package com.example.myproject.web.rest;

import com.example.myproject.domain.*;
import com.example.myproject.repository.*;
import com.example.myproject.security.SecurityUtils;
import com.example.myproject.service.ContactCleaningService;
import com.example.myproject.service.dto.ProgressStatus;
import com.example.myproject.service.dto.ProgressTracker;
import com.example.myproject.service.helper.PhoneNumberHelper;
import com.example.myproject.web.rest.dto.*;
import com.example.myproject.web.rest.errors.BadRequestAlertException;
import com.example.myproject.web.rest.errors.ResourceNotFoundException;
import com.example.myproject.web.rest.errors.UnauthorizedException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.exceptions.CsvException; // Assurez-vous que cette bibliothèque est incluse
import com.opencsv.exceptions.CsvException;
import jakarta.servlet.http.HttpServletResponse;
import java.io.*;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.List;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link Contact}.
 */
@RestController
@RequestMapping("/api/contacts")
@Transactional
public class ContactResource {

    private final Logger log = LoggerFactory.getLogger(ContactResource.class);

    private static final String ENTITY_NAME = "contact";
    private static final int BATCH_SIZE = 1000; // Taille de batch pour traitement en mémoire
    private static final String ERROR_HEADER = "LineNumber,Error,LineContent";
    private static final String CSV_DELIMITER = "[,;]";
    private final SmsRepository smsRepository;

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final ImportHistoryRepository importHistoryRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final GroupeRepository groupeRepository;
    private final ContactCleaningService contactCleaningService;
    private final ProgressTracker progressTracker;

    @Autowired
    private ObjectMapper objectMapper;

    public ContactResource(
        SmsRepository smsRepository,
        ImportHistoryRepository importHistoryRepository,
        UserRepository userRepository,
        ContactRepository contactRepository,
        GroupeRepository groupeRepository,
        ContactCleaningService contactCleaningService,
        ProgressTracker progressTracker
    ) {
        this.smsRepository = smsRepository;
        this.importHistoryRepository = importHistoryRepository;
        this.userRepository = userRepository;
        this.contactRepository = contactRepository;
        this.groupeRepository = groupeRepository;
        this.contactCleaningService = contactCleaningService;
        this.progressTracker = progressTracker;
    }

