package com.example.smartdoc.service;

import com.example.smartdoc.dto.request.QAQuestionRequest;
import com.example.smartdoc.dto.response.QAAnswerResponse;
import com.example.smartdoc.entity.Document;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIServiceClient {
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    
    @Value("${ai.service.url}")
    private String aiServiceUrl;
    
    public void processDocument(Long documentId, String filePath) {
        String url = aiServiceUrl + "/api/ai/process-document";
        
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("document_id", documentId.toString());
        body.add("file", new FileSystemResource(new File(filePath)));
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        
        HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
        
        ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
        
        if (response.getStatusCode().is2xxSuccessful()) {
            log.info("Document processing completed: {}", documentId);
        } else {
            throw new RuntimeException("AI processing failed: " + response.getBody());
        }
    }
    
    public QAAnswerResponse query(String question, List<Long> documentIds, List<QAQuestionRequest.ChatMessage> history) {
        try {
            String url = aiServiceUrl + "/api/ai/query";
            
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("question", question);
            if (documentIds != null && !documentIds.isEmpty()) {
                body.add("document_ids", documentIds.toString());
            }
            if (history != null && !history.isEmpty()) {
                body.add("history", objectMapper.writeValueAsString(history));
            }
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
            
            ResponseEntity<QAAnswerResponse> response = restTemplate.postForEntity(url, request, QAAnswerResponse.class);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return response.getBody();
            }
        } catch (Exception e) {
            log.error("Error calling AI service for query", e);
        }
        
        return QAAnswerResponse.builder()
                .answer("抱歉，暂时无法回答您的问题")
                .sources(Collections.emptyList())
                .responseTime(0L)
                .isCached(false)
                .build();
    }
    
    public void deleteDocumentVectors(Long documentId) {
        try {
            String url = aiServiceUrl + "/api/ai/delete-document/" + documentId;
            restTemplate.delete(url);
            log.info("Document vectors deleted: {}", documentId);
        } catch (Exception e) {
            log.error("Error deleting document vectors", e);
        }
    }
}
