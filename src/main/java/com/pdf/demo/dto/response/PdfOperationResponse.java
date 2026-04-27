package com.pdf.demo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

// ─────────────────────────────────────────────────────────────────────────────
// Generic PDF operation response
// ─────────────────────────────────────────────────────────────────────────────
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Schema(description = "Generic PDF operation response envelope")
public class PdfOperationResponse {

    @Schema(description = "Audit record ID in H2")
    private Long recordId;

    @Schema(description = "Operation type: GENERATE, PARSE, MERGE, SPLIT, WATERMARK, ENCRYPT, CONVERT, FORM_FILL, SIGN, COMPRESS")
    private String operationType;

    @Schema(description = "Output filename for download")
    private String outputFilename;

    @Schema(description = "Output file size in bytes")
    private Long fileSizeBytes;

    @Schema(description = "Page count of resulting document")
    private Integer pageCount;

    @Schema(description = "SUCCESS or FAILED")
    private String status;

    @Schema(description = "Operation-specific metadata")
    private Map<String, Object> metadata;

    @Schema(description = "Operation timestamp")
    private LocalDateTime timestamp;
}
