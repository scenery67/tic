package com.tic.backend.web.dto;

import javax.validation.constraints.NotBlank;

public class GenerateJsonRequest {

    @NotBlank
    private String sourceText;

    private String title;

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
