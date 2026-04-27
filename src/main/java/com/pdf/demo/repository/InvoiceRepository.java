package com.pdf.demo.repository;

import com.pdf.demo.model.InvoiceData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for {@link InvoiceData}.
 */
@Repository
public interface InvoiceRepository extends JpaRepository<InvoiceData, Long> {

    Optional<InvoiceData> findByInvoiceNumber(String invoiceNumber);

    List<InvoiceData> findByCustomerNameContainingIgnoreCase(String customerName);

    List<InvoiceData> findByStatus(String status);

    boolean existsByInvoiceNumber(String invoiceNumber);
}
