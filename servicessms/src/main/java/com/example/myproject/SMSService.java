package com.example.myproject;

import com.example.myproject.domain.SendSms;
import com.example.myproject.domain.Sms;
import com.example.myproject.domain.enumeration.MessageType;
import com.example.myproject.repository.ChatRepository;
import com.example.myproject.repository.SendSmsRepository;
import com.example.myproject.repository.SmsRepository;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.List;
import org.apache.camel.CamelContext;
import org.apache.camel.Exchange;
import org.apache.camel.ExchangePattern;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.ExchangeBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
public class SMSService {

    @Autowired
    private CamelContext context;

    @Autowired
    private ProducerTemplate template;

    private final SmsRepository smsRepository;
    private final SendSmsRepository sendSmsRepository;
    private final Logger log = LoggerFactory.getLogger(SMSService.class);

    @Autowired
    private ChatRepository chatRepository;

    public SMSService(SmsRepository smsRepository, SendSmsRepository sendSmsRepository) {
        this.smsRepository = smsRepository;
        this.sendSmsRepository = sendSmsRepository;
    }

    public boolean executeAndLog(Sms sendSms, String numero) {
        try {
            boolean ok = goforSend(sendSms.getSender(), numero, sendSms.getMsgdata());
            if (ok) {
                log.info("SMS #{} envoyé à {}", sendSms.getId(), numero);
            } else {
                log.error("Échec envoi de SMS #{} vers {}", sendSms.getId(), numero);
            }
            return ok;
        } catch (Exception ex) {
            log.error("Exception lors de l'envoi de SMS #{} à {}: {}", sendSms.getId(), numero, ex.getMessage());
            return false;
        }
    }

    private Exchange sendTextMessage(ProducerTemplate template, String sourceAddress, String destinationAddress, String message) {
        var exchange = ExchangeBuilder.anExchange(context)
            .withHeader("CamelSmppDestAddr", List.of(destinationAddress))
            .withHeader("CamelSmppSourceAddr", sourceAddress)
            .withPattern(ExchangePattern.InOnly)
            .withBody(message)
            .build();

        // exceptions are not thrown from this method
        // exceptions are stored in Exchange#setException()
        return template.send("smpp://{{camel.component.smpp.configuration.host}}", exchange);
    }

    public boolean goforSend(String sourceAddress, String destinationAddress, String message) {
        boolean res = false;
        try {
            var exchange = sendTextMessage(template, sourceAddress, destinationAddress, message);
            if (exchange.getException() == null) {
                log.info("Message Id - {}", exchange.getMessage().getHeader("CamelSmppId"));
                res = true;
            } else {
                log.error("Could not send message", exchange.getException());
            }
        } catch (Exception e) {
            log.error("Could not send message Exception :{}", e.getMessage());
        }
        return res;
    }

    @PostConstruct
    public void init() {
        // Initialization logic after dependencies are injected
        log.info("SMS SERVICE CONSTRUCTION");
    }

    @Async
    @Transactional
    public void deleteAllSendSmsAsync() {
        try {
            // Étape 1 : Supprimer les lignes dépendantes (par exemple, sms_log)
            int deletedLogs = smsRepository.deleteAllSms();
            log.info("Deleted {} sms_log records", deletedLogs);

            // Étape 2 : Supprimer toutes les lignes de send_sms
            int deletedCount = sendSmsRepository.deleteAllSendSms();
            int deletedChat = chatRepository.deleteAllChat();
            log.info("Deleted {} send_sms records", deletedCount);
        } catch (Exception e) {
            log.error("Error during async deletion of send_sms: {}", e.getMessage(), e);

            throw new RuntimeException("Deletion failed", e);
        }
    }

    public Sms createSms(Sms sms) {
        sms.setSendDate(Instant.now());
        sms.setSent(false);
        return smsRepository.save(sms);
    }

    public Page<Sms> getMessagesByChatId(Long chatId, Pageable pageable) {
        return smsRepository.findByChatIdOrderBySendDateAsc(chatId, pageable);
    }

    public Page<Sms> getAllSms(Pageable pageable) {
        return smsRepository.findAll(pageable);
    }
}
