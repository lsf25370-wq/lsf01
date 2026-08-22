package com.example.smartdoc.repository;

import com.example.smartdoc.entity.QALog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface QALogRepository extends JpaRepository<QALog, Long> {
    List<QALog> findByUserId(Long userId);
    
    Page<QALog> findByUserId(Long userId, Pageable pageable);
    
    List<QALog> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    
    long countByUserId(Long userId);
    
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}
