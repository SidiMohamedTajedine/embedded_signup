package com.example.myproject.web.rest;

import com.example.myproject.service.WhatsAppWebhookService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class WhatsAppWebhookController {

    @Value("${whatsapp.verify-token}")
    private String VERIFY_TOKEN;

    private final WhatsAppWebhookService whatsAppWebhookService;

    public WhatsAppWebhookController(WhatsAppWebhookService whatsAppWebhookService) {
        this.whatsAppWebhookService = whatsAppWebhookService;
    }

    /**
     * Vérification initiale par Meta (GET)
     */
    @GetMapping
    public ResponseEntity<String> verifyWebhook(
        @RequestParam(name = "hub.mode", required = false) String mode,
        @RequestParam(name = "hub.verify_token", required = false) String token,
        @RequestParam(name = "hub.challenge", required = false) String challenge
    ) {
        if ("subscribe".equals(mode) && VERIFY_TOKEN.equals(token)) {
            return ResponseEntity.ok(challenge);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid verify token");
    }

    /**
     * Réception POST (messages entrants & statuts)
     * AUCUNE vérification de header : on laisse passer Meta tel quel
     */

    @PostMapping
    public ResponseEntity<String> receiveWebhook(@RequestBody JsonNode payload) {
        JsonNode value = payload.path("entry").get(0).path("changes").get(0).path("value");
        whatsAppWebhookService.processWebhook(value);
        return ResponseEntity.ok("EVENT_RECEIVED");
    }
}
