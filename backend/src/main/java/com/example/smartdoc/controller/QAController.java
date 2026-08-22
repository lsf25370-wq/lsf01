package com.example.smartdoc.controller;

import com.example.smartdoc.dto.request.QAQuestionRequest;
import com.example.smartdoc.dto.response.ApiResponse;
import com.example.smartdoc.dto.response.QAAnswerResponse;
import com.example.smartdoc.entity.User;
import com.example.smartdoc.service.QAService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/qa")
@RequiredArgsConstructor
public class QAController {
    
    private final QAService qaService;
    
    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<QAAnswerResponse>> askQuestion(@Valid @RequestBody QAQuestionRequest request,
                                                                    @AuthenticationPrincipal User user) {
        QAAnswerResponse response = qaService.askQuestion(request, user);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
