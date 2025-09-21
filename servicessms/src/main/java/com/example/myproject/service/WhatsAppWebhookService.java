package com.example.myproject.service;

import com.example.myproject.domain.*;
import com.example.myproject.domain.enumeration.Channel;
import com.example.myproject.domain.enumeration.ContentType;
import com.example.myproject.domain.enumeration.Direction;
import com.example.myproject.domain.enumeration.MessageType;
import com.example.myproject.repository.*;
import com.example.myproject.service.helper.PhoneNumberHelper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WhatsAppWebhookService {

    private final Logger log = LoggerFactory.getLogger(WhatsAppWebhookService.class);
    private final SendSmsRepository sendSmsRepository;
    private final SmsRepository smsRepository;
    private final ChatService chatService;
    private final ContactRepository contactRepository;
    private final MessageDeliveryStatusRepository messageDeliveryStatusRepository;
    ObjectMapper mapper = new ObjectMapper();

    public WhatsAppWebhookService(
        SendSmsRepository sendSmsRepository,
        SmsRepository smsRepository,
        ChatService chatService,
        ContactRepository contactRepository,
        MessageDeliveryStatusRepository messageDeliveryStatusRepository
    ) {
        this.sendSmsRepository = sendSmsRepository;
        this.smsRepository = smsRepository;
        this.chatService = chatService;
        this.contactRepository = contactRepository;
        this.messageDeliveryStatusRepository = messageDeliveryStatusRepository;
    }

    @Transactional
    public void processWebhook(JsonNode value) {
        log.info("Webhook WhatsApp reçu : {} messages, {} statuts", value.path("messages").size(), value.path("statuses").size());
        processIncomingMessages(value);
        processStatuses(value);
    }

    private void processIncomingMessages(JsonNode value) {
        if (!value.has("messages")) return;

        List<Sms> smsToSave = new ArrayList<>();
        List<Chat> chatsToUpdate = new ArrayList<>();

        for (JsonNode msg : value.path("messages")) {
            try {
                String prettyJson = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(msg);
                System.out.println("Webhook WhatsApp msg :\n" + prettyJson);
            } catch (Exception e) {
                System.out.println("Webhook WhatsApp msg : " + msg.toString());
            }

            String typeStr = msg.path("type").asText();
            boolean isButton = false;
            String buttonName;
            String originMsgId = null;

            // 1. Cas bouton quick reply ou interactive button
            if ("button".equals(typeStr) && msg.has("button")) {
                isButton = true;
                buttonName = msg.path("button").path("text").asText(null);
                originMsgId = msg.path("context").path("id").asText(null);
            } else if ("interactive".equals(typeStr) && msg.has("interactive")) {
                JsonNode interactive = msg.path("interactive");
                if ("button_reply".equals(interactive.path("type").asText())) {
                    isButton = true;
                    buttonName = interactive.path("button_reply").path("title").asText(null);
                    originMsgId = msg.path("context").path("id").asText(null);
                } else {
                    buttonName = null;
                }
            } else {
                buttonName = null;
            }

            if (isButton && originMsgId != null) {
                // Cas bouton : on update le SMS existant
                smsRepository
                    .findByMessageId(originMsgId)
                    .ifPresent(existingSms -> {
                        // MAJ compteur dans SendSms parent
                        SendSms sendSms = existingSms.getBatch();
                        if (sendSms != null) {
                            // --- Stockage compteur sous forme texte JSON ---
                            Map<String, Integer> counters = new HashMap<>();
                            if (sendSms.getReactionCounters() != null && !sendSms.getReactionCounters().isEmpty()) {
                                try {
                                    counters = new ObjectMapper().readValue(sendSms.getReactionCounters(), new TypeReference<>() {});
                                } catch (Exception ignore) {}
                            }
                            counters.put(buttonName, counters.getOrDefault(buttonName, 0) + 1);
                            try {
                                sendSms.setReactionCounters(new ObjectMapper().writeValueAsString(counters));
                            } catch (Exception ignore) {}
                            sendSmsRepository.save(sendSms);
                        }
                    });
            } else {
                // Cas classique : nouveau message entrant
                String msgId = msg.path("id").asText();
                if (smsRepository.findByMessageId(msgId).isPresent()) continue;

                String from = msg.path("from").asText();
                String content = getContent(msg, typeStr);

                String contactName = extractContactName(value);
                String normalized = PhoneNumberHelper.normalizePhoneNumber(from);

                Contact contact = findOrCreateContact(normalized, contactName);
                Chat chat = chatService.getOrCreateChat(contact, Channel.WHATSAPP);

                Sms sms = buildInboundSms(msg, chat, msgId, typeStr, content);
                smsToSave.add(sms);
                chat.setLastUpdated(Instant.now());
                chatsToUpdate.add(chat);
            }
        }
        if (!smsToSave.isEmpty()) smsRepository.saveAll(smsToSave);
        if (!chatsToUpdate.isEmpty()) chatService.saveAll(chatsToUpdate);
    }

    private void processStatuses(JsonNode value) {
        if (!value.has("statuses")) return;

        Map<String, MessageDeliveryStatus> lastStatusByMessageId = new HashMap<>();
        for (JsonNode st : value.path("statuses")) {
            String messageId = st.path("id").asText();
            String newStatus = st.path("status").asText().toLowerCase();
            String errorTitle = null, errorDetails = null;
            if ("failed".equals(newStatus) && st.has("errors")) {
                JsonNode error = st.path("errors").get(0);
                errorTitle = error.path("title").asText("");
                errorDetails = error.path("details").asText("");
            }
            String phone = st.path("recipient_id").asText("");

            MessageDeliveryStatus status = new MessageDeliveryStatus();
            status.setMessageId(messageId);
            status.setStatus(newStatus);
            status.setErrorTitle(errorTitle);
            status.setErrorDetails(errorDetails);
            status.setPhone(phone);
            status.setReceivedAt(Instant.now());
            status.setProcessedAt(null);

            lastStatusByMessageId.put(messageId, status);
        }
        List<MessageDeliveryStatus> toSave = new ArrayList<>();
        for (Map.Entry<String, MessageDeliveryStatus> entry : lastStatusByMessageId.entrySet()) {
            String messageId = entry.getKey();
            MessageDeliveryStatus latestStatus = entry.getValue();

            List<MessageDeliveryStatus> statusesInDb = messageDeliveryStatusRepository.findAllByMessageId(messageId);
            if (!statusesInDb.isEmpty()) {
                for (MessageDeliveryStatus statusInDb : statusesInDb) {
                    statusInDb.setStatus(latestStatus.getStatus());
                    statusInDb.setErrorTitle(latestStatus.getErrorTitle());
                    statusInDb.setErrorDetails(latestStatus.getErrorDetails());
                    statusInDb.setPhone(latestStatus.getPhone());
                    statusInDb.setReceivedAt(latestStatus.getReceivedAt());
                    statusInDb.setProcessedAt(null);
                }
                toSave.addAll(statusesInDb);
            } else {
                toSave.add(latestStatus);
            }
        }

        if (!toSave.isEmpty()) messageDeliveryStatusRepository.saveAll(toSave);
    }

    private Contact findOrCreateContact(String phone, String name) {
        return contactRepository
            .findByContelephone(phone)
            .orElseGet(() -> {
                Contact c = new Contact();
                c.setContelephone(phone);
                c.setConnom(name);
                return contactRepository.save(c);
            });
    }

    private String extractContactName(JsonNode value) {
        JsonNode contacts = value.path("contacts");
        if (contacts.isArray() && !contacts.isEmpty()) {
            return contacts.get(0).path("profile").path("name").asText(null);
        }
        return null;
    }

    private Sms buildInboundSms(JsonNode msg, Chat chat, String msgId, String typeStr, String content) {
        Sms sms = new Sms();
        sms.setChat(chat);
        sms.setBatch(null);
        sms.setMessageId(msgId);
        sms.setDirection(Direction.INBOUND);
        sms.setType(MessageType.WHATSAPP);
        sms.setContentType(
            msg.has("template")
                ? ContentType.TEMPLATE
                : msg.has("image") ? ContentType.MEDIA_IMAGE : msg.has("video") ? ContentType.MEDIA_VIDEO : ContentType.PLAIN_TEXT
        );
        sms.setMsgdata(content);
        sms.setSendDate(Instant.ofEpochSecond(msg.path("timestamp").asLong()));
        sms.setDeliveryStatus(null);
        return sms;
    }

    private String getContent(JsonNode msg, String typeStr) {
        return "text".equals(typeStr) ? msg.path("text").path("body").asText() : msg.path(typeStr).path("id").asText();
    }

    public void incrementSendSmsTextCounter(SendSms sendSms, String textButton) {
        if (textButton == null) return;
        String json = sendSms.getVars();
        Map<String, Integer> stats;

        try {
            if (json == null || json.trim().isEmpty()) {
                stats = new HashMap<>();
            } else {
                stats = new ObjectMapper().readValue(json, HashMap.class);
            }
        } catch (Exception e) {
            stats = new HashMap<>();
        }

        // Incrémente ou initialise à 1
        stats.put(textButton, stats.getOrDefault(textButton, 0) + 1);

        // Sauvegarde dans le champ text de sendsms
        try {
            String updatedJson = new ObjectMapper().writeValueAsString(stats);
            sendSms.setVars(updatedJson);
        } catch (Exception e) {
            // En cas d'erreur, on ne fait rien
        }
    }
}
