package com.example.myproject.web.rest.dto;

public class SmsUpdateDTO {

    public final Long smsId;
    public final boolean success;
    public final String messageId;

    public SmsUpdateDTO(Long smsId, boolean success, String messageId) {
        this.smsId = smsId;
        this.success = success;
        this.messageId = messageId;
    }
}
