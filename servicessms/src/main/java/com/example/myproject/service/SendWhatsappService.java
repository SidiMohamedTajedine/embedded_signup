package com.example.myproject.service;

import com.example.myproject.domain.Configuration;
import com.example.myproject.domain.SendWhatsapp;
import com.example.myproject.domain.Template;
import com.example.myproject.domain.User;
import com.example.myproject.repository.ConfigurationRepository;
import com.example.myproject.repository.SendWhatsappRepository;
import com.example.myproject.repository.TemplateRepository;
import com.example.myproject.security.SecurityUtils;
import com.example.myproject.web.rest.SendSmsResource;
import com.example.myproject.web.rest.dto.*;
import com.example.myproject.web.rest.errors.BadRequestAlertException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Lists;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.AbstractMap.SimpleEntry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.commons.text.StringEscapeUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.util.Pair;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Service
@Transactional
public class SendWhatsappService {

    private final Logger log = LoggerFactory.getLogger(SendWhatsappService.class);

    private final TemplateMessageBuilder builder;

    @Autowired
    private ObjectMapper objectMapper;

    private final ConfigurationRepository configurationRepository;

    @Autowired
    private RestTemplate restTemplate;

    private final ObjectMapper mapper = new ObjectMapper();
    private final RestTemplate rest = new RestTemplate();

    @Autowired
    private SendWhatsappRepository sendWhatsappRepository;

    @Autowired
    private TemplateRepository templateRepository;

    private static final String GRAPH_URL = "https://graph.facebook.com/v22.0";

    public SendWhatsappService(TemplateMessageBuilder builder, ConfigurationRepository configurationRepository) {
        this.builder = builder;
        this.configurationRepository = configurationRepository;
    }

    public SendWhatsapp save(SendWhatsapp sendWhatsapp) {
        return sendWhatsappRepository.save(sendWhatsapp);
    }

    public SendWhatsapp update(SendWhatsapp sendWhatsapp) {
        return sendWhatsappRepository.save(sendWhatsapp);
    }

    // … vos champs restTemplate, objectMapper, repo, ACCESS_TOKEN …

    /**
     * Upload le contenu Base64 en tant que media (IMAGE ou VIDEO)
     * et renvoie le media_id retourné par Meta.
     */

    public Optional<SendWhatsapp> partialUpdate(SendWhatsapp sendWhatsapp) {
        return sendWhatsappRepository
            .findById(sendWhatsapp.getId())
            .map(existing -> {
                if (sendWhatsapp.getSendDate() != null) {
                    existing.setSendDate(sendWhatsapp.getSendDate());
                }
                if (sendWhatsapp.getIsSent() != null) {
                    existing.setIsSent(sendWhatsapp.getIsSent());
                }
                // Ajoute ici d'autres champs partiels si besoin

                return sendWhatsappRepository.save(existing);
            });
    }

    public Page<SendWhatsapp> findAll(Pageable pageable) {
        return sendWhatsappRepository.findAllSms(pageable);
    }

    public Optional<SendWhatsapp> findOne(Long id) {
        return sendWhatsappRepository.findById(id);
    }

    public void delete(Long id) {
        sendWhatsappRepository.deleteById(id);
    }

    /**
     * Uploads a Base64‐encoded media (IMAGE or VIDEO) via multipart/form-data
     * and returns the media_id assigned by Meta.
     */

    /** 2) Crée le template → WhatsApp Cloud → persist */

    // Extraction des méthodes pour améliorer la lisibilité et la maintenance
    public ResponseEntity<String> sendTemplateToWhatsApp(TemplateRequest req, User user, Configuration cfg) {
        try {
            // Constante pour pattern de recherche des placeholders (compilée une seule fois)
            final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{(\\w+):(.*?)}}");

            // 1) Construire le payload WhatsApp de manière optimisée
            ObjectNode payload = objectMapper.createObjectNode();
            payload
                .put("messaging_product", "whatsapp")
                .put("name", req.getName())
                .put("language", req.getLanguage())
                .put("category", req.getCategory());
            ArrayNode comps = payload.putArray("components");

            // Préallouer la liste avec une capacité initiale
            List<String> mediaHandles = new ArrayList<>(4); // Capacité initiale raisonnable

            // Utiliser un Stream pour traiter les composants plus efficacement
            for (ComponentRequest c : req.getComponents()) {
                ObjectNode comp = comps.addObject();
                comp.put("type", c.getType());

                switch (c.getType()) {
                    case "HEADER" -> processHeaderComponent(c, comp, mediaHandles, cfg);
                    case "BODY" -> processBodyComponent(c, comp, PLACEHOLDER_PATTERN);
                    case "FOOTER" -> processFooterComponent(c, comp, PLACEHOLDER_PATTERN);
                    case "BUTTONS" -> processButtonsComponent(c, comp);
                }
            }

            // Sérialiser une seule fois le payload
            String jsonPayload = objectMapper.writeValueAsString(payload);

            // 2) Envoyer à Meta (configuration optimisée)
            HttpHeaders hdr = new HttpHeaders();
            hdr.setContentType(MediaType.APPLICATION_JSON);
            hdr.setBearerAuth(cfg.getAccessToken());
            String url = GRAPH_URL + "/" + cfg.getBusinessId() + "/message_templates";
            ResponseEntity<String> resp = restTemplate.postForEntity(url, new HttpEntity<>(jsonPayload, hdr), String.class);
            System.out.println("Debug: ########### resp" + resp.getBody());
            // 3) Si Meta a bien créé le template, on persiste en base
            if (resp.getStatusCode().is2xxSuccessful()) {
                persistTemplate(resp.getBody(), req, user, mediaHandles);
            }

            return resp;
        } catch (HttpClientErrorException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(ex.getResponseBodyAsString());
        } catch (Exception ex) {
            // Logguer l'exception pour le debugging
            log.error("Erreur lors de l'envoi du template WhatsApp", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Internal error: " + ex.getMessage());
        }
    }

