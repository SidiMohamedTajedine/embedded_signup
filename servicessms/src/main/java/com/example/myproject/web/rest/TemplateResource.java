package com.example.myproject.web.rest;

import com.example.myproject.domain.Configuration;
import com.example.myproject.domain.Template;
import com.example.myproject.repository.ConfigurationRepository;
import com.example.myproject.repository.TemplateRepository;
import com.example.myproject.security.SecurityUtils;
import com.example.myproject.service.SendWhatsappService;
import com.example.myproject.service.TemplateService;
import com.example.myproject.web.rest.errors.BadRequestAlertException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.support.ResourceRegion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api")
public class TemplateResource {

    private static final String GRAPH_API_PREFIX = "https://graph.facebook.com/v22.0/";
    private final ConfigurationRepository configurationRepository;

    @Autowired
    private SendWhatsappService sendWhatsappService;

    @Autowired
    private RestTemplate restTemplate;

    private final TemplateService templateService;
    private final TemplateRepository templateRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TemplateResource(
        ConfigurationRepository configurationRepository,
        TemplateService templateService,
        TemplateRepository templateRepository
    ) {
        this.configurationRepository = configurationRepository;
        this.templateService = templateService;
        this.templateRepository = templateRepository;
    }

    @PostMapping("/templates")
    public ResponseEntity<Template> createTemplate(@RequestBody Template template) throws URISyntaxException {
        // Si l'utilisateur n'est pas administrateur, renseigner le champ user_id
        if (!SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN")) {
            Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
            if (currentUserLoginOpt.isPresent()) {
                String userId = SecurityUtils.getCurrentUserLogin()
                    .orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas connecté"));
                try {
                    template.setUser_id(userId);
                    template.setUser_id(userId);
                } catch (NumberFormatException e) {
                    // Gérer le cas où la conversion échoue (login non convertible en Long)
                    throw new IllegalArgumentException("L'identifiant utilisateur actuel n'est pas un nombre valide", e);
                }
            } else {
                // En cas d'absence de login, vous pouvez renvoyer une erreur ou gérer le cas différemment
                throw new IllegalStateException("L'utilisateur n'est pas connecté");
            }
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String currentDate = LocalDateTime.now().format(formatter);
        template.setCreated_at(currentDate);
        template.setStatus("PENDING");
        template.setApproved(false);
        Template result = templateService.save(template);
        return ResponseEntity.created(new URI("/api/templates/" + result.getId())).body(result);
    }

    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @PutMapping("/templates/{id}/approve")
    public ResponseEntity<Template> approveTemplate(@PathVariable Long id) {
        try {
            Template template = templateService.approveTemplate(id, true);
            return ResponseEntity.ok(template);
        } catch (EntityNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @PutMapping("/templates/{id}/rejected")
    public ResponseEntity<Template> rejectedTemplate(@PathVariable Long id) {
        try {
            Template template = templateService.approveTemplate(id, false);
            return ResponseEntity.ok(template);
        } catch (EntityNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/templates/{id}")
    public ResponseEntity<Template> updateTemplate(@PathVariable Long id, @RequestBody Template template) {
        // Vérifie que l'objet reçu possède bien un ID
        if (template.getId() == null) {
            throw new BadRequestAlertException("L'ID du template ne peut pas être nul", "Template", "idnull");
        }
        // Vérifie que l'ID dans l'URL correspond à celui du template
        if (!Objects.equals(id, template.getId())) {
            throw new BadRequestAlertException("L'ID de l'URL ne correspond pas à l'ID de l'objet", "Template", "idinvalid");
        }
        // Vérifier que le template existe avant la mise à jour
        if (!templateRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        template.setApproved(Boolean.FALSE);
        // Sauvegarde du template mis à jour
        Template result = templateRepository.save(template);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/templates/refresh")
    public ResponseEntity<Void> refreshTemplates() throws JsonProcessingException {
        sendWhatsappService.refreshUnapprovedTemplates();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/templates")
    public ResponseEntity<Page<Template>> getAllTemplates(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String approved,
        @RequestParam(required = false) Boolean isWhatsapp,
        @RequestParam(required = false) String search
    ) {
        // Préparation de la pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<Template> templates;

        System.out.println("isWhatsapp: " + isWhatsapp);

        // Récupération des templates selon les droits de l'utilisateur et les critères
        if (SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN")) {
            if (approved == null) {
                if (isWhatsapp == null) {
                    templates = templateService.findTemplatesBySearch(search, pageable);
                } else {
                    templates = templateService.findTemplatesByWhatsappAndSearch(isWhatsapp, search, pageable);
                }
            } else {
                if (isWhatsapp == null) {
                    templates = templateService.findTemplatesByApprovedAndSearch(approved, search, pageable);
                } else {
                    templates = templateService.findTemplatesByApprovedAndWhatsappAndSearch(approved, isWhatsapp, search, pageable);
                }
            }
        } else {
            String userId = SecurityUtils.getCurrentUserLogin()
                .orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas authentifié"));

            if (approved == null) {
                if (isWhatsapp == null) {
                    templates = templateService.findTemplatesByUserAndSearch(userId, search, pageable);
                } else {
                    templates = templateService.findTemplatesByUserAndWhatsappAndSearch(userId, isWhatsapp, search, pageable);
                }
            } else {
                if (isWhatsapp == null) {
                    templates = templateService.findTemplatesByUserAndApprovedAndSearch(userId, approved, search, pageable);
                } else {
                    templates = templateService.findTemplatesByUserAndApprovedAndWhatsappAndSearch(
                        userId,
                        approved,
                        isWhatsapp,
                        search,
                        pageable
                    );
                }
            }
        }

        return ResponseEntity.ok(templates);
    }

    @GetMapping("/templates/media/header/{id}/{userLogin}")
    public ResponseEntity<StreamingResponseBody> streamHeaderMedia(@PathVariable Long id, @PathVariable String userLogin) {
        Template tmpl = templateRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        Configuration cfg = configurationRepository
            .findOneByUserLogin(userLogin)
            .orElseThrow(() -> new BadRequestAlertException("Partner has no WhatsApp configuration", "whatsapp", "noconfig"));
        // 2.1) premier handle CSV
        String handle = Arrays.stream(tmpl.getCode().split("\\s*,\\s*"))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NO_CONTENT));

        // 2.2) interroger Graph API pour obtenir l’URL “url”
        String graphUrl = GRAPH_API_PREFIX + handle + "?fields=url&phone_number_id=" + cfg.getPhoneNumberId();

        JsonNode mediaMeta = restTemplate.getForObject(graphUrl + "&access_token=" + cfg.getAccessToken(), JsonNode.class);
        if (mediaMeta == null || !mediaMeta.has("url")) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "media URL non retournée");
        }
        String cdnUrl = mediaMeta.get("url").asText();

        // 2.3) on prépare le StreamingResponseBody
        StreamingResponseBody body = outputStream -> {
            // on établit un InputStream direct vers le CDN (avec auth)
            HttpHeaders hdr = new HttpHeaders();
            hdr.setBearerAuth(cfg.getAccessToken());
            RequestEntity<Void> req = new RequestEntity<>(hdr, HttpMethod.GET, URI.create(cdnUrl));
            ResponseEntity<Resource> cdnResp = restTemplate.exchange(req, Resource.class);
            try (InputStream in = cdnResp.getBody().getInputStream()) {
                byte[] buf = new byte[8192];
                int r;
                while ((r = in.read(buf)) != -1) {
                    outputStream.write(buf, 0, r);
                }
            }
        };

        // 2.4) on déduit le type mime depuis Graph meta (optionnel, ici on fixe “video/mp4”)
        HttpHeaders respHdr = new HttpHeaders();
        respHdr.setContentType(MediaType.valueOf(mediaMeta.path("mime_type").asText("video/mp4")));
        // on ne fixe PAS Content-Length pour éviter l’erreur si on ne connais pas la taille à l’avance

        return ResponseEntity.ok().headers(respHdr).body(body);
    }

    @GetMapping("/templates/header/{id}")
    public ResponseEntity<byte[]> getHeaderMedia(@PathVariable Long id) throws IOException {
        // 1) Récupère le Template
        Template tmpl = templateRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String userLogin = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User login not found", "whatsapp", "nouser"));

        Configuration cfg = configurationRepository
            .findOneByUserLogin(userLogin)
            .orElseThrow(() -> new BadRequestAlertException("Partner has no WhatsApp configuration", "whatsapp", "noconfig"));
        // 2) Extrait le premier handle
        String firstHandle = Arrays.stream(tmpl.getCode().split("\\s*,\\s*"))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NO_CONTENT));

        // 3) Récupère l’URL CDN via Graph API
        HttpHeaders graphHdr = new HttpHeaders();
        graphHdr.setBearerAuth(cfg.getAccessToken());
        String graphUrl = String.format(
            "https://graph.facebook.com/v22.0/%s?phone_number_id=%s&fields=url",
            firstHandle,
            cfg.getPhoneNumberId()
        );
        ResponseEntity<String> graphResp = restTemplate.exchange(graphUrl, HttpMethod.GET, new HttpEntity<>(graphHdr), String.class);
        String cdnUrl = new ObjectMapper().readTree(graphResp.getBody()).path("url").asText();

        // 4) Télécharge le binaire du CDN avec le même token
        ResponseEntity<byte[]> cdnResp = restTemplate.exchange(cdnUrl, HttpMethod.GET, new HttpEntity<>(graphHdr), byte[].class);

        // 5) Renvoie le flux binaire avec le bon content‐type
        HttpHeaders respHdr = new HttpHeaders();
        respHdr.setContentType(MediaType.valueOf(cdnResp.getHeaders().getContentType().toString()));
        respHdr.setContentLength(cdnResp.getBody().length);

        return new ResponseEntity<>(cdnResp.getBody(), respHdr, HttpStatus.OK);
    }

    /** Optionnel : dans votre GET /templates/{id} replacez header.mediaUrl par ce endpoint : */
    @GetMapping("/templates/{id}")
    public ResponseEntity<Template> getTemplate(@PathVariable Long id) throws JsonProcessingException {
        String login = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas authentifié."));

        Template tmpl = templateRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (tmpl.getTemplateId() != null) {
            ObjectMapper om = new ObjectMapper();
            ObjectNode root = (ObjectNode) om.readTree(tmpl.getContent());
            ArrayNode comps = (ArrayNode) root.get("components");
            ObjectNode header = (ObjectNode) comps.get(0);

            // plutôt que l’URL lookaside direct ou un proxy-byte-stream, on met
            header.put("mediaUrl", "/api/templates/media/header/" + tmpl.getId() + "/" + login);

            tmpl.setContent(om.writeValueAsString(root));
        }

        return ResponseEntity.ok(tmpl);
    }

    @DeleteMapping("/templates/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/templates/delete-all")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Void> deleteAllTemplates() {
        try {
            templateService.deleteAllTempaltesAsync();
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }
}
