package com.pdf.demo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Entry point for the Spring Boot PDF Service Application.
 *
 * <p>PDF Operations exposed via REST APIs:
 * <ul>
 *   <li>Generate PDF from template / data (invoice)</li>
 *   <li>Upload and parse PDF – text extraction per page</li>
 *   <li>Merge multiple PDFs into one</li>
 *   <li>Split PDF into page ranges or individual pages</li>
 *   <li>Add text watermark / stamp on every page</li>
 *   <li>Password-protect / encrypt PDF (user + owner password)</li>
 *   <li>Convert PDF pages to PNG / JPEG images</li>
 *   <li>Fill AcroForm PDF form fields programmatically</li>
 *   <li>Add a self-signed digital signature</li>
 *   <li>Compress PDF to reduce file size</li>
 * </ul>
 *
 * <p>Data layer: H2 in-memory database (auto-created on startup).
 * <p>PDF library: iText 7 (kernel, layout, forms, sign) + Apache PDFBox (image conversion).
 */
@Slf4j
@SpringBootApplication
@EnableJpaRepositories(basePackages = "com.pdf.demo.repository")
public class SpringBootPdfServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringBootPdfServiceApplication.class, args);
        log.info("=====================================================================");
        log.info("  Spring Boot PDF Service started successfully                      ");
        log.info("  Swagger UI  : http://localhost:8080/swagger-ui.html               ");
        log.info("  H2 Console  : http://localhost:8080/h2-console                    ");
        log.info("  Actuator    : http://localhost:8080/actuator/health                ");
        log.info("=====================================================================");
    }
}