    // Extraction des méthodes pour améliorer la lisibilité et la maintenance
    private void processHeaderComponent(ComponentRequest c, ObjectNode comp, List<String> mediaHandles, Configuration cfg)
        throws IOException {
        comp.put("format", c.getFormat());

        if ("TEXT".equals(c.getFormat()) && c.getText() != null) {
            // Traiter le texte de l'en-tête
            String md = htmlToMarkdown(c.getText());
            SimpleEntry<String, List<String>> processed = processPlaceholders(md);

            comp.put("text", processed.getKey());

            // Ajouter les exemples si présents
            if (!processed.getValue().isEmpty()) {
                ObjectNode exNode = comp.putObject("example");
                ArrayNode arr = exNode.putArray("header_text");
                processed.getValue().forEach(arr::add);
            }
        } else if (("IMAGE".equals(c.getFormat()) || "VIDEO".equals(c.getFormat())) && c.getMediaUrl() != null) {
            // Optimisation pour l'upload de médias
            String base64 = c.getMediaUrl().split(",", 2)[1];
            byte[] fileBytes = Base64.getDecoder().decode(base64);

            // Création de session et upload en parallèle si possible
            String sessionId = createUploadSession(fileBytes.length, c.getFormat(), cfg);
            String handle = uploadFileToSession(sessionId, fileBytes, c.getFormat(), cfg);
            String mediaId = registerMedia(handle, c.getFormat(), cfg);
            mediaHandles.add(mediaId);

            ObjectNode example = comp.putObject("example");
            example.put("header_handle", handle);
        }
    }

    private void processBodyComponent(ComponentRequest c, ObjectNode comp, Pattern pattern) {
        if (c.getText() == null) return;

        // Traiter le texte du corps
        String md = htmlToMarkdown(c.getText());
        SimpleEntry<String, List<String>> processed = processPlaceholders(md, pattern);

        comp.put("text", processed.getKey());

        // Ajouter les exemples si présents
        if (!processed.getValue().isEmpty()) {
            ObjectNode exNode = comp.putObject("example");
            ArrayNode outer = exNode.putArray("body_text");
            ArrayNode inner = outer.addArray();
            processed.getValue().forEach(inner::add);
        }
    }

    private void processFooterComponent(ComponentRequest c, ObjectNode comp, Pattern pattern) {
        if (c.getText() == null) return;

        // Traiter le texte du pied de page
        String md = htmlToMarkdown(c.getText());
        SimpleEntry<String, List<String>> processed = processPlaceholders(md, pattern);

        comp.put("text", processed.getKey());

        // Ajouter les exemples si présents
        if (!processed.getValue().isEmpty()) {
            ObjectNode exNode = comp.putObject("example");
            ArrayNode arr = exNode.putArray("footer_text");
            processed.getValue().forEach(arr::add);
        }
    }

    private void processButtonsComponent(ComponentRequest c, ObjectNode comp) {
        ArrayNode btns = comp.putArray("buttons");
        for (ButtonRequest b : c.getButtons()) {
            ObjectNode btn = btns.addObject();
            btn.put("type", b.getType());
            btn.put("text", b.getText());

            // Optimisation: n'ajouter que les champs non nuls
            if (b.getUrl() != null) {
                btn.put("url", b.getUrl());
            }
            if (b.getPhoneNumber() != null) {
                btn.put("phone_number", b.getPhoneNumber());
            }
        }
    }

