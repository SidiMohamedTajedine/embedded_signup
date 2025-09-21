package com.example.myproject.web.rest;

import com.example.myproject.SMSService;
import com.example.myproject.domain.*;
import com.example.myproject.domain.enumeration.ContentType;
import com.example.myproject.domain.enumeration.MessageType;
import com.example.myproject.repository.*;
import com.example.myproject.security.SecurityUtils;
import com.example.myproject.service.*;
import com.example.myproject.web.rest.dto.*;
import com.example.myproject.web.rest.errors.BadRequestAlertException;
import com.example.myproject.web.rest.errors.ResourceNotFoundException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jcraft.jsch.JSchException;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.*;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link SendSms}.
 */

@RestController
@RequestMapping("/api/send-sms")
public class SendSmsResource {

    private final Logger log = LoggerFactory.getLogger(SendSmsResource.class);

    private static final String ENTITY_NAME = "sendSms";
    private final GroupedecontactRepository groupedecontactRepository;
    private final TemplateRepository templateRepository;
    private final GroupeRepository groupeRepository;
    private final SmsRepository smsRepository;
    private final TemplateMessageBuilder builder;

    @Autowired
    private SendWhatsappService sendWhatsappService;

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final ObjectMapper mapper = new ObjectMapper();
    private final TemplateService templateService;

    @Autowired
    private SmsBulkService smsBulkService;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private SMSService sMSSErvice;

    private int maxSmsLimit;

    @Autowired
    private SMSService smsService;

    private final ExtendedUserRepository extendedUserRepository;
    private final AbonnementRepository abonnementRepository;

    private final SendSmsService sendSmsService;
    private String url = "jdbc:postgresql://localhost:5432/kannel";
    //private String url = "jdbc:postgresql://192.168.122.78:5432/kannel";

    private String username = "backend";
    private String password = "backend";
    private static final String INSERT_sms_SQL =
        "INSERT INTO send_sms" + "  (sender,receiver,msgdata,smsc_id) VALUES " + " (?, ?, ?,'http');";
    private final SendSmsRepository sendSmsRepository;
    private final ApplicationRepository applicationRepository;
    private final ContactRepository contactRepository;
    private final TokensAppRepository tokensAppRepository;

    public SendSmsResource(
        SendSmsService sendSmsService,
        ApplicationRepository applicationRepository,
        TokensAppRepository tokensAppRepository,
        ExtendedUserRepository extendedUserRepository,
        AbonnementRepository abonnementRepository,
        SendSmsRepository sendSmsRepository,
        ContactRepository contactRepository,
        GroupedecontactRepository groupedecontactRepository,
        TemplateRepository templateRepository,
        GroupeRepository groupeRepository,
        SmsRepository smsRepository,
        TemplateMessageBuilder builder,
        TemplateService templateService
    ) {
        this.sendSmsService = sendSmsService;
        this.sendSmsRepository = sendSmsRepository;
        this.tokensAppRepository = tokensAppRepository;
        this.applicationRepository = applicationRepository;
        this.extendedUserRepository = extendedUserRepository;
        this.abonnementRepository = abonnementRepository;
        this.contactRepository = contactRepository;
        this.templateRepository = templateRepository;
        this.groupedecontactRepository = groupedecontactRepository;
        this.groupeRepository = groupeRepository;
        this.smsRepository = smsRepository;
        this.builder = builder;
        this.templateService = templateService;
    }

    @GetMapping("/getSmsByUser/{id}")
    public ResponseEntity<List<SendSms>> getSmsByUser(@PathVariable(value = "id", required = true) final long id) {
        Optional<ExtendedUser> extendedUser = this.extendedUserRepository.findById(id);

        if (extendedUser.isPresent()) {
            List<SendSms> page = this.sendSmsRepository.findByUser(extendedUser.orElse(null));
            log.error("we get the list");
            return new ResponseEntity<>(page, HttpStatus.OK);
        } else {
            log.error("user :" + id + "not found");
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }

    public int insertBulksms(List<SendSms> sendSmsList) {
        // On choisit une taille de pool en fonction du nombre de processeurs disponibles
        int availableCores = Runtime.getRuntime().availableProcessors();
        ExecutorService executorService = Executors.newFixedThreadPool(availableCores);

        try {
            // Pour chaque SMS, on lance son envoi de manière asynchrone
            List<CompletableFuture<Boolean>> futures = sendSmsList
                .stream()
                .map(sendSms -> CompletableFuture.supplyAsync(() -> executeSending(sendSms), executorService))
                .collect(Collectors.toList());

            // Attendre que tous les envois soient terminés et récupérer les résultats
            List<Boolean> results = futures.stream().map(CompletableFuture::join).collect(Collectors.toList());

            // Calculer le nombre de messages envoyés avec succès et ceux qui ont échoué
            long successes = results.stream().filter(success -> success).count();
            long failures = results.size() - successes;

            log.info("{} messages envoyés avec succès", successes);
            log.info("{} messages n'ont pas pu être envoyés", failures);

            return (int) successes;
        } finally {
            executorService.shutdown();
        }
    }

    private boolean executeSending(SendSms sendSms) {
        boolean res = false;
        try {
            // Simulation d'un délai (si nécessaire pour le throttling)
            Thread.sleep(100);
            res = smsService.goforSend(sendSms.getSender(), sendSms.getReceiver(), sendSms.getMsgdata());
        } catch (InterruptedException e) {
            log.error("Thread interrompu : {}", e.getMessage());
            // Rétablir le statut d'interruption
            Thread.currentThread().interrupt();
        }
        log.info("Résultat de l'envoi : {}", res);
        return res;
    }

    public List<Contact> readContactsFromCSV(MultipartFile file) throws IOException, CsvException {
        Set<String> uniquePhoneNumbers = new HashSet<>();
        List<Contact> contacts = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            String[] line;
            while ((line = reader.readNext()) != null) {
                // Supposons que le fichier CSV ait deux colonnes: name et phoneNumber
                String receiver = line[0];
                //  String phoneNumber = line[2];
                String phoneNumber = line[2].replaceAll("[^\\d]", "").trim();
                if (isValidPhoneNumber(phoneNumber)) {
                    if (uniquePhoneNumbers.add(phoneNumber)) {
                        Contact contact = new Contact();
                        contact.setContelephone(phoneNumber);
                        contacts.add(contact);
                    }
                } else {
                    log.error("Le numéro de téléphone '{}' est invalide.", phoneNumber);
                }
            }
        }
        return contacts;
    }

