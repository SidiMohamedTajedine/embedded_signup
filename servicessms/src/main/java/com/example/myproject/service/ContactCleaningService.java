package com.example.myproject.service;

import com.example.myproject.domain.Contact;
import com.example.myproject.repository.ContactRepository;
import com.example.myproject.repository.GroupedecontactRepository;
import com.example.myproject.repository.ImportHistoryRepository;
import com.example.myproject.service.dto.ProgressTracker;
import com.example.myproject.web.rest.ContactResource;
import com.example.myproject.web.rest.dto.CleanPreparationResult;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ContactCleaningService {

    private final Logger log = LoggerFactory.getLogger(ContactResource.class);
    private final ContactRepository contactRepository;
    private final GroupedecontactRepository groupedecontactRepository;
    private final ProgressTracker progressTracker;
    private final ImportHistoryRepository importHistoryRepository;
    private final TaskExecutor bulkInsertExecutor;

    public ContactCleaningService(
        ContactRepository contactRepository,
        GroupedecontactRepository groupedecontactRepository,
        ProgressTracker progressTracker,
        ImportHistoryRepository importHistoryRepository,
        @Qualifier("bulkInsertExecutor") TaskExecutor bulkInsertExecutor
    ) {
        this.contactRepository = contactRepository;
        this.groupedecontactRepository = groupedecontactRepository;
        this.progressTracker = progressTracker;
        this.importHistoryRepository = importHistoryRepository;
        this.bulkInsertExecutor = bulkInsertExecutor;
    }

    public CleanPreparationResult prepareContacts(MultipartFile file, Long groupId, String login) {
        List<Contact> validContacts = new ArrayList<>();
        // Parsing et validation ici (comme ton code actuel)

        // Une fois que la liste est prête :
        UUID progressId = UUID.randomUUID();
        progressTracker.init(progressId.toString(), validContacts.size());

        return new CleanPreparationResult(validContacts, groupId, progressId.toString());
    }

    @Async("bulkInsertExecutor")
    public void insertContactsAsync(List<Contact> contacts, String login, String progressId) {
        int totalContacts = contacts.size();
        int batchSize = calculateOptimalBatchSize(totalContacts);
        int totalBatches = (int) Math.ceil((double) totalContacts / batchSize);

        log.info(
            "Starting async insertion for {} contacts with progressId {} using {} batches of size {}",
            totalContacts,
            progressId,
            totalBatches,
            batchSize
        );

        try {
            // Initialize progress tracking
            progressTracker.init(progressId, totalContacts);
            updateImportHistoryStatus(progressId, "PROCESSING");

            // Process contacts in optimal batch sizes
            AtomicInteger successCount = new AtomicInteger(0);
            CountDownLatch latch = new CountDownLatch(totalBatches);

            for (int i = 0; i < totalContacts; i += batchSize) {
                final int batchIndex = i;
                final int finalBatchSize = Math.min(batchSize, totalContacts - i);

                bulkInsertExecutor.execute(() -> {
                    try {
                        List<Contact> batch = contacts.subList(batchIndex, batchIndex + finalBatchSize);

                        // Prepare contacts for insertion
                        batch.forEach(c -> {
                            c.setUser_login(login);
                            c.setProgressId(progressId);
                            c.getGroupedecontacts().forEach(gc -> gc.setContact(c));
                        });

                        // Save batch with dedicated transaction
                        int inserted = saveBatchWithNewTransaction(batch);
                        successCount.addAndGet(inserted);

                        // Update progress
                        progressTracker.increment(progressId, inserted);
                        log.info("Batch {}/{}: Inserted {} contacts successfully", (batchIndex / batchSize) + 1, totalBatches, inserted);
                    } catch (Exception e) {
                        log.error("Error in batch starting at index {}: {}", batchIndex, e.getMessage(), e);
                    } finally {
                        latch.countDown();
                    }
                });
            }

            // Wait for all batches to complete
            boolean completed = latch.await(2, TimeUnit.HOURS);

            // Update final status
            if (completed) {
                updateImportHistoryStatus(progressId, "COMPLETED");
                log.info(
                    "Completed async insertion for progressId {}: {} of {} contacts inserted",
                    progressId,
                    successCount.get(),
                    totalContacts
                );
            } else {
                updateImportHistoryStatus(progressId, "TIMEOUT");
                log.warn(
                    "Timeout during async insertion for progressId {}: {} of {} contacts inserted",
                    progressId,
                    successCount.get(),
                    totalContacts
                );
            }
        } catch (Exception e) {
            log.error("Error in async insertion for progressId {}: {}", progressId, e.getMessage(), e);
            updateImportHistoryStatus(progressId, "FAILED");
            throw new RuntimeException("Insertion failed", e);
        } finally {
            progressTracker.complete(progressId);
        }
    }

    /**
     * Calculate optimal batch size based on total records
     */
    private int calculateOptimalBatchSize(int totalRecords) {
        if (totalRecords <= 1000) return 100;
        if (totalRecords <= 10000) return 500;
        if (totalRecords <= 100000) return 1000;
        return 2000; // For very large imports
    }

    /**
     * Update import history status with new transaction
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateImportHistoryStatus(String bulkId, String status) {
        importHistoryRepository
            .findByBulkId(bulkId)
            .ifPresent(importHistory -> {
                importHistory.setStatus(status);
                importHistoryRepository.save(importHistory);
                log.info("Updated ImportHistory status to {} for bulkId {}", status, bulkId);
            });
    }

    /**
     * Save a batch of contacts with a new transaction and error handling
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int saveBatchWithNewTransaction(List<Contact> batch) {
        try {
            List<Contact> savedContacts = contactRepository.saveAll(batch);
            contactRepository.flush();
            return savedContacts.size();
        } catch (Exception e) {
            log.error("Error saving batch: {}", e.getMessage());
            throw e; // Re-throw to allow proper error handling in parent method
        }
    }

    @Async
    @Transactional
    public void deleteAllContactsAsync() {
        try {
            long totalCount = contactRepository.count();
            // Étape 1 : Supprimer tous les Groupedecontact
            groupedecontactRepository.deleteAllGroupedecontacts();
            log.info("Deleted all groupedecontacts");
            importHistoryRepository.deleteAllImports();
            // Étape 2 : Supprimer tous les Contact
            contactRepository.deleteAllContacts();
            log.info("Deleted {} contacts", totalCount);
        } catch (Exception e) {
            log.error("Error during async deletion: {}", e.getMessage(), e);
            throw new RuntimeException("Deletion failed", e);
        }
    }
}
