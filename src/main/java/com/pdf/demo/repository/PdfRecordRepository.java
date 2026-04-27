package com.pdf.demo.repository;

import com.pdf.demo.model.PdfRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for {@link PdfRecord} – audit log of all PDF operations.
 */
@Repository
public interface PdfRecordRepository extends JpaRepository<PdfRecord, Long> {

    List<PdfRecord> findByOperationType(String operationType);

    List<PdfRecord> findByStatus(String status);

    List<PdfRecord> findByOperationTypeAndStatus(String operationType, String status);

    @Query("SELECT p FROM PdfRecord p WHERE p.createdAt BETWEEN :from AND :to ORDER BY p.createdAt DESC")
    List<PdfRecord> findByDateRange(@Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);

    @Query("SELECT p.operationType, COUNT(p) FROM PdfRecord p GROUP BY p.operationType")
    List<Object[]> countGroupedByOperation();

    List<PdfRecord> findTop10ByOrderByCreatedAtDesc();
}
