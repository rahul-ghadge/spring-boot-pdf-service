package com.pdf.demo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

// ─────────────────────────────────────────────────────────────────────────────

@Data
@Schema(description = "PDF split request")
public class SplitRequest {
    @Min(1)
    @Schema(description = "Start page (1-based, inclusive)", example = "1")
    private int startPage = 1;

    @Schema(description = "End page (1-based, inclusive). 0 = last page", example = "0")
    private int endPage = 0;

    @Schema(description = "When true, extract every page as a separate PDF (ignores startPage/endPage)", example = "false")
    private boolean splitEachPage = false;
}
