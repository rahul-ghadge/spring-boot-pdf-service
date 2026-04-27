//package com.pdf.demo.controller;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.pdf.demo.dto.request.InvoiceRequest;
//import com.pdf.demo.dto.request.WatermarkRequest;
//import com.pdf.demo.dto.response.ParsedPdfResponse;
//import com.pdf.demo.dto.response.PdfOperationResponse;
//import com.pdf.demo.model.PdfRecord;
//import com.pdf.demo.service.PdfService;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
//import org.springframework.boot.test.mock.mockito.MockBean;
//import org.springframework.http.MediaType;
//import org.springframework.mock.web.MockMultipartFile;
//import org.springframework.test.web.servlet.MockMvc;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.time.LocalDateTime;
//import java.util.List;
//import java.util.Map;
//
//import static org.mockito.ArgumentMatchers.*;
//import static org.mockito.Mockito.*;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
//
///**
// * Unit tests for {@link PdfController} using {@code @WebMvcTest} with a mocked {@link PdfService}.
// */
//@WebMvcTest(PdfController.class)
//@DisplayName("PdfController – MockMvc Tests")
//class PdfControllerTest {
//
//    @Autowired
//    private MockMvc mockMvc;
//
//    @Autowired
//    private ObjectMapper objectMapper;
//
//    @MockBean
//    private PdfService pdfService;
//
//    // ── helpers ───────────────────────────────────────────────────────────────
//
//    private PdfOperationResponse stubResponse(String op, Long recordId) {
//        return PdfOperationResponse.builder()
//                .recordId(recordId)
//                .operationType(op)
//                .outputFilename(op.toLowerCase() + "_output.pdf")
//                .fileSizeBytes(12345L)
//                .pageCount(2)
//                .status("SUCCESS")
//                .metadata(Map.of("op", op))
//                .timestamp(LocalDateTime.now())
//                .build();
//    }
//
//    private MockMultipartFile fakePdf(String paramName) {
//        return new MockMultipartFile(
//                paramName,
//                "test.pdf",
//                MediaType.APPLICATION_PDF_VALUE,
//                "%PDF-1.4 fake content".getBytes()
//        );
//    }
//
//    // =========================================================================
//    // 1. GENERATE
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /generate – returns 200 with PdfOperationResponse")
//    void generate_shouldReturn200() throws Exception {
//        InvoiceRequest req = buildInvoiceRequest();
//        when(pdfService.generateInvoicePdf(any(InvoiceRequest.class)))
//                .thenReturn(stubResponse("GENERATE", 1L));
//
//        mockMvc.perform(post("/api/v1/pdf/generate")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content(objectMapper.writeValueAsString(req)))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("GENERATE"))
//                .andExpect(jsonPath("$.recordId").value(1))
//                .andExpect(jsonPath("$.status").value("SUCCESS"));
//    }
//
//    @Test
//    @DisplayName("POST /generate – returns 400 when invoiceNumber is blank")
//    void generate_shouldReturn400WhenMissingInvoiceNumber() throws Exception {
//        InvoiceRequest req = buildInvoiceRequest();
//        req.setInvoiceNumber("");   // blank → validation error
//
//        mockMvc.perform(post("/api/v1/pdf/generate")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content(objectMapper.writeValueAsString(req)))
//                .andExpect(status().isBadRequest())
//                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
//    }
//
//    @Test
//    @DisplayName("GET /generate/{id}/download – streams PDF bytes")
//    void downloadGenerated_shouldReturn200() throws Exception {
//        PdfRecord rec = PdfRecord.builder()
//                .id(1L).operationType("GENERATE")
//                .outputFilename("invoice.pdf").outputPath("/tmp/invoice.pdf").build();
//        when(pdfService.getRecordById(1L)).thenReturn(rec);
//        when(pdfService.downloadPdf(1L)).thenReturn("fake-pdf-bytes".getBytes());
//
//        mockMvc.perform(get("/api/v1/pdf/generate/1/download"))
//                .andExpect(status().isOk())
//                .andExpect(header().string("Content-Disposition",
//                        "attachment; filename=\"invoice.pdf\""));
//    }
//
//    // =========================================================================
//    // 2. PARSE
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /parse – returns 200 with ParsedPdfResponse")
//    void parse_shouldReturn200() throws Exception {
//        ParsedPdfResponse resp = ParsedPdfResponse.builder()
//                .recordId(2L).filename("test.pdf").totalPages(3)
//                .fullText("Hello World").pages(List.of())
//                .timestamp(LocalDateTime.now()).build();
//        when(pdfService.parsePdf(any())).thenReturn(resp);
//
//        mockMvc.perform(multipart("/api/v1/pdf/parse").file(fakePdf("file")))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.totalPages").value(3))
//                .andExpect(jsonPath("$.fullText").value("Hello World"));
//    }
//
//    @Test
//    @DisplayName("POST /parse – returns 400 when file is not PDF")
//    void parse_shouldReturn400ForNonPdf() throws Exception {
//        MockMultipartFile notPdf = new MockMultipartFile(
//                "file", "doc.docx", "application/msword", "data".getBytes());
//
//        mockMvc.perform(multipart("/api/v1/pdf/parse").file(notPdf))
//                .andExpect(status().isBadRequest());
//    }
//
//    // =========================================================================
//    // 3. MERGE
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /merge – returns 200 for 2 PDF files")
//    void merge_shouldReturn200() throws Exception {
//        when(pdfService.mergePdfs(anyList())).thenReturn(stubResponse("MERGE", 3L));
//
//        mockMvc.perform(multipart("/api/v1/pdf/merge")
//                        .file(fakePdf("files"))
//                        .file(new MockMultipartFile("files", "b.pdf",
//                                MediaType.APPLICATION_PDF_VALUE, "%PDF-1.4 b".getBytes())))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("MERGE"));
//    }
//
//    @Test
//    @DisplayName("POST /merge – returns 400 when only one file supplied")
//    void merge_shouldReturn400ForSingleFile() throws Exception {
//        when(pdfService.mergePdfs(anyList()))
//                .thenThrow(new IllegalArgumentException("At least 2 PDF files are required."));
//
//        mockMvc.perform(multipart("/api/v1/pdf/merge").file(fakePdf("files")))
//                .andExpect(status().isBadRequest());
//    }
//
//    // =========================================================================
//    // 4. SPLIT
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /split – returns 200 with page-range split")
//    void split_shouldReturn200() throws Exception {
//        when(pdfService.splitPdf(any(), any())).thenReturn(stubResponse("SPLIT", 4L));
//
//        mockMvc.perform(multipart("/api/v1/pdf/split")
//                        .file(fakePdf("file"))
//                        .param("startPage", "1")
//                        .param("endPage", "2")
//                        .param("splitEachPage", "false"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("SPLIT"));
//    }
//
//    // =========================================================================
//    // 5. WATERMARK
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /watermark – returns 200 with watermark metadata")
//    void watermark_shouldReturn200() throws Exception {
//        when(pdfService.addWatermark(any(), any())).thenReturn(stubResponse("WATERMARK", 5L));
//
//        mockMvc.perform(multipart("/api/v1/pdf/watermark")
//                        .file(fakePdf("file"))
//                        .param("watermarkText", "DRAFT")
//                        .param("opacity", "0.3")
//                        .param("fontSize", "60")
//                        .param("rotation", "45")
//                        .param("colorHex", "808080"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("WATERMARK"));
//    }
//
//    // =========================================================================
//    // 6. ENCRYPT
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /encrypt – returns 200 for valid passwords")
//    void encrypt_shouldReturn200() throws Exception {
//        when(pdfService.encryptPdf(any(), any())).thenReturn(stubResponse("ENCRYPT", 6L));
//
//        mockMvc.perform(multipart("/api/v1/pdf/encrypt")
//                        .file(fakePdf("file"))
//                        .param("userPassword", "user1234")
//                        .param("ownerPassword", "owner5678")
//                        .param("allowPrinting", "true")
//                        .param("allowCopying", "false")
//                        .param("allowModifying", "false"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("ENCRYPT"));
//    }
//
//    @Test
//    @DisplayName("POST /encrypt – returns 400 when password is too short")
//    void encrypt_shouldReturn400ForShortPassword() throws Exception {
//        mockMvc.perform(multipart("/api/v1/pdf/encrypt")
//                        .file(fakePdf("file"))
//                        .param("userPassword", "ab")   // < 4 chars
//                        .param("ownerPassword", "owner5678"))
//                .andExpect(status().isBadRequest());
//    }
//
//    // =========================================================================
//    // 7. CONVERT TO IMAGE
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /convert-to-image – returns 200 for single page PNG")
//    void convertToImage_shouldReturn200() throws Exception {
//        when(pdfService.convertToImages(any(), any())).thenReturn(stubResponse("CONVERT", 7L));
//
//        mockMvc.perform(multipart("/api/v1/pdf/convert-to-image")
//                        .file(fakePdf("file"))
//                        .param("format", "PNG")
//                        .param("dpi", "150")
//                        .param("pageNumber", "1"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("CONVERT"));
//    }
//
//    // =========================================================================
//    // 9. SIGN
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /sign – returns 200 with signed PDF metadata")
//    void sign_shouldReturn200() throws Exception {
//        when(pdfService.signPdf(any())).thenReturn(stubResponse("SIGN", 9L));
//
//        mockMvc.perform(multipart("/api/v1/pdf/sign").file(fakePdf("file")))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("SIGN"));
//    }
//
//    // =========================================================================
//    // 10. COMPRESS
//    // =========================================================================
//
//    @Test
//    @DisplayName("POST /compress – returns 200 with compression metadata")
//    void compress_shouldReturn200() throws Exception {
//        when(pdfService.compressPdf(any(), any())).thenReturn(stubResponse("COMPRESS", 10L));
//
//        mockMvc.perform(multipart("/api/v1/pdf/compress")
//                        .file(fakePdf("file"))
//                        .param("imageQuality", "0.7")
//                        .param("removeMetadata", "true"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.operationType").value("COMPRESS"));
//    }
//
//    // =========================================================================
//    // Audit records
//    // =========================================================================
//
//    @Test
//    @DisplayName("GET /records – returns 200 with list of all records")
//    void getAllRecords_shouldReturn200() throws Exception {
//        PdfRecord r = PdfRecord.builder().id(1L).operationType("GENERATE")
//                .status("SUCCESS").build();
//        when(pdfService.getAllRecords()).thenReturn(List.of(r));
//
//        mockMvc.perform(get("/api/v1/pdf/records"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$[0].operationType").value("GENERATE"));
//    }
//
//    @Test
//    @DisplayName("GET /records?operationType=MERGE – filters by operation")
//    void getRecordsByOperation_shouldReturn200() throws Exception {
//        PdfRecord r = PdfRecord.builder().id(2L).operationType("MERGE")
//                .status("SUCCESS").build();
//        when(pdfService.getRecordsByOperation("MERGE")).thenReturn(List.of(r));
//
//        mockMvc.perform(get("/api/v1/pdf/records").param("operationType", "MERGE"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$[0].operationType").value("MERGE"));
//    }
//
//    @Test
//    @DisplayName("GET /records/{id} – returns 200 for existing record")
//    void getRecordById_shouldReturn200() throws Exception {
//        PdfRecord r = PdfRecord.builder().id(5L).operationType("SPLIT")
//                .status("SUCCESS").build();
//        when(pdfService.getRecordById(5L)).thenReturn(r);
//
//        mockMvc.perform(get("/api/v1/pdf/records/5"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.id").value(5));
//    }
//
//    // =========================================================================
//    // Helper
//    // =========================================================================
//
//    private InvoiceRequest buildInvoiceRequest() {
//        InvoiceRequest req = new InvoiceRequest();
//        req.setInvoiceNumber("INV-TEST-001");
//        req.setCustomerName("Test Customer");
//        req.setCustomerEmail("customer@test.com");
//        req.setIssueDate(LocalDate.now());
//        req.setDueDate(LocalDate.now().plusDays(30));
//        req.setTaxPercent(new BigDecimal("10.0"));
//        req.setCurrency("USD");
//
//        InvoiceRequest.LineItemRequest item = new InvoiceRequest.LineItemRequest();
//        item.setDescription("Test Service");
//        item.setQuantity(2);
//        item.setUnitPrice(new BigDecimal("500.00"));
//        req.setLineItems(List.of(item));
//        return req;
//    }
//}
