package com.pdf.demo.constants;

/**
 * Application-wide constants for the PDF Service.
 */
public final class PdfConstants {

    private PdfConstants() {}

    // ── MIME types ────────────────────────────────────────────────────────────
    public static final String MIME_PDF   = "application/pdf";
    public static final String MIME_PNG   = "image/png";
    public static final String MIME_JPEG  = "image/jpeg";
    public static final String MIME_ZIP   = "application/zip";

    // ── File extensions ───────────────────────────────────────────────────────
    public static final String EXT_PDF  = ".pdf";
    public static final String EXT_PNG  = ".png";
    public static final String EXT_JPEG = ".jpeg";
    public static final String EXT_ZIP  = ".zip";

    // ── Operation type values ─────────────────────────────────────────────────
    public static final String OP_GENERATE  = "GENERATE";
    public static final String OP_PARSE     = "PARSE";
    public static final String OP_MERGE     = "MERGE";
    public static final String OP_SPLIT     = "SPLIT";
    public static final String OP_WATERMARK = "WATERMARK";
    public static final String OP_ENCRYPT   = "ENCRYPT";
    public static final String OP_CONVERT   = "CONVERT";
    public static final String OP_FORM_FILL = "FORM_FILL";
    public static final String OP_SIGN      = "SIGN";
    public static final String OP_COMPRESS  = "COMPRESS";

    // ── Status values ─────────────────────────────────────────────────────────
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED  = "FAILED";

    // ── HTTP header helpers ───────────────────────────────────────────────────
    public static final String HEADER_CONTENT_DISPOSITION = "Content-Disposition";
    public static final String HEADER_ATTACHMENT          = "attachment; filename=\"%s\"";

    // ── Defaults ──────────────────────────────────────────────────────────────
    public static final String DEFAULT_WATERMARK_TEXT    = "CONFIDENTIAL";
    public static final float  DEFAULT_WATERMARK_OPACITY = 0.3f;
    public static final int    DEFAULT_IMAGE_DPI         = 150;
}
