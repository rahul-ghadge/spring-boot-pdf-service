package com.pdf.demo.service;

import com.pdf.demo.dto.request.*;
import com.pdf.demo.dto.response.ParsedPdfResponse;
import com.pdf.demo.dto.response.PdfOperationResponse;
import com.pdf.demo.model.PdfRecord;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Unified PDF service interface exposing all 10 PDF operations.
 */
public interface PdfService {

    // ── 1. Generate ───────────────────────────────────────────────────────────
    /** Generate an invoice PDF from structured data and persist to H2. */
    PdfOperationResponse generateInvoicePdf(InvoiceRequest request);

    /** Download raw PDF bytes by record ID. */
    byte[] downloadPdf(Long recordId);

    // ── 2. Parse ──────────────────────────────────────────────────────────────
    /** Upload a PDF and extract text content page by page. */
    ParsedPdfResponse parsePdf(MultipartFile file);

    // ── 3. Merge ──────────────────────────────────────────────────────────────
    /** Merge two or more uploaded PDFs into one document. */
    PdfOperationResponse mergePdfs(List<MultipartFile> files);

    /** Download merged PDF bytes by record ID. */
    byte[] downloadMergedPdf(Long recordId);

    // ── 4. Split ──────────────────────────────────────────────────────────────
    /** Split a PDF by page range or into individual pages (returns ZIP if splitEachPage=true). */
    PdfOperationResponse splitPdf(MultipartFile file, SplitRequest request);

    byte[] downloadSplitOutput(Long recordId);

    // ── 5. Watermark ──────────────────────────────────────────────────────────
    /** Overlay a text watermark / stamp on every page of the uploaded PDF. */
    PdfOperationResponse addWatermark(MultipartFile file, WatermarkRequest request);

    byte[] downloadWatermarkedPdf(Long recordId);

    // ── 6. Encrypt ────────────────────────────────────────────────────────────
    /** Password-protect and encrypt the uploaded PDF. */
    PdfOperationResponse encryptPdf(MultipartFile file, EncryptRequest request);

    byte[] downloadEncryptedPdf(Long recordId);

    // ── 7. Convert to image ───────────────────────────────────────────────────
    /** Convert PDF pages to PNG/JPEG images. Single page → image; all pages → ZIP. */
    PdfOperationResponse convertToImages(MultipartFile file, ImageConvertRequest request);

    byte[] downloadConvertedImages(Long recordId);

    // ── 8. Form fill ──────────────────────────────────────────────────────────
    /** Fill AcroForm fields in a PDF and optionally flatten. */
    PdfOperationResponse fillForm(MultipartFile file, FormFillRequest request);

    byte[] downloadFilledForm(Long recordId);

    // ── 9. Sign ───────────────────────────────────────────────────────────────
    /** Apply a self-signed digital signature to the uploaded PDF. */
    PdfOperationResponse signPdf(MultipartFile file);

    byte[] downloadSignedPdf(Long recordId);

    // ── 10. Compress ──────────────────────────────────────────────────────────
    /** Compress the uploaded PDF to reduce file size. */
    PdfOperationResponse compressPdf(MultipartFile file, CompressRequest request);

    byte[] downloadCompressedPdf(Long recordId);

    // ── Audit / records ───────────────────────────────────────────────────────
    List<PdfRecord> getAllRecords();
    List<PdfRecord> getRecordsByOperation(String operationType);
    PdfRecord getRecordById(Long id);
}
