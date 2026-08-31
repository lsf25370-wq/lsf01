package com.example.smartdoc.repository;

import com.example.smartdoc.entity.QALog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface QALogRepository extends JpaRepository<QALog, Long> {
    List<QALog> findByUserId(Long userId);
    
    Page<QALog> findByUserId(Long userId, Pageable pageable);
    
    List<QALog> findByUserIdAndConversationIdOrderByCreatedAtAsc(Long userId, String conversationId);
    
    List<QALog> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    
    long countByUserId(Long userId);
    
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    
    @Query("SELECT q.conversationId, MIN(q.question), COUNT(q), MAX(q.createdAt) " +
           "FROM QALog q WHERE q.userId = :userId AND q.conversationId IS NOT NULL " +
           "GROUP BY q.conversationId ORDER BY MAX(q.createdAt) DESC")
    List<Object[]> findConversationSummaries(@Param("userId") Long userId);
    
    long deleteByUserIdAndConversationId(Long userId, String conversationId);
}
