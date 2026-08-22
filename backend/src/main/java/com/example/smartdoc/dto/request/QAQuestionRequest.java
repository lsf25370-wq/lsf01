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
    
    @Builder.Default
    private Boolean useCache = true;
}
