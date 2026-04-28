package com.pdf.demo.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itextpdf.forms.PdfAcroForm;
import com.itextpdf.forms.fields.PdfFormCreator;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.extgstate.PdfExtGState;
import com.itextpdf.kernel.pdf.xobject.PdfFormXObject;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.signatures.*;
import com.pdf.demo.config.PdfStorageConfig;
import com.pdf.demo.constants.PdfConstants;
import com.pdf.demo.dto.request.*;
import com.pdf.demo.dto.response.ParsedPdfResponse;
import com.pdf.demo.dto.response.PdfOperationResponse;
import com.pdf.demo.exception.PdfProcessingException;
import com.pdf.demo.exception.ResourceNotFoundException;
import com.pdf.demo.model.InvoiceData;
import com.pdf.demo.model.InvoiceLineItem;
import com.pdf.demo.model.PdfRecord;
import com.pdf.demo.repository.InvoiceRepository;
import com.pdf.demo.repository.PdfRecordRepository;
import com.pdf.demo.service.PdfService;
import com.pdf.demo.util.SelfSignedCertGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.Loader;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.*;
import java.security.cert.Certificate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Full implementation of {@link PdfService} covering all 10 PDF operations.
 *
 * <p>Libraries used:
 * <ul>
 *   <li><b>iText 7</b> – generate, merge, split, watermark, encrypt, form-fill, sign</li>
 *   <li><b>Apache PDFBox</b> – parse (text extraction) + convert-to-image + compress</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PdfServiceImpl implements PdfService {

    private final PdfRecordRepository recordRepository;
    private final InvoiceRepository invoiceRepository;
    private final PdfStorageConfig storageConfig;
    private final ObjectMapper objectMapper;

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    // =========================================================================
    // 1. GENERATE – Invoice PDF
    // =========================================================================

    @Override
    public PdfOperationResponse generateInvoicePdf(InvoiceRequest req) {
        log.debug("generateInvoicePdf() – invoiceNumber={}", req.getInvoiceNumber());

        if (invoiceRepository.existsByInvoiceNumber(req.getInvoiceNumber())) {
            throw new IllegalArgumentException(
                    "Invoice already exists: " + req.getInvoiceNumber());
        }

        // Build and persist InvoiceData
        InvoiceData invoice = buildInvoiceEntity(req);
        invoice = invoiceRepository.save(invoice);

        String filename = "invoice_" + req.getInvoiceNumber() + "_"
                + ts() + PdfConstants.EXT_PDF;
        Path outPath = storageConfig.resolveOutputPath(filename);

        try (PdfWriter writer = new PdfWriter(outPath.toFile());
             PdfDocument pdf = new PdfDocument(writer);
             Document doc = new Document(pdf, PageSize.A4)) {

            doc.setMargins(36, 50, 36, 50);
            PdfFont bold   = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont normal = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            renderInvoice(doc, invoice, bold, normal);
        } catch (IOException e) {
            throw new PdfProcessingException("Failed to generate invoice PDF", e);
        }

        long size = outPath.toFile().length();
        PdfRecord record = saveRecord(PdfConstants.OP_GENERATE, req.getInvoiceNumber(),
                filename, outPath, size, 1,
                Map.of("invoiceNumber", req.getInvoiceNumber(),
                       "customer", req.getCustomerName(),
                       "total", invoice.getTotalAmount()));

        return toResponse(record);
    }

    private void renderInvoice(Document doc, InvoiceData inv, PdfFont bold, PdfFont normal) {
        DeviceRgb headerColor = new DeviceRgb(41, 128, 185);
        DeviceRgb lightGray   = new DeviceRgb(242, 242, 242);

        // Company header
        Paragraph companyHeader = new Paragraph(
                inv.getCompanyName() != null ? inv.getCompanyName() : "PDF Services Ltd")
                .setFont(bold).setFontSize(20).setFontColor(headerColor);
        doc.add(companyHeader);

        if (inv.getCompanyAddress() != null) {
            doc.add(new Paragraph(inv.getCompanyAddress())
                    .setFont(normal).setFontSize(9)
                    .setFontColor(ColorConstants.GRAY));
        }

        doc.add(new Paragraph("\n"));

        // Invoice title + number
        doc.add(new Paragraph("INVOICE")
                .setFont(bold).setFontSize(24)
                .setFontColor(headerColor)
                .setTextAlignment(TextAlignment.RIGHT));

        doc.add(new Paragraph("Invoice #: " + inv.getInvoiceNumber())
                .setFont(normal).setFontSize(10)
                .setTextAlignment(TextAlignment.RIGHT));

        if (inv.getIssueDate() != null)
            doc.add(new Paragraph("Issue Date: " + inv.getIssueDate())
                    .setFont(normal).setFontSize(10).setTextAlignment(TextAlignment.RIGHT));
        if (inv.getDueDate() != null)
            doc.add(new Paragraph("Due Date:   " + inv.getDueDate())
                    .setFont(bold).setFontSize(10)
                    .setFontColor(new DeviceRgb(192, 57, 43))
                    .setTextAlignment(TextAlignment.RIGHT));

        doc.add(new Paragraph("\n"));

        // Bill to
        doc.add(new Paragraph("Bill To:").setFont(bold).setFontSize(11));
        doc.add(new Paragraph(inv.getCustomerName()).setFont(bold).setFontSize(10));
        if (inv.getCustomerEmail() != null)
            doc.add(new Paragraph(inv.getCustomerEmail()).setFont(normal).setFontSize(9));
        if (inv.getCustomerAddress() != null)
            doc.add(new Paragraph(inv.getCustomerAddress()).setFont(normal).setFontSize(9));

        doc.add(new Paragraph("\n"));

        // Line items table
        Table table = new Table(UnitValue.createPercentArray(new float[]{5, 45, 15, 17, 18}))
                .setWidth(UnitValue.createPercentValue(100));

        // Header row
        String[] headers = {"#", "Description", "Qty", "Unit Price", "Total"};
        for (String h : headers) {
            table.addHeaderCell(new Cell()
                    .add(new Paragraph(h).setFont(bold).setFontSize(9)
                            .setFontColor(ColorConstants.WHITE))
                    .setBackgroundColor(headerColor)
                    .setPadding(6));
        }

        // Data rows
        int idx = 1;
        for (InvoiceLineItem item : inv.getLineItems()) {
            boolean even = idx % 2 == 0;
            DeviceRgb rowBg = even ? lightGray : new DeviceRgb(255, 255, 255);
            addCell(table, String.valueOf(idx++), normal, 9, rowBg);
            addCell(table, item.getDescription(), normal, 9, rowBg);
            addCell(table, String.valueOf(item.getQuantity()), normal, 9, rowBg);
            addCell(table, String.format("%s %.2f", inv.getCurrency(), item.getUnitPrice()), normal, 9, rowBg);
            addCell(table, String.format("%s %.2f", inv.getCurrency(), item.getLineTotal()), normal, 9, rowBg);
        }

        doc.add(table);
        doc.add(new Paragraph("\n"));

        // Totals
        String currency = inv.getCurrency();
        Table totals = new Table(UnitValue.createPercentArray(new float[]{75, 25}))
                .setWidth(UnitValue.createPercentValue(100));
        addTotalRow(totals, "Subtotal:", String.format("%s %.2f", currency, inv.getSubtotal()), normal, bold, false);
        addTotalRow(totals, "Tax (" + inv.getTaxPercent() + "%):",
                String.format("%s %.2f", currency,
                        inv.getSubtotal().multiply(inv.getTaxPercent()).divide(BigDecimal.valueOf(100))),
                normal, bold, false);
        addTotalRow(totals, "TOTAL DUE:", String.format("%s %.2f", currency, inv.getTotalAmount()),
                bold, bold, true);
        doc.add(totals);

        if (inv.getNotes() != null && !inv.getNotes().isBlank()) {
            doc.add(new Paragraph("\n"));
            doc.add(new Paragraph("Notes:").setFont(bold).setFontSize(10));
            doc.add(new Paragraph(inv.getNotes()).setFont(normal).setFontSize(9)
                    .setFontColor(ColorConstants.GRAY));
        }

        // Footer
        doc.add(new Paragraph("\nGenerated by Spring Boot PDF Service")
                .setFont(normal).setFontSize(8)
                .setFontColor(ColorConstants.LIGHT_GRAY)
                .setTextAlignment(TextAlignment.CENTER));
    }

    private void addCell(Table t, String text, PdfFont font, float size, DeviceRgb bg) {
        t.addCell(new Cell().add(new Paragraph(text).setFont(font).setFontSize(size))
                .setBackgroundColor(bg).setPadding(5));
    }

    private void addTotalRow(Table t, String label, String value,
                              PdfFont labelFont, PdfFont valueFont, boolean highlight) {
        DeviceRgb bg = highlight ? new DeviceRgb(41, 128, 185) : new DeviceRgb(255, 255, 255);
        DeviceRgb fg = (DeviceRgb) (highlight ? ColorConstants.WHITE : ColorConstants.BLACK);

        t.addCell(new Cell().add(new Paragraph(label).setFont(labelFont).setFontSize(10).setFontColor(fg))
                .setBackgroundColor(bg).setPadding(5).setTextAlignment(TextAlignment.RIGHT));
        t.addCell(new Cell().add(new Paragraph(value).setFont(valueFont).setFontSize(10).setFontColor(fg))
                .setBackgroundColor(bg).setPadding(5).setTextAlignment(TextAlignment.RIGHT));
    }

    private InvoiceData buildInvoiceEntity(InvoiceRequest req) {
        InvoiceData invoice = InvoiceData.builder()
                .invoiceNumber(req.getInvoiceNumber())
                .customerName(req.getCustomerName())
                .customerEmail(req.getCustomerEmail())
                .customerAddress(req.getCustomerAddress())
                .companyName(req.getCompanyName())
                .companyAddress(req.getCompanyAddress())
                .issueDate(req.getIssueDate())
                .dueDate(req.getDueDate())
                .currency(req.getCurrency() != null ? req.getCurrency() : "USD")
                .taxPercent(req.getTaxPercent() != null ? req.getTaxPercent() : BigDecimal.ZERO)
                .notes(req.getNotes())
                .status("ISSUED")
                .lineItems(new ArrayList<>())
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;
        for (InvoiceRequest.LineItemRequest li : req.getLineItems()) {
            BigDecimal lineTotal = li.getUnitPrice().multiply(BigDecimal.valueOf(li.getQuantity()));
            subtotal = subtotal.add(lineTotal);
            InvoiceLineItem item = InvoiceLineItem.builder()
                    .invoice(invoice)
                    .description(li.getDescription())
                    .quantity(li.getQuantity())
                    .unitPrice(li.getUnitPrice())
                    .lineTotal(lineTotal)
                    .build();
            invoice.getLineItems().add(item);
        }
        invoice.setSubtotal(subtotal);
        BigDecimal tax = subtotal.multiply(invoice.getTaxPercent()).divide(BigDecimal.valueOf(100));
        invoice.setTotalAmount(subtotal.add(tax));
        return invoice;
    }

    @Override
    public byte[] downloadPdf(Long recordId) {
        return readFile(getRecordById(recordId));
    }

    // =========================================================================
    // 2. PARSE – Text Extraction
    // =========================================================================

    @Override
    public ParsedPdfResponse parsePdf(MultipartFile file) {
        log.debug("parsePdf() – file={}", file.getOriginalFilename());
        try (PDDocument pdDoc = Loader.loadPDF(file.getBytes())) {
            int totalPages = pdDoc.getNumberOfPages();
            org.apache.pdfbox.text.PDFTextStripper stripper =
                    new org.apache.pdfbox.text.PDFTextStripper();

            List<ParsedPdfResponse.PageContent> pages = new ArrayList<>();
            StringBuilder fullText = new StringBuilder();

            for (int p = 1; p <= totalPages; p++) {
                stripper.setStartPage(p);
                stripper.setEndPage(p);
                String text = stripper.getText(pdDoc).trim();
                fullText.append(text).append("\n");
                int wordCount = text.isBlank() ? 0
                        : text.split("\\s+").length;
                pages.add(ParsedPdfResponse.PageContent.builder()
                        .pageNumber(p).text(text).wordCount(wordCount).build());
            }

            // Metadata
            Map<String, String> meta = new LinkedHashMap<>();
            org.apache.pdfbox.pdmodel.PDDocumentInformation info = pdDoc.getDocumentInformation();
            if (info.getTitle()   != null) meta.put("title",   info.getTitle());
            if (info.getAuthor()  != null) meta.put("author",  info.getAuthor());
            if (info.getSubject() != null) meta.put("subject", info.getSubject());
            if (info.getCreator() != null) meta.put("creator", info.getCreator());

            PdfRecord record = saveRecord(PdfConstants.OP_PARSE,
                    file.getOriginalFilename(), null, null,
                    file.getSize(), totalPages,
                    Map.of("pages", totalPages, "filename", file.getOriginalFilename()));

            return ParsedPdfResponse.builder()
                    .recordId(record.getId())
                    .filename(file.getOriginalFilename())
                    .totalPages(totalPages)
                    .fullText(fullText.toString())
                    .pages(pages)
                    .documentMetadata(meta)
                    .timestamp(LocalDateTime.now())
                    .build();

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to parse PDF: " + e.getMessage(), e);
        }
    }

    // =========================================================================
    // 3. MERGE
    // =========================================================================

    @Override
    public PdfOperationResponse mergePdfs(List<MultipartFile> files) {
        log.debug("mergePdfs() – fileCount={}", files.size());
        if (files == null || files.size() < 2)
            throw new IllegalArgumentException("At least 2 PDF files are required for merging.");

        String filename = "merged_" + ts() + PdfConstants.EXT_PDF;
        Path outPath = storageConfig.resolveOutputPath(filename);

        try (PdfWriter writer = new PdfWriter(outPath.toFile());
             PdfDocument merged = new PdfDocument(writer)) {

            String originalNames = files.stream()
                    .map(MultipartFile::getOriginalFilename)
                    .reduce((a, b) -> a + ", " + b).orElse("unknown");

            int totalPages = 0;
            for (MultipartFile f : files) {
                try (PdfDocument src = new PdfDocument(
                        new PdfReader(new ByteArrayInputStream(f.getBytes())))) {
                    src.copyPagesTo(1, src.getNumberOfPages(), merged);
                    totalPages += src.getNumberOfPages();
                }
            }

            long size = outPath.toFile().length();
            PdfRecord record = saveRecord(PdfConstants.OP_MERGE, originalNames,
                    filename, outPath, size, totalPages,
                    Map.of("sourceFiles", files.size(), "totalPages", totalPages));
            return toResponse(record);

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to merge PDFs: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadMergedPdf(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // 4. SPLIT
    // =========================================================================

    @Override
    public PdfOperationResponse splitPdf(MultipartFile file, SplitRequest req) {
        log.debug("splitPdf() – file={}, splitEachPage={}", file.getOriginalFilename(), req.isSplitEachPage());

        try (PdfDocument src = new PdfDocument(
                new PdfReader(new ByteArrayInputStream(file.getBytes())))) {

            int totalPages = src.getNumberOfPages();

            if (req.isSplitEachPage()) {
                // Each page → separate PDF, all bundled in a ZIP
                String zipFilename = "split_" + ts() + PdfConstants.EXT_ZIP;
                Path zipPath = storageConfig.resolveOutputPath(zipFilename);

                try (ZipOutputStream zos = new ZipOutputStream(
                        new FileOutputStream(zipPath.toFile()))) {
                    for (int p = 1; p <= totalPages; p++) {
                        String entryName = "page_" + p + PdfConstants.EXT_PDF;
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        try (PdfWriter w = new PdfWriter(baos);
                             PdfDocument out = new PdfDocument(w)) {
                            src.copyPagesTo(p, p, out);
                        }
                        zos.putNextEntry(new ZipEntry(entryName));
                        zos.write(baos.toByteArray());
                        zos.closeEntry();
                    }
                }
                long size = zipPath.toFile().length();
                PdfRecord record = saveRecord(PdfConstants.OP_SPLIT,
                        file.getOriginalFilename(), zipFilename, zipPath, size, totalPages,
                        Map.of("splitEachPage", true, "pages", totalPages));
                return toResponse(record);

            } else {
                // Page range
                int start = Math.max(1, req.getStartPage());
                int end   = (req.getEndPage() <= 0 || req.getEndPage() > totalPages)
                        ? totalPages : req.getEndPage();
                if (start > end) throw new IllegalArgumentException(
                        "startPage (" + start + ") cannot exceed endPage (" + end + ")");

                String filename = "split_p" + start + "_p" + end + "_" + ts() + PdfConstants.EXT_PDF;
                Path outPath = storageConfig.resolveOutputPath(filename);

                try (PdfWriter w = new PdfWriter(outPath.toFile());
                     PdfDocument out = new PdfDocument(w)) {
                    src.copyPagesTo(start, end, out);
                }

                long size = outPath.toFile().length();
                PdfRecord record = saveRecord(PdfConstants.OP_SPLIT,
                        file.getOriginalFilename(), filename, outPath, size, (end - start + 1),
                        Map.of("startPage", start, "endPage", end));
                return toResponse(record);
            }

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to split PDF: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadSplitOutput(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // 5. WATERMARK
    // =========================================================================

    @Override
    public PdfOperationResponse addWatermark(MultipartFile file, WatermarkRequest req) {
        log.debug("addWatermark() – file={}, text={}", file.getOriginalFilename(), req.getWatermarkText());

        String filename = "watermarked_" + ts() + PdfConstants.EXT_PDF;
        Path outPath = storageConfig.resolveOutputPath(filename);

        try (PdfReader reader = new PdfReader(new ByteArrayInputStream(file.getBytes()));
             PdfWriter writer = new PdfWriter(outPath.toFile());
             PdfDocument pdf  = new PdfDocument(reader, writer)) {

            PdfFont font  = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            int[] rgb     = hexToRgb(req.getColorHex());
            DeviceRgb color = new DeviceRgb(rgb[0], rgb[1], rgb[2]);
            int pages = pdf.getNumberOfPages();

            for (int p = 1; p <= pages; p++) {
                PdfPage page    = pdf.getPage(p);
                Rectangle size  = page.getPageSize();
                PdfCanvas canvas = new PdfCanvas(page.newContentStreamBefore(), page.getResources(), pdf);

                // Set transparency
                PdfExtGState gs = new PdfExtGState();
                gs.setFillOpacity(req.getOpacity());
                canvas.setExtGState(gs);
                canvas.setFillColor(color);

                // Centre of page, rotated
                float cx = size.getWidth()  / 2;
                float cy = size.getHeight() / 2;

                canvas.beginText();
                canvas.setFontAndSize(font, req.getFontSize());
                canvas.setTextMatrix(
                        (float) Math.cos(Math.toRadians(req.getRotation())),
                        (float) Math.sin(Math.toRadians(req.getRotation())),
                        -(float) Math.sin(Math.toRadians(req.getRotation())),
                        (float) Math.cos(Math.toRadians(req.getRotation())),
                        cx, cy);
                canvas.showText(req.getWatermarkText());
                canvas.endText();
                canvas.release();
            }

            long outSize = outPath.toFile().length();
            PdfRecord record = saveRecord(PdfConstants.OP_WATERMARK,
                    file.getOriginalFilename(), filename, outPath, outSize, pages,
                    Map.of("watermarkText", req.getWatermarkText(), "opacity", req.getOpacity()));
            return toResponse(record);

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to add watermark: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadWatermarkedPdf(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // 6. ENCRYPT
    // =========================================================================

    @Override
    public PdfOperationResponse encryptPdf(MultipartFile file, EncryptRequest req) {
        log.debug("encryptPdf() – file={}", file.getOriginalFilename());

        String filename = "encrypted_" + ts() + PdfConstants.EXT_PDF;
        Path outPath = storageConfig.resolveOutputPath(filename);

        try (PdfReader reader = new PdfReader(new ByteArrayInputStream(file.getBytes()));
             PdfWriter writer = new PdfWriter(outPath.toAbsolutePath().toString(),
                     new WriterProperties().setStandardEncryption(
                             req.getUserPassword().getBytes(),
                             req.getOwnerPassword().getBytes(),
                             buildPermissions(req),
                             EncryptionConstants.ENCRYPTION_AES_256));
             PdfDocument pdf = new PdfDocument(reader, writer)) {

            int pages = pdf.getNumberOfPages();
            long size = outPath.toFile().length();
            PdfRecord record = saveRecord(PdfConstants.OP_ENCRYPT,
                    file.getOriginalFilename(), filename, outPath, size, pages,
                    Map.of("allowPrinting", req.isAllowPrinting(),
                           "allowCopying",  req.isAllowCopying(),
                           "allowModifying", req.isAllowModifying(),
                           "algorithm", "AES-256"));
            return toResponse(record);

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to encrypt PDF: " + e.getMessage(), e);
        }
    }

    private int buildPermissions(EncryptRequest req) {
        int perms = 0;
        if (req.isAllowPrinting())  perms |= EncryptionConstants.ALLOW_PRINTING;
        if (req.isAllowCopying())   perms |= EncryptionConstants.ALLOW_COPY;
        if (req.isAllowModifying()) perms |= EncryptionConstants.ALLOW_MODIFY_CONTENTS;
        return perms;
    }

    @Override
    public byte[] downloadEncryptedPdf(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // 7. CONVERT TO IMAGES (PDFBox renders each page to BufferedImage)
    // =========================================================================

    @Override
    public PdfOperationResponse convertToImages(MultipartFile file, ImageConvertRequest req) {
        log.debug("convertToImages() – file={}, format={}, dpi={}, page={}",
                file.getOriginalFilename(), req.getFormat(), req.getDpi(), req.getPageNumber());

        String fmt = req.getFormat().toUpperCase();
        if (!Set.of("PNG", "JPEG").contains(fmt))
            throw new IllegalArgumentException("Unsupported format. Use PNG or JPEG.");

        try (PDDocument pdDoc = Loader.loadPDF(file.getBytes())) {
            PDFRenderer renderer = new PDFRenderer(pdDoc);
            int totalPages = pdDoc.getNumberOfPages();
            float dpi = req.getDpi();

            if (req.getPageNumber() > 0) {
                // Single page
                int pageIdx = req.getPageNumber() - 1;
                if (pageIdx >= totalPages)
                    throw new IllegalArgumentException("pageNumber " + req.getPageNumber()
                            + " exceeds document page count " + totalPages);

                BufferedImage img = renderer.renderImageWithDPI(pageIdx, dpi,
                        "JPEG".equals(fmt) ? ImageType.RGB : ImageType.ARGB);
                String ext      = "JPEG".equals(fmt) ? PdfConstants.EXT_JPEG : PdfConstants.EXT_PNG;
                String filename = "page_" + req.getPageNumber() + "_" + ts() + ext;
                Path outPath    = storageConfig.resolveOutputPath(filename);
                ImageIO.write(img, fmt.equals("JPEG") ? "JPEG" : "PNG", outPath.toFile());

                long size = outPath.toFile().length();
                PdfRecord record = saveRecord(PdfConstants.OP_CONVERT,
                        file.getOriginalFilename(), filename, outPath, size, 1,
                        Map.of("format", fmt, "dpi", dpi, "page", req.getPageNumber()));
                return toResponse(record);

            } else {
                // All pages → ZIP
                String zipFilename = "images_" + ts() + PdfConstants.EXT_ZIP;
                Path zipPath = storageConfig.resolveOutputPath(zipFilename);

                try (ZipOutputStream zos = new ZipOutputStream(
                        new FileOutputStream(zipPath.toFile()))) {
                    for (int p = 0; p < totalPages; p++) {
                        BufferedImage img = renderer.renderImageWithDPI(p, dpi,
                                "JPEG".equals(fmt) ? ImageType.RGB : ImageType.ARGB);
                        String ext = "JPEG".equals(fmt) ? ".jpg" : ".png";
                        String entry = "page_" + (p + 1) + ext;
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        ImageIO.write(img, "JPEG".equals(fmt) ? "JPEG" : "PNG", baos);
                        zos.putNextEntry(new ZipEntry(entry));
                        zos.write(baos.toByteArray());
                        zos.closeEntry();
                    }
                }

                long size = zipPath.toFile().length();
                PdfRecord record = saveRecord(PdfConstants.OP_CONVERT,
                        file.getOriginalFilename(), zipFilename, zipPath, size, totalPages,
                        Map.of("format", fmt, "dpi", dpi, "pages", totalPages));
                return toResponse(record);
            }

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to convert PDF to images: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadConvertedImages(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // 8. FILL FORM (AcroForm)
    // =========================================================================

    @Override
    public PdfOperationResponse fillForm(MultipartFile file, FormFillRequest req) {
        log.debug("fillForm() – file={}, fieldCount={}", file.getOriginalFilename(),
                req.getFields() != null ? req.getFields().size() : 0);

        String filename = "filled_form_" + ts() + PdfConstants.EXT_PDF;
        Path outPath = storageConfig.resolveOutputPath(filename);

        try (PdfReader reader = new PdfReader(new ByteArrayInputStream(file.getBytes()));
             PdfWriter writer = new PdfWriter(outPath.toFile());
             PdfDocument pdf  = new PdfDocument(reader, writer)) {

            PdfAcroForm form = PdfFormCreator.getAcroForm(pdf, false);
            if (form == null)
                throw new PdfProcessingException("The uploaded PDF does not contain an AcroForm.");

            Map<String, com.itextpdf.forms.fields.PdfFormField> fields = form.getAllFormFields();
            List<String> filled = new ArrayList<>();
            List<String> notFound = new ArrayList<>();

            for (Map.Entry<String, String> entry : req.getFields().entrySet()) {
                if (fields.containsKey(entry.getKey())) {
                    fields.get(entry.getKey()).setValue(entry.getValue());
                    filled.add(entry.getKey());
                } else {
                    notFound.add(entry.getKey());
                    log.warn("Form field '{}' not found in PDF", entry.getKey());
                }
            }

            if (req.isFlatten()) form.flattenFields();

            int pages = pdf.getNumberOfPages();
            long size = outPath.toFile().length();
            PdfRecord record = saveRecord(PdfConstants.OP_FORM_FILL,
                    file.getOriginalFilename(), filename, outPath, size, pages,
                    Map.of("filledFields", filled, "notFoundFields", notFound,
                           "flattened", req.isFlatten()));
            return toResponse(record);

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to fill PDF form: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadFilledForm(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // 9. DIGITAL SIGNATURE (self-signed keystore generated at runtime)
    // =========================================================================

    @Override
    public PdfOperationResponse signPdf(MultipartFile file) {
        log.debug("signPdf() – file={}", file.getOriginalFilename());

        String filename = "signed_" + ts() + PdfConstants.EXT_PDF;
        Path outPath = storageConfig.resolveOutputPath(filename);

        try {
            // Generate an ephemeral self-signed RSA key pair + certificate
            KeyPair keyPair = generateKeyPair();
            java.security.cert.X509Certificate cert = SelfSignedCertGenerator.generate(keyPair);
            Certificate[] chain = new Certificate[]{cert};
            PrivateKey privateKey = keyPair.getPrivate();

            try (PdfReader reader = new PdfReader(new ByteArrayInputStream(file.getBytes()));
                 FileOutputStream fos = new FileOutputStream(outPath.toFile())) {
                 PdfSigner signer = new PdfSigner(reader, fos,
                         new StampingProperties().useAppendMode());

                signer.setFieldName("PDFServiceSignature");
                PdfSignatureAppearance appearance = signer.getSignatureAppearance();
                appearance.setReason("Digitally signed by Spring Boot PDF Service")
                          .setLocation("Server")
                          .setContact("pdfservice@demo.com");

                IExternalSignature signature = new PrivateKeySignature(
                        privateKey, DigestAlgorithms.SHA256,
                        BouncyCastleProvider.PROVIDER_NAME);
                IExternalDigest digest = new BouncyCastleDigest();
                signer.signDetached(digest, signature, chain, null, null, null,
                        0, PdfSigner.CryptoStandard.CMS);
            }

            long size = outPath.toFile().length();
            PdfRecord record = saveRecord(PdfConstants.OP_SIGN,
                    file.getOriginalFilename(), filename, outPath, size, null,
                    Map.of("algorithm", "SHA256withRSA", "keySize", 2048,
                           "standard", "CMS/PKCS#7"));
            return toResponse(record);

        } catch (Exception e) {
            throw new PdfProcessingException("Failed to sign PDF: " + e.getMessage(), e);
        }
    }

    private KeyPair generateKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048, new SecureRandom());
        return gen.generateKeyPair();
    }

    @Override
    public byte[] downloadSignedPdf(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // 10. COMPRESS (PDFBox re-save + optional metadata strip)
    // =========================================================================

    @Override
    public PdfOperationResponse compressPdf(MultipartFile file, CompressRequest req) {
        log.debug("compressPdf() – file={}, removeMetadata={}", file.getOriginalFilename(), req.isRemoveMetadata());

        String filename = "compressed_" + ts() + PdfConstants.EXT_PDF;
        Path outPath = storageConfig.resolveOutputPath(filename);

        long originalSize = file.getSize();

        // iText re-write with compression enabled
        try (PdfReader reader = new PdfReader(new ByteArrayInputStream(file.getBytes()));
             PdfWriter writer = new PdfWriter(outPath.toAbsolutePath().toString(),
                     new WriterProperties()
                             .setCompressionLevel(CompressionConstants.BEST_COMPRESSION)
                             .useSmartMode());
             PdfDocument pdf = new PdfDocument(reader, writer)) {

            if (req.isRemoveMetadata()) {
                PdfDocumentInfo info = pdf.getDocumentInfo();
                info.setTitle("");
                info.setAuthor("");
                info.setSubject("");
                info.setKeywords("");
                info.setCreator("Spring Boot PDF Service");
            }

            int pages = pdf.getNumberOfPages();
            long compressedSize = outPath.toFile().length();
            double reduction = originalSize > 0
                    ? (1.0 - (double) compressedSize / originalSize) * 100 : 0;

            PdfRecord pdfRecord = saveRecord(PdfConstants.OP_COMPRESS,
                    file.getOriginalFilename(), filename, outPath, compressedSize, pages,
                    Map.of("originalSizeBytes", originalSize,
                           "compressedSizeBytes", compressedSize,
                           "reductionPercent", String.format("%.1f", reduction),
                           "metadataRemoved", req.isRemoveMetadata()));
            return toResponse(pdfRecord);

        } catch (IOException e) {
            throw new PdfProcessingException("Failed to compress PDF: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadCompressedPdf(Long recordId) { return readFile(getRecordById(recordId)); }

    // =========================================================================
    // Audit / Record management
    // =========================================================================

    @Override
    public List<PdfRecord> getAllRecords() { return recordRepository.findAll(); }

    @Override
    public List<PdfRecord> getRecordsByOperation(String operationType) {
        return recordRepository.findByOperationType(operationType.toUpperCase());
    }

    @Override
    public PdfRecord getRecordById(Long id) {
        return recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PdfRecord", "id", id));
    }

    // =========================================================================
    // Private helpers
    // =========================================================================

    private PdfRecord saveRecord(String opType, String originalFilename,
                                  String outputFilename, Path outputPath,
                                  long fileSizeBytes, Integer pageCount,
                                  Map<String, Object> metadata) {
        String metaJson = null;
        try { metaJson = objectMapper.writeValueAsString(metadata); }
        catch (JsonProcessingException ignored) {} // ignored

        PdfRecord rec = PdfRecord.builder()
                .operationType(opType)
                .originalFilename(originalFilename)
                .outputFilename(outputFilename)
                .outputPath(outputPath != null ? outputPath.toAbsolutePath().toString() : null)
                .fileSizeBytes(fileSizeBytes)
                .pageCount(pageCount)
                .status(PdfConstants.STATUS_SUCCESS)
                .metadata(metaJson)
                .build();
        return recordRepository.save(rec);
    }

    private PdfOperationResponse toResponse(PdfRecord rec) {
        Map<String, Object> meta = null;
        if (rec.getMetadata() != null) {
            try { meta = objectMapper.readValue(rec.getMetadata(), Map.class); }
            catch (JsonProcessingException ignored) {} // Ignored
        }
        return PdfOperationResponse.builder()
                .recordId(rec.getId())
                .operationType(rec.getOperationType())
                .outputFilename(rec.getOutputFilename())
                .fileSizeBytes(rec.getFileSizeBytes())
                .pageCount(rec.getPageCount())
                .status(rec.getStatus())
                .metadata(meta)
                .timestamp(rec.getCreatedAt())
                .build();
    }

    private byte[] readFile(PdfRecord pdfRecord) {
        if (pdfRecord.getOutputPath() == null)
            throw new PdfProcessingException("No output file path recorded for pdfRecord id=" + pdfRecord.getId());
        try {
            return Files.readAllBytes(Path.of(pdfRecord.getOutputPath()));
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read output file: " + e.getMessage(), e);
        }
    }

    private String ts() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS"));
    }

    private int[] hexToRgb(String hex) {
        if (hex == null || hex.length() < 6) return new int[]{128, 128, 128};
        hex = hex.replace("#", "");
        return new int[]{
                Integer.parseInt(hex.substring(0, 2), 16),
                Integer.parseInt(hex.substring(2, 4), 16),
                Integer.parseInt(hex.substring(4, 6), 16)
        };
    }
}
