package com.example.myproject.service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageDeliveryStatusSyncService {

    private final Logger log = LoggerFactory.getLogger(MessageDeliveryStatusSyncService.class);
    private static final int BATCH_SIZE = 5000;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final AtomicBoolean running = new AtomicBoolean(false);

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void syncMessageDeliveryStatus() {
        if (!running.compareAndSet(false, true)) {
            log.warn("Schedule déjà en cours, on saute cette exécution !");
            return;
        }

        long start = System.currentTimeMillis();
        List<Long> idsToProcess = List.of();

        try {
            // 1. Récupération des IDs de message_delivery_status à traiter
            idsToProcess = jdbcTemplate.queryForList(
                """
                SELECT mds.id
                FROM message_delivery_status mds
                JOIN sms s ON s.message_id = mds.message_id
                WHERE mds.processed_at IS NULL
                LIMIT ?
                """,
                Long.class,
                BATCH_SIZE
            );

            if (idsToProcess.isEmpty()) return;

            log.info(">>> Début du schedule syncMessageDeliveryStatus ({} lignes à traiter) à {}", idsToProcess.size(), Instant.now());

            // 2. Récupération des send_sms_id concernés
            Set<Long> batchIds = new HashSet<>();
            for (Long statusId : idsToProcess) {
                Long sendSmsId = jdbcTemplate.queryForObject(
                    """
                    SELECT s.send_sms_id
                    FROM sms s
                    JOIN message_delivery_status mds ON s.message_id = mds.message_id
                    WHERE mds.id = ?
                    """,
                    Long.class,
                    statusId
                );
                if (sendSmsId != null) batchIds.add(sendSmsId);
            }

            // 3. Mise à jour des statuts dans sms
            for (Long statusId : idsToProcess) {
                jdbcTemplate.update(
                    """
                    UPDATE sms s
                    SET delivery_status = mds.status,
                        last_error = CASE
                            WHEN mds.error_title IS NOT NULL THEN mds.error_title || ' - ' || mds.error_details
                            ELSE NULL
                        END
                    FROM message_delivery_status mds
                    WHERE s.message_id = mds.message_id
                      AND mds.id = ?
                    """,
                    statusId
                );
            }

            // 4. Marquer les statuts comme traités
            for (Long statusId : idsToProcess) {
                jdbcTemplate.update(
                    """
                    UPDATE message_delivery_status
                    SET processed_at = now()
                    WHERE id = ?
                    """,
                    statusId
                );
            }

            // 5. Mettre à jour send_sms (totaux + delivery_status)
            for (Long sendSmsId : batchIds) {
                // 5.1 Mise à jour des totaux
                jdbcTemplate.update(
                    """
                    UPDATE send_sms s
                    SET
                        total_sent = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'sent'), 0),
                        total_delivered = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'delivered'), 0),
                        total_read = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'read'), 0),
                        total_pending = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'pending'), 0),
                        total_failed = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'failed'), 0)
                    WHERE s.id = ?
                    """,
                    sendSmsId
                );

                // 5.2 Mise à jour du statut global
                jdbcTemplate.update(
                    """
                    UPDATE send_sms s SET delivery_status = sub.status
                    FROM (
                        SELECT
                            id,
                            total_sent,
                            total_delivered,
                            total_read,
                            total_pending,
                            total_failed,
                            total_sent + total_delivered + total_read + total_pending + total_failed AS total_all,
                            CASE
                                WHEN total_read > 0 AND total_read = total_sent + total_delivered + total_read + total_pending + total_failed THEN 'read'
                                WHEN total_delivered > 0 AND total_delivered = total_sent + total_delivered + total_read + total_pending + total_failed THEN 'delivered'
                                WHEN total_failed > 0 THEN 'failed'
                                WHEN total_pending > 0 THEN 'pending'
                                WHEN total_sent > 0 THEN 'sent'
                                ELSE 'pending'
                            END AS status
                        FROM send_sms
                        WHERE id = ?
                    ) sub
                    WHERE s.id = sub.id
                    """,
                    sendSmsId
                );
            }
        } catch (Exception e) {
            log.error("Erreur pendant le schedule syncMessageDeliveryStatus", e);
        } finally {
            running.set(false);
            if (!idsToProcess.isEmpty()) {
                log.info(
                    "<<< Fin du schedule syncMessageDeliveryStatus à {} (durée: {} ms)",
                    Instant.now(),
                    System.currentTimeMillis() - start
                );
            }
        }
    }

    @Scheduled(cron = "0 0 3 * * *") // Tous les jours à 3h du matin
    @Transactional
    public void purgeOldDeliveryStatuses() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(14));
        int batchSize = 5000; // Ajuste selon la capacité de ton infra
        log.info(">>> Début du  purgeOldDeliveryStatuses à {}", Instant.now());
        int deleted;
        do {
            deleted = jdbcTemplate.update(
                """
                    DELETE FROM message_delivery_status
                    WHERE processed_at < ?
                    LIMIT ?
                """,
                cutoff,
                batchSize
            );
        } while (deleted == batchSize);
    }

    @Transactional
    public void updateSendSmsStatus(Long sendSmsId) {
        if (sendSmsId == null) {
            log.warn("Aucun ID fourni pour updateSendSmsStatus");
            return;
        }

        try {
            // 1. Mise à jour des totaux (compteurs par statut)
            jdbcTemplate.update(
                """
                UPDATE send_sms s
                SET
                    total_sent = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'sent'), 0),
                    total_delivered = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'delivered'), 0),
                    total_read = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'read'), 0),
                    total_pending = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'pending'), 0),
                    total_failed = COALESCE((SELECT COUNT(*) FROM sms WHERE send_sms_id = s.id AND delivery_status = 'failed'), 0)
                WHERE s.id = ?
                """,
                sendSmsId
            );

            // 2. Mise à jour du statut global (delivery_status)
            jdbcTemplate.update(
                """
                UPDATE send_sms s SET delivery_status = sub.status
                FROM (
                    SELECT
                        id,
                        total_sent,
                        total_delivered,
                        total_read,
                        total_pending,
                        total_failed,
                        total_sent + total_delivered + total_read + total_pending + total_failed AS total_all,
                        CASE
                            WHEN total_read > 0 AND total_read = (total_sent + total_delivered + total_read + total_pending + total_failed) THEN 'read'
                            WHEN total_delivered > 0 AND total_delivered = (total_sent + total_delivered + total_read + total_pending + total_failed) THEN 'delivered'
                            WHEN total_failed > 0 THEN 'failed'
                            WHEN total_pending > 0 THEN 'pending'
                            WHEN total_sent > 0 THEN 'sent'
                            ELSE 'pending'
                        END AS status
                    FROM send_sms
                    WHERE id = ?
                ) sub
                WHERE s.id = sub.id
                """,
                sendSmsId
            );

            log.info("✅ Mise à jour réussie du statut de send_sms id={}", sendSmsId);
        } catch (Exception e) {
            log.error("❌ Erreur lors de la mise à jour du send_sms id={}", sendSmsId, e);
        }
    }

    @Transactional
    public void syncDeliveryStatusBySendSmsId(Long sendSmsId) {
        if (sendSmsId == null) {
            log.warn("Aucun ID fourni pour syncDeliveryStatusBySendSmsId");
            return;
        }

        try {
            // 1. Récupérer tous les IDs de message_delivery_status liés à ce send_sms_id et non encore traités
            List<Long> statusIds = jdbcTemplate.queryForList(
                """
                    SELECT mds.id
                    FROM message_delivery_status mds
                    JOIN sms s ON s.message_id = mds.message_id
                    WHERE s.send_sms_id = ? AND mds.processed_at IS NULL
                """,
                Long.class,
                sendSmsId
            );

            if (statusIds.isEmpty()) {
                log.info("Aucun status à synchroniser pour send_sms_id={}", sendSmsId);
                return;
            }

            // 2. Mise à jour des SMS avec les nouveaux statuts
            for (Long statusId : statusIds) {
                jdbcTemplate.update(
                    """
                    UPDATE sms s
                    SET delivery_status = mds.status,
                        last_error = CASE
                            WHEN mds.error_title IS NOT NULL THEN mds.error_title || ' - ' || mds.error_details
                            ELSE NULL
                        END
                    FROM message_delivery_status mds
                    WHERE s.message_id = mds.message_id
                      AND mds.id = ?
                    """,
                    statusId
                );
            }

            // 3. Marquer comme traités
            for (Long statusId : statusIds) {
                jdbcTemplate.update(
                    """
                    UPDATE message_delivery_status
                    SET processed_at = now()
                    WHERE id = ?
                    """,
                    statusId
                );
            }

            // 4. Mettre à jour les totaux et statut global
            updateSendSmsStatus(sendSmsId);

            log.info("✅ Synchronisation terminée pour send_sms_id={} ({} statuts traités)", sendSmsId, statusIds.size());
        } catch (Exception e) {
            log.error("❌ Erreur lors de la synchronisation du statut de delivery pour send_sms_id={}", sendSmsId, e);
        }
    }

    @Transactional
    public void deleteSendSmsWithMessages(Long sendSmsId) {
        jdbcTemplate.update("DELETE FROM sms WHERE send_sms_id = ?", sendSmsId);
        jdbcTemplate.update("DELETE FROM send_sms WHERE id = ?", sendSmsId);
        log.info("Suppression du send_sms {} et de ses messages associées terminée", sendSmsId);
    }
}
