package com.example.myproject.service;

import com.example.myproject.SMSService;
import com.example.myproject.domain.SendSms;
import com.example.myproject.domain.Sms;
import com.example.myproject.domain.Template;
import com.example.myproject.domain.enumeration.ContentType;
import com.example.myproject.domain.enumeration.MessageType;
import com.example.myproject.repository.SendSmsRepository;
import com.example.myproject.web.rest.dto.ProcessResult;
import com.example.myproject.web.rest.dto.SendMessageResult;
import com.example.myproject.web.rest.dto.SmsUpdateDTO;
import com.example.myproject.web.rest.dto.VariableDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.RateLimiter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceContext;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SmsBulkService {

    private static final Logger log = LoggerFactory.getLogger(SmsBulkService.class);
    private static final int CHUNK_SIZE = 5_000;
    private final RateLimiter rateLimiter = RateLimiter.create(20.0);
    private static final int BATCH_SIZE = 100;
    private final ObjectMapper mapper = new ObjectMapper();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private SMSService smsService;

    @Autowired
    private SendWhatsappService sendWhatsappService;

    @Autowired
    @Qualifier("bulkSmsExecutor")
    private Executor bulkExecutor;

    private final SendSmsRepository sendSmsRepository;

    @Autowired
    private ThreadPoolTaskExecutor bulkSmsExecutor;

    @PersistenceContext
    private EntityManager em;

    public SmsBulkService(SendSmsRepository sendSmsRepository) {
        this.sendSmsRepository = sendSmsRepository;
    }

    /**
     * Insère en batch tous les SMS via JDBC, récupère les IDs générés,
     * puis lance le traitement asynchrone (chunk + envoi + batch update) sur le même pool.
     */
    @Async("bulkSmsExecutor")
    @Transactional
    public void insertAndProcess(List<Sms> smsList, boolean test, Long sendSmsId, Long templateId, String login) {
        if (smsList == null || smsList.isEmpty()) {
            log.info("[BULK] Liste de SMS vide, aucun traitement nécessaire");
            return;
        }

        SendSms sendSms = sendSmsRepository.findById(sendSmsId).orElseThrow(() -> new EntityNotFoundException("SendSms non trouvé"));
        Template template = templateId != null ? entityManager.find(Template.class, templateId) : null;

        log.info("[BULK] Démarrage du traitement de {} SMS pour SendSmsId={}", smsList.size(), sendSmsId);

        List<CompletableFuture<ProcessResult>> futures = smsList
            .stream()
            .map(
                sms ->
                    CompletableFuture.supplyAsync(
                        () -> retryableProcessSingleSms(sms, test, template, sendSms.getType(), login),
                        bulkSmsExecutor
                    )
            )
            .toList();

        List<SmsUpdateDTO> batchUpdates = new ArrayList<>(smsList.size());
        int successCount = 0;
        int failCount = 0;
        String LastError = null;
        for (int i = 0; i < smsList.size(); i++) {
            Sms sms = smsList.get(i);
            try {
                ProcessResult result = futures.get(i).join();
                batchUpdates.add(new SmsUpdateDTO(sms.getId(), result.isSuccess(), result.getMessageId()));
                if (result.isSuccess()) {
                    successCount++;
                } else {
                    failCount++;
                    LastError = result.getError();
                    logLastError(sms.getId(), result.getException());
                }
            } catch (Exception e) {
                failCount++;
                batchUpdates.add(new SmsUpdateDTO(sms.getId(), false, null));
                logLastError(sms.getId(), e);
            }
        }

        batchUpdateSmsSendStatus(batchUpdates);
        log.info("[BULK] Traitement terminé : {} succès, {} échecs", successCount, failCount);

        updateSendSmsStatus(sendSms, successCount, failCount, LastError);
    }

    // === Utilitaires batch update
    private void batchUpdateSmsSendStatus(List<SmsUpdateDTO> updates) {
        if (updates.isEmpty()) return;
        String sql = "UPDATE sms SET status = ?, is_sent = ?, message_id = ?, content_type = ?, send_date = ? WHERE id = ?";
        List<Object[]> batchArgs = updates
            .stream()
            .map(
                dto ->
                    new Object[] {
                        dto.success ? "SENT" : "FAILED",
                        dto.success,
                        dto.messageId,
                        ContentType.TEMPLATE.name(),
                        Timestamp.from(Instant.now()),
                        dto.smsId,
                    }
            )
            .toList();
        try {
            jdbcTemplate.batchUpdate(sql, batchArgs);
            log.info("[BULK] Batch update réalisé sur {} SMS", updates.size());
        } catch (Exception e) {
            log.warn("[BULK] Erreur lors du batch update : {}", e.getMessage());
        }
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    public ProcessResult retryableProcessSingleSms(Sms sms, boolean test, Template template, MessageType messageType, String login) {
        Long smsId = sms.getId();
        String to = sms.getReceiver();
        String messageId = null;
        try {
            rateLimiter.acquire();
            if (test) return new ProcessResult(true, null, null, null);
            boolean result;
            if (messageType == MessageType.SMS) {
                result = smsService.goforSend(sms.getBatch().getSender(), to, sms.getMsgdata());
                return new ProcessResult(result, null, null, null);
            } else {
                List<VariableDTO> varsList = parseVarsJson(sms.getVars());
                SendMessageResult sendResult = sendWhatsappService.sendMessageAndGetId(to, template, varsList, login);
                if (sendResult.isSuccess()) {
                    return new ProcessResult(true, null, sendResult.getMessageId(), null);
                } else {
                    return new ProcessResult(false, new Exception(sendResult.getError()), null, sendResult.getError());
                }
            }
        } catch (Exception ex) {
            return new ProcessResult(false, ex, null, ex.getMessage());
        }
    }

    private void updateSendSmsStatus(SendSms sendSms, int successCount, int failCount, String lastError) {
        try {
            int total = successCount + failCount;
            sendSms.setTotalSuccess(successCount);
            sendSms.setTotalFailure(failCount);
            sendSms.setSuccessRate(total == 0 ? 0 : (successCount * 100.0) / total);
            sendSms.setFailureRate(total == 0 ? 0 : (failCount * 100.0) / total);
            sendSms.setIsSent(failCount <= 0);
            sendSms.setLast_error(lastError);
            sendSms.setInprocess(false);
            sendSmsRepository.save(sendSms);
            log.info("[BULK] Statut SendSms mis à jour : {} succès, {} échecs.", successCount, failCount);
        } catch (Exception e) {
            log.warn("[BULK] Erreur lors de la mise à jour du status SendSms | {}", e.getMessage());
        }
    }

    private void logLastError(Long smsId, Exception ex) {
        if (ex == null) return;
        try {
            jdbcTemplate.update("UPDATE sms SET last_error = ? WHERE id = ?", ex.getMessage(), smsId);
        } catch (Exception e) {
            log.warn("[BULK] Erreur lors de la journalisation de l'erreur du SMS id={} | {}", smsId, e.getMessage());
        }
    }

    // Parse les variables JSON pour WA
    private List<VariableDTO> parseVarsJson(String varsJson) {
        if (varsJson == null || varsJson.isBlank()) return Collections.emptyList();
        try {
            return mapper.readValue(varsJson, new TypeReference<List<VariableDTO>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    @Async("bulkInsertExecutor")
    @Transactional
    public void insert(List<Sms> smsList, SendSms sendSms) {
        final int BATCH_SIZE = 50;
        log.info("Début de l’insertion asynchrone de {} SMS", smsList.size());

        sendSms.setInprocess(true);
        sendSmsRepository.save(sendSms);

        List<Object[]> batchArgs = new ArrayList<>();
        try {
            for (int i = 0; i < smsList.size(); i++) {
                Sms sms = smsList.get(i);
                batchArgs.add(
                    new Object[] {
                        sms.getBatch().getId(),
                        sms.getSender(),
                        sms.getReceiver(),
                        sms.getMsgdata(),
                        sms.getTotalMessage(),
                        sms.getSent(),
                        Timestamp.from(Optional.ofNullable(sms.getSendDate()).orElse(Instant.now())),
                        sms.getStatus(),
                        sms.getBulkId(),
                        Timestamp.from(Optional.ofNullable(sms.getBulkCreatedAt()).orElse(Instant.now())),
                        sms.getVars(),
                        sms.getTemplate_id(),
                        sms.getType().name(),
                        sms.getDeliveryStatus(),
                        sms.getNamereceiver(),
                    }
                );

                if (batchArgs.size() == BATCH_SIZE || i == smsList.size() - 1) {
                    insertBatch(batchArgs);
                    batchArgs.clear();
                }
            }
            log.info("Insertion asynchrone terminée sans erreur.");
        } catch (Exception ex) {
            log.error("Erreur lors de l’insertion asynchrone des SMS", ex);
            sendSms.setInprocess(false);
            sendSmsRepository.save(sendSms);
            throw ex;
        }

        sendSms.setInprocess(false);
        sendSmsRepository.save(sendSms);
    }

    private void insertBatch(List<Object[]> batchArgs) {
        String sql =
            """
                INSERT INTO sms (
                    send_sms_id, sender, receiver, msgdata,
                    total_message, is_sent, send_date, status,
                    bulk_id, bulk_created_at, vars, template_id, type,delivery_status,namereceiver
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,?,?)
            """;
        jdbcTemplate.batchUpdate(sql, batchArgs);
        log.info("Batch de {} SMS insérés.", batchArgs.size());
    }
}