    /**
     * Traite les placeholders dans le texte et retourne le texte numéroté et la liste des exemples
     */
    private SimpleEntry<String, List<String>> processPlaceholders(String text, Pattern pattern) {
        Matcher m = pattern.matcher(text);
        List<String> placeholders = new ArrayList<>();
        List<String> examples = new ArrayList<>();

        while (m.find()) {
            placeholders.add(m.group(1));
            examples.add(m.group(2));
        }

        // Numéroter les placeholders
        String numbered = text;
        for (int i = 0; i < placeholders.size(); i++) {
            numbered = numbered.replace("{{" + placeholders.get(i) + ":" + examples.get(i) + "}}", "{{" + (i + 1) + "}}");
        }

        return new SimpleEntry<>(numbered, examples);
    }

    /**
     * Version surchargée qui utilise le pattern PLACEHOLDER_PATTERN par défaut
     */
    private SimpleEntry<String, List<String>> processPlaceholders(String text) {
        return processPlaceholders(text, Pattern.compile("\\{\\{(\\w+):(.*?)}}"));
    }

    /**
     * Persiste le template en base de données
     */
    private void persistTemplate(String responseBody, TemplateRequest req, User user, List<String> mediaHandles) throws IOException {
        String tplId = objectMapper.readTree(responseBody).path("id").asText();
        String status = objectMapper.readTree(responseBody).path("status").asText();
        // Créer une copie de la requête avec des médias nettoyés
        TemplateRequest sanitized = objectMapper.readValue(objectMapper.writeValueAsString(req), TemplateRequest.class);

        // Nettoyer les URLs des médias pour éviter de stocker les base64
        sanitized.getComponents().forEach(c -> c.setMediaUrl(null));
        String contentToStore = objectMapper.writeValueAsString(sanitized);

        // Construire et sauvegarder l'entité
        Template ent = new Template();
        ent.setTemplateId(tplId);
        ent.setName(req.getName());
        ent.setTemplateName(req.getName());
        ent.setApproved(false);
        ent.setStatus(status);
        ent.setUser_id(user.getLogin());
        ent.setExpediteur(user.getExpediteur());
        ent.setCode(String.join(",", mediaHandles));
        ent.setContent(contentToStore);
        ent.setCreated_at(LocalDateTime.now().toString());

        templateRepository.save(ent);
    }

    private String htmlToMarkdown(String html) {
        if (html == null) return "";

        // 0) Décoder les entités HTML (&nbsp;, &amp;…)
        String md = StringEscapeUtils.unescapeHtml4(html);

        // 1) Purger les balises <strong> / <b>
        md = md.replaceAll("(?i)<\\s*(strong|b)[^>]*>(.*?)<\\s*/\\s*\\1>", "*$2*");

        // 2) Purger les balises <em> / <i>
        md = md.replaceAll("(?i)<\\s*(em|i)[^>]*>(.*?)<\\s*/\\s*\\1>", "_$2_");

        // 3) Enlever toutes les autres balises HTML restantes
        md = md.replaceAll("<[^>]+>", " ");

        // 4) Normaliser les espaces
        md = md.replaceAll("\\s+", " ").trim();

        return md;
    }

    private String registerMedia(String handle, String mediaType, Configuration cfg) throws IOException {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(cfg.getAccessToken());
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        // This is the *handle* you got from the upload session
        body.add("file", handle);
        body.add("messaging_product", "whatsapp");
        // e.g. "image/jpeg" or "video/mp4"
        body.add("type", mediaType.equals("IMAGE") ? "image/jpeg" : "video/mp4");

        // replace PHONE_NUMBER_ID with yours (or pull from config)
        String url = GRAPH_URL + "/" + cfg.getPhoneNumberId() + "/media";
        ResponseEntity<String> resp = restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
        if (!resp.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Media registration failed: " + resp.getBody());
        }
        // the JSON will be { "id": "1043106347720596" }
        return objectMapper.readTree(resp.getBody()).path("id").asText();
    }

    // Step 1: Create a session for the file upload
    private String createUploadSession(int fileLength, String mediaType, Configuration cfg) throws IOException {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(cfg.getAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);

        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("file_length", fileLength); // Size of your file in bytes
        requestBody.put("file_type", mediaType.equals("IMAGE") ? "image/jpeg" : "video/mp4");
        requestBody.put("messaging_product", "whatsapp");
        String url = "https://graph.facebook.com/v22.0/" + cfg.getAppId() + "/uploads";
        ResponseEntity<String> response = restTemplate.postForEntity(
            url,
            new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers),
            String.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Failed to create upload session: " + response.getBody());
        }

