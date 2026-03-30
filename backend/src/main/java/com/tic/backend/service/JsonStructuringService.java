package com.tic.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tic.backend.domain.DocumentRecord;
import com.tic.backend.repository.DocumentRecordRepository;
import com.tic.backend.web.dto.DocumentResponse;
import com.tic.backend.web.dto.GenerateJsonRequest;
import com.tic.backend.web.dto.SaveDocumentRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class JsonStructuringService {

    private static final Set<String> STOP_WORDS = new HashSet<String>(Arrays.asList(
            "the", "and", "for", "with", "that", "this", "from", "into", "about", "have",
            "will", "they", "them", "their", "there", "where", "when", "what", "which", "while",
            "subject", "concept", "json", "data", "document", "text", "info", "정보", "주제", "개념"
    ));

    private final DocumentRecordRepository repository;
    private final ObjectMapper objectMapper;

    public JsonStructuringService(DocumentRecordRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> findAll() {
        return repository.findAllByOrderByUpdatedAtDesc().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DocumentResponse findById(Long id) {
        return repository.findById(id)
                .map(this::toResponse)
                .orElseThrow(new java.util.function.Supplier<ResponseStatusException>() {
                    @Override
                    public ResponseStatusException get() {
                        return new ResponseStatusException(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다.");
                    }
                });
    }

    public Map<String, Object> generateStructure(GenerateJsonRequest request) {
        String normalized = normalize(request.getSourceText());
        List<String> sentences = splitSentences(normalized);
        List<String> concepts = extractConcepts(normalized);
        String subject = inferSubject(request.getTitle(), sentences, concepts);

        Map<String, Object> root = new LinkedHashMap<String, Object>();
        root.put("SUBJECT", subject);
        root.put("CONCEPTS", concepts);
        root.put("SUMMARY", buildSummary(sentences));
        root.put("KEYWORDS", concepts);
        root.put("SOURCE_LANGUAGE", detectLanguage(normalized));
        root.put("ATTRIBUTES", buildAttributes(normalized, sentences, concepts));
        root.put("SECTIONS", buildSections(normalized));
        return root;
    }

    public DocumentResponse create(SaveDocumentRequest request) {
        Map<String, Object> parsedJson = parseJson(request.getStructuredJson());
        DocumentRecord record = new DocumentRecord();
        apply(record, request, parsedJson);
        return toResponse(repository.save(record));
    }

    public DocumentResponse update(Long id, SaveDocumentRequest request) {
        Map<String, Object> parsedJson = parseJson(request.getStructuredJson());
        DocumentRecord record = repository.findById(id)
                .orElseThrow(new java.util.function.Supplier<ResponseStatusException>() {
                    @Override
                    public ResponseStatusException get() {
                        return new ResponseStatusException(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다.");
                    }
                });
        apply(record, request, parsedJson);
        return toResponse(repository.save(record));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다.");
        }
        repository.deleteById(id);
    }

    private void apply(DocumentRecord record, SaveDocumentRequest request, Map<String, Object> parsedJson) {
        String subject = Objects.toString(parsedJson.getOrDefault("SUBJECT", request.getTitle()), request.getTitle());
        List<String> concepts = toStringList(parsedJson.get("CONCEPTS"));

        record.setTitle(request.getTitle().trim());
        record.setSourceText(normalize(request.getSourceText()));
        record.setSubject(subject);
        record.setConcepts(String.join(", ", concepts));
        record.setStructuredJson(prettyJson(parsedJson));
    }

    private DocumentResponse toResponse(DocumentRecord record) {
        DocumentResponse response = new DocumentResponse();
        response.setId(record.getId());
        response.setTitle(record.getTitle());
        response.setSourceText(record.getSourceText());
        response.setSubject(record.getSubject());
        response.setConcepts(Arrays.stream(record.getConcepts().split(","))
                .map(String::trim)
                .filter(new java.util.function.Predicate<String>() {
                    @Override
                    public boolean test(String value) {
                        return !value.isEmpty();
                    }
                })
                .collect(Collectors.toList()));
        response.setStructuredData(parseJson(record.getStructuredJson()));
        response.setCreatedAt(record.getCreatedAt());
        response.setUpdatedAt(record.getUpdatedAt());
        return response;
    }

    private Map<String, Object> parseJson(String rawJson) {
        try {
            return objectMapper.readValue(rawJson, new TypeReference<Map<String, Object>>() { });
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "JSON 형식이 올바르지 않습니다.");
        }
    }

    private String prettyJson(Map<String, Object> payload) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "JSON 직렬화에 실패했습니다.");
        }
    }

    private String normalize(String raw) {
        return raw == null ? "" : raw.trim().replace("\r\n", "\n");
    }

    private List<String> splitSentences(String normalized) {
        if (normalized.isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(normalized.split("(?<=[.!?。！？])\\s+|\\n+"))
                .map(String::trim)
                .filter(new java.util.function.Predicate<String>() {
                    @Override
                    public boolean test(String value) {
                        return !value.isEmpty();
                    }
                })
                .collect(Collectors.toList());
    }

    private String inferSubject(String title, List<String> sentences, List<String> concepts) {
        if (title != null && !title.trim().isEmpty()) {
            return title.trim();
        }
        if (!sentences.isEmpty()) {
            String first = sentences.get(0);
            return first.length() > 60 ? first.substring(0, 60).trim() + "..." : first;
        }
        return concepts.isEmpty() ? "Untitled Subject" : concepts.get(0);
    }

    private List<String> extractConcepts(String normalized) {
        Map<String, Long> counts = Arrays.stream(normalized.toLowerCase(Locale.ROOT).split("[^\\p{IsAlphabetic}\\p{IsDigit}가-힣]+"))
                .map(String::trim)
                .filter(new java.util.function.Predicate<String>() {
                    @Override
                    public boolean test(String token) {
                        return token.length() >= 2 && !STOP_WORDS.contains(token);
                    }
                })
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        List<String> result = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(6)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        if (result.isEmpty() && !normalized.isEmpty()) {
            result.add(normalized.substring(0, Math.min(12, normalized.length())));
        }
        return result;
    }

    private String buildSummary(List<String> sentences) {
        if (sentences.isEmpty()) {
            return "";
        }
        return sentences.stream().limit(2).collect(Collectors.joining(" "));
    }

    private Map<String, Object> buildAttributes(String normalized, List<String> sentences, List<String> concepts) {
        Map<String, Object> attributes = new LinkedHashMap<String, Object>();
        attributes.put("CHARACTER_COUNT", normalized.length());
        attributes.put("SENTENCE_COUNT", sentences.size());
        attributes.put("CONCEPT_COUNT", concepts.size());
        attributes.put("HAS_MULTIPLE_LINES", normalized.contains("\n"));
        return attributes;
    }

    private List<Map<String, Object>> buildSections(String normalized) {
        String[] blocks = normalized.split("\\n\\s*\\n");
        List<Map<String, Object>> sections = new ArrayList<Map<String, Object>>();
        for (int index = 0; index < blocks.length; index++) {
            String block = blocks[index].trim();
            if (block.isEmpty()) {
                continue;
            }
            Map<String, Object> section = new LinkedHashMap<String, Object>();
            section.put("name", "SECTION_" + (index + 1));
            section.put("content", block);
            section.put("length", block.length());
            sections.add(section);
        }
        return sections;
    }

    private String detectLanguage(String normalized) {
        return normalized.matches(".*[가-힣].*") ? "ko" : "en";
    }

    private List<String> toStringList(Object value) {
        if (value instanceof List) {
            List<?> rawList = (List<?>) value;
            return rawList.stream().map(String::valueOf).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
