package com.example.smartdoc.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class QAAnswerResponse {
    @JsonProperty("answer")
    private String answer;
    
    @JsonProperty("sources")
    private List<SourceReference> sources;
    
    @JsonProperty("response_time")
    private Long responseTime;
    
    @JsonProperty("is_cached")
    private Boolean isCached;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class SourceReference {
        @JsonProperty("document_id")
        private Long documentId;
        
        @JsonProperty("content")
        private String content;
        
        @JsonProperty("score")
        private Double score;
    }
}
