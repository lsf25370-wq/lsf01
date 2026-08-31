package com.example.smartdoc.controller;

import com.example.smartdoc.dto.request.QAQuestionRequest;
import com.example.smartdoc.dto.response.ApiResponse;
import com.example.smartdoc.dto.response.ConversationResponse;
import com.example.smartdoc.dto.response.QAAnswerResponse;
import com.example.smartdoc.entity.User;
import com.example.smartdoc.service.AIServiceClient;
import com.example.smartdoc.service.QAService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/api/qa")
@RequiredArgsConstructor
public class QAController {
    
    private static final ExecutorService STREAM_EXECUTOR = Executors.newCachedThreadPool();
    
    private final QAService qaService;
    private final AIServiceClient aiServiceClient;
    private final ObjectMapper objectMapper;
    
    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<QAAnswerResponse>> askQuestion(@Valid @RequestBody QAQuestionRequest request,
                                                                    @AuthenticationPrincipal User user) {
        QAAnswerResponse response = qaService.askQuestion(request, user);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
    
    @PostMapping(value = "/ask-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter askStream(@Valid @RequestBody QAQuestionRequest request,
                                @AuthenticationPrincipal User user) {
        SseEmitter emitter = new SseEmitter(0L);
        long startTime = System.currentTimeMillis();
        
        STREAM_EXECUTOR.execute(() -> {
            StringBuilder answerBuilder = new StringBuilder();
            StringBuilder sourcesJson = new StringBuilder();
            try (InputStream in = aiServiceClient.streamQuery(
                    request.getQuestion(), request.getDocumentIds(), request.getHistory())) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data: ")) {
                        continue;
                    }
                    String data = line.substring(6).trim();
                    if (data.equals("[DONE]")) {
                        break;
                    }
                    JsonNode node = objectMapper.readTree(data);
                    String type = node.path("type").asText();
                    if ("chunk".equals(type)) {
                        String content = node.path("content").asText();
                        answerBuilder.append(content);
                        emitter.send(SseEmitter.event().name("message")
                                .data(data, MediaType.APPLICATION_JSON));
                    } else if ("sources".equals(type)) {
                        sourcesJson.setLength(0);
                        sourcesJson.append(node.path("sources").toString());
                    }
                }
                emitter.complete();
                qaService.saveStreamedLog(request, answerBuilder.toString(), sourcesJson.toString(),
                        System.currentTimeMillis() - startTime, user);
            } catch (Exception e) {
                log.error("ask-stream failed", e);
                try {
                    emitter.completeWithError(e);
                } catch (Exception ignored) {
                }
            }
        });
        return emitter;
    }
    
    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<ConversationResponse.Summary>>> getConversations(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success(qaService.getConversations(user)));
    }
    
    @GetMapping("/conversations/{conversationId}")
    public ResponseEntity<ApiResponse<List<ConversationResponse.Message>>> getConversationHistory(
            @PathVariable String conversationId, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success(qaService.getConversationHistory(user, conversationId)));
    }
    
    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<ApiResponse<Boolean>> clearConversation(
            @PathVariable String conversationId, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success(qaService.clearConversation(user, conversationId)));
    }
}
