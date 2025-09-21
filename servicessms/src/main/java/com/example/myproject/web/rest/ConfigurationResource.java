package com.example.myproject.web.rest;

import com.example.myproject.service.ConfigurationService;
import com.example.myproject.service.dto.ConfigurationDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/configuration")
public class ConfigurationResource {

    private final Logger log = LoggerFactory.getLogger(ConfigurationResource.class);
    private final ConfigurationService configurationService;

    public ConfigurationResource(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * POST /partner : crée ou met à jour la config du partner.
     */
    @PostMapping("/partner")
    public ResponseEntity<ConfigurationDTO> createForPartner(@RequestBody ConfigurationDTO config) {
        log.debug("REST request to create configuration for partner: {}", config.getUserLogin());
        ConfigurationDTO result = configurationService.createOrUpdateForPartner(config);
        return ResponseEntity.ok(result);
    }

    /**
     * GET  /partner : Récupère la configuration du user connecté.
     */
    @GetMapping("/partner")
    public ResponseEntity<ConfigurationDTO> getConfigurationForCurrentUser() {
        log.debug("REST request to get configuration for current user");
        ConfigurationDTO dto = configurationService.getConfigurationForCurrentUser();
        return ResponseEntity.ok(dto);
    }

    /**
     * POST /partner/test : valide la configuration auprès de l’API Meta.
     */
    @PostMapping("/partner/test")
    public ResponseEntity<Void> testConfigurationForPartner(@RequestBody ConfigurationDTO config) {
        log.debug("REST request to test configuration for partner");
        configurationService.testConfigurationForPartner(config);
        return ResponseEntity.ok().build();
    }
}
