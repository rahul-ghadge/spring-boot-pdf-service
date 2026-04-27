package com.pdf.demo.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Ensures the PDF storage directory exists when the application starts.
 */
@Slf4j
@Getter
@Configuration
public class PdfStorageConfig {

    @Value("${pdf.storage.path:./pdf-storage}")
    private String storagePath;

    @PostConstruct
    public void init() throws IOException {
        Path path = Paths.get(storagePath);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
            log.info("PDF storage directory created: {}", path.toAbsolutePath());
        } else {
            log.info("PDF storage directory: {}", path.toAbsolutePath());
        }
    }

    public Path resolveOutputPath(String filename) {
        return Paths.get(storagePath).resolve(filename);
    }
}