    /**
     * {@code POST  /contacts} : Create a new contact.
     *
     * @param contactDTO the contact to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new contact, or with status {@code 400 (Bad Request)} if the contact has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<Contact> createContact(@RequestBody ContactDTO contactDTO) throws URISyntaxException {
        log.debug("REST request to save Contact : {}", contactDTO);

        if (contactDTO.getId() != null) {
            throw new BadRequestAlertException("A new contact cannot already have an ID", ENTITY_NAME, "idexists");
        }

        // Récupérer le login de l'utilisateur connecté
        String currentUserLogin = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas connecté"));
        String rawPhone = contactDTO.getContelephone();
        if (!PhoneNumberHelper.isValidPhoneNumber(rawPhone)) {
            throw new BadRequestAlertException("Le numéro de téléphone fourni est invalide.", ENTITY_NAME, "invalidPhone");
        }

        // 2️⃣ Normalisation (uniquement pour Mauritanien)
        String normalized = PhoneNumberHelper.normalizePhoneNumber(rawPhone);
        // Vérifier si le contact existe déjà pour cet utilisateur
        boolean contactExists = contactRepository.existsByContelephoneAndUserLogin(normalized, currentUserLogin);
        if (contactExists) {
            throw new BadRequestAlertException("Un contact avec ce numéro existe déjà pour cet utilisateur", ENTITY_NAME, "contactexists");
        }

        // Mapper le DTO vers l'entité Contact
        Contact contact = new Contact();
        contact.setConnom(contactDTO.getConnom());
        contact.setConprenom(contactDTO.getConprenom());
        contact.setContelephone(normalized);
        contact.setStatuttraitement(contactDTO.getStatuttraitement());
        contact.setUser_login(currentUserLogin);
        contact.setCustomFields(contactDTO.getCustomFields());

        // Associations de groupes
        if (contactDTO.getGroupes() != null && !contactDTO.getGroupes().isEmpty()) {
            Set<Groupedecontact> associations = new HashSet<>();
            for (Groupe groupe : contactDTO.getGroupes()) {
                Groupedecontact association = new Groupedecontact();
                association.setCgrgroupe(groupe);
                association.setContact(contact);
                associations.add(association);
            }
            contact.setGroupedecontacts(associations);
        }

        // Sauvegarde en base
        contact = contactRepository.save(contact);

        return ResponseEntity.created(new URI("/api/contacts/" + contact.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, contact.getId().toString()))
            .body(contact);
    }

    // Modification à apporter à votre contrôleur backend pour supporter la pagination des messages

    @GetMapping("/{contactId}/messages")
    public ResponseEntity<List<Sms>> getMessagesForContact(
        @PathVariable Long contactId,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        Contact contact = contactRepository
            .findById(contactId)
            .orElseThrow(() -> new ResourceNotFoundException("Contact introuvable avec id " + contactId));

        String phone = contact.getContelephone();

        // Création d'un objet Pageable pour la pagination
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "sendDate"));

        // Récupération des messages paginés
        Page<Sms> messagesPage = smsRepository.findBySenderOrReceiverOrderBySendDateAsc(phone, phone, pageable);

        // Ajout de l'en-tête X-Total-Count
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-Total-Count", String.valueOf(messagesPage.getTotalElements()));

        return ResponseEntity.ok().headers(headers).body(messagesPage.getContent());
    }

    @GetMapping("/import-history")
    public ResponseEntity<Page<ImportHistory>> getImportHistory(
        @org.springdoc.core.annotations.ParameterObject Pageable pageable,
        @RequestParam(value = "search", required = false) String search
    ) {
        log.debug("REST request to get a page of ImportHistory with search: {}", search);
        Page<ImportHistory> page;

        if (SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN")) {
            if (search != null && !search.trim().isEmpty()) {
                page = importHistoryRepository.searchImportHistory(search.trim(), pageable);
            } else {
                page = importHistoryRepository.findAll(pageable);
            }
        } else {
            Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
            if (currentUserLoginOpt.isPresent()) {
                String currentUserLogin = currentUserLoginOpt.orElseThrow(
                    () -> new IllegalStateException("L'utilisateur n'est pas authentifié")
                );
                if (search != null && !search.trim().isEmpty()) {
                    page = importHistoryRepository.findByUserLoginAndSearch(currentUserLogin, search.trim(), pageable);
                } else {
                    page = importHistoryRepository.findByUserLogin(currentUserLogin, pageable);
                }
            } else {
                page = Page.empty(pageable);
            }
        }

        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page);
    }

    public List<Contact> importContact(MultipartFile file) throws IOException {
        List<Contact> contacts = new ArrayList<>();
        if (file.isEmpty()) {
            return contacts;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            //List<Contact> contacts = new ArrayList<>();
            Set<String> uniquePhoneNumbers = new HashSet<>();
            // Skip the header line
            reader.readLine();
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");
                Contact contact = new Contact();

                //contact.setContelephone(fields[2]);
                //String phoneNumber = fields[2];
                log.info("Numéro de téléphone brut : '{}'", fields[2]);
                String Name = fields[0].replaceAll("[^\\d]", "").trim();
                String Prenom = fields[1].replaceAll("[^\\d]", "").trim();
                String phoneNumber = fields[2].replaceAll("[^\\d]", "").trim();

                contact.setConnom(Name);
                contact.setConprenom(Prenom);
                contact.setContelephone(phoneNumber);
                contacts.add(contact);
                // Set other fields as needed

            }

            return contacts;
            // return contactRepository.saveAll(contacts);
        }
    }

    /**
     * {@code PUT  /contacts/:id} : Updates an existing contact.
     *
     * @param file the contact to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated contact,
     * or with status {@code 400 (Bad Request)} if the contact is not valid,
     * or with status {@code 500 (Internal Server Error)} if the contact couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */

