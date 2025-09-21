package com.example.myproject.web.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class TemplateRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String language; // ex "en_US"

    @NotBlank
    private String category; // MARKETING, TRANSACTIONAL…

    @NotNull
    @Size(min = 1)
    private List<ComponentRequest> components;

    public @NotBlank String getName() {
        return name;
    }

    public void setName(@NotBlank String name) {
        this.name = name;
    }

    public @NotBlank String getLanguage() {
        return language;
    }

    public void setLanguage(@NotBlank String language) {
        this.language = language;
    }

    public @NotBlank String getCategory() {
        return category;
    }

    public void setCategory(@NotBlank String category) {
        this.category = category;
    }

    public @NotNull @Size(min = 1) List<ComponentRequest> getComponents() {
        return components;
    }

    public void setComponents(@NotNull @Size(min = 1) List<ComponentRequest> components) {
        this.components = components;
    }
}
