package com.pdf.demo.config;

import com.pdf.demo.model.InvoiceData;
import com.pdf.demo.model.InvoiceLineItem;
import com.pdf.demo.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds the H2 database with sample invoices on startup so that
 * the API can be tested immediately without manual data entry.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final InvoiceRepository invoiceRepository;

    @Bean
    public CommandLineRunner seedDatabase() {
        return args -> {
            if (invoiceRepository.count() == 0) {
                seedInvoices();
                log.info("Sample invoices seeded successfully.");
            } else {
                log.info("Database already contains data – skipping seed.");
            }
        };
    }

    private void seedInvoices() {
        // Invoice 1
        InvoiceData inv1 = InvoiceData.builder()
                .invoiceNumber("INV-2025-001")
                .customerName("Acme Corporation")
                .customerEmail("billing@acme.com")
                .customerAddress("123 Business Park, New York, NY 10001, USA")
                .companyName("PDF Services Ltd")
                .companyAddress("456 Tech Street, San Francisco, CA 94105, USA")
                .issueDate(LocalDate.now())
                .dueDate(LocalDate.now().plusDays(30))
                .currency("USD")
                .taxPercent(new BigDecimal("18.00"))
                .notes("Thank you for your business. Payment due within 30 days.")
                .status("ISSUED")
                .lineItems(new ArrayList<>())
                .build();

        addLineItem(inv1, "Enterprise Software License (Annual)", 2, "2500.00");
        addLineItem(inv1, "Cloud Hosting – Pro Plan (12 months)", 1, "1200.00");
        addLineItem(inv1, "Priority Support Package", 1,  "800.00");
        calculateTotals(inv1);
        invoiceRepository.save(inv1);

        // Invoice 2
        InvoiceData inv2 = InvoiceData.builder()
                .invoiceNumber("INV-2025-002")
                .customerName("TechStart Solutions")
                .customerEmail("accounts@techstart.io")
                .customerAddress("789 Innovation Ave, Austin, TX 78701, USA")
                .companyName("PDF Services Ltd")
                .companyAddress("456 Tech Street, San Francisco, CA 94105, USA")
                .issueDate(LocalDate.now().minusDays(15))
                .dueDate(LocalDate.now().plusDays(15))
                .currency("USD")
                .taxPercent(new BigDecimal("10.00"))
                .notes("Early payment discount of 2% if paid within 10 days.")
                .status("PENDING")
                .lineItems(new ArrayList<>())
                .build();

        addLineItem(inv2, "API Integration Consulting (40 hrs)", 40, "150.00");
        addLineItem(inv2, "Custom PDF Report Module", 1, "3500.00");
        calculateTotals(inv2);
        invoiceRepository.save(inv2);

        log.info("Seeded 2 sample invoices: INV-2025-001, INV-2025-002");
    }

    private void addLineItem(InvoiceData invoice, String desc, int qty, String price) {
        BigDecimal unitPrice = new BigDecimal(price);
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty));
        InvoiceLineItem item = InvoiceLineItem.builder()
                .invoice(invoice)
                .description(desc)
                .quantity(qty)
                .unitPrice(unitPrice)
                .lineTotal(lineTotal)
                .build();
        invoice.getLineItems().add(item);
    }

    private void calculateTotals(InvoiceData invoice) {
        BigDecimal subtotal = invoice.getLineItems().stream()
                .map(InvoiceLineItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        invoice.setSubtotal(subtotal);
        BigDecimal tax = subtotal.multiply(invoice.getTaxPercent())
                .divide(BigDecimal.valueOf(100));
        invoice.setTotalAmount(subtotal.add(tax));
    }
}
