package com.example.myproject.repository;

import com.example.myproject.domain.Sms;
import com.example.myproject.domain.enumeration.MessageType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SmsRepository extends JpaRepository<Sms, Long> {
    long countByBatch_BulkId(String bulkId);
    long countByBatch_BulkIdAndStatus(String bulkId, String status);
    long countByBulkId(String bulkId);
    Page<Sms> findBySenderOrReceiverOrderBySendDateAsc(String sender, String receiver, Pageable pageable);
    long countByBatch_Id(Long sendSmsId);
    List<Sms> findAllByMessageIdIn(List<String> messageIds);

    @Modifying
    @Query(value = "DELETE FROM sms", nativeQuery = true)
    int deleteAllSms();

    Page<Sms> findByBulkId(String bulkId, Pageable pageable);
    Optional<Sms> findByMessageId(String messageId);

    @Query(
        """
        SELECT s FROM Sms s
         WHERE s.batch.id = :sendSmsId
        """
    )
    Page<Sms> findBysendSmsId(Long sendSmsId, Pageable pageable);

    @Query(
        """
        SELECT s FROM Sms s
         WHERE s.batch.id  = :bulkId
           AND (
             LOWER(s.receiver)  LIKE CONCAT('%', LOWER(:term), '%')
             OR LOWER(s.status) LIKE CONCAT('%', LOWER(:term), '%')
             OR LOWER(s.msgdata) LIKE CONCAT('%', LOWER(:term), '%')
           )
        """
    )
    Page<Sms> searchByBulkIdAndTerm(@Param("bulkId") Long bulkId, @Param("term") String term, Pageable pageable);

    /**
     * Nombre de lignes Sms envoyées (status = "SENT") pour ce bulkId.
     */
    List<Sms> findByBulkIdAndDeliveryStatusIn(String bulkId, List<String> statuses);
    List<Sms> findByBatch_Id(Long sendSmsId);
    long countByBulkIdAndStatus(String bulkId, String status);

    Page<Sms> findByChatIdOrderBySendDateAsc(Long chatId, Pageable pageable);
}
