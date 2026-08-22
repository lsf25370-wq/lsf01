package com.example.smartdoc.controller;

import com.example.smartdoc.dto.response.ApiResponse;
import com.example.smartdoc.entity.Document;
import com.example.smartdoc.entity.User;
import com.example.smartdoc.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {
    
    private final DocumentService documentService;
    
    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<Document>> uploadDocument(@RequestParam("file") MultipartFile file,
                                                                @AuthenticationPrincipal User user) {
        Document document = documentService.uploadDocument(file, user);
        return ResponseEntity.ok(ApiResponse.success("上传成功", document));
    }
    
    @GetMapping
    public ResponseEntity<ApiResponse<List<Document>>> getUserDocuments(@AuthenticationPrincipal User user) {
        List<Document> documents = documentService.getUserDocuments(user.getId());
        return ResponseEntity.ok(ApiResponse.success(documents));
    }
    
    @GetMapping("/all")
    public ResponseEntity<ApiResponse<List<Document>>> getAllDocuments() {
        List<Document> documents = documentService.getAllDocuments();
        return ResponseEntity.ok(ApiResponse.success(documents));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Document>> getDocument(@PathVariable Long id) {
        Document document = documentService.getDocument(id);
        return ResponseEntity.ok(ApiResponse.success(document));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Document>> updateDocument(@PathVariable Long id,
                                                                @RequestParam("description") String description) {
        Document document = documentService.updateDocument(id, description);
        return ResponseEntity.ok(ApiResponse.success("更新成功", document));
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(@PathVariable Long id) {
        documentService.deleteDocument(id);
        return ResponseEntity.ok(ApiResponse.success("删除成功", null));
    }
}
