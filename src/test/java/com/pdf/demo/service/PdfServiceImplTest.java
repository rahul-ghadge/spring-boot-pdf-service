//package com.pdf.demo.service;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.pdf.demo.config.PdfStorageConfig;
//import com.pdf.demo.dto.request.CompressRequest;
//import com.pdf.demo.dto.request.EncryptRequest;
//import com.pdf.demo.dto.request.InvoiceRequest;
//import com.pdf.demo.dto.request.WatermarkRequest;
//import com.pdf.demo.dto.response.PdfOperationResponse;
//import com.pdf.demo.exception.ResourceNotFoundException;
//import com.pdf.demo.model.PdfRecord;
//import com.pdf.demo.repository.InvoiceRepository;
//import com.pdf.demo.repository.PdfRecordRepository;
//import com.pdf.demo.service.impl.PdfServiceImpl;
//import org.junit.jupiter.api.*;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.*;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.math.BigDecimal;
//import java.nio.file.Path;
//import java.time.LocalDate;
//import java.time.LocalDateTime;
//import java.util.List;
//import java.util.Optional;
//
//import static org.assertj.core.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.*;
//import static org.mockito.Mockito.*;
//
///**
// * Unit tests for {@link PdfServiceImpl} with mocked repositories and storage config.
// */
//@ExtendWith(MockitoExtension.class)
//@DisplayName("PdfServiceImpl – Unit Tests")
//class PdfServiceImplTest {
//
//    @Mock private PdfRecordRepository recordRepository;
//    @Mock private InvoiceRepository    invoiceRepository;
//    @Mock private PdfStorageConfig     storageConfig;
//    @Spy  private ObjectMapper         objectMapper = new ObjectMapper()
//            .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
//
//    @InjectMocks
//    private PdfServiceImpl pdfService;
//
//    // ── shared stubs ──────────────────────────────────────────────────────────
//
//    private PdfRecord savedRecord(Long id, String op) {
//        return PdfRecord.builder()
//                .id(id)
//                .operationType(op)
//                .outputFilename(op.toLowerCase() + "_output.pdf")
//                .outputPath("/tmp/" + op.toLowerCase() + "_output.pdf")
//                .fileSizeBytes(9999L)
//                .pageCount(1)
//                .status("SUCCESS")
//                .createdAt(LocalDateTime.now())
//                .build();
//    }
//
//    // =========================================================================
//    // getAllRecords / getRecordById
//    // =========================================================================
//
//    @Test
//    @DisplayName("getAllRecords() – delegates to repository findAll")
//    void getAllRecords_shouldReturnList() {
//        when(recordRepository.findAll())
//                .thenReturn(List.of(savedRecord(1L, "GENERATE"), savedRecord(2L, "PARSE")));
//
//        List<PdfRecord> result = pdfService.getAllRecords();
//
//        assertThat(result).hasSize(2);
//        verify(recordRepository).findAll();
//    }
//
//    @Test
//    @DisplayName("getRecordById() – returns record when found")
//    void getRecordById_shouldReturnRecord() {
//        when(recordRepository.findById(1L))
//                .thenReturn(Optional.of(savedRecord(1L, "GENERATE")));
//
//        PdfRecord rec = pdfService.getRecordById(1L);
//
//        assertThat(rec.getId()).isEqualTo(1L);
//        assertThat(rec.getOperationType()).isEqualTo("GENERATE");
//    }
//
//    @Test
//    @DisplayName("getRecordById() – throws ResourceNotFoundException when not found")
//    void getRecordById_shouldThrowWhenNotFound() {
//        when(recordRepository.findById(99L)).thenReturn(Optional.empty());
//
//        assertThatThrownBy(() -> pdfService.getRecordById(99L))
//                .isInstanceOf(ResourceNotFoundException.class)
//                .hasMessageContaining("99");
//    }
//
//    @Test
//    @DisplayName("getRecordsByOperation() – delegates to repository")
//    void getRecordsByOperation_shouldFilterCorrectly() {
//        when(recordRepository.findByOperationType("MERGE"))
//                .thenReturn(List.of(savedRecord(3L, "MERGE")));
//
//        List<PdfRecord> result = pdfService.getRecordsByOperation("MERGE");
//
//        assertThat(result).hasSize(1);
//        assertThat(result.get(0).getOperationType()).isEqualTo("MERGE");
//        verify(recordRepository).findByOperationType("MERGE");
//    }
//
//    // =========================================================================
//    // generateInvoicePdf – validation guard
//    // =========================================================================
//
//    @Test
//    @DisplayName("generateInvoicePdf() – throws IllegalArgumentException for duplicate invoiceNumber")
//    void generateInvoice_shouldThrowForDuplicateNumber() {
//        when(invoiceRepository.existsByInvoiceNumber("INV-DUP-001")).thenReturn(true);
//
//        InvoiceRequest req = buildInvoiceRequest("INV-DUP-001");
//
//        assertThatThrownBy(() -> pdfService.generateInvoicePdf(req))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("INV-DUP-001");
//
//        verify(invoiceRepository, never()).save(any());
//    }
//
//    // =========================================================================
//    // downloadPdf – reads output path from PdfRecord
//    // =========================================================================
//
//    @Test
//    @DisplayName("downloadPdf() – throws PdfProcessingException when outputPath is null")
//    void downloadPdf_shouldThrowWhenPathNull() {
//        PdfRecord rec = PdfRecord.builder().id(1L).outputPath(null).build();
//        when(recordRepository.findById(1L)).thenReturn(Optional.of(rec));
//
//        assertThatThrownBy(() -> pdfService.downloadPdf(1L))
//                .isInstanceOf(com.pdf.demo.exception.PdfProcessingException.class)
//                .hasMessageContaining("No output file path");
//    }
//
//    // =========================================================================
//    // WatermarkRequest defaults
//    // =========================================================================
//
//    @Test
//    @DisplayName("WatermarkRequest – default values are correct")
//    void watermarkRequest_defaultsShouldBeCorrect() {
//        WatermarkRequest req = new WatermarkRequest();
//
//        assertThat(req.getWatermarkText()).isEqualTo("CONFIDENTIAL");
//        assertThat(req.getOpacity()).isEqualTo(0.3f);
//        assertThat(req.getFontSize()).isEqualTo(60f);
//        assertThat(req.getRotation()).isEqualTo(45f);
//        assertThat(req.getColorHex()).isEqualTo("808080");
//    }
//
//    // =========================================================================
//    // EncryptRequest defaults
//    // =========================================================================
//
//    @Test
//    @DisplayName("EncryptRequest – allowPrinting defaults to true, copying/modifying to false")
//    void encryptRequest_defaultPermissions() {
//        EncryptRequest req = new EncryptRequest();
//        req.setUserPassword("user1234");
//        req.setOwnerPassword("owner5678");
//
//        assertThat(req.isAllowPrinting()).isTrue();
//        assertThat(req.isAllowCopying()).isFalse();
//        assertThat(req.isAllowModifying()).isFalse();
//    }
//
//    // =========================================================================
//    // CompressRequest defaults
//    // =========================================================================
//
//    @Test
//    @DisplayName("CompressRequest – imageQuality defaults to 0.7, removeMetadata to true")
//    void compressRequest_defaultsShouldBeCorrect() {
//        CompressRequest req = new CompressRequest();
//
//        assertThat(req.getImageQuality()).isEqualTo(0.7f);
//        assertThat(req.isRemoveMetadata()).isTrue();
//    }
//
//    // =========================================================================
//    // InvoiceRequest – line item calculation sanity
//    // =========================================================================
//
//    @Test
//    @DisplayName("InvoiceRequest.LineItemRequest – lineTotal = qty * unitPrice")
//    void invoiceLineItem_lineTotalCalculation() {
//        InvoiceRequest.LineItemRequest item = new InvoiceRequest.LineItemRequest();
//        item.setQuantity(3);
//        item.setUnitPrice(new BigDecimal("250.00"));
//
//        BigDecimal expected = new BigDecimal("750.00");
//        BigDecimal actual   = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
//
//        assertThat(actual).isEqualByComparingTo(expected);
//    }
//
//    // =========================================================================
//    // Helper
//    // =========================================================================
//
//    private InvoiceRequest buildInvoiceRequest(String invoiceNumber) {
//        InvoiceRequest req = new InvoiceRequest();
//        req.setInvoiceNumber(invoiceNumber);
//        req.setCustomerName("Unit Test Corp");
//        req.setCustomerEmail("test@corp.com");
//        req.setIssueDate(LocalDate.now());
//        req.setDueDate(LocalDate.now().plusDays(30));
//        req.setTaxPercent(new BigDecimal("10.0"));
//        req.setCurrency("USD");
//
//        InvoiceRequest.LineItemRequest li = new InvoiceRequest.LineItemRequest();
//        li.setDescription("Test Item");
//        li.setQuantity(1);
//        li.setUnitPrice(new BigDecimal("100.00"));
//        req.setLineItems(List.of(li));
//        return req;
//    }
//}
