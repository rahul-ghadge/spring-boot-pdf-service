package com.pdf.demo.controller;

import com.pdf.demo.constants.PdfConstants;
import com.pdf.demo.dto.request.*;
import com.pdf.demo.dto.response.ApiErrorResponse;
import com.pdf.demo.dto.response.ParsedPdfResponse;
import com.pdf.demo.dto.response.PdfOperationResponse;
import com.pdf.demo.model.PdfRecord;
import com.pdf.demo.service.PdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller exposing all 10 PDF operations.
 *
 * <p>Base path: {@code /api/v1/pdf}
 *
 * <table border="1">
 * <tr><th>#</th><th>Operation</th><th>Method + Path</th></tr>
 * <tr><td>1</td><td>Generate invoice PDF</td><td>POST /generate</td></tr>
 * <tr><td>1</td><td>Download generated PDF</td><td>GET  /generate/{recordId}/download</td></tr>
 * <tr><td>2</td><td>Parse PDF (text extract)</td><td>POST /parse</td></tr>
 * <tr><td>3</td><td>Merge multiple PDFs</td><td>POST /merge</td></tr>
 * <tr><td>3</td><td>Download merged PDF</td><td>GET  /merge/{recordId}/download</td></tr>
 * <tr><td>4</td><td>Split PDF</td><td>POST /split</td></tr>
 * <tr><td>4</td><td>Download split output</td><td>GET  /split/{recordId}/download</td></tr>
 * <tr><td>5</td><td>Add watermark</td><td>POST /watermark</td></tr>
 * <tr><td>5</td><td>Download watermarked PDF</td><td>GET  /watermark/{recordId}/download</td></tr>
 * <tr><td>6</td><td>Encrypt PDF</td><td>POST /encrypt</td></tr>
 * <tr><td>6</td><td>Download encrypted PDF</td><td>GET  /encrypt/{recordId}/download</td></tr>
 * <tr><td>7</td><td>Convert to images</td><td>POST /convert-to-image</td></tr>
 * <tr><td>7</td><td>Download converted output</td><td>GET  /convert-to-image/{recordId}/download</td></tr>
 * <tr><td>8</td><td>Fill AcroForm</td><td>POST /fill-form</td></tr>
 * <tr><td>8</td><td>Download filled form</td><td>GET  /fill-form/{recordId}/download</td></tr>
 * <tr><td>9</td><td>Digital signature</td><td>POST /sign</td></tr>
 * <tr><td>9</td><td>Download signed PDF</td><td>GET  /sign/{recordId}/download</td></tr>
 * <tr><td>10</td><td>Compress PDF</td><td>POST /compress</td></tr>
 * <tr><td>10</td><td>Download compressed PDF</td><td>GET  /compress/{recordId}/download</td></tr>
 * <tr><td>–</td><td>List audit records</td><td>GET  /records</td></tr>
 * <tr><td>–</td><td>Get record by ID</td><td>GET  /records/{id}</td></tr>
 * </table>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/pdf")
@RequiredArgsConstructor
@Tag(name = "PDF Operations", description = "Enterprise PDF Service – 10 operations via REST using iText 7")
public class PdfController {

    private final PdfService pdfService;

    // =========================================================================
    // 1. GENERATE – Invoice PDF
    // =========================================================================

    @PostMapping("/generate")
    @Operation(
            summary = "Generate invoice PDF",
            description = "Creates a professional invoice PDF from the supplied JSON data, " +
                    "persists the invoice to H2, saves the PDF to disk, and returns metadata.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "PDF generated successfully",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Validation error",
                            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
                    @ApiResponse(responseCode = "500", description = "PDF processing error",
                            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
            })
    public ResponseEntity<PdfOperationResponse> generateInvoice(
            @Valid @RequestBody InvoiceRequest request) {
        log.info("POST /generate – invoiceNumber={}", request.getInvoiceNumber());
        return ResponseEntity.ok(pdfService.generateInvoicePdf(request));
    }

