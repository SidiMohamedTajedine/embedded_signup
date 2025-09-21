package com.example.myproject.web.rest.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ComponentRequest {

    @NotBlank
    private String type; // HEADER, BODY, FOOTER, BUTTONS

    private Map<String, String> media;
    private String format; // pour HEADER : TEXT, IMAGE, VIDEO, DOCUMENT
    private String text; // contenu texte
    private String mediaUrl; // dataURL ou URL hébergée
    private String documentName; // si format == DOCUMENT
    private List<ButtonRequest> buttons = new ArrayList<>();
    private List<String> bodyExamples;

    public @NotBlank String getType() {
        return type;
    }

    public void setType(@NotBlank String type) {
        this.type = type;
    }

    public List<ButtonRequest> getButtons() {
        return buttons;
    }

    public void setButtons(List<ButtonRequest> buttons) {
        this.buttons = buttons;
    }

    public String getDocumentName() {
        return documentName;
    }

    public List<String> getBodyExamples() {
        return bodyExamples;
    }

    public void setBodyExamples(List<String> bodyExamples) {
        this.bodyExamples = bodyExamples;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public Map<String, String> getMedia() {
        return media;
    }

    public void setMedia(Map<String, String> media) {
        this.media = media;
    }

    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }
    // getters/setters
}
