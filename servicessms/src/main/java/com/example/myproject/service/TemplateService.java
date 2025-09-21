package com.example.myproject.service;

import com.example.myproject.domain.Contact;
import com.example.myproject.domain.Template;
import com.example.myproject.repository.TemplateRepository;
import com.example.myproject.web.rest.SendSmsResource;
import com.example.myproject.web.rest.dto.ButtonRequest;
import com.example.myproject.web.rest.dto.ComponentRequest;
import com.example.myproject.web.rest.dto.TemplateRequest;
import com.example.myproject.web.rest.dto.VariableDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TemplateService {

    private final Logger log = LoggerFactory.getLogger(TemplateService.class);
    private final TemplateRepository templateRepository;
    private static final Pattern VAR_PATTERN = Pattern.compile("\\{\\{([^:}]+)(?::([^}]*))?\\}\\}");

    public TemplateService(TemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    public Template save(Template template) {
        return templateRepository.save(template);
    }

    public List<Template> findAll() {
        return templateRepository.findAll();
    }

    public Optional<Template> findOne(Long id) {
        return templateRepository.findById(id);
    }

    public Optional<Template> findByTemplateId(String templateId) {
        return templateRepository.findByTemplateId(templateId);
    }

    public void delete(Long id) {
        templateRepository.deleteById(id);
    }

    public Template approveTemplate(Long id, Boolean aproved) {
        Optional<Template> templateOptional = templateRepository.findById(id);
        if (!templateOptional.isPresent()) {
            throw new EntityNotFoundException("Template non trouvé pour l'id : " + id);
        }
        Template template = templateOptional.orElseThrow(() -> new EntityNotFoundException("Template not found"));
        if (!Boolean.TRUE.equals(template.getApproved())) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String currentDate = LocalDateTime.now().format(formatter);
            template.setApproved_at(currentDate);
            if (aproved) {
                template.setStatus("APPROVED");
            } else {
                template.setStatus("REJECTED");
            }

            template.setApproved(aproved);
            template = templateRepository.save(template);
        }
        return template;
    }

    public List<Template> findAllByUserId(Long userId) {
        return templateRepository.findAllByUser(userId);
    }

    // Méthodes existantes
    public Page<Template> findTemplatesByApprovedAndSearch(String approved, String search, Pageable pageable) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByApprovedAndNameContainingIgnoreCase(approved, search, pageable);
        } else {
            return templateRepository.findByApproved(approved, pageable);
        }
    }

    public Page<Template> findTemplatesByUserAndApprovedAndSearch(String userId, String approved, String search, Pageable pageable) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByUserIdAndApprovedAndNameContainingIgnoreCase(userId, approved, search, pageable);
        } else {
            return templateRepository.findByUserIdAndApproved(userId, approved, pageable);
        }
    }

    public Page<Template> findTemplatesBySearch(String search, Pageable pageable) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByNameContainingIgnoreCase(search, pageable);
        } else {
            return templateRepository.findAllTemplates(pageable);
        }
    }

    public Page<Template> findTemplatesByUserAndSearch(String userId, String search, Pageable pageable) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByUserIdAndNameContainingIgnoreCase(userId, search, pageable);
        } else {
            return templateRepository.findByUserId(userId, pageable);
        }
    }

    // Nouvelles méthodes pour le critère isWhatsapp
    public Page<Template> findTemplatesByWhatsappAndSearch(Boolean isWhatsapp, String search, Pageable pageable) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByWhatsappAndNameContainingIgnoreCase(isWhatsapp, search, pageable);
        } else {
            return templateRepository.findByWhatsapp(isWhatsapp, pageable);
        }
    }

    public Page<Template> findTemplatesByApprovedAndWhatsappAndSearch(
        String approved,
        Boolean isWhatsapp,
        String search,
        Pageable pageable
    ) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByWhatsappAndApprovedAndNameContainingIgnoreCase(isWhatsapp, approved, search, pageable);
        } else {
            return templateRepository.findByWhatsappAndApproved(isWhatsapp, approved, pageable);
        }
    }

    public Page<Template> findTemplatesByUserAndWhatsappAndSearch(String userId, Boolean isWhatsapp, String search, Pageable pageable) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByUserIdAndWhatsappAndNameContainingIgnoreCase(userId, isWhatsapp, search, pageable);
        } else {
            return templateRepository.findByUserIdAndWhatsapp(userId, isWhatsapp, pageable);
        }
    }

    public Page<Template> findTemplatesByUserAndApprovedAndWhatsappAndSearch(
        String userId,
        String approved,
        Boolean isWhatsapp,
        String search,
        Pageable pageable
    ) {
        if (search != null && !search.isEmpty()) {
            return templateRepository.findByUserIdAndApprovedAndWhatsappAndNameContainingIgnoreCase(
                userId,
                approved,
                isWhatsapp,
                search,
                pageable
            );
        } else {
            return templateRepository.findByUserIdAndApprovedAndWhatsapp(userId, approved, isWhatsapp, pageable);
        }
    }

    @Async
    @Transactional
    public void deleteAllTempaltesAsync() {
        try {
            // Étape 1 : Supprimer les lignes dépendantes (par exemple, sms_log)
            int deletedLogs = templateRepository.deleteAllTemplates();
        } catch (Exception e) {
            throw new RuntimeException("Deletion failed", e);
        }
    }

    public String applyTemplate(String templateContent, Contact contact) {
        if (templateContent == null) {
            return "";
        }
        String result = templateContent;

        if (contact != null) {
            // Remplacement des variables standard
            result = result.replaceAll("\\{\\{\\s*nom\\s*\\}\\}", contact.getConnom() != null ? contact.getConnom() : "");
            result = result.replaceAll("\\{\\{\\s*prenom\\s*\\}\\}", contact.getConprenom() != null ? contact.getConprenom() : "");
            result = result.replaceAll("\\{\\{\\s*telephone\\s*\\}\\}", contact.getContelephone() != null ? contact.getContelephone() : "");

            // Remplacement des variables personnalisées
            if (contact.getCustomFields() != null && !contact.getCustomFields().trim().isEmpty()) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    Map<String, String> customMap = mapper.readValue(
                        contact.getCustomFields(),
                        new TypeReference<Map<String, String>>() {}
                    );
                    for (Map.Entry<String, String> entry : customMap.entrySet()) {
                        // On utilise Pattern.quote pour éviter les problèmes si la clé contient des caractères spéciaux
                        result = result.replaceAll(
                            "\\{\\{\\s*" + Pattern.quote(entry.getKey()) + "\\s*\\}\\}",
                            entry.getValue() != null ? entry.getValue() : ""
                        );
                    }
                } catch (Exception e) {
                    // En cas de problème de conversion, on log et on continue
                    log.error("Erreur lors du parsing des customFields pour le contact {}: {}", contact.getContelephone(), e.getMessage());
                }
            }
        }
        return result;
    }

    public List<VariableDTO> buildListeVars(TemplateRequest tplReq, Map<String, String> extracted) {
        List<VariableDTO> liste = new ArrayList<>();
        int ordre = 1;
        for (ComponentRequest comp : tplReq.getComponents()) {
            if (comp.getText() != null) {
                Matcher m = VAR_PATTERN.matcher(comp.getText());
                while (m.find()) {
                    String key = m.group(1).trim();
                    String defaultVal = m.group(2) != null ? m.group(2).trim() : "";
                    String val = extracted.getOrDefault(key, defaultVal);
                    liste.add(new VariableDTO(ordre++, val, comp.getType()));
                }
            }
            // Si boutons à traiter :
            if (comp.getButtons() != null) {
                for (ButtonRequest btn : comp.getButtons()) {
                    if (btn.getText() != null) {
                        Matcher m = VAR_PATTERN.matcher(btn.getText());
                        while (m.find()) {
                            String key = m.group(1).trim();
                            String defaultVal = m.group(2) != null ? m.group(2).trim() : "";
                            String val = extracted.getOrDefault(key, defaultVal);
                            liste.add(new VariableDTO(ordre++, val, comp.getType()));
                        }
                    }
                    if (btn.getUrl() != null) {
                        Matcher m = VAR_PATTERN.matcher(btn.getUrl());
                        while (m.find()) {
                            String key = m.group(1).trim();
                            String defaultVal = m.group(2) != null ? m.group(2).trim() : "";
                            String val = extracted.getOrDefault(key, defaultVal);
                            liste.add(new VariableDTO(ordre++, val, comp.getType()));
                        }
                    }
                }
            }
        }
        return liste;
    }

    public int calculateSmsSegments(String message) {
        final int SINGLE_SMS_LIMIT = 160;
        final int MULTI_SMS_SEGMENT_LIMIT = 153; // Caractères utilisables par segment en cas de concaténation

        if (message == null) {
            return 0;
        }
        int messageLength = message.length();
        if (messageLength <= SINGLE_SMS_LIMIT) {
            return 1;
        } else {
            // On calcule le nombre de segments en arrondissant au segment supérieur
            return (int) Math.ceil((double) messageLength / MULTI_SMS_SEGMENT_LIMIT);
        }
    }
}
