package com.example.myproject.web.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/meta")
public class MetaController {
    @GetMapping("/redirect")
    public ResponseEntity<String> handleRedirect(
        @RequestParam Map<String, String> params
    ) {
        System.out.println("Redirection reçue !");
        params.forEach((k, v) -> System.out.println(k + ": " + v));

        return ResponseEntity.ok("Connexion réussie, vous pouvez fermer cette page.");
    }

    @PostMapping("/log")
    public ResponseEntity<Void> handleLog(@RequestBody Map<String, Object> payload) {
        System.out.println("LOG META EMBEDDED:");
        System.out.println(payload);
        return ResponseEntity.ok().build();
    }
}
