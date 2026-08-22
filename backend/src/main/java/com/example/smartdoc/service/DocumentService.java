package com.example.smartdoc.service;

import com.example.smartdoc.entity.Document;
import com.example.smartdoc.entity.User;
import com.example.smartdoc.exception.BusinessException;
import com.example.smartdoc.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {
    
    private final DocumentRepository documentRepository;
    private final AIServiceClient aiServiceClient;
    
    private static final String UPLOAD_DIR = "uploads/documents";
    private static final List<String> ALLOWED_EXTENSIONS = List.of("pdf", "docx", "txt", "doc");
    
    static {
        try {
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
        } catch (IOException e) {
            log.error("Failed to create upload directory", e);
        }
    }
    
    @Transactional
    public Document uploadDocument(MultipartFile file, User user) {
        validateFile(file);
        
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String newFilename = UUID.randomUUID().toString() + "." + extension;
        
        try {
            Path uploadPath = Paths.get(UPLOAD_DIR);
            Path filePath = uploadPath.resolve(newFilename);
            Files.copy(file.getInputStream(), filePath);
            
            Document document = Document.builder()
                    .filename(newFilename)
                    .originalFilename(originalFilename)
                    .filePath(filePath.toString())
                    .fileSize(file.getSize())
                    .contentType(file.getContentType())
                    .userId(user.getId())
                    .vectorStatus("pending")
                    .active(true)
                    .build();
            
            Document savedDocument = documentRepository.save(document);
            
            try {
                aiServiceClient.processDocument(savedDocument.getId(), filePath.toString());
                savedDocument.setVectorStatus("completed");
            } catch (Exception e) {
                savedDocument.setVectorStatus("failed");
                log.error("AI processing failed for document {}", savedDocument.getId(), e);
            }
            documentRepository.save(savedDocument);
            
            log.info("Document uploaded: {} by user {}", savedDocument.getId(), user.getId());
            return savedDocument;
            
        } catch (IOException e) {
            log.error("Failed to save file", e);
            throw new BusinessException("文件保存失败");
        }
    }
    
    public List<Document> getUserDocuments(Long userId) {
        return documentRepository.findByUserIdAndActiveTrue(userId);
    }
    
    public List<Document> getAllDocuments() {
        return documentRepository.findByActiveTrue();
    }
    
    public Document getDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new BusinessException("文档不存在", HttpStatus.NOT_FOUND));
    }
    
    @Transactional
    public void deleteDocument(Long id) {
        Document document = getDocument(id);
        
        try {
            Path filePath = Paths.get(document.getFilePath());
            if (Files.exists(filePath)) {
                Files.delete(filePath);
            }
        } catch (IOException e) {
            log.warn("Failed to delete file: {}", document.getFilePath());
        }
        
        aiServiceClient.deleteDocumentVectors(id);
        
        document.setActive(false);
        documentRepository.save(document);
        
        log.info("Document deleted: {}", id);
    }
    
    @Transactional
    public Document updateDocument(Long id, String description) {
        Document document = getDocument(id);
        document.setDescription(description);
        return documentRepository.save(document);
    }
    
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            throw new BusinessException("文件名不能为空");
        }
        
        String extension = getFileExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("不支持的文件格式，仅支持: " + String.join(", ", ALLOWED_EXTENSIONS));
        }
        
        if (file.getSize() > 50 * 1024 * 1024) {
            throw new BusinessException("文件大小超过限制（最大50MB）");
        }
    }
    
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }
}
