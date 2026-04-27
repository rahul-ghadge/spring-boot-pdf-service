package com.pdf.demo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

@Data
@Schema(description = "Watermark / stamp request")
public class WatermarkRequest {

    @Schema(description = "Text to stamp on every page", example = "CONFIDENTIAL")
    private String watermarkText = "CONFIDENTIAL";

    @DecimalMin("0.05") @DecimalMax("1.0")
    @Schema(description = "Opacity 0.05 (faint) to 1.0 (solid)", example = "0.3")
    private float opacity = 0.3f;

    @Schema(description = "Font size in points", example = "60")
    private float fontSize = 60f;

    @Schema(description = "Rotation angle in degrees (counter-clockwise)", example = "45")
    private float rotation = 45f;

    @Schema(description = "Hex colour without #  (e.g. FF0000 = red)", example = "808080")
    private String colorHex = "808080";
}
