package com.example.smartdoc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

public class ConversationResponse {
    // 仅作为 Summary / Message 两个内部 DTO 的容器类

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Summary {
        private String conversationId;
        private String title;
        private Long messageCount;
        private LocalDateTime lastTime;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Message {
        private String role;
        private String content;
        private List<QAAnswerResponse.SourceReference> sources;
        private Long responseTime;
        private Boolean isCached;
    }
}