    public static boolean isValidPhoneNumber(String phoneNumber) {
        // Vérifie que la longueur est exactement 8 et que tous les caractères sont des chiffres
        String phonePattern = "^(\\+?222)?([324])\\d{7}$";
        //return phoneNumber != null && phoneNumber.length() == 8 && phoneNumber.chars().allMatch(Character::isDigit)&& phoneNumber.matches(phonePattern);
        return phoneNumber != null && phoneNumber.matches(phonePattern);
    }

    @PostMapping("/insertMultiSms")
    public ResponseEntity<String> sendBulkSms(
        @RequestParam("file") MultipartFile file,
        @RequestParam("sender") String sender,
        @RequestParam("msgdata") String msgdata
    ) {
        try {
            // Lire les contacts depuis le fichier CSV
            // this.readContactsFromCSV(file);
            List<Contact> contacts = this.readContactsFromCSV(file);
            // Créer des objets SendSms pour chaque contact
            List<SendSms> sendSmsList = new ArrayList<>();
            for (Contact contact : contacts) {
                SendSms sendSms = new SendSms();
                sendSms.setSender(sender);
                //sendSms.setReceiver(phoneNumber);
                sendSms.setReceiver(contact.getContelephone());
                sendSms.setMsgdata(msgdata); // Utilisation correcte de msgdata
                sendSmsList.add(sendSms);
            }

            int i = this.insertBulksms(sendSmsList);
            int j = sendSmsList.size() - i;
            return ResponseEntity.ok("SMS sent successfully");
            //sendSms result = sendSmsRepository.saveAll(sendSms);

        } catch (IOException | CsvException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to process CSV file: " + e.getMessage());
        }
    }

