package com.pdf.demo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Schema(description = "Standardised API error response")
public class ApiErrorResponse {
    private int status;
    private String errorCode;
    private String message;
    private List<FieldError> fieldErrors;
    private String path;
    private LocalDateTime timestamp;

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class FieldError {
        private String field;
        private String message;
    }
}
