package com.pdf.demo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "PDF password-protection / encryption request")
public class EncryptRequest {

    @NotBlank
    @Size(min = 4, message = "User password must be at least 4 characters")
    @Schema(description = "Password to open the document", example = "userPass123")
    private String userPassword;

    @NotBlank
    @Size(min = 4, message = "Owner password must be at least 4 characters")
    @Schema(description = "Owner password for full permissions", example = "ownerPass456")
    private String ownerPassword;

    @Schema(description = "Allow printing", example = "true")
    private boolean allowPrinting = true;

    @Schema(description = "Allow content copying", example = "false")
    private boolean allowCopying = false;

    @Schema(description = "Allow modifications", example = "false")
    private boolean allowModifying = false;
}
