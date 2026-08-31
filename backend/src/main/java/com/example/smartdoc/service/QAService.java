package com.example.smartdoc.service;

import com.example.smartdoc.dto.request.QAQuestionRequest;
import com.example.smartdoc.dto.response.ConversationResponse;
import com.example.smartdoc.dto.response.QAAnswerResponse;
import com.example.smartdoc.entity.QALog;
import com.example.smartdoc.entity.User;
import com.example.smartdoc.repository.QALogRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QAService {
    
    private final AIServiceClient aiServiceClient;
    private final QALogRepository qaLogRepository;
    private final ObjectMapper objectMapper;
    
    public QAAnswerResponse askQuestion(QAQuestionRequest request, User user) {
        long startTime = System.currentTimeMillis();
        
        QAAnswerResponse response = aiServiceClient.query(
                request.getQuestion(), request.getDocumentIds(), request.getHistory());
        long responseTime = System.currentTimeMillis() - startTime;
        response.setResponseTime(responseTime);
        response.setIsCached(false);
        
        saveLog(request, response, responseTime, user);
        
        return response;
    }
    
    @Transactional
    protected void saveLog(QAQuestionRequest request, QAAnswerResponse response, 
                           long responseTime, User user) {
        try {
            QALog logEntry = QALog.builder()
                    .userId(user != null ? user.getId() : null)
                    .conversationId(request.getConversationId())
                    .question(request.getQuestion())
                    .answer(response.getAnswer())
                    .sources(writeSources(response.getSources()))
                    .documentIds(request.getDocumentIds() != null ? request.getDocumentIds().toString() : null)
                    .responseTime(responseTime)
                    .isCached(false)
                    .build();
            qaLogRepository.save(logEntry);
        } catch (Exception e) {
            log.warn("Failed to save QA log: {}", e.getMessage());
        }
    }
    
    @Transactional
    public void saveStreamedLog(QAQuestionRequest request, String answer, String sourcesJson,
                                long responseTime, User user) {
        try {
            QALog logEntry = QALog.builder()
                    .userId(user != null ? user.getId() : null)
                    .conversationId(request.getConversationId())
                    .question(request.getQuestion())
                    .answer(answer)
                    .sources(sourcesJson == null || sourcesJson.isBlank() ? null : sourcesJson)
                    .documentIds(request.getDocumentIds() != null ? request.getDocumentIds().toString() : null)
                    .responseTime(responseTime)
                    .isCached(false)
                    .build();
            qaLogRepository.save(logEntry);
        } catch (Exception e) {
            log.warn("Failed to save streamed QA log: {}", e.getMessage());
        }
    }
    
    public List<ConversationResponse.Summary> getConversations(User user) {
        if (user == null) {
            return Collections.emptyList();
        }
        List<Object[]> rows = qaLogRepository.findConversationSummaries(user.getId());
        return rows.stream().map(r -> {
            String title = (String) r[1];
            if (title != null && title.length() > 30) {
                title = title.substring(0, 30) + "...";
            }
            return ConversationResponse.Summary.builder()
                    .conversationId((String) r[0])
                    .title(title)
                    .messageCount((Long) r[2])
                    .lastTime((java.time.LocalDateTime) r[3])
                    .build();
        }).collect(Collectors.toList());
    }
    
    public List<ConversationResponse.Message> getConversationHistory(User user, String conversationId) {
        if (user == null || conversationId == null || conversationId.isBlank()) {
            return Collections.emptyList();
        }
        List<QALog> logs = qaLogRepository
                .findByUserIdAndConversationIdOrderByCreatedAtAsc(user.getId(), conversationId);
        
        List<ConversationResponse.Message> messages = new ArrayList<>();
        for (QALog log : logs) {
            messages.add(ConversationResponse.Message.builder()
                    .role("user")
                    .content(log.getQuestion())
                    .build());
            messages.add(ConversationResponse.Message.builder()
                    .role("assistant")
                    .content(log.getAnswer())
                    .sources(parseSources(log.getSources()))
                    .responseTime(log.getResponseTime())
                    .isCached(log.getIsCached())
                    .build());
        }
        return messages;
    }
    
    @Transactional
    public boolean clearConversation(User user, String conversationId) {
        if (user == null || conversationId == null || conversationId.isBlank()) {
            return false;
        }
        long deleted = qaLogRepository.deleteByUserIdAndConversationId(user.getId(), conversationId);
        return deleted > 0;
    }
    
    private String writeSources(List<QAAnswerResponse.SourceReference> sources) {
        try {
            return sources == null ? null : objectMapper.writeValueAsString(sources);
        } catch (Exception e) {
            return null;
        }
    }
    
    private List<QAAnswerResponse.SourceReference> parseSources(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<QAAnswerResponse.SourceReference>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
    
    public List<QALog> getLogsByUser(Long userId) {
        return qaLogRepository.findByUserId(userId);
    }
    
    public long getLogCountByUser(Long userId) {
        return qaLogRepository.countByUserId(userId);
    }
}