    @PostMapping("/insertSms")
    public ResponseEntity<SendSms> insertSendSms(@RequestBody SendSms sendSms) {
        log.error("here");
        log.error(sendSms.toString());

        try (
            Connection connection = DriverManager.getConnection(url, username, password);
            PreparedStatement preparedStatement = connection.prepareStatement(INSERT_sms_SQL)
        ) {
            log.error("sendSms" + sendSms.toString());
            preparedStatement.setString(1, sendSms.getSender());
            preparedStatement.setString(2, sendSms.getReceiver());
            preparedStatement.setString(3, sendSms.getMsgdata());
            //preparedStatement.setString(4, this.smsc_id);

            log.error(preparedStatement.toString());

            int rowsAffected = preparedStatement.executeUpdate();
            log.error("rows affected " + rowsAffected);

            SendSms result = sendSmsService.save(sendSms);
            log.error("sms inseted localy" + rowsAffected);

            return new ResponseEntity<>(result, HttpStatus.OK);
            //return new ResponseEntity<>(sendSms, HttpStatus.CREATED);

        } catch (SQLException e) {
            log.error("catch error:");
            //log.error(this.smsc_id);
            log.error(e.getMessage());
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * {@code POST  /send-sms} : Create a new sendSms.
     *
     * @param sendSms the sendSms to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new sendSms, or with status {@code 400 (Bad Request)} if the sendSms has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<SendSms> createSendSms(@RequestBody SendSms sendSms, @RequestParam(defaultValue = "false") boolean test)
        throws URISyntaxException, JsonProcessingException {
        log.debug("REST request to save SendSms : {}", sendSms);

        validateNewSendSms(sendSms);

        String login = getCurrentLoginOrThrow();
        setPartnerUserIfNeeded(sendSms, login);

        Template template = getTemplateOrThrow(sendSms.getTemplate_id());
        TemplateRequest tplReq = parseTemplateIfNeeded(sendSms, template);

        boolean isBulk = Boolean.TRUE.equals(sendSms.getIsbulk());
        initializeSendSms(sendSms, template, isBulk);

        if (isBulk) {
            processBulkSend(sendSms, template, test, tplReq);
            return ResponseEntity.created(new URI("/api/send-sms/" + sendSms.getId())).body(sendSms);
        } else {
            processSingleSend(sendSms, template, tplReq);
            return ResponseEntity.created(new URI("/api/send-sms/" + sendSms.getId())).body(sendSms);
        }
    }

    private void validateNewSendSms(SendSms sendSms) {
        if (sendSms.getId() != null) {
            throw new BadRequestAlertException("Un nouveau SMS ne peut pas déjà avoir un ID.", ENTITY_NAME, "idexists");
        }
    }

    private String getCurrentLoginOrThrow() {
        return SecurityUtils.getCurrentUserLogin().orElseThrow(() -> new IllegalStateException("Non authentifié"));
    }

    private void setPartnerUserIfNeeded(SendSms sendSms, String login) {
        if (SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_PARTNER")) {
            ExtendedUser partner = extendedUserRepository
                .findOneByUserLogin(login)
                .orElseThrow(() -> new IllegalStateException("Partner introuvable"));
            sendSms.setUser(partner);
        }
    }

    private Template getTemplateOrThrow(Long templateId) {
        return templateRepository
            .findById(templateId)
            .orElseThrow(() -> new ResourceNotFoundException("Template " + templateId + " not found"));
    }

    private TemplateRequest parseTemplateIfNeeded(SendSms sendSms, Template template) {
        if (sendSms.getType() == MessageType.WHATSAPP) {
            try {
                return MAPPER.readValue(template.getContent(), TemplateRequest.class);
            } catch (JsonProcessingException e) {
                throw new CustomException("Contenu du template invalide", HttpStatus.INTERNAL_SERVER_ERROR.value());
            }
        }
        return null;
    }

    private void initializeSendSms(SendSms sendSms, Template template, boolean isBulk) {
        sendSms.setDeliveryStatus("pending");
        sendSms.setMsgdata(template.getContent());
        sendSms.setSent(null);
        sendSms.setBulkCreatedAt(Instant.now());
        sendSms.setTotalRecipients(isBulk ? 0 : 1);
    }

    private void processBulkSend(SendSms sendSms, Template template, boolean test, TemplateRequest tplReq) throws JsonProcessingException {
        if (!handleInsertBulkSms(sendSms, template, test, tplReq)) {
            throw new BadRequestAlertException("Erreur insertion bulk", ENTITY_NAME, "errorCreate");
        }
        // handleInsertBulkSms gère la persistance
    }

    private void processSingleSend(SendSms sendSms, Template template, TemplateRequest tplReq) throws JsonProcessingException {
        Instant now = Instant.now();
        Contact dest = Optional.ofNullable(sendSms.getDestinateur()).filter(c -> c.getContelephone() != null).orElse(null);
        String numero = dest != null ? dest.getContelephone() : sendSms.getReceiver();
        if (numero == null || numero.isBlank()) {
            throw new BadRequestAlertException("Le numéro est requis", ENTITY_NAME, "errorNumber");
        }
        assert dest != null;
        sendSms.setNamereceiver(dest.getConnom());
        sendSms.setReceiver(numero);
        sendSms.setConnom(dest.getConnom());

        if (sendSms.getType() == MessageType.SMS) {
            String contenu = templateService.applyTemplate(template.getContent(), dest);
            sendSms.setMsgdata(contenu);
            int segments = templateService.calculateSmsSegments(contenu);
            sendSms.setTotalMessage(segments);
        } else {
            Map<String, String> extracted = builder.extractVariables(template, dest);
            List<VariableDTO> listeVars = templateService.buildListeVars(tplReq, extracted);
            sendSms.setVars(MAPPER.writeValueAsString(listeVars));
            sendSms.setMsgdata(builder.buildMsgDataWithHtml(template.getContent(), dest));
            sendSms.setTotalMessage(1);
        }

        sendSmsRepository.save(sendSms);
        createAndSaveSmsEntity(sendSms, template, dest, now);
    }

    private void createAndSaveSmsEntity(SendSms sendSms, Template template, Contact dest, Instant now) {
        Sms sms = new Sms();
        sms.setBatch(sendSms);
        sms.setTemplate_id(template.getId());
        sms.setType(sendSms.getType());
        sms.setSender(sendSms.getSender());
        sms.setNamereceiver(dest.getConnom());
        sms.setReceiver(dest.getContelephone());
        sms.setStatus("PENDING");
        sms.setDeliveryStatus("pending");
        sms.setSent(null);
        sms.setBulkCreatedAt(now);
        sms.setMsgdata(sendSms.getMsgdata());
        sms.setVars(sendSms.getVars());
        smsRepository.save(sms);
    }

    @Transactional
    public boolean handleInsertBulkSms(SendSms sendSms, Template template, boolean skipAsync, TemplateRequest tplReq)
        throws JsonProcessingException {
        Instant now = Instant.now();

        Long groupeId = extractGroupeIdOrThrow(sendSms);
        List<Contact> contacts = findContactsOrThrow(groupeId);

        Groupe groupe = groupeRepository.findById(groupeId).orElseThrow(() -> new ResourceNotFoundException("Groupe introuvable."));
        setBatchMetadata(sendSms, groupe, contacts, now);

        String bulkIdTech = generateUniqueBulkId();
        sendSms.setBulkId(bulkIdTech);
        sendSms.setNamereceiver(groupe.getGrotitre());
        SendSms savedBatch = sendSmsRepository.save(sendSms);

        int totalMessages = 0;
        List<Sms> toInsert = new ArrayList<>(contacts.size());

        for (Contact contact : contacts) {
            Sms sms = buildSmsForContact(contact, savedBatch, template, sendSms, bulkIdTech, tplReq, now);
            totalMessages += sms.getTotalMessage() != null ? sms.getTotalMessage() : 1;
            toInsert.add(sms);
        }

        updateBatchTotals(savedBatch, totalMessages);

        if (!skipAsync) {
            smsBulkService.insert(toInsert, savedBatch);
        }

        return true;
    }

    private Long extractGroupeIdOrThrow(SendSms sendSms) {
        return Optional.ofNullable(sendSms.getDestinataires())
            .map(Groupe::getId)
            .orElseThrow(() -> new CustomException("Groupe non défini.", HttpStatus.BAD_REQUEST.value()));
    }

    private List<Contact> findContactsOrThrow(Long groupeId) {
        List<Contact> contacts = groupedecontactRepository.findAllContactsByGroupeId(groupeId);
        if (contacts.isEmpty()) {
            throw new CustomException("Aucun contact trouvé pour ce groupe.", HttpStatus.BAD_REQUEST.value());
        }
        return contacts;
    }

    private void setBatchMetadata(SendSms sendSms, Groupe groupe, List<Contact> contacts, Instant now) {
        sendSms.setGrotitre(groupe.getGrotitre());
        sendSms.setBulkCreatedAt(now);
        sendSms.setIsbulk(true);
        sendSms.setInprocess(true);
        sendSms.setTotalRecipients(contacts.size());
    }

    private String generateUniqueBulkId() {
        String bulkIdTech;
        do {
            bulkIdTech = UUID.randomUUID().toString();
        } while (sendSmsRepository.existsByBulkId(bulkIdTech));
        return bulkIdTech;
    }

    private Sms buildSmsForContact(
        Contact contact,
        SendSms savedBatch,
        Template template,
        SendSms sendSms,
        String bulkIdTech,
        TemplateRequest tplReq,
        Instant now
    ) throws JsonProcessingException {
        Sms sms = new Sms();
        sms.setBatch(savedBatch);
        sms.setTemplate_id(template.getId());
        sms.setSender(sendSms.getSender());
        sms.setReceiver(contact.getContelephone());
        sms.setBulkId(bulkIdTech);
        sms.setStatus("PENDING");
        sms.setNamereceiver(contact.getConnom());
        sms.setDeliveryStatus("pending");
        sms.setType(sendSms.getType());
        sms.setSent(null);
        sms.setBulkCreatedAt(now);

        if (sendSms.getType() == MessageType.SMS) {
            String msgData = templateService.applyTemplate(template.getContent(), contact);
            sms.setMsgdata(msgData);
            sms.setTotalMessage(templateService.calculateSmsSegments(msgData));
        } else {
            Map<String, String> extracted = builder.extractVariables(template, contact);
            List<VariableDTO> varsList = templateService.buildListeVars(tplReq, extracted);
            sms.setVars(MAPPER.writeValueAsString(varsList));
            sms.setMsgdata(builder.buildMsgDataWithHtml(template.getContent(), contact));
            sms.setTotalMessage(1);
        }

        return sms;
    }

    private void updateBatchTotals(SendSms savedBatch, int totalMessages) {
        savedBatch.setTotalMessage(totalMessages);
        savedBatch.setTotalPending(totalMessages);
        sendSmsRepository.save(savedBatch);
    }

    /**
     * Construit la liste ordonnée de VariableDTO à partir
     * d'un TemplateRequest déjà parsé et de la map extracted.
     */

    @DeleteMapping("/delete-all")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Void> deleteAllSendSms() {
        try {
            smsService.deleteAllSendSmsAsync();
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.error("Error initiating deletion: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    public boolean isAbonnementExists(Integer applicationId) {
        // Vérifie s'il existe un abonnement actif pour l'applicationId donné
        return abonnementRepository.existsByApplication_Id(applicationId);
    }

    @PostMapping("/issend/{id}")
    public ResponseEntity<String> sendSms(
        @RequestBody SendSms sendSms,
        @RequestHeader("token") String token,
        // @RequestHeader("id") Integer id,
        @PathVariable(value = "id", required = true) final Integer id
        //@PathVariable(value = "token", required = true) final String token
    ) throws URISyntaxException, JSchException {
        // Vérifie si le token et l'ID de l'application sont valides
        Optional<TokensApp> tokensApp = this.tokensAppRepository.findByApplication_IdAndToken(id, token);

        if (tokensApp.isPresent()) {
            log.debug("REST request to save SendSms : {}", sendSms);

            if (sendSms.getId() != null) {
                throw new BadRequestAlertException("A new sendSms cannot already have an ID", ENTITY_NAME, "idexists");
            }

            // Vérifie si l'abonnement existe pour l'ID de l'application
            if (isAbonnementExists(id)) {
                Optional<Abonnement> abonnementOpt = abonnementRepository.findByApplication_Id(id);

                if (abonnementOpt.isPresent()) {
                    Abonnement abonnement = abonnementOpt.orElse(null);

                    // Vérifier si le compteur est null ou inférieur ou égal à 0
                    if (abonnement.getAboCompteur() == null || abonnement.getAboCompteur() <= 0) {
                        String message =
                            "Impossible d'envoyer le SMS : le compteur d'abonnement est épuisé ou non défini. Veuillez renouveler votre abonnement pour pouvoir continuer";
                        //log.error(message);
                        return new ResponseEntity<>(message, HttpStatus.PAYMENT_REQUIRED);
                        // throw new CustomException("le message", 429);
                    }
                    boolean ab = this.insertSms(sendSms);
                    log.info("Insert done");

                    // Sauvegarde le SMS en base de données
                    //SendSms result = sendSmsService.save(sendSms);

                    if (ab = true) {
                        // Décrémente le compteur SMS
                        abonnement.setAboCompteur(abonnement.getAboCompteur() - 1);
                        abonnementRepository.save(abonnement);

                        return ResponseEntity.ok("SMS envoyé avec succès !  compteur mis à jour");
                        //throw new CustomException("le message", 200);
                    } else {
                        log.error("Failed to save SendSms");
                        return new ResponseEntity<>("Failed to save SMS", HttpStatus.INTERNAL_SERVER_ERROR);
                    }
                } else {
                    //throw new RuntimeException("Abonnement not found");
                    return new ResponseEntity<>("message", HttpStatus.FORBIDDEN);
                }
            } else {
                String message = "L'utilisateur n'est pas abonné. Un abonnement  est nécessaire pour accéder à ce service";
                //log.error(message);
                return new ResponseEntity<>(message, HttpStatus.FORBIDDEN);
                //return new ResponseEntity<>(message, HttpStatus.UNAUTHORIZED);
            }
        } else {
            String message = "Veuillez vérifier l'identifiant de l'application ainsi que le jeton fourni.";
            log.error(message);
            return new ResponseEntity<>(message, HttpStatus.UNAUTHORIZED);
            //throw new CustomException("le message", 400);
            //return new ResponseEntity<>(message, HttpStatus.UNAUTHORIZED);
        }
    }

    @GetMapping("/sms/by-bulk/{bulkId}")
    public ResponseEntity<Page<Sms>> getSmsByBulk(
        @PathVariable Long bulkId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String search
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("sendDate").descending());
        Page<Sms> result;

        if (StringUtils.hasText(search)) {
            result = smsRepository.searchByBulkIdAndTerm(bulkId, search.trim(), pageable);
        } else {
            result = smsRepository.findBysendSmsId(bulkId, pageable);
        }

        return ResponseEntity.ok(result);
    }

    @GetMapping("/sms/{id}")
    public ResponseEntity<Sms> getSmsById(@PathVariable Long id) {
        return smsRepository.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/send-bulk/{id}")
    public ResponseEntity<String> sendBulkSms(
        @PathVariable(value = "id", required = true) final Integer id,
        @RequestHeader("token") String token,
        @RequestBody SmsRequest smsRequest // Utilisation du corps de la requête pour obtenir contacts et message
    ) {
        // Vérification de l'authenticité du token
        Optional<TokensApp> tokensApp = this.tokensAppRepository.findByApplication_IdAndToken(id, token);

        if (tokensApp.isPresent()) {
            try {
                // Obtenir la liste des contacts directement à partir de la requête
                List<String> contacts = smsRequest.getContacts(); // Liste des numéros
                String msgdata = smsRequest.getMsgdata(); // Message à envoyer

                int maxSmsLimit = 2; // Limite par envoi
                List<SendSms> sendSmsList = new ArrayList<>();
                for (String contact : contacts) {
                    SendSms sendSms = new SendSms();
                    sendSms.setSender(smsRequest.getSender());
                    sendSms.setReceiver(contact);
                    sendSms.setMsgdata(msgdata); // Message à envoyer
                    sendSmsList.add(sendSms);
                }

                int numberOfPhones = sendSmsList.size();
                if (isAbonnementExists(id)) {
                    Optional<Abonnement> abonnementOpt = abonnementRepository.findByApplication_Id(id);

                    if (abonnementOpt.isPresent()) {
                        Abonnement abonnement = abonnementOpt.orElse(null);

                        if (abonnement.getAboCompteur() < numberOfPhones || abonnement.getAboCompteur() <= 0) {
                            String message =
                                "Impossible d'envoyer le SMS! le compteur d'abonnement est épuisé ou non défini. Veuillez renouveler votre abonnement pour pouvoir continuer";
                            log.error(message);
                            return new ResponseEntity<>(message, HttpStatus.PAYMENT_REQUIRED);
                        }

                        this.insertBulksms(sendSmsList);
                        log.info("Insert done");

                        // Sauvegarder en base de données
                        List<SendSms> savedSmsList = sendSmsRepository.saveAll(sendSmsList);

                        if (numberOfPhones != 0) {
                            // Décrémenter le compteur SMS
                            abonnement.setAboCompteur(abonnement.getAboCompteur() - numberOfPhones);
                            abonnementRepository.save(abonnement);
                        } else {
                            log.error("Failed to save SendSms");
                            return new ResponseEntity<>("Failed to save SMS", HttpStatus.INTERNAL_SERVER_ERROR);
                        }
                    } else {
                        throw new RuntimeException("Abonnement non trouvé");
                    }
                } else {
                    String message = " L'utilisateur n'est pas abonné. Un abonnement est nécessaire pour accéder à ce service ";
                    log.error(message);
                    return new ResponseEntity<>(message, HttpStatus.UNAUTHORIZED);
                }

                // Pause pour éviter le spam des envois
                try {
                    Thread.sleep(1000); // Pause de 1 seconde entre chaque envoi
                } catch (InterruptedException e) {
                    log.error("Interrupted during sleep", e);
                    return new ResponseEntity<>("Failed to send SMS", HttpStatus.INTERNAL_SERVER_ERROR);
                }

                return ResponseEntity.ok("SMS envoyé avec succès");
            } catch (Exception e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Erreur lors de l'envoi des SMS : " + e.getMessage());
            }
        } else {
            String message = "Veuillez vérifier l'identifiant de l'application ainsi que le token fourni.";
            log.error(message);
            return new ResponseEntity<>(message, HttpStatus.UNAUTHORIZED);
        }
    }

    private boolean estAbonne(Integer utilisateurId) {
        // Remplacez ceci par la logique réelle pour vérifier l'abonnement de l'utilisateur
        Optional<Abonnement> abonnement1 = abonnementRepository.findByAboUser_Id(utilisateurId);
        return abonnement1.isPresent();
    }

    public boolean insertSms(SendSms sendSms) {
        try {
            boolean isSent = sMSSErvice.goforSend(sendSms.getSender(), sendSms.getReceiver(), sendSms.getMsgdata());
            if (isSent) {
                log.info("SMS envoyé avec succès à {}", sendSms.getReceiver());
            } else {
                log.error("Échec de l'envoi du SMS à {}", sendSms.getReceiver());
            }
            return isSent;
        } catch (Exception ex) {
            log.error("Exception lors de l'appel API d'envoi du SMS: {}", ex.getMessage());
            return false;
        }
    }

    @PostMapping("/send/{id}")
    public ResponseEntity<SendSmsResponseDTO> sendSmsById(
        @PathVariable Long id,
        @RequestParam(value = "test", required = false, defaultValue = "false") boolean test
    ) {
        try {
            String login = SecurityUtils.getCurrentUserLogin().orElseThrow(() -> new IllegalStateException("Non authentifié"));
            SendSms sendSms = sendSmsRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SMS avec l'ID " + id + " non trouvé."));
            sendSms.setLast_error(null);
            Template template = templateRepository
                .findById(sendSms.getTemplate_id())
                .orElseThrow(() -> new ResourceNotFoundException("Template avec l'ID " + sendSms.getTemplate_id() + " non trouvé."));
            if (Boolean.FALSE.equals(template.getApproved()) && sendSms.getType().equals(MessageType.SMS)) {
                SendSmsResponseDTO dto = new SendSmsResponseDTO(null, 1, false, sendSms.getIsSent());
                return ResponseEntity.ok(dto);
            }
            Integer utilisateurId = resolveUtilisateurId(sendSms, login);
            Abonnement abonnement = abonnementRepository
                .findByAboUser_Id(utilisateurId)
                .orElseThrow(() -> new CustomException("Abonnement introuvable pour l'utilisateur.", HttpStatus.FORBIDDEN.value()));
            if (Optional.ofNullable(abonnement.getAboCompteur()).orElse(0) <= 0) {
                throw new CustomException("Compteur d'abonnement épuisé.", HttpStatus.TOO_MANY_REQUESTS.value());
            }
            return sendSms.getIsbulk()
                ? handleBulkSms(sendSms, template, abonnement, test, login)
                : handleSingleSms(sendSms, template, abonnement, test, login);
        } catch (CustomException ex) {
            log.warn("Erreur métier: {}", ex.getMessage());
            return ResponseEntity.status(ex.getHttpStatusCode()).body(SendSmsResponseDTO.empty());
        } catch (ResourceNotFoundException ex) {
            log.warn("Ressource manquante: {}", ex.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SendSmsResponseDTO.empty());
        } catch (Exception ex) {
            log.error("Erreur interne", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(SendSmsResponseDTO.empty());
        }
    }

    // Résolution de l'utilisateur connecté
    private Integer resolveUtilisateurId(SendSms sendSms, String login) {
        if (SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_PARTNER")) {
            ExtendedUser extendedUser = extendedUserRepository
                .findOneByUserLogin(login)
                .orElseThrow(() -> new IllegalStateException("Utilisateur partenaire introuvable."));
            return extendedUser.getId();
        } else {
            return sendSms.getUser().getId();
        }
    }

    // Traitement pour les envois bulk
    @Transactional
    public ResponseEntity<SendSmsResponseDTO> handleBulkSms(
        SendSms sendSms,
        Template template,
        Abonnement abonnement,
        boolean test,
        String login
    ) {
        String bulkId = sendSms.getBulkId();
        List<Sms> pendingSms = smsRepository.findByBulkIdAndDeliveryStatusIn(bulkId, List.of("pending", "failed"));

        if (pendingSms.isEmpty()) {
            return ResponseEntity.ok(new SendSmsResponseDTO(bulkId, sendSms.getTotalRecipients(), true, sendSms.getIsSent()));
        }

        int totalSegments = pendingSms.stream().mapToInt(Sms::getTotalMessage).sum();

        if (abonnement.getAboCompteur() < totalSegments) {
            throw new CustomException("Pas assez de segments disponibles pour envoyer tous les SMS.", HttpStatus.TOO_MANY_REQUESTS.value());
        }
        sendSms.setInprocess(true);
        sendSms.setIsSent(null);
        abonnement.decrementCompteur(totalSegments);
        abonnementRepository.save(abonnement);
        sendSmsRepository.save(sendSms);
        smsBulkService.insertAndProcess(pendingSms, test, sendSms.getId(), template.getId(), login);

        return ResponseEntity.ok(new SendSmsResponseDTO(bulkId, sendSms.getTotalRecipients(), true, sendSms.getIsSent()));
    }

    // Traitement d'un envoi individuel
    @Transactional
    public ResponseEntity<SendSmsResponseDTO> handleSingleSms(
        SendSms sendSms,
        Template template,
        Abonnement abonnement,
        boolean test,
        String login
    ) {
        // 1️⃣ Parser JSON vars en liste
        List<VariableDTO> varsList = parseVarsJson(sendSms.getVars());
        String error = null;
        // 2️⃣ Envoi via WhatsApp ou SMS
        boolean success = false;
        String messageId = null;
        try {
            if (!sendSms.getType().equals(MessageType.SMS)) {
                if (test) {
                    success = true;
                } else {
                    SendMessageResult sendMessageResult = sendWhatsappService.sendMessageAndGetId(
                        sendSms.getReceiver(),
                        template,
                        varsList,
                        login
                    );
                    messageId = sendMessageResult.getMessageId();
                    error = sendMessageResult.getError();
                    sendSms.setLast_error(error);
                    success = messageId != null && !messageId.isEmpty();
                }
            } else {
                Sms sms = new Sms();
                sms.setMsgdata(sendSms.getMsgdata());
                sms.setSender(sendSms.getSender());
                success = test || smsService.executeAndLog(sms, sendSms.getReceiver());
            }
        } catch (Exception ex) {
            log.error("Erreur lors de l'envoi du message : {}", ex.getMessage(), ex);
            sendSms.setLast_error(ex.getMessage());
        }
        if (!success) {
            sendSms.setDeliveryStatus("failed");
        }

        sendSms.setIsSent(success);
        sendSmsRepository.save(sendSms);
        abonnement.setAboCompteur(abonnement.getAboCompteur() - sendSms.getTotalMessage());
        abonnementRepository.save(abonnement);
        List<Sms> smsList = smsRepository.findByBatch_Id(sendSms.getId());
        if (smsList.isEmpty()) {
            System.out.println("[WARN] Aucun Sms trouvé pour batch " + sendSms.getId());
        } else {
            Instant now = Instant.now();
            for (Sms sms : smsList) {
                sms.setStatus(success ? "SENT" : "FAILED");
                sms.setSent(success);
                if (messageId != null) {
                    sms.setMessageId(messageId);
                }
                sms.setContentType(ContentType.TEMPLATE);
                sms.setLast_error(error);
                sms.setSendDate(now);
            }
            // 5️⃣ Sauvegarder en une seule passe
            smsRepository.saveAll(smsList);
            System.out.println("[DEBUG] Mis à jour " + smsList.size() + " Sms(s) lié(s) au batch");
        }
        SendSmsResponseDTO dto = new SendSmsResponseDTO(null, sendSms.getTotalMessage(), true, success);
        System.out.println("[DEBUG] Returning DTO: " + dto);
        return ResponseEntity.ok(dto);
    }

    /**
     * Désérialise la liste ordonnée de variables depuis JSON.
     */
    private List<VariableDTO> parseVarsJson(String varsJson) {
        System.out.println("[DEBUG] parseVarsJson input: " + varsJson);
        if (varsJson == null || varsJson.isBlank()) {
            System.out.println("[DEBUG] varsJson is null or blank");
            return Collections.emptyList();
        }
        try {
            List<VariableDTO> list = mapper.readValue(varsJson, new TypeReference<List<VariableDTO>>() {});
            System.out.println("[DEBUG] parseVarsJson output: " + list);
            return list;
        } catch (Exception e) {
            System.out.println("[ERROR] parseVarsJson exception: " + e.getMessage());
            e.printStackTrace(System.out);
            return Collections.emptyList();
        }
    }

    /**
     * {@code PATCH  /send-sms/:id} : Partial updates given fields of an existing sendSms, field will ignore if it is null
     *
     * @param bulkId the id of the sendSms to save.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated sendSms,
     * or with status {@code 400 (Bad Request)} if the sendSms is not valid,
     * or with status {@code 404 (Not Found)} if the sendSms is not found,
     * or with status {@code 500 (Internal Server Error)} if the sendSms couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @GetMapping("/sms/progress/test")
    public Long getBulkSmsProgress2(@RequestParam(required = false) Long sendSmsId, @RequestParam(required = false) String bulkId) {
        SendSms sendSms = null;
        log.debug("REST request  sendSmsId : {}", sendSmsId);

        return smsRepository.countByBatch_Id(sendSmsId);
    }

    @GetMapping("/sms/progress")
    public ResponseEntity<BulkProgressDto> getBulkSmsProgress(
        @RequestParam(required = false) Long sendSmsId,
        @RequestParam(required = false) String bulkId
    ) {
        SendSms sendSms = null;
        log.debug("REST request  sendSmsId : {}", sendSmsId);
        if (sendSmsId != null) {
            sendSms = sendSmsRepository.findById(sendSmsId).orElse(null);
        } else if (bulkId != null) {
            sendSms = sendSmsRepository.findOneByBulkId(bulkId).orElse(null);
        }

        if (sendSms == null) {
            return ResponseEntity.notFound().build();
        }

        int total = sendSms.getTotalRecipients();
        long inserted = smsRepository.countByBulkId(bulkId);
        long sent = smsRepository.countByBulkIdAndStatus(bulkId, "SENT");
        long failed = smsRepository.countByBulkIdAndStatus(bulkId, "FAILED");
        log.debug("REST request  inserted : {}", inserted);
        long pendingInsertion = total - inserted;
        long pendingSend = inserted - (sent + failed);

        Instant start = sendSms.getBulkCreatedAt(); // à adapter selon ton entité
        long elapsed = Duration.between(start, Instant.now()).getSeconds();
        double rate = elapsed > 0 ? inserted / (double) elapsed : 0;

        long etaInsert = rate > 0 ? (long) (pendingInsertion / rate) : -1;
        long etaSend = rate > 0 ? (long) (pendingSend / rate) : -1;

        double insertionProgress = total > 0 ? (inserted * 100.0) / total : 100.0;
        double sendProgress = inserted > 0 ? ((sent + failed) * 100.0) / inserted : 0;

        boolean insertionComplete = pendingInsertion <= 0;

        BulkProgressDto dto = new BulkProgressDto(
            total,
            inserted,
            sent,
            failed,
            pendingInsertion,
            pendingSend,
            insertionProgress,
            sendProgress,
            rate,
            elapsed,
            etaInsert,
            etaSend,
            insertionComplete
        );

        return ResponseEntity.ok(dto);
    }

    @GetMapping("/sms/progress/{bulkId}")
    public ResponseEntity<?> getBulkProgress(@PathVariable String bulkId) {
        // 1. Retrouver le batch
        SendSms batch = sendSmsRepository.findOneByBulkId(bulkId).orElse(null);
        if (batch == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "bulkId inconnu"));
        }

        int total = batch.getTotalRecipients();
        Instant start = batch.getBulkCreatedAt();
        long elapsed = Duration.between(start, Instant.now()).getSeconds();

        // 2. Comptages
        long inserted = smsRepository.countByBulkId(bulkId);
        long sent = smsRepository.countByBulkIdAndStatus(bulkId, "SENT");
        long failed = smsRepository.countByBulkIdAndStatus(bulkId, "FAILED");

        long pendingInsertion = total - inserted;
        long processedSend = sent + failed;
        long pendingSend = inserted - processedSend;

        // 3. Ratios
        double insertionPct = total == 0 ? 100.0 : ((inserted * 100.0) / total);
        double sendPct = inserted == 0 ? 0.0 : ((processedSend * 100.0) / inserted);

        // 4. Débit et estimation
        double rate = elapsed > 0 ? (inserted / (double) elapsed) : inserted;
        long remainInsert = rate > 0 ? (long) (pendingInsertion / rate) : Long.MAX_VALUE;
        long remainSend = rate > 0 ? (long) (pendingSend / rate) : Long.MAX_VALUE;
        boolean insertionComplete = inserted >= total;
        // 5. Construit le DTO et renvoie
        BulkProgressDto dto = new BulkProgressDto(
            total,
            inserted,
            sent,
            failed,
            pendingInsertion,
            pendingSend,
            insertionPct,
            sendPct,
            rate,
            elapsed,
            remainInsert,
            remainSend,
            insertionComplete
        );
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SendSms> updateSendSms(@PathVariable(value = "id", required = false) final Long id, @RequestBody SendSms sendSms)
        throws URISyntaxException {
        log.debug("REST request to update SendSms : {}, {}", id, sendSms);

        // Vérifie si l'ID de l'objet envoyé est null
        if (sendSms.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }

        // Vérifie si l'ID dans l'URL correspond à l'ID de l'objet envoyé
        if (!Objects.equals(id, sendSms.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        // Vérifie si l'entité SendSms existe dans le référentiel
        if (!sendSmsRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        // Sauvegarde l'objet mis à jour

        sendSms = sendSmsService.update(sendSms);
        // Retourne la réponse avec l'objet mis à jour
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, sendSms.getId().toString()))
            .body(sendSms);
    }

    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<SendSms> partialUpdateSendSms(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody SendSms sendSms
    ) throws URISyntaxException {
        log.debug("REST request to partial update SendSms partially : {}, {}", id, sendSms);
        if (sendSms.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, sendSms.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!sendSmsRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<SendSms> result = sendSmsService.partialUpdate(sendSms);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, sendSms.getId().toString())
        );
    }

    /**
     * {@code GET  /send-sms} : get all the sendSms.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of sendSms in body.
     */
    @GetMapping("")
    public ResponseEntity<List<SendSms>> getAllSendSms(
        @ParameterObject Pageable pageable,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Boolean isSent,
        @RequestParam(required = false) Boolean isBulk,
        @RequestParam(required = false) String receiver,
        @RequestParam(required = false) String receivers,
        @RequestParam(required = false) MessageType type
    ) {
        log.debug("REST request to get filtered page of SendSms");

        String currentUserLogin = SecurityUtils.getCurrentUserLogin().orElse(null);
        boolean isAdmin = SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN");

        Page<SendSms> page = sendSmsService.findFiltered(
            search,
            isSent,
            isBulk,
            receiver,
            receivers,
            pageable,
            isAdmin,
            currentUserLogin,
            type
        );

        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    //  @GetMapping("/messages")
    //  public ResponseEntity<List<SendSms>> getAllSendSms(@org.springdoc.core.annotations.ParameterObject Pageable pageable
    // @PathVariable("value") int value) {

    @GetMapping("/sms/stats/{periode}")
    public ResponseEntity<Long> getSmsStats(@PathVariable("periode") int periode) {
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime startDateZone;
        // startDateZone = startDateZone.toLocalDate();  // Si vous ne travaillez qu'avec des dates sans heure
        String currentUserLogin = SecurityUtils.getCurrentUserLogin().orElse(null);
        boolean isAdmin = SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN");
        if (isAdmin) {
            // Déterminer la période en fonction de la valeur choisie
            switch (periode) {
                case 1: // 7 derniers jours
                    startDateZone = now.minus(7, ChronoUnit.DAYS);
                    break;
                case 2: // Mois en cours
                    startDateZone = now.withDayOfMonth(1); // Premier jour du mois
                    break;
                case 3: // Mois précédent
                    startDateZone = now.minus(1, ChronoUnit.MONTHS).withDayOfMonth(1); // Premier jour du mois précédent
                    break;
                case 4: // Personnalisé
                    // Logique personnalisée pour récupérer la période choisie par l'utilisateur
                    // Exemple : startDateZone = ...
                    throw new UnsupportedOperationException("Non implémentée");
                default: // Période par défaut (aujourd'hui)
                    startDateZone = now.minus(1, ChronoUnit.DAYS);
            }

            // Récupérer le nombre total de SMS pour la période sélectionnée
            long totalSms = sendSmsRepository.countBySendateEnvoiAfter(startDateZone);

            return ResponseEntity.ok(totalSms);
        }
        return ResponseEntity.ok(0L);
    }

    @GetMapping("/count")
    public ResponseEntity<Long> getTotalSendMSCount() {
        Long count = sendSmsRepository.count();
        // Implémenter cette méthode dans votre service
        return ResponseEntity.ok(count);
    }

    // @GetMapping("/status")
    // public ResponseEntity<Map<String, Long>> getSmsStats() {
    //     // Compter les SMS par statut
    //     long successCount = sendSmsRepository.countByStatus("success");
    //     long failedCount = sendSmsRepository.countByStatus("failed");
    //     long pendingCount = sendSmsRepository.countByStatus("pending");

    //     Map<String, Long> stats = new HashMap<>();
    //     stats.put("success", successCount);
    //     stats.put("failed", failedCount);
    //     stats.put("pending", pendingCount);

    //     return ResponseEntity.ok(stats);
    // }

    //         log.debug("REST request to get a page of SendSms");
    //         Page<SendSms> page = sendSmsService.findAll(pageable);
    //         HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
    //         return ResponseEntity.ok().headers(headers).body(page.getContent());
    //     }

    //   @GetMapping("/sms/total")
    //     public ResponseEntity<Long> getTotalSmsCount() {
    //         long totalSms = sendSmsRepository.count();

    //         return ResponseEntity.ok(totalSms);
    //     }
    //    @GetMapping("/sms/last-week")
    //     public ResponseEntity<Long> getTotalSmsLastWeek() {
    //         // Calculer la date il y a 7 jours
    //         Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);

    //         // Compter les SMS envoyés après cette date
    //         long totalSmsLastWeek = sendSmsRepository.countByCreatedDateAfter(sevenDaysAgo);

    //         return ResponseEntity.ok(totalSmsLastWeek);
    //     }

    /**
     * {@code GET  /send-sms/:id} : get the "id" sendSms.
     *
     * @param id the id of the sendSms to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the sendSms, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<SendSms> getSendSms(@PathVariable("id") Long id) {
        log.debug("REST request to get SendSms : {}", id);
        Optional<SendSms> sendSms = sendSmsRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(sendSms);
    }

    @GetMapping("/ById/{id}")
    public ResponseEntity<SendSms> getSendSmsById(@PathVariable Long id) {
        return sendSmsRepository.findSendSmsById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    /**
     * {@code DELETE  /send-sms/:id} : delete the "id" sendSms.
     *
     * @param id the id of the sendSms to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSendSms(@PathVariable("id") Long id) {
        log.debug("REST request to delete SendSms : {}", id);
        sendSmsService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    /**
     * Calcule le nombre de segments d'un SMS en fonction de sa longueur.
     * Pour cet exemple simple, nous considérons que :
     *   - Un SMS simple contient 160 caractères
     *   - En mode concaténé, chaque segment contient 153 caractères.
     *
     * Vous pouvez affiner cette méthode pour tenir compte des caractères étendus et d'un éventuel passage en Unicode.
     */

    @GetMapping("/delivery-status")
    public ResponseEntity<Map<String, Long>> getDeliveryStatusStats() {
        Map<String, Long> stats = new LinkedHashMap<>();

        stats.put("Lu", 0L);
        stats.put("Livré", 0L);
        stats.put("Envoyé", 0L);
        stats.put("Échec", 0L);
        stats.put("En attente", 0L);

        List<Object[]> results = sendSmsRepository.countByDeliveryStatusGrouped();

        for (Object[] row : results) {
            String rawStatus = (String) row[0];
            Long count = (Long) row[1];

            String label;
            switch (rawStatus != null ? rawStatus : "") {
                case "READ":
                    label = "Lu";
                    break;
                case "DELIVERED":
                    label = "Livré";
                    break;
                case "SENT":
                    label = "Envoyé";
                    break;
                case "FAILED":
                    label = "Échec";
                    break;
                default:
                    label = "En attente";
            }

            stats.put(label, count);
        }

        return ResponseEntity.ok(stats);
    }

    @GetMapping("/is-sent-statistics")
    public ResponseEntity<Map<String, Long>> getIsSentStats() {
        List<Object[]> results = sendSmsRepository.countIsSentStats();

        if (results.isEmpty()) {
            return ResponseEntity.ok(Map.of("Envoyé", 0L, "Échec", 0L, "En attente", 0L));
        }

        Object[] result = results.get(0);

        Long sent = ((Number) result[0]).longValue();
        Long failed = ((Number) result[1]).longValue();
        Long pending = ((Number) result[2]).longValue();

        Map<String, Long> stats = new HashMap<>();
        stats.put("Envoyé", sent);
        stats.put("Échec", failed);
        stats.put("En attente", pending);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/stats-last-7-days")
    public ResponseEntity<List<DailyStats>> getSentSmsStatsLast7Days() {
        ZonedDateTime startDate = ZonedDateTime.now().minusDays(6).withHour(0).withMinute(0).withSecond(0).withNano(0);
        List<Object[]> rawStats = sendSmsRepository.countSentByDateLast7Days(startDate);

        // Convert raw DB results into a map of date → count
        Map<LocalDate, Long> statsMap = rawStats.stream().collect(Collectors.toMap(row -> ((LocalDate) row[0]), row -> (Long) row[1]));

        List<DailyStats> finalStats = new ArrayList<>();

        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dayName = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.FRENCH); // ou Locale.ENGLISH

            Long count = statsMap.getOrDefault(date, 0L);
            finalStats.add(new DailyStats(dayName, date, count));
        }

        return ResponseEntity.ok(finalStats);
    }

    @GetMapping("/stats-by-range")
    public ResponseEntity<StatsResponseDTO> getStatsBetweenDates(
        @RequestParam(value = "startDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm") LocalDateTime startDate,
        @RequestParam(value = "endDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm") LocalDateTime endDate
    ) {
        String login = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas authentifié."));

        ZonedDateTime start = startDate != null ? startDate.atZone(ZoneId.systemDefault()) : null;
        ZonedDateTime end = endDate != null ? endDate.atZone(ZoneId.systemDefault()) : null;

        List<Object[]> statsList;
        if (start != null && end != null) {
            statsList = sendSmsRepository.sumStatsByLoginAndTypeWithDate(login, start, end);
        } else {
            statsList = sendSmsRepository.sumStatsByLoginAndType(login);
        }

        ExtendedUser extendedUser = extendedUserRepository
            .findOneByUserLogin(login)
            .orElseThrow(() -> new IllegalStateException("Utilisateur étendu non trouvé pour ce login."));

        Optional<Abonnement> abonnementOpt = abonnementRepository.findByAboUser_Id(extendedUser.getId());
        Abonnement abo = abonnementOpt.orElse(null);

        double prixSms = (abo != null && abo.getSmsPrice() != null) ? abo.getSmsPrice() : 0.0;
        double prixWhatsapp = (abo != null && abo.getWhatsappPrice() != null) ? abo.getWhatsappPrice() : 0.0;
        double soldeAbonnement = (abo != null && abo.getAboCompteur() != null) ? abo.getAboCompteur() : 0.0;

        List<TypeStatsDTO> typeStats = new ArrayList<>();
        double totalConsomme = 0;
        double totalMessages = 0;
        double totalMessagesPending = 0;
        double totalMessagesFailed = 0;
        for (Object[] row : statsList) {
            String type = row[0] != null ? row[0].toString() : "";
            long total = row[1] != null ? ((Number) row[1]).longValue() : 0;
            long success = row[2] != null ? ((Number) row[2]).longValue() : 0;
            long failed = row[3] != null ? ((Number) row[3]).longValue() : 0;
            long pending = total - (success + failed);

            double unitPrice = 0.0;
            if ("SMS".equalsIgnoreCase(type)) {
                unitPrice = prixSms;
            } else if ("WHATSAPP".equalsIgnoreCase(type)) {
                unitPrice = prixWhatsapp;
            }

            totalConsomme += success * unitPrice;
            totalMessages += success;
            totalMessagesFailed += failed;
            totalMessagesPending += pending;
            typeStats.add(new TypeStatsDTO(type, total, success, failed, pending, unitPrice));
        }

        List<String> expectedTypes = Arrays.asList("SMS", "WHATSAPP");
        for (String expectedType : expectedTypes) {
            boolean found = typeStats.stream().anyMatch(ts -> expectedType.equalsIgnoreCase(ts.getType()));
            if (!found) {
                double price = "SMS".equalsIgnoreCase(expectedType) ? prixSms : prixWhatsapp;
                typeStats.add(new TypeStatsDTO(expectedType, 0L, 0L, 0L, 0L, price));
            }
        }

        double soldeRestant = soldeAbonnement - totalConsomme;

        StatsResponseDTO responseDTO = new StatsResponseDTO(
            typeStats,
            soldeAbonnement,
            totalConsomme,
            soldeRestant,
            totalMessages,
            totalMessagesFailed,
            totalMessagesPending
        );

        return ResponseEntity.ok(responseDTO);
    }
}
