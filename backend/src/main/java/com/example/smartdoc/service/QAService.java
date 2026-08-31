package com.example.smartdoc.service;

import com.example.smartdoc.dto.request.QAQuestionRequest;
import com.example.smartdoc.dto.response.QAAnswerResponse;
import com.example.smartdoc.entity.QALog;
import com.example.smartdoc.entity.User;
import com.example.smartdoc.repository.QALogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class QAService {
    
    private final AIServiceClient aiServiceClient;
    private final QALogRepository qaLogRepository;
    
    public QAAnswerResponse askQuestion(QAQuestionRequest request, User user) {
        long startTime = System.currentTimeMillis();
        
        QAAnswerResponse response = aiServiceClient.query(
                request.getQuestion(), request.getDocumentIds(), request.getHistory());
        long responseTime = System.currentTimeMillis() - startTime;
        response.setResponseTime(responseTime);
        response.setIsCached(false);
        
        saveLog(request.getQuestion(), response.getAnswer(), 
                request.getDocumentIds(), responseTime, false, user);
        
        return response;
    }
    
    @Transactional
    protected void saveLog(String question, String answer, List<Long> documentIds, 
                           long responseTime, boolean isCached, User user) {
        try {
            String docIds = documentIds != null ? documentIds.toString() : null;
            QALog logEntry = QALog.builder()
                    .userId(user != null ? user.getId() : null)
                    .question(question)
                    .answer(answer)
                    .documentIds(docIds)
                    .responseTime(responseTime)
                    .isCached(isCached)
                    .build();
            qaLogRepository.save(logEntry);
        } catch (Exception e) {
            log.warn("Failed to save QA log: {}", e.getMessage());
        }
    }
    
    public List<QALog> getLogsByUser(Long userId) {
        return qaLogRepository.findByUserId(userId);
    }
    
    public long getLogCountByUser(Long userId) {
        return qaLogRepository.countByUserId(userId);
    }
}
