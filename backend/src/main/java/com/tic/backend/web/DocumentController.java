package com.tic.backend.web;

import com.tic.backend.service.JsonStructuringService;
import com.tic.backend.web.dto.DocumentResponse;
import com.tic.backend.web.dto.GenerateJsonRequest;
import com.tic.backend.web.dto.SaveDocumentRequest;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final JsonStructuringService service;

    public DocumentController(JsonStructuringService service) {
        this.service = service;
    }

    @GetMapping
    public List<DocumentResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public DocumentResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping("/generate")
    public Map<String, Object> generate(@Valid @RequestBody GenerateJsonRequest request) {
        return service.generateStructure(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse create(@Valid @RequestBody SaveDocumentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public DocumentResponse update(@PathVariable Long id, @Valid @RequestBody SaveDocumentRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
