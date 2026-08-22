package com.example.smartdoc.repository;

import com.example.smartdoc.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByUserId(Long userId);
    
    List<Document> findByUserIdAndActiveTrue(Long userId);
    
    List<Document> findByActiveTrue();
    
    Optional<Document> findByFilename(String filename);
    
    boolean existsByFilename(String filename);
}