    @PostMapping("/pushfile/idop")
    public ResponseEntity<Void> uploadCSV(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            List<Contact> contacts = new ArrayList<>();
            Set<String> uniquePhoneNumbers = new HashSet<>();
            // Skip the header line
            reader.readLine();
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");
                Contact contact = new Contact();

                //contact.setContelephone(fields[2]);
                //String phoneNumber = fields[2];
                log.info("Numéro de téléphone brut : '{}'", fields[2]);
                //String Name = fields[0].replaceAll("[^\\d]", "").trim();
                //String Prenom =fields[1].replaceAll("[^\\d]", "").trim();
                String phoneNumber = fields[2].replaceAll("[^\\d]", "").trim();
                if (PhoneNumberHelper.isValidPhoneNumber(phoneNumber)) {
                    if (uniquePhoneNumbers.add(phoneNumber)) {
                        contact.setConnom(fields[0]);
                        contact.setConprenom(fields[1]);
                        contact.setContelephone(phoneNumber);
                        contacts.add(contact);
                    }
                } else {
                    log.error("Le numéro de téléphone '{}' est invalide.", phoneNumber);
                }
                // Set other fields as needed

            }

            contactRepository.saveAll(contacts);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }

        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Contact> updateContact(@PathVariable("id") final Long id, @RequestBody ContactDTO contactDTO)
        throws URISyntaxException {
        log.debug("REST request to update Contact : {}, {}", id, contactDTO);

        if (contactDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, contactDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }
        if (!contactRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        // Récupérer le login de l'utilisateur connecté
        Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
        if (!currentUserLoginOpt.isPresent()) {
            throw new IllegalStateException("L'utilisateur n'est pas connecté");
        }
        String currentUserLogin = currentUserLoginOpt.orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas authentifié"));

        if (!PhoneNumberHelper.isValidPhoneNumber(contactDTO.getContelephone())) {
            throw new BadRequestAlertException(
                "\"Le numéro de téléphone fourni est invalide. Veuillez vérifier sa saisie. ",
                ENTITY_NAME,
                "contactInvalid"
            );
        }
        String normalizedPhone = PhoneNumberHelper.normalizePhoneNumber(contactDTO.getContelephone());

        // Mapper le DTO vers l'entité existante
        Contact contactToUpdate = contactRepository
            .findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Le contact avec l'ID " + id + " n'a pas été trouvé"));
        if (!Objects.equals(contactToUpdate.getContelephone(), contactDTO.getContelephone())) {
            boolean contactExists = contactRepository.existsByContelephoneAndUserLogin(normalizedPhone, currentUserLogin);
            if (contactExists) {
                throw new BadRequestAlertException(
                    "Un contact avec ce numéro existe déjà pour cet utilisateur",
                    ENTITY_NAME,
                    "contactexists"
                );
            }
        }

        contactToUpdate.setConnom(contactDTO.getConnom());
        contactToUpdate.setConprenom(contactDTO.getConprenom());
        contactToUpdate.setContelephone(normalizedPhone);
        contactToUpdate.setStatuttraitement(contactDTO.getStatuttraitement());
        contactToUpdate.setUser_login(currentUserLogin);
        contactToUpdate.setCustomFields(contactDTO.getCustomFields());

        // Réinitialiser les associations actuelles
        contactToUpdate.getGroupedecontacts().clear();
        if (contactDTO.getGroupes() != null && !contactDTO.getGroupes().isEmpty()) {
            for (Groupe groupe : contactDTO.getGroupes()) {
                Groupedecontact association = new Groupedecontact();
                association.setCgrgroupe(groupe);
                association.setContact(contactToUpdate);
                contactToUpdate.getGroupedecontacts().add(association);
            }
        }

        contactToUpdate = contactRepository.save(contactToUpdate);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, contactToUpdate.getId().toString()))
            .body(contactToUpdate);
    }

    /**
     * {@code PATCH  /contacts/:id} : Partial updates given fields of an existing contact, field will ignore if it is null
     *
     * @param id the id of the contact to save.
     * @param contact the contact to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated contact,
     * or with status {@code 400 (Bad Request)} if the contact is not valid,
     * or with status {@code 404 (Not Found)} if the contact is not found,
     * or with status {@code 500 (Internal Server Error)} if the contact couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<Contact> partialUpdateContact(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody Contact contact
    ) throws URISyntaxException {
        log.debug("REST request to partial update Contact partially : {}, {}", id, contact);
        if (contact.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, contact.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!contactRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<Contact> result = contactRepository
            .findById(contact.getId())
            .map(existingContact -> {
                if (contact.getConid() != null) {
                    existingContact.setConid(contact.getConid());
                }
                if (contact.getConnom() != null) {
                    existingContact.setConnom(contact.getConnom());
                }
                if (contact.getConprenom() != null) {
                    existingContact.setConprenom(contact.getConprenom());
                }
                if (contact.getContelephone() != null) {
                    existingContact.setContelephone(contact.getContelephone());
                }
                if (contact.getStatuttraitement() != null) {
                    existingContact.setStatuttraitement(contact.getStatuttraitement());
                }

                return existingContact;
            })
            .map(contactRepository::save);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, contact.getId().toString())
        );
    }

    /**
     * {@code GET  /contacts} : get all the contacts.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of contacts in body.
     */
    @GetMapping("")
    public ResponseEntity<List<Contact>> getAllContacts(
        @ParameterObject Pageable pageable,
        @RequestParam(value = "search", required = false) String search
    ) {
        log.debug("REST request to get a page of Contacts with search: {}", search);
        Page<Contact> page;

        // Si l'utilisateur connecté est administrateur, renvoyer tous les contacts (filtrés par recherche si renseigné)
        if (SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN")) {
            if (search != null && !search.trim().isEmpty()) {
                page = contactRepository.searchContacts(search.trim(), pageable);
            } else {
                page = contactRepository.findAll(pageable);
            }
        } else {
            // Sinon, récupérer le login de l'utilisateur connecté pour filtrer les contacts
            Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
            if (currentUserLoginOpt.isPresent()) {
                String currentUserLogin = currentUserLoginOpt.orElseThrow(
                    () -> new IllegalStateException("L'utilisateur n'est pas authentifié")
                );
                if (search != null && !search.trim().isEmpty()) {
                    page = contactRepository.findByUserLoginAndSearch(currentUserLogin, search.trim(), pageable);
                } else {
                    page = contactRepository.findByUserLogin(currentUserLogin, pageable);
                }
            } else {
                // Si l'utilisateur n'est pas identifié (cela ne devrait pas arriver normalement), on renvoie une page vide
                page = Page.empty(pageable);
            }
        }

        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    @GetMapping("/groupe/{groupeId}")
    public ResponseEntity<List<Contact>> getContactsByGroupeId(@PathVariable Long groupeId) {
        List<Contact> contacts = contactRepository.findByGroupeId(groupeId);
        if (!contacts.isEmpty()) {
            return ResponseEntity.ok().body(contacts);
        }
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(Collections.emptyList());
    }

    /**
     * {@code GET  /contacts/:id} : get the "id" contact.
     *
     * @param id the id of the contact to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the contact, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Contact> getContact(@PathVariable("id") Long id) {
        log.debug("REST request to get Contact : {}", id);
        Optional<Contact> contact = contactRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(contact);
    }

    @GetMapping("/valides")
    public ResponseEntity<List<Contact>> getValidContacts() {
        // Utiliser la méthode findByStatuttraitement pour récupérer les contacts valides
        List<Contact> validContacts = contactRepository.findByStatuttraitement(1);

        // Retourner la réponse avec la liste des contacts valides
        return ResponseEntity.ok(validContacts);
    }

    @GetMapping("/dublants")
    public ResponseEntity<List<Contact>> getdublantContacts() {
        // Utiliser la méthode findByStatuttraitement pour récupérer les contacts valides
        List<Contact> doublantContacts = contactRepository.findByStatuttraitement(3);

        // Retourner la réponse avec la liste des contacts valides
        return ResponseEntity.ok(doublantContacts);
    }

    @GetMapping("/allContacts")
    public ResponseEntity<List<Contact>> getContacts() {
        List<Contact> contactList = this.contactRepository.findAll();
        return ResponseEntity.ok().body(contactList);
    }

    /**
     * {@code DELETE  /contacts/:id} : delete the "id" contact.
     *
     * @param id the id of the contact to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteContact(@PathVariable("id") Long id) {
        log.debug("REST request to delete Contact : {}", id);
        contactRepository.deleteById(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    @PostMapping("/clean")
    public ResponseEntity<DuplicateContactsResponse> cleanContacts(
        @RequestParam("file") MultipartFile file,
        @RequestParam("groupId") Long groupId,
        @RequestParam(value = "insert", defaultValue = "true") boolean insert
    ) {
        Optional<String> loginOpt = SecurityUtils.getCurrentUserLogin();
        if (!loginOpt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        int getTotalInserted = 0;
        String login = loginOpt.get();
        String progressId;
        do {
            progressId = UUID.randomUUID().toString();
        } while (contactRepository.existsByProgressId(progressId) || importHistoryRepository.existsByBulkId(progressId));
        ImportHistory importHistory = new ImportHistory();
        try {
            DuplicateContactsResponse result = processContacts(file, groupId, login, progressId);
            getTotalInserted = result.getTotalInserted();
            if (insert && result.getTotalInserted() > 0) {
                importHistory.setBulkId(progressId);
                importHistory.setImportDate(ZonedDateTime.now());
                importHistory.setStatus("PENDING");
                importHistory.setUser_login(login);
                importHistory.setTotalLines(result.getTotalFileLines());
                importHistory.setInsertedCount(result.getTotalInserted());
                importHistory.setRejectedCount(result.getTotalErrors());
                importHistory.setDuplicateCount(result.getTotalDuplicates());
                importHistoryRepository.save(importHistory);
                contactCleaningService.insertContactsAsync(result.getAllContactsToInsert(), login, progressId);
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            if (insert && getTotalInserted > 0) {
                importHistory.setStatus("FAILED");
                importHistoryRepository.save(importHistory);
                progressTracker.complete(progressId);
            }
            log.error("Error processing file: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/import-history/{bulkId}")
    public ResponseEntity<ImportHistory> getImportHistoryByBulkId(@PathVariable String bulkId) {
        log.debug("REST request to get ImportHistory by bulkId: {}", bulkId);
        Optional<ImportHistory> importHistoryOpt = importHistoryRepository.findByBulkId(bulkId);
        if (importHistoryOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        ImportHistory importHistory = importHistoryOpt.get();
        if (!SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN")) {
            Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
            if (currentUserLoginOpt.isEmpty() || !currentUserLoginOpt.get().equals(importHistory.getUser_login())) {
                return ResponseEntity.status(403).build();
            }
        }
        return ResponseEntity.ok(importHistory);
    }

    @GetMapping("/bulk/{bulkId}/export")
    public void exportContactsByBulkId(@PathVariable String bulkId, HttpServletResponse response) throws IOException {
        log.debug("REST request to export contacts as CSV by bulkId: {}", bulkId);
        Optional<ImportHistory> importHistoryOpt = importHistoryRepository.findByBulkId(bulkId);
        if (importHistoryOpt.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        ImportHistory importHistory = importHistoryOpt.get();
        if (!SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN")) {
            Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
            if (currentUserLoginOpt.isEmpty() || !currentUserLoginOpt.get().equals(importHistory.getUser_login())) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }

        // Set response headers for CSV download
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", String.format("attachment; filename=\"contacts_%s.csv\"", bulkId));
        response.setCharacterEncoding("UTF-8");

        // Write CSV
        try (PrintWriter writer = response.getWriter()) {
            // Write headers
            writer.write("id,connom,conprenom,contelephone\n");

            // Stream contacts
            int page = 0;
            int size = 1000; // Smaller page size for streaming
            while (true) {
                Page<Contact> contactPage = contactRepository.findByProgressId(bulkId, PageRequest.of(page, size));
                if (contactPage.isEmpty()) {
                    break;
                }
                for (Contact contact : contactPage.getContent()) {
                    writer.write(
                        String.format(
                            "%d,\"%s\",\"%s\",\"%s\"\n",
                            contact.getId(),
                            contact.getConnom() != null ? contact.getConnom().replace("\"", "\"\"") : "",
                            contact.getConprenom() != null ? contact.getConprenom().replace("\"", "\"\"") : "",
                            contact.getContelephone() != null ? contact.getContelephone().replace("\"", "\"\"") : ""
                        )
                    );
                }
                page++;
            }
        } catch (Exception e) {
            log.error("Error exporting contacts for bulkId {}: {}", bulkId, e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/bulk/{bulkId}")
    public ResponseEntity<Page<Contact>> getContactsByBulkId(
        @PathVariable String bulkId,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        log.debug("REST request to get contacts by bulkId: {}", bulkId);
        Optional<ImportHistory> importHistoryOpt = importHistoryRepository.findByBulkId(bulkId);
        if (importHistoryOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        ImportHistory importHistory = importHistoryOpt.get();
        if (!SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN")) {
            Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
            if (currentUserLoginOpt.isEmpty() || !currentUserLoginOpt.get().equals(importHistory.getUser_login())) {
                return ResponseEntity.status(403).build();
            }
        }
        Page<Contact> page = contactRepository.findByProgressId(bulkId, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page);
    }

    @GetMapping("/progress/{progressId}")
    public ResponseEntity<ProgressStatus> getProgress(@PathVariable String progressId) {
        ProgressStatus status = progressTracker.getProgress(progressId);
        return ResponseEntity.ok(status);
    }

    @DeleteMapping("/delete-all")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Void> deleteAllContacts() {
        try {
            contactCleaningService.deleteAllContactsAsync();
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.error("Error initiating deletion: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /*@PostMapping("/clean")
    public ResponseEntity<DuplicateContactsResponse> nettoyage(
        @RequestParam("file") MultipartFile file,
        @RequestParam("groupId") Long selectedGroupId
    ) {
        Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
        if (!currentUserLoginOpt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String currentUserLogin = currentUserLoginOpt.orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas authentifié"));
        DuplicateContactsResponse response = processContacts(file, selectedGroupId, currentUserLogin, progressId);
        return ResponseEntity.ok(response);
    }*/

    public DuplicateContactsResponse processContacts(MultipartFile file, Long selectedGroupId, String currentUserLogin, String progressId) {
        AtomicInteger totalFileLines = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        AtomicInteger duplicateCount = new AtomicInteger(0);
        Path errorFilePath;
        Path duplicateFilePath;
        String errorFileLocation;
        String duplicateFileLocation;

        try {
            errorFilePath = Files.createTempFile("contacts_error_", ".csv");
            duplicateFilePath = Files.createTempFile("contacts_duplicate_", ".csv");
            errorFileLocation = errorFilePath.getFileName().toString();
            duplicateFileLocation = duplicateFilePath.getFileName().toString();
        } catch (IOException ex) {
            throw new RuntimeException("Erreur lors de la création des fichiers temporaires", ex);
        }

        Map<String, Map<String, Object>> allowedCustomFields = loadCustomFields(currentUserLogin);
        Set<String> existingPhones = contactRepository.findAllPhoneNumbersByUserLogin(currentUserLogin);
        Groupe groupe = groupeRepository
            .findById(selectedGroupId)
            .orElseThrow(() -> new IllegalArgumentException("Groupe introuvable pour l'ID " + selectedGroupId));

        List<Contact> contactsToInsert = new ArrayList<>();
        List<Contact> duplicateContacts = new ArrayList<>();
        List<Contact> errorContacts = new ArrayList<>();
        Set<String> uniquePhones = new HashSet<>();

        try (
            BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter errorWriter = Files.newBufferedWriter(errorFilePath, StandardCharsets.UTF_8);
            BufferedWriter duplicateWriter = Files.newBufferedWriter(duplicateFilePath, StandardCharsets.UTF_8)
        ) {
            errorWriter.write(ERROR_HEADER);
            errorWriter.newLine();

            String headerLine = reader.readLine();
            if (headerLine == null) {
                return emptyResponse(totalFileLines.get(), errorCount.get(), errorFileLocation, duplicateFileLocation, progressId);
            }
            String[] headers = headerLine.split(CSV_DELIMITER);

            duplicateWriter.write(headerLine);
            duplicateWriter.newLine();

            AtomicInteger lineNumber = new AtomicInteger(1);
            reader
                .lines()
                .collect(Collectors.groupingBy(it -> lineNumber.getAndIncrement() / BATCH_SIZE))
                .values()
                .forEach(batchLines -> {
                    List<Contact> batchContacts = new ArrayList<>();
                    for (String line : batchLines) {
                        totalFileLines.incrementAndGet();
                        String[] fields = line.split(CSV_DELIMITER);

                        if (fields.length < 3) {
                            writeError(errorWriter, lineNumber.get(), "Colonnes insuffisantes", line);
                            errorCount.incrementAndGet();
                            Contact errorContact = new Contact();
                            errorContact.setCustomFields(line); // Store line content for error reporting
                            errorContacts.add(errorContact);
                            continue;
                        }

                        String nom = fields[0].trim();
                        String prenom = fields[1].trim();
                        String phoneNumber = fields[2].trim();

                        if (nom.isEmpty() || prenom.isEmpty() || !PhoneNumberHelper.isValidPhoneNumber(phoneNumber)) {
                            String errorReason = nom.isEmpty()
                                ? "Nom manquant"
                                : prenom.isEmpty() ? "Prenom manquant" : "Telephone invalide : " + phoneNumber;
                            writeError(errorWriter, lineNumber.get(), errorReason, line);
                            errorCount.incrementAndGet();
                            Contact errorContact = new Contact();
                            errorContact.setConnom(nom);
                            errorContact.setConprenom(prenom);
                            errorContact.setContelephone(phoneNumber);
                            errorContacts.add(errorContact);
                            continue;
                        }

                        Contact contact = new Contact();
                        contact.setConnom(nom);
                        contact.setConprenom(prenom);
                        contact.setContelephone(PhoneNumberHelper.normalizePhoneNumber(phoneNumber));

                        try {
                            Map<String, String> customValues = parseCustomFields(fields, headers, allowedCustomFields);
                            if (!customValues.isEmpty()) {
                                contact.setCustomFields(new ObjectMapper().writeValueAsString(customValues));
                            }
                        } catch (IOException e) {
                            writeError(errorWriter, lineNumber.get(), "Erreur champs personnalisés : " + e.getMessage(), line);
                            errorCount.incrementAndGet();
                            errorContacts.add(contact);
                            continue;
                        }

                        String normalizedPhone = contact.getContelephone();
                        if (!uniquePhones.add(normalizedPhone) || existingPhones.contains(normalizedPhone)) {
                            contact.setStatuttraitement(3);
                            writeDuplicate(duplicateWriter, line);
                            duplicateCount.incrementAndGet();
                            duplicateContacts.add(contact);
                            continue;
                        }

                        contact.setStatuttraitement(1);
                        contact.setProgressId(progressId);
                        contact.setUser_login(currentUserLogin);

                        Groupedecontact association = new Groupedecontact();
                        association.setContact(contact);
                        association.setCgrgroupe(groupe);
                        contact.getGroupedecontacts().add(association);

                        batchContacts.add(contact);
                    }
                    contactsToInsert.addAll(batchContacts);
                });
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de la lecture/écriture du fichier CSV", e);
        }

        progressTracker.init(progressId, contactsToInsert.size());

        List<Contact> displayUnique = contactsToInsert.size() > 10 ? contactsToInsert.subList(0, 10) : contactsToInsert;
        DuplicateContactsResponse response = new DuplicateContactsResponse(
            displayUnique,
            duplicateContacts,
            errorContacts,
            totalFileLines.get(),
            contactsToInsert.size(),
            duplicateCount.get(),
            errorCount.get(),
            errorFileLocation,
            duplicateFileLocation,
            progressId
        );
        response.setAllContactsToInsert(contactsToInsert);
        return response;
    }

    private void writeError(BufferedWriter errorWriter, int lineNumber, String errorReason, String line) {
        try {
            errorWriter.write(String.format("%d,%s,%s", lineNumber, errorReason, line));
            errorWriter.newLine();
        } catch (IOException e) {
            log.error("Erreur lors de l'écriture dans le fichier d'erreur: {}", e.getMessage(), e);
        }
    }

    private void writeDuplicate(BufferedWriter duplicateWriter, String line) {
        try {
            duplicateWriter.write(line);
            duplicateWriter.newLine();
        } catch (IOException e) {
            log.error("Erreur lors de l'écriture dans le fichier de doublons: {}", e.getMessage(), e);
        }
    }

    private Map<String, Map<String, Object>> loadCustomFields(String currentUserLogin) {
        Map<String, Map<String, Object>> allowedCustomFields = new HashMap<>();
        userRepository
            .findOneByLogin(currentUserLogin)
            .ifPresent(user -> {
                if (user.getCustomFields() != null && !user.getCustomFields().isEmpty()) {
                    try {
                        ObjectMapper mapper = new ObjectMapper();
                        allowedCustomFields.putAll(mapper.readValue(user.getCustomFields(), new TypeReference<>() {}));
                    } catch (IOException e) {
                        throw new RuntimeException("Erreur de parsing des customFields utilisateur", e);
                    }
                }
            });
        return allowedCustomFields;
    }

    private Map<String, String> parseCustomFields(String[] fields, String[] headers, Map<String, Map<String, Object>> allowedCustomFields)
        throws IOException {
        Map<String, String> customValues = new HashMap<>();
        for (int i = 3; i < Math.min(fields.length, headers.length); i++) {
            String key = headers[i].trim();
            String value = fields[i].trim();
            if (!key.isEmpty() && !value.isEmpty() && allowedCustomFields.containsKey(key)) {
                customValues.put(key, value);
            }
        }
        return customValues;
    }

    private DuplicateContactsResponse emptyResponse(
        int totalFileLines,
        int errorCount,
        String errorFileLocation,
        String duplicateFileLocation,
        String progressId
    ) {
        return new DuplicateContactsResponse(
            Collections.emptyList(),
            Collections.emptyList(),
            Collections.emptyList(),
            totalFileLines,
            0,
            0,
            errorCount,
            errorFileLocation,
            duplicateFileLocation,
            progressId
        );
    }

    @PostMapping(value = "/custom-fields", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> addCustomFields(@RequestBody List<CustomFieldDTO> fields) {
        String login = SecurityUtils.getCurrentUserLogin().orElseThrow(() -> new IllegalStateException("User not authenticated"));

        User user = userRepository.findOneByLogin(login).orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        try {
            // Désérialiser l’existant
            Map<String, Map<String, Object>> existing = new HashMap<>();
            String raw = user.getCustomFields();
            if (raw != null && !raw.isBlank()) {
                existing = objectMapper.readValue(raw, new TypeReference<Map<String, Map<String, Object>>>() {});
            }

            // Insérer / mettre à jour
            for (CustomFieldDTO dto : fields) {
                Map<String, Object> meta = new HashMap<>();
                meta.put("label", dto.getLabel());
                meta.put("maxLength", dto.getMaxLength());
                existing.put(dto.getApiName(), meta);
            }

            // Sauvegarder
            user.setCustomFields(objectMapper.writeValueAsString(existing));
            userRepository.save(user);
            return ResponseEntity.ok().build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // src/main/java/com/example/myproject/web/CustomFieldsController.java
    @GetMapping("/custom-fields")
    public ResponseEntity<Map<String, CustomFieldDTO>> getCustomFields() {
        String login = SecurityUtils.getCurrentUserLogin().orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        User user = userRepository.findOneByLogin(login).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        String raw = user.getCustomFields();
        if (raw == null || raw.isBlank()) {
            return ResponseEntity.ok(Collections.emptyMap());
        }

        try {
            // on désérialise vers Map<String, Map<String,Object>>
            Map<String, Map<String, Object>> temp = new ObjectMapper().readValue(raw, new TypeReference<>() {});
            // on convertit en Map<String,CustomFieldDTO>
            Map<String, CustomFieldDTO> result = new HashMap<>();
            for (var entry : temp.entrySet()) {
                CustomFieldDTO dto = new CustomFieldDTO();
                dto.setApiName(entry.getKey());
                dto.setLabel((String) entry.getValue().get("label"));
                dto.setMaxLength((Integer) entry.getValue().get("maxLength"));
                result.put(entry.getKey(), dto);
            }
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Collections.emptyMap());
        }
    }

    @GetMapping("/download/error/{fileName}")
    public ResponseEntity<Resource> downloadErrorFile(@PathVariable String fileName) {
        try {
            // Supposons que les fichiers sont dans le répertoire temporaire
            Path filePath = Paths.get(System.getProperty("java.io.tmpdir")).resolve(fileName);
            Resource resource = new FileSystemResource(filePath);
            if (!resource.exists()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/download/duplicate/{fileName}")
    public ResponseEntity<Resource> downloadDuplicateFile(@PathVariable String fileName) {
        try {
            Path filePath = Paths.get(System.getProperty("java.io.tmpdir")).resolve(fileName);
            Resource resource = new FileSystemResource(filePath);
            if (!resource.exists()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
