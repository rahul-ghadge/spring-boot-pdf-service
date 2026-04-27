# 📄 Spring Boot PDF Service

Enterprise-grade PDF microservice built with **Spring Boot 3.4.5**, **iText 7**, **Apache PDFBox**, and **H2 in-memory database**. Exposes 10 fully-documented REST APIs for every common PDF operation.

---

## ✨ Features

| # | Operation | Endpoint |
|---|---|---|
| 1 | **Generate** invoice PDF from JSON data | `POST /api/v1/pdf/generate` |
| 2 | **Parse** PDF – extract text per page | `POST /api/v1/pdf/parse` |
| 3 | **Merge** multiple PDFs into one | `POST /api/v1/pdf/merge` |
| 4 | **Split** PDF by page range / individual pages | `POST /api/v1/pdf/split` |
| 5 | **Watermark** every page with text stamp | `POST /api/v1/pdf/watermark` |
| 6 | **Encrypt** / password-protect (AES-256) | `POST /api/v1/pdf/encrypt` |
| 7 | **Convert** pages to PNG / JPEG images | `POST /api/v1/pdf/convert-to-image` |
| 8 | **Fill** AcroForm fields programmatically | `POST /api/v1/pdf/fill-form` |
| 9 | **Sign** with digital signature (CMS/PKCS#7) | `POST /api/v1/pdf/sign` |
| 10 | **Compress** to reduce file size | `POST /api/v1/pdf/compress` |

Every operation also exposes a corresponding `GET /{operation}/{recordId}/download` endpoint to download the resulting file.

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.4.5 |
| PDF Library | iText 8.0.5 (kernel, layout, forms, sign) |
| PDF Parsing / Images | Apache PDFBox 3.0.3 |
| Database | H2 in-memory (auto-configured) |
| ORM | Spring Data JPA / Hibernate |
| Validation | Jakarta Bean Validation |
| API Docs | Springdoc OpenAPI 2 / Swagger UI |
| Build | Maven 3.9+ |
| Java | Java 21 (LTS) |
| Security | BouncyCastle (digital signatures) |

---

## 📁 Project Structure

```
spring-boot-pdf-service/
├── src/
│   ├── main/
│   │   ├── java/com/pdf/demo/
│   │   │   ├── SpringBootPdfServiceApplication.java  ← Entry point
│   │   │   ├── config/
│   │   │   │   ├── OpenApiConfig.java               ← Swagger UI
│   │   │   │   ├── PdfStorageConfig.java            ← Output directory init
│   │   │   │   └── DataInitializer.java             ← Seeds 2 sample invoices
│   │   │   ├── constants/
│   │   │   │   └── PdfConstants.java
│   │   │   ├── controller/
│   │   │   │   └── PdfController.java               ← All 10 REST operations
│   │   │   ├── dto/
│   │   │   │   ├── request/   ← InvoiceRequest, WatermarkRequest, EncryptRequest …
│   │   │   │   └── response/  ← PdfOperationResponse, ParsedPdfResponse, ApiErrorResponse
│   │   │   ├── exception/
│   │   │   │   ├── PdfProcessingException.java
│   │   │   │   ├── ResourceNotFoundException.java
│   │   │   │   └── GlobalExceptionHandler.java      ← Centralised error handling
│   │   │   ├── model/
│   │   │   │   ├── PdfRecord.java                   ← Audit log entity (H2)
│   │   │   │   ├── InvoiceData.java                 ← Invoice entity (H2)
│   │   │   │   └── InvoiceLineItem.java
│   │   │   ├── repository/
│   │   │   │   ├── PdfRecordRepository.java
│   │   │   │   └── InvoiceRepository.java
│   │   │   ├── service/
│   │   │   │   ├── PdfService.java                  ← Interface (all 10 ops)
│   │   │   │   └── impl/PdfServiceImpl.java         ← Full iText 7 implementation
│   │   │   └── util/
│   │   │       └── SelfSignedCertGenerator.java     ← Runtime X.509 cert for signing
│   │   └── resources/
│   │       ├── application.properties
│   │       └── templates/invoice.html               ← Thymeleaf reference template
│   └── test/
│       ├── java/com/pdf/demo/
│       │   ├── SpringBootPdfServiceApplicationTests.java
│       │   ├── controller/PdfControllerTest.java    ← @WebMvcTest (13 tests)
│       │   └── service/PdfServiceImplTest.java      ← @MockitoExtension (10 tests)
│       └── resources/application-test.properties
├── .gitignore
├── Dockerfile
├── docker-compose.yml
├── pom.xml
└── README.md
```

---

## ⚙️ Prerequisites

| Tool | Version |
|---|---|
| Java | 21+ |
| Maven | 3.9+ |
| Docker (optional) | 24+ |

> **No external database required.** H2 runs in-memory and is auto-configured on startup.

---

## 🚀 Quick Start

### Run locally

```bash
# 1. Clone
git clone https://github.com/rahul-ghadge/spring-boot-pdf-service.git
cd spring-boot-pdf-service

# 2. Build
mvn clean install -DskipTests

# 3. Run
mvn spring-boot:run
```

### Run with Docker

```bash
docker-compose up --build
```

### Run tests

```bash
mvn test
```

---

## 🌐 API Reference

Once running:

| URL | Description |
|---|---|
| http://localhost:8080/swagger-ui.html | Interactive Swagger UI |
| http://localhost:8080/api-docs | Raw OpenAPI JSON |
| http://localhost:8080/h2-console | H2 in-memory DB console (JDBC URL: `jdbc:h2:mem:pdf_service_db`) |
| http://localhost:8080/actuator/health | Health check |

---

### 1. Generate Invoice PDF

```bash
curl -X POST http://localhost:8080/api/v1/pdf/generate \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceNumber": "INV-2025-099",
    "customerName":  "Global Corp",
    "customerEmail": "billing@globalcorp.com",
    "customerAddress": "1 Enterprise Way, New York, NY",
    "companyName":   "PDF Services Ltd",
    "issueDate":     "2025-05-01",
    "dueDate":       "2025-05-31",
    "taxPercent":    18,
    "currency":      "USD",
    "notes":         "Net 30 payment terms.",
    "lineItems": [
      { "description": "Software License", "quantity": 2, "unitPrice": 1500.00 },
      { "description": "Support Package",  "quantity": 1, "unitPrice":  800.00 }
    ]
  }'
```

**Download:**

```bash
curl -O -J http://localhost:8080/api/v1/pdf/generate/1/download
```

---

### 2. Parse PDF (Text Extraction)

```bash
curl -X POST http://localhost:8080/api/v1/pdf/parse \
  -F "file=@/path/to/document.pdf"
```

---

### 3. Merge PDFs

```bash
curl -X POST http://localhost:8080/api/v1/pdf/merge \
  -F "files=@/path/to/doc1.pdf" \
  -F "files=@/path/to/doc2.pdf" \
  -F "files=@/path/to/doc3.pdf"
```

---

### 4. Split PDF

```bash
# Extract pages 2–5
curl -X POST http://localhost:8080/api/v1/pdf/split \
  -F "file=@/path/to/document.pdf" \
  -F "startPage=2" \
  -F "endPage=5"

# Split every page into individual PDFs (returns ZIP)
curl -X POST http://localhost:8080/api/v1/pdf/split \
  -F "file=@/path/to/document.pdf" \
  -F "splitEachPage=true"
```

---

### 5. Add Watermark

```bash
curl -X POST http://localhost:8080/api/v1/pdf/watermark \
  -F "file=@/path/to/document.pdf" \
  -F "watermarkText=DRAFT" \
  -F "opacity=0.3" \
  -F "fontSize=60" \
  -F "rotation=45" \
  -F "colorHex=FF0000"
```

---

### 6. Encrypt PDF (AES-256)

```bash
curl -X POST http://localhost:8080/api/v1/pdf/encrypt \
  -F "file=@/path/to/document.pdf" \
  -F "userPassword=open123" \
  -F "ownerPassword=admin456" \
  -F "allowPrinting=true" \
  -F "allowCopying=false"
```

---

### 7. Convert to Images

```bash
# Convert page 1 to PNG
curl -X POST http://localhost:8080/api/v1/pdf/convert-to-image \
  -F "file=@/path/to/document.pdf" \
  -F "format=PNG" \
  -F "dpi=150" \
  -F "pageNumber=1"

# Convert ALL pages to JPEG – returns ZIP
curl -X POST http://localhost:8080/api/v1/pdf/convert-to-image \
  -F "file=@/path/to/document.pdf" \
  -F "format=JPEG" \
  -F "dpi=200" \
  -F "pageNumber=0"
```

---

### 8. Fill AcroForm

```bash
curl -X POST http://localhost:8080/api/v1/pdf/fill-form \
  -F "file=@/path/to/form.pdf" \
  -F 'request={"fields":{"firstName":"John","lastName":"Doe","email":"john@doe.com"},"flatten":true};type=application/json'
```

---

### 9. Digital Signature

```bash
curl -X POST http://localhost:8080/api/v1/pdf/sign \
  -F "file=@/path/to/document.pdf"
```

> Uses a self-signed RSA-2048 / SHA-256 certificate generated at runtime (demo only).  
> For production, replace `SelfSignedCertGenerator` with a CA-signed PKCS#12 KeyStore.

---

### 10. Compress PDF

```bash
curl -X POST http://localhost:8080/api/v1/pdf/compress \
  -F "file=@/path/to/document.pdf" \
  -F "imageQuality=0.7" \
  -F "removeMetadata=true"
```

---

### Audit Records

```bash
# All records
curl http://localhost:8080/api/v1/pdf/records

# Filter by operation
curl "http://localhost:8080/api/v1/pdf/records?operationType=MERGE"

# By ID
curl http://localhost:8080/api/v1/pdf/records/1
```

---

## 🗃️ H2 Database Schema

| Table | Purpose |
|---|---|
| `pdf_records` | Audit log — every PDF operation, status, output path, metadata |
| `invoices` | Invoice entities (source data for PDF generation) |
| `invoice_line_items` | Line items belonging to each invoice |

Access H2 console at http://localhost:8080/h2-console  
JDBC URL: `jdbc:h2:mem:pdf_service_db` · Username: `sa` · Password: *(empty)*

---

## 📝 License

Apache 2.0 — see [LICENSE](LICENSE).
