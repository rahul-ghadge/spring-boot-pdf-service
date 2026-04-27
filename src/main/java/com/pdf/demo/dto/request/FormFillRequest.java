package com.pdf.demo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.Map;

@Data
@Schema(description = "AcroForm PDF form fill request")
public class FormFillRequest {

    @NotNull
    @Schema(description = "Map of AcroForm field name → value to fill",
            example = "{\"firstName\":\"John\",\"lastName\":\"Doe\",\"email\":\"john@example.com\"}")
    private Map<String, String> fields;

    @Schema(description = "Flatten form after filling (makes fields read-only / uneditable)", example = "true")
    private boolean flatten = true;
}