        return objectMapper.readTree(response.getBody()).path("id").asText();
    }

    // Step 2: Upload the file to the session
    private String uploadFileToSession(String sessionId, byte[] fileBytes, String mediaType, Configuration cfg) throws IOException {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(cfg.getAccessToken());
        headers.set("file_offset", "0");
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

        HttpEntity<byte[]> requestEntity = new HttpEntity<>(fileBytes, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(
            "https://graph.facebook.com/v22.0/" + sessionId,
            requestEntity,
            String.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Failed to upload file: " + response.getBody());
        }

        // Extract the handle from the response
        String handle = objectMapper.readTree(response.getBody()).path("h").asText();
        return handle;
    }

    public SendMessageResult sendMessageAndGetId(String recipient, Template tpl, List<VariableDTO> varsList, String userLogin) {
        try {
            var cfg = configurationRepository.findOneByUserLogin(userLogin).orElse(null);

            if (cfg == null) {
                return SendMessageResult.error("Partner has no WhatsApp configuration");
            }

            String to = recipient.startsWith("+") ? recipient : "+" + recipient;
            Map<String, Object> payload = builder.buildPayload(tpl, varsList, to);

            String url = String.format("https://graph.facebook.com/v22.0/%s/messages", cfg.getPhoneNumberId());
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(cfg.getAccessToken());

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return SendMessageResult.error("Failed to send WhatsApp message: HTTP " + response.getStatusCode());
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode messages = root.path("messages");
            if (messages.isArray() && messages.size() > 0) {
                String msgId = messages.get(0).path("id").asText();
                return new SendMessageResult(msgId);
            } else {
                return SendMessageResult.error("No message ID in WhatsApp response");
            }
        } catch (Exception e) {
            return SendMessageResult.error("Error parsing WhatsApp response: " + e.getMessage());
        }
    }

    public boolean sendMessageAuth(User user, String sendService) {
        return true;
    }

    public boolean sendMessage(String recipient, Template tpl, List<VariableDTO> varsList) {
        // 1️⃣ Récupérer le login du user connecté
        String userLogin = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User login not found", "whatsapp", "nouser"));

        Configuration cfg = configurationRepository
            .findOneByUserLogin(userLogin)
            .orElseThrow(() -> new BadRequestAlertException("Partner has no WhatsApp configuration", "whatsapp", "noconfig"));

        String to = recipient.startsWith("+") ? recipient : "+" + recipient;
        Map<String, Object> payload = builder.buildPayload(tpl, varsList, to);
        System.out.println("[DEBUG] WhatsApp payload: " + payload);
        String base = "https://graph.facebook.com/v22.0";
        String phoneId = cfg.getPhoneNumberId();
        String url = String.format("%s/%s/messages", base, phoneId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(cfg.getAccessToken());

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);

        // 7️⃣ Appeler l’API WhatsApp
        ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

        return response.getStatusCode().is2xxSuccessful();
    }

    @Transactional
    public void refreshUnapprovedTemplates() throws JsonProcessingException {
        // 1) charger en base tous les Template.approved == false
        List<Template> toRefresh = templateRepository.findByApprovedFalse();
        if (toRefresh.isEmpty()) return;
        String userLogin = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User login not found", "whatsapp", "nouser"));

        Configuration cfg = configurationRepository
            .findOneByUserLogin(userLogin)
            .orElseThrow(() -> new BadRequestAlertException("Partner has no WhatsApp configuration", "whatsapp", "noconfig"));

        // 2) découper la liste en paquets de 50
        List<String> ids = toRefresh.stream().map(Template::getTemplateId).collect(Collectors.toList());

        for (List<String> chunk : Lists.partition(ids, 50)) {
            // construire le batch array
            ArrayNode batch = mapper.createArrayNode();
            for (String tplId : chunk) {
                ObjectNode call = mapper.createObjectNode();
                call.put("method", "GET");
                call.put("relative_url", tplId + "?fields=status");
                batch.add(call);
            }

            // envoyer en form-urlencoded
            HttpHeaders hdr = new HttpHeaders();
            hdr.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("access_token", cfg.getAccessToken());
            form.add("batch", mapper.writeValueAsString(batch));

            String raw = rest.postForObject(GRAPH_URL, new HttpEntity<>(form, hdr), String.class);
            ArrayNode responses = (ArrayNode) mapper.readTree(raw);

            // 3) traiter chaque réponse
            for (JsonNode resp : responses) {
                if (resp.path("code").asInt() != 200) continue;
                JsonNode body = mapper.readTree(resp.path("body").asText());
                String id = body.path("id").asText();
                String status = body.path("status").asText();
                boolean appr = "APPROVED".equalsIgnoreCase(status);

                templateRepository
                    .findByTemplateId(id)
                    .ifPresent(tpl -> {
                        tpl.setApproved(appr);
                        tpl.setStatus(status);
                        if (appr && tpl.getApproved_at() == null) {
                            tpl.setApproved_at(LocalDateTime.now().toString());
                        }
                        templateRepository.save(tpl);
                    });
            }
        }
    }
}
