package com.pdf.demo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
@Schema(description = "PDF to image conversion request")
public class ImageConvertRequest {

    @Schema(description = "Output image format", example = "PNG", allowableValues = {"PNG", "JPEG"})
    private String format = "PNG";

    @Min(72) @Max(600)
    @Schema(description = "Resolution in DPI", example = "150")
    private int dpi = 150;

    @Schema(description = "1-based page number to convert. 0 = convert all pages (returns ZIP)", example = "0")
    private int pageNumber = 0;
}
