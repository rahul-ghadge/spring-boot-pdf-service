package com.pdf.demo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// ─────────────────────────────────────────────────────────────────────────────
// Parse / text-extraction response
// ─────────────────────────────────────────────────────────────────────────────
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Schema(description = "Response returned after parsing / text-extracting a PDF")
public class ParsedPdfResponse {

    private Long recordId;
    private String filename;
    private int totalPages;

    @Schema(description = "All extracted text concatenated")
    private String fullText;

    @Schema(description = "Per-page breakdown")
    private List<PageContent> pages;

    @Schema(description = "PDF document metadata (author, title, creator…)")
    private Map<String, String> documentMetadata;

    private LocalDateTime timestamp;

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    @Schema(description = "Text content for a single page")
    public static class PageContent {
        private int pageNumber;
        private String text;
        private int wordCount;
    }
}
