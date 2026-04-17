package com.suda.ragassistant.chat.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ChatRequest(
        @NotBlank(message = "question 不能为空")
        String question,
        String sessionId,
        String kbId,
        @Min(value = 1, message = "topK 不能小于 1")
        @Max(value = 8, message = "topK 不能大于 8")
        Integer topK
) {
}
