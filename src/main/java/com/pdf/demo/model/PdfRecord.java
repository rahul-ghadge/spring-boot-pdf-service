package com.pdf.demo.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * JPA entity that records every PDF operation performed.
 * Stored in the H2 {@code pdf_records} table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "pdf_records",
       indexes = {
           @Index(name = "idx_operation_type", columnList = "operation_type"),
           @Index(name = "idx_status",         columnList = "status"),
           @Index(name = "idx_created_at",     columnList = "created_at")
       })
public class PdfRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** E.g. GENERATE, MERGE, SPLIT, WATERMARK … */
    @Column(name = "operation_type", nullable = false, length = 50)
    private String operationType;

    /** Original filename(s) supplied by the caller (comma-separated for multi-file ops). */
    @Column(name = "original_filename", length = 1000)
    private String originalFilename;

    /** Absolute path to the output file on disk. */
    @Column(name = "output_path", length = 1000)
    private String outputPath;

    /** Filename returned to the caller. */
    @Column(name = "output_filename", length = 500)
    private String outputFilename;

    /** Output file size in bytes. */
    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    /** Number of pages in the source or resulting document. */
    @Column(name = "page_count")
    private Integer pageCount;

    /** SUCCESS or FAILED. */
    @Column(name = "status", nullable = false, length = 30)
    private String status;

    /** JSON blob for operation-specific metadata (watermark text, encryption flags, etc.). */
    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata;

    /** Error detail when status = FAILED. */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
