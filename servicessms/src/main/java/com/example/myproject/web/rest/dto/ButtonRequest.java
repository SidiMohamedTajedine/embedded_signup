package com.example.myproject.web.rest.dto;

import jakarta.validation.constraints.NotBlank;

public class ButtonRequest {

    @NotBlank
    private String type; // QUICK_REPLY, URL, PHONE_NUMBER

    @NotBlank
    private String text;

    private String url; // si type == URL
    private String phoneNumber; // si type == PHONE_NUMBER

    public @NotBlank String getType() {
        return type;
    }

    public void setType(@NotBlank String type) {
        this.type = type;
    }

    public @NotBlank String getText() {
        return text;
    }

    public void setText(@NotBlank String text) {
        this.text = text;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
    // getters/setters
}
