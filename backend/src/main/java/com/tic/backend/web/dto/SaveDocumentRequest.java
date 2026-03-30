package com.tic.backend.web.dto;

import javax.validation.constraints.NotBlank;

public class SaveDocumentRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String sourceText;

    @NotBlank
    private String structuredJson;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText;
    }

    public String getStructuredJson() {
        return structuredJson;
    }

    public void setStructuredJson(String structuredJson) {
        this.structuredJson = structuredJson;
    }
}
