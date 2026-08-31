package com.example.smartdoc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "qa_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QALog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id")
    private Long userId;
    
    @Column(name = "conversation_id", length = 64)
    private String conversationId;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;
    
    @Column(columnDefinition = "TEXT")
    private String answer;
    
    @Column(columnDefinition = "TEXT")
    private String sources;
    
    @Column(name = "document_ids", length = 500)
    private String documentIds;
    
    @Column(name = "response_time")
    private Long responseTime;
    
    @Column(name = "is_cached")
    @Builder.Default
    private Boolean isCached = false;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
