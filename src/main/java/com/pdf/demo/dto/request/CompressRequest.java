package com.pdf.demo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

@Data
@Schema(description = "PDF compression request")
public class CompressRequest {

    @DecimalMin("0.1") @DecimalMax("1.0")
    @Schema(description = "Quality for embedded images (0.1 = smallest file, 1.0 = lossless)", example = "0.7")
    private float imageQuality = 0.7f;

    @Schema(description = "Strip document metadata (author, subject, keywords)", example = "true")
    private boolean removeMetadata = true;
}
