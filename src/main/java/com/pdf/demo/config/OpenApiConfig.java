package com.pdf.demo.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger / OpenAPI 3 configuration.
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private String port;

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Spring Boot PDF Service API")
                        .version("1.0.0")
                        .description("""
                                **Enterprise PDF Service** – 10 operations via REST using iText 7:

                                | # | Operation | Endpoint |
                                |---|---|---|
                                | 1 | Generate invoice PDF | `POST /api/v1/pdf/generate` |
                                | 2 | Parse PDF & extract text | `POST /api/v1/pdf/parse` |
                                | 3 | Merge multiple PDFs | `POST /api/v1/pdf/merge` |
                                | 4 | Split PDF into pages | `POST /api/v1/pdf/split` |
                                | 5 | Add text watermark | `POST /api/v1/pdf/watermark` |
                                | 6 | Encrypt / password-protect | `POST /api/v1/pdf/encrypt` |
                                | 7 | Convert pages to images | `POST /api/v1/pdf/convert-to-image` |
                                | 8 | Fill AcroForm fields | `POST /api/v1/pdf/fill-form` |
                                | 9 | Add digital signature | `POST /api/v1/pdf/sign` |
                                | 10 | Compress PDF | `POST /api/v1/pdf/compress` |
                                """)
                        .contact(new Contact().name("PDF Service Team").email("dev@pdfservice.com"))
                        .license(new License().name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(new Server()
                        .url("http://localhost:" + port)
                        .description("Local Development Server")));
    }
}
