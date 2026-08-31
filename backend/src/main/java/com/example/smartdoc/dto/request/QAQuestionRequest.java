package com.example.smartdoc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QAQuestionRequest {
    @NotBlank(message = "问题不能为空")
    private String question;
    
    private List<Long> documentIds;
    
    private String conversationId;
    
    private List<ChatMessage> history;
    
    @Builder.Default
    private Boolean useCache = true;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatMessage {
        private String role;
        private String content;
    }
}
