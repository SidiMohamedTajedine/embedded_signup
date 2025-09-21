package com.example.myproject.web.rest;

import com.example.myproject.SMSService;
import com.example.myproject.domain.Sms;
import com.example.myproject.domain.enumeration.MessageType;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sms")
public class SmsResource {

    @Autowired
    private SMSService smsService;

    @PostMapping("/create")
    public ResponseEntity<Sms> createSms(@RequestBody Sms sms) {
        Sms createdSms = smsService.createSms(sms);
        return ResponseEntity.ok(createdSms);
    }

    @GetMapping
    public ResponseEntity<Page<Sms>> getAllSms(Pageable pageable) {
        Page<Sms> allSms = smsService.getAllSms(pageable);
        return ResponseEntity.ok(allSms);
    }
}
