package com.example.myproject.web.rest;



import com.example.myproject.domain.WebhookEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/webhook")
@CrossOrigin(origins = "*")
public class WebhookResource {
    private String whatsappToken="EAAll4u9O60cBPMbH77TCzjJreuRwwtqSxkmckrdDwGjaQ6hzZAgTtTUg8pZBUKhlLUdcIZB7kxUlMZBiKZBlyeZAyQNuuRzKGhHl66eHEbbhHFAoRGxEYigwl9OSDjGEHcpJLMrGXdZBLJAnNn5MP9jpZCQB31lj3CZA4Wr4VE3ZC4ExsjbgWMqPBZAuLgI7NZCgSuWJfXAMWiVmVT7dTq22exATh04WzaLYtbZBuJpKWZCYoxuFZBKc8Ix9pNOI7QZD";

    private String phoneNumberId="415516888322049";

    private final RestTemplate restTemplate = new RestTemplate();

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Remplacez par le token que vous avez configuré dans votre tableau de bord Meta
    private static final String VERIFY_TOKEN = "T0kenS3cr3t12345";

    @GetMapping
    public ResponseEntity<String> verifyWebhook(@RequestParam("hub.mode") String mode,
                                                @RequestParam("hub.verify_token") String token,
                                                @RequestParam("hub.challenge") String challenge) {
        if ("subscribe".equals(mode) && VERIFY_TOKEN.equals(token)) {
            System.out.println("✅ Webhook verified successfully!");
            return ResponseEntity.ok(challenge);
        } else {
            System.err.println("❌ Webhook verification failed!");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Webhook verification failed");
        }
    }

    @PostMapping
    public ResponseEntity<String> handleWebhookEvent(@RequestBody String payload) {
        System.out.println("📥 Webhook event received: " + payload);

        try {
            WebhookEvent event = objectMapper.readValue(payload, WebhookEvent.class);
            System.out.println("✅ Payload successfully parsed to WebhookEvent object.");

            if (event.getEntry() != null) {
                event.getEntry().forEach(entry -> {
                    if (entry.getChanges() != null) {
                        entry.getChanges().forEach(change -> {
                            if (change.getValue() != null) {
                                WebhookEvent.Value value = change.getValue();

                                // Messages
                                if (value.getMessages() != null) {
                                    value.getMessages().forEach(message -> {
                                        System.out.println("--- Nouveau message ---");
                                        System.out.println("De: " + message.getFrom());
                                        System.out.println("ID du message: " + message.getId());
                                        if (message.getText() != null) {
                                            System.out.println("Contenu: " + message.getText().getBody());
                                        }
                                        System.out.println("Timestamp: " + message.getTimestamp());
                                        System.out.println("--- Fin du message ---");
                                    });
                                }

                                // Statuses
                                if (value.getStatuses() != null) {
                                    value.getStatuses().forEach(status -> {
                                        System.out.println("--- Nouveau statut ---");
                                        System.out.println("ID: " + status.getId());
                                        System.out.println("Status: " + status.getStatus());
                                        System.out.println("Destinataire: " + status.getRecipient_id());
                                        System.out.println("Timestamp: " + status.getTimestamp());
                                        System.out.println("--- Fin du statut ---");
                                    });
                                }
                            }
                        });
                    }
                });
            }

        } catch (JsonProcessingException e) {
            System.err.println("❌ Error parsing webhook payload: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid payload");
        } catch (Exception e) {
            System.err.println("❌ Unexpected error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Internal server error");
        }

        return ResponseEntity.ok("EVENT_RECEIVED");
    }

    @PostMapping("/calls/start")
    public ResponseEntity<?> startCall(@RequestBody Map<String, String> request) {
        String to = request.get("to");
        String sdp = request.get("sdp"); // SDP envoyé depuis client
        String sdpType = request.getOrDefault("sdp_type", "offer");

        String url = "https://graph.facebook.com/v23.0/" + phoneNumberId + "/calls";

        Map<String, Object> body = Map.of(
            "messaging_product", "whatsapp",
            "to", to,
            "action", "connect",
            "session", Map.of(
                "sdp_type", sdpType,
                "sdp", sdp
            )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(whatsappToken);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
            System.out.println("📞 WhatsApp call response: " + response.getBody());
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            System.err.println("❌ Error calling WhatsApp API: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/calls/end")
    public ResponseEntity<?> endCall(@RequestBody Map<String, String> request) {
        String callId = request.get("callId");
        System.out.println("🔴 Fin de l'appel [callId=" + callId + "]");

        // Pas d'endpoint officiel WhatsApp pour terminer un call => simulation
        return ResponseEntity.ok(Map.of("status", "ended"));
    }
}
