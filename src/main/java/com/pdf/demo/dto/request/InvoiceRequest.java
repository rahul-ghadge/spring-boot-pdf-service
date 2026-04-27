package com.pdf.demo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// ─────────────────────────────────────────────────────────────────────────────
// 1. Invoice Generate Request
// ─────────────────────────────────────────────────────────────────────────────

@Data
@Schema(description = "Invoice PDF generation request")
public class InvoiceRequest {

    @NotBlank
    @Schema(example = "INV-2025-001")
    private String invoiceNumber;

    @NotBlank
    @Schema(example = "Acme Corporation")
    private String customerName;

    @Email
    @Schema(example = "billing@acme.com")
    private String customerEmail;

    @Schema(example = "123 Main Street, New York, NY 10001, USA")
    private String customerAddress;

    @Schema(description = "Company name (from)")
    private String companyName;

    @Schema(description = "Company address (from)")
    private String companyAddress;

    @Schema(example = "2025-01-15")
    private LocalDate issueDate;

    @Schema(example = "2025-02-14")
    private LocalDate dueDate;

    @DecimalMin("0.0")
    @Schema(example = "18.0", description = "Tax percentage")
    private BigDecimal taxPercent;

    @Schema(example = "USD")
    private String currency = "USD";

    @Schema(description = "Optional footer notes")
    private String notes;

    @NotEmpty
    @Valid
    @Schema(description = "Invoice line items (at least one required)")
    private List<LineItemRequest> lineItems;

    @Data
    @Schema(description = "A single line item")
    public static class LineItemRequest {
        @NotBlank
        @Schema(example = "Enterprise Software License")
        private String description;

        @Min(1)
        @Schema(example = "3")
        private Integer quantity;

        @DecimalMin("0.01")
        @Schema(example = "1500.00")
        private BigDecimal unitPrice;
    }
}
