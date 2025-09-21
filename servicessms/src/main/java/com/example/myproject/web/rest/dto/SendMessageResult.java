package com.example.myproject.web.rest.dto;

public class SendMessageResult {

    private final String messageId;
    private final String error;

    public SendMessageResult(String messageId) {
        this.messageId = messageId;
        this.error = null;
    }

    public SendMessageResult(String messageId, String error) {
        this.messageId = messageId;
        this.error = error;
    }

    public static SendMessageResult error(String err) {
        return new SendMessageResult(null, err);
    }

    public boolean isSuccess() {
        return messageId != null && error == null;
    }

    public String getMessageId() {
        return messageId;
    }

    public String getError() {
        return error;
    }
}
