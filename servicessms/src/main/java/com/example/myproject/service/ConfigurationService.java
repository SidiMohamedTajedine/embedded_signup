package com.example.myproject.service;

import com.example.myproject.config.GraphApiProperties;
import com.example.myproject.domain.Configuration;
import com.example.myproject.repository.ConfigurationRepository;
import com.example.myproject.security.SecurityUtils;
import com.example.myproject.service.dto.ConfigurationDTO;
import com.example.myproject.service.mapper.ConfigurationMapper;
import com.example.myproject.web.rest.errors.BadRequestAlertException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Service
@Transactional
public class ConfigurationService {

    private final Logger log = LoggerFactory.getLogger(ConfigurationService.class);
    private final GraphApiProperties graphApiProperties;
    private final ConfigurationRepository configurationRepository;
    private final ConfigurationMapper configurationMapper;
    private final RestTemplate restTemplate;
    private String baseUrl = "https://graph.facebook.com/v18.0";

    public ConfigurationService(
        GraphApiProperties graphApiProperties,
        ConfigurationRepository configurationRepository,
        ConfigurationMapper configurationMapper,
        RestTemplateBuilder restTemplateBuilder
    ) {
        this.graphApiProperties = graphApiProperties;
        this.configurationRepository = configurationRepository;
        this.configurationMapper = configurationMapper;
        this.restTemplate = restTemplateBuilder.build();
    }

    /**
     * Crée ou met à jour la config (vous l’avez déjà)…
     */
    public ConfigurationDTO createOrUpdateForPartner(ConfigurationDTO config) {
        String userLogin = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User login not found", "configuration", "nouser"));

        Configuration cfg = configurationRepository
            .findOneByUserLogin(userLogin)
            .orElseGet(() -> {
                Configuration c = new Configuration();
                c.setUserLogin(userLogin);
                c.setCreatedAt(Instant.now());
                return c;
            });

        // mise à jour des champs
        cfg.setBusinessId(config.getBusinessId());
        cfg.setAccessToken(config.getAccessToken());
        cfg.setPhoneNumberId(config.getPhoneNumberId());
        cfg.setAppId(config.getAppId());

        Configuration saved = configurationRepository.save(cfg);
        return configurationMapper.toDto(saved);
    }

    /**
     * Récupère la config du user courant.
     */
    public ConfigurationDTO getConfigurationForCurrentUser() {
        // 1️⃣ Récupérer le login courant
        String userLogin = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User login not found", "configuration", "nouser"));

        // 2️⃣ Chercher la configuration ; si absente, retourner null
        return configurationRepository.findOneByUserLogin(userLogin).map(configurationMapper::toDto).orElse(null);
    }

    /**
     * Valide auprès de Meta que businessId et phoneNumberId sont corrects.
     * Lève BadRequestAlertException en cas d’erreur.
     */
    /**
     * Valide auprès de Meta que businessId et phoneNumberId sont corrects.
     * Lève BadRequestAlertException en cas d’erreur 400 ou si l’ID n’est pas trouvé.
     */
    public void testConfigurationForPartner(ConfigurationDTO dto) {
        String login = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User login not found", "configuration", "nouser"));
        Configuration cfg = configurationRepository
            .findOneByUserLogin(login)
            .orElseThrow(() -> new BadRequestAlertException("No configuration", "configuration", "noconfig"));

        String baseUrl = graphApiProperties.getBaseUrl();
        String token = dto.getAccessToken();
        String businessId = dto.getBusinessId();
        String phoneNumberId = dto.getPhoneNumberId();
        String appId = dto.getAppId();

        // 0️⃣ Vérification App ID
        try {
            String url = String.format("%s/%s?fields=name&access_token=%s", baseUrl, appId, token);
            BusinessCheckResponse resp = restTemplate.getForObject(url, BusinessCheckResponse.class);
            if (resp == null || resp.getName() == null) {
                throw new BadRequestAlertException("App ID invalide", "configuration", "invalidAppId");
            }
        } catch (HttpClientErrorException ex) {
            throw new BadRequestAlertException("App ID invalide", "configuration", "invalidAppId");
        }

        // 1️⃣ Vérification Business ID
        try {
            String url = String.format("%s/%s?fields=name&access_token=%s", baseUrl, businessId, token);
            BusinessCheckResponse resp = restTemplate.getForObject(url, BusinessCheckResponse.class);
            if (resp == null || resp.getName() == null) {
                throw new BadRequestAlertException("Business ID invalide", "configuration", "invalidBusinessId");
            }
        } catch (HttpClientErrorException ex) {
            throw new BadRequestAlertException("Business ID invalide", "configuration", "invalidBusinessId");
        }

        // 2️⃣ Vérification Phone Number ID
        try {
            String url = String.format("%s/%s/phone_numbers?access_token=%s", baseUrl, businessId, token);
            PhoneNumbersResponse resp = restTemplate.getForObject(url, PhoneNumbersResponse.class);
            boolean ok = resp != null && resp.getData() != null && resp.getData().stream().anyMatch(p -> p.getId().equals(phoneNumberId));
            if (!ok) {
                throw new BadRequestAlertException("Phone Number ID invalide", "configuration", "invalidPhoneNumberId");
            }
        } catch (HttpClientErrorException ex) {
            throw new BadRequestAlertException("Phone Number ID invalide", "configuration", "invalidPhoneNumberId");
        }

        // 3️⃣ Si tout est OK, on marque verified=true
        cfg.setVerified(true);
        configurationRepository.save(cfg);
    }

    public static class BusinessCheckResponse {

        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public static class PhoneNumbersResponse {

        private List<PhoneNumber> data;

        public List<PhoneNumber> getData() {
            return data;
        }

        public void setData(List<PhoneNumber> data) {
            this.data = data;
        }

        public static class PhoneNumber {

            private String id;

            public String getId() {
                return id;
            }

            public void setId(String id) {
                this.id = id;
            }
        }
    }
}