    @GetMapping("/generate/{recordId}/download")
    @Operation(summary = "Download generated invoice PDF",
            description = "Streams the invoice PDF bytes for the given record ID.")
    public ResponseEntity<byte[]> downloadGeneratedPdf(@PathVariable Long recordId) {
        log.info("GET /generate/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        byte[] bytes = pdfService.downloadPdf(recordId);
        return buildPdfDownload(bytes, rec.getOutputFilename());
    }

    // =========================================================================
    // 2. PARSE – Text Extraction
    // =========================================================================

    @PostMapping(value = "/parse", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Parse PDF and extract text",
            description = "Uploads a PDF and extracts text content page by page using Apache PDFBox. " +
                    "Returns full text, per-page breakdown, word counts and document metadata.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "PDF parsed successfully",
                            content = @Content(schema = @Schema(implementation = ParsedPdfResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid file",
                            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
            })
    public ResponseEntity<ParsedPdfResponse> parsePdf(
            @RequestParam("file") MultipartFile file) {
        log.info("POST /parse – file={}, size={} bytes", file.getOriginalFilename(), file.getSize());
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.parsePdf(file));
    }

    // =========================================================================
    // 3. MERGE
    // =========================================================================

    @PostMapping(value = "/merge", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Merge multiple PDFs",
            description = "Accepts 2 or more PDF files and merges them into a single document " +
                    "in the order they are uploaded.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "PDFs merged successfully",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Fewer than 2 files supplied")
            })
    public ResponseEntity<PdfOperationResponse> mergePdfs(
            @RequestParam("files") List<MultipartFile> files) {
        log.info("POST /merge – fileCount={}", files.size());
        files.forEach(this::validatePdfFile);
        return ResponseEntity.ok(pdfService.mergePdfs(files));
    }

    @GetMapping("/merge/{recordId}/download")
    @Operation(summary = "Download merged PDF")
    public ResponseEntity<byte[]> downloadMergedPdf(@PathVariable Long recordId) {
        log.info("GET /merge/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        return buildPdfDownload(pdfService.downloadMergedPdf(recordId), rec.getOutputFilename());
    }

    // =========================================================================
    // 4. SPLIT
    // =========================================================================

    @PostMapping(value = "/split", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Split PDF into pages",
            description = "Splits the uploaded PDF by page range (startPage–endPage) or into " +
                    "individual pages (splitEachPage=true, returns a ZIP archive).",
            responses = {
                    @ApiResponse(responseCode = "200", description = "PDF split successfully",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid page range or file")
            })
    public ResponseEntity<PdfOperationResponse> splitPdf(
            @RequestPart("request") @Valid SplitRequest request,
            @RequestParam("file") MultipartFile file) {
        log.info("POST /split – file={}, splitEachPage={}", file.getOriginalFilename(), request.isSplitEachPage());
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.splitPdf(file, request));
    }

    @GetMapping("/split/{recordId}/download")
    @Operation(summary = "Download split PDF output (PDF or ZIP)")
    public ResponseEntity<byte[]> downloadSplitPdf(@PathVariable Long recordId) {
        log.info("GET /split/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        byte[] bytes  = pdfService.downloadSplitOutput(recordId);
        String fname  = rec.getOutputFilename();
        if (fname != null && fname.endsWith(".zip")) {
            return buildDownload(bytes, fname, PdfConstants.MIME_ZIP);
        }
        return buildPdfDownload(bytes, fname);
    }

    // =========================================================================
    // 5. WATERMARK
    // =========================================================================

    @PostMapping(value = "/watermark", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Add text watermark / stamp",
            description = "Overlays a customisable text watermark (opacity, font size, rotation, colour) " +
                    "on every page of the uploaded PDF using iText 7.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Watermark added",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class)))
            })
    public ResponseEntity<PdfOperationResponse> addWatermark(
            @RequestPart("request") @Valid WatermarkRequest request,
            @RequestParam("file") MultipartFile file) {
        log.info("POST /watermark – file={}, text={}", file.getOriginalFilename(), request.getWatermarkText());
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.addWatermark(file, request));
    }

    @GetMapping("/watermark/{recordId}/download")
    @Operation(summary = "Download watermarked PDF")
    public ResponseEntity<byte[]> downloadWatermarkedPdf(@PathVariable Long recordId) {
        log.info("GET /watermark/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        return buildPdfDownload(pdfService.downloadWatermarkedPdf(recordId), rec.getOutputFilename());
    }

    // =========================================================================
    // 6. ENCRYPT
    // =========================================================================

    @PostMapping(value = "/encrypt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Encrypt / password-protect PDF",
            description = "Applies AES-256 encryption to the uploaded PDF with separate user " +
                    "(open) and owner (permissions) passwords. Fine-grained permission flags for " +
                    "printing, copying and modifying are supported.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "PDF encrypted",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Passwords too short or missing")
            })
    public ResponseEntity<PdfOperationResponse> encryptPdf(
            @RequestPart("request") @Valid EncryptRequest request,
            @RequestParam("file") MultipartFile file) {
        log.info("POST /encrypt – file={}", file.getOriginalFilename());
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.encryptPdf(file, request));
    }

    @GetMapping("/encrypt/{recordId}/download")
    @Operation(summary = "Download encrypted PDF")
    public ResponseEntity<byte[]> downloadEncryptedPdf(@PathVariable Long recordId) {
        log.info("GET /encrypt/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        return buildPdfDownload(pdfService.downloadEncryptedPdf(recordId), rec.getOutputFilename());
    }

    // =========================================================================
    // 7. CONVERT TO IMAGES
    // =========================================================================

    @PostMapping(value = "/convert-to-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Convert PDF pages to PNG / JPEG images",
            description = "Renders PDF pages to raster images using Apache PDFBox. " +
                    "Set pageNumber=0 to convert all pages (returned as a ZIP archive). " +
                    "Set pageNumber=N to convert a single page (returned as PNG/JPEG).",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Conversion complete",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid page number or format")
            })
    public ResponseEntity<PdfOperationResponse> convertToImages(
            @RequestPart("request") @Valid ImageConvertRequest request,
            @RequestParam("file") MultipartFile file) {
        log.info("POST /convert-to-image – file={}, format={}, dpi={}, page={}",
                file.getOriginalFilename(), request.getFormat(), request.getDpi(), request.getPageNumber());
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.convertToImages(file, request));
    }

    @GetMapping("/convert-to-image/{recordId}/download")
    @Operation(summary = "Download converted image(s) – single image or ZIP of all pages")
    public ResponseEntity<byte[]> downloadConvertedImages(@PathVariable Long recordId) {
        log.info("GET /convert-to-image/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        byte[] bytes  = pdfService.downloadConvertedImages(recordId);
        String fname  = rec.getOutputFilename();
        if (fname != null && fname.endsWith(".zip"))
            return buildDownload(bytes, fname, PdfConstants.MIME_ZIP);
        if (fname != null && fname.endsWith(".jpeg"))
            return buildDownload(bytes, fname, PdfConstants.MIME_JPEG);
        return buildDownload(bytes, fname, PdfConstants.MIME_PNG);
    }

    // =========================================================================
    // 8. FILL FORM
    // =========================================================================

    @PostMapping(value = "/fill-form", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Fill AcroForm PDF fields",
            description = "Accepts a PDF with an AcroForm and a JSON map of field name → value. " +
                    "Optionally flattens the form after filling to make it read-only.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Form fields filled",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class))),
                    @ApiResponse(responseCode = "400", description = "No AcroForm found or missing fields map")
            })
    public ResponseEntity<PdfOperationResponse> fillForm(
            @RequestPart("request") @Valid FormFillRequest request,
            @RequestParam("file") MultipartFile file) {
        log.info("POST /fill-form – file={}, fieldCount={}", file.getOriginalFilename(),
                request.getFields() != null ? request.getFields().size() : 0);
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.fillForm(file, request));
    }

    @GetMapping("/fill-form/{recordId}/download")
    @Operation(summary = "Download the filled PDF form")
    public ResponseEntity<byte[]> downloadFilledForm(@PathVariable Long recordId) {
        log.info("GET /fill-form/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        return buildPdfDownload(pdfService.downloadFilledForm(recordId), rec.getOutputFilename());
    }

    // =========================================================================
    // 9. SIGN
    // =========================================================================

    @PostMapping(value = "/sign", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Add digital signature",
            description = "Applies a CMS/PKCS#7 detached digital signature using a runtime-generated " +
                    "self-signed RSA-2048 / SHA-256 certificate. In production, supply a CA-signed " +
                    "certificate via a secure KeyStore.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "PDF signed",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class))),
                    @ApiResponse(responseCode = "500", description = "Signing failed")
            })
    public ResponseEntity<PdfOperationResponse> signPdf(
            @RequestParam("file") MultipartFile file) {
        log.info("POST /sign – file={}", file.getOriginalFilename());
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.signPdf(file));
    }

    @GetMapping("/sign/{recordId}/download")
    @Operation(summary = "Download the digitally signed PDF")
    public ResponseEntity<byte[]> downloadSignedPdf(@PathVariable Long recordId) {
        log.info("GET /sign/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        return buildPdfDownload(pdfService.downloadSignedPdf(recordId), rec.getOutputFilename());
    }

    // =========================================================================
    // 10. COMPRESS
    // =========================================================================

    @PostMapping(value = "/compress", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Compress PDF",
            description = "Re-writes the PDF with iText 7 BEST_COMPRESSION + smart mode. " +
                    "Optionally strips document metadata (author, title, keywords) for additional savings. " +
                    "Returns size reduction percentage in metadata.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "PDF compressed",
                            content = @Content(schema = @Schema(implementation = PdfOperationResponse.class)))
            })
    public ResponseEntity<PdfOperationResponse> compressPdf(
           @RequestPart("request") @Valid CompressRequest request,
           @RequestParam("file") MultipartFile file) {
        log.info("POST /compress – file={}, removeMetadata={}", file.getOriginalFilename(), request.isRemoveMetadata());
        validatePdfFile(file);
        return ResponseEntity.ok(pdfService.compressPdf(file, request));
    }

    @GetMapping("/compress/{recordId}/download")
    @Operation(summary = "Download the compressed PDF")
    public ResponseEntity<byte[]> downloadCompressedPdf(@PathVariable Long recordId) {
        log.info("GET /compress/{}/download", recordId);
        PdfRecord rec = pdfService.getRecordById(recordId);
        return buildPdfDownload(pdfService.downloadCompressedPdf(recordId), rec.getOutputFilename());
    }

    // =========================================================================
    // Audit records
    // =========================================================================

    @GetMapping("/records")
    @Operation(
            summary = "List all PDF operation records",
            description = "Returns the H2 audit log of every PDF operation performed. " +
                    "Filter by operationType using the query param (GENERATE, PARSE, MERGE, " +
                    "SPLIT, WATERMARK, ENCRYPT, CONVERT, FORM_FILL, SIGN, COMPRESS).")
    public ResponseEntity<List<PdfRecord>> getAllRecords(
            @RequestParam(required = false) String operationType) {
        if (operationType != null && !operationType.isBlank()) {
            return ResponseEntity.ok(pdfService.getRecordsByOperation(operationType));
        }
        return ResponseEntity.ok(pdfService.getAllRecords());
    }

    @GetMapping("/records/{id}")
    @Operation(summary = "Get a PDF operation record by ID")
    public ResponseEntity<PdfRecord> getRecordById(@PathVariable Long id) {
        return ResponseEntity.ok(pdfService.getRecordById(id));
    }

    // =========================================================================
    // Private helpers
    // =========================================================================

    private void validatePdfFile(MultipartFile file) {
        if (file == null || file.isEmpty())
            throw new IllegalArgumentException("File must not be empty.");
        String name = file.getOriginalFilename();
        if (name != null && !name.toLowerCase().endsWith(".pdf"))
            throw new IllegalArgumentException("Only PDF files are accepted. Got: " + name);
    }

    private ResponseEntity<byte[]> buildPdfDownload(byte[] bytes, String filename) {
        return buildDownload(bytes, filename, PdfConstants.MIME_PDF);
    }

    private ResponseEntity<byte[]> buildDownload(byte[] bytes, String filename, String mimeType) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(mimeType))
                .contentLength(bytes.length)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        String.format(PdfConstants.HEADER_ATTACHMENT,
                                filename != null ? filename : "output"))
                .body(bytes);
    }

    // Small in-memory MultipartFile implementation used to wrap raw request bodies
    private static class InMemoryMultipartFile implements MultipartFile {
        private final String name;
        private final String originalFilename;
        private final String contentType;
        private final byte[] content;

        public InMemoryMultipartFile(String name, String originalFilename, String contentType, byte[] content) {
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.content = content != null ? content : new byte[0];
        }

        @Override
        public String getName() { return name; }

        @Override
        public String getOriginalFilename() { return originalFilename; }

        @Override
        public String getContentType() { return contentType; }

        @Override
        public boolean isEmpty() { return content.length == 0; }

        @Override
        public long getSize() { return content.length; }

        @Override
        public byte[] getBytes() { return content; }

        @Override
        public java.io.InputStream getInputStream() { return new java.io.ByteArrayInputStream(content); }

        @Override
        public void transferTo(java.io.File dest) throws java.io.IOException, java.lang.IllegalStateException {
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(dest)) {
                fos.write(content);
            }
        }
    }
}

