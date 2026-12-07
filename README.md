# SheetFlow PDF — Excel to PDF Converter (Java Full-Stack)

A production-quality, full-stack **Excel to PDF Converter** built with **Java 21**, **Spring Boot 3**, **Apache POI**, **LibreOffice Headless**, **Apache PDFBox**, **MySQL**, and a **React + Vite + Tailwind CSS** SaaS frontend.

---

## Key Features

- **Real Spreadsheet Rendering**: Uses **LibreOffice Headless (`soffice --headless`)** to preserve cell borders, fonts, background fills, alignment, merged cells, tables, charts, column widths, row heights, print areas, and page breaks.
- **Supported Input Formats**: `.xlsx`, `.xls`, `.xlsm` (macro-safe, macros stripped/disabled), and `.csv`.
- **Granular Worksheet Control**:
  - Single-sheet, multi-sheet, or entire workbook conversion.
  - Export only selected worksheets (unselected sheets are excluded from PDF output).
  - Generate a **Combined PDF** or **Individual Sheet PDFs** (packaged as a ZIP bundle with per-sheet preview and download).
- **Full PDF Page Customization**:
  - **Orientation**: Portrait, Landscape.
  - **Paper Size**: A4, A3, A5, Letter, Legal.
  - **Margins**: Normal, Narrow, Wide, Custom (inches).
  - **Scaling**: Fit all columns on one page, Fit entire worksheet on one page, Actual size (100%), Custom scaling (10%–400%).
  - **Print Options**: Gridlines, row & column headings, repeat header rows (`1:1`), and custom page ranges (`1-3, 5`).
- **PDF Verification & Preview**: Uses **Apache PDFBox** to validate every generated PDF, extract exact page counts, slice page ranges, and serve inline browser previews.
- **Security & Concurrency**:
  - UUID-based file storage (never trusts original filenames as paths) with strict path traversal checks.
  - Isolated per-conversion LibreOffice user profiles (`-env:UserInstallation`) and semaphore concurrency limiting for safe parallel conversions.
  - Process execution timeouts and automatic temporary workspace cleanup.
- **Conversion History**: Persists uploaded files and conversion records in **MySQL** with search, re-preview, re-download, and deletion (including disk cleanup).

---

## Project Structure

```text
excel-to-pdf/
├── backend/
│   ├── src/main/java/com/excelpdf/
│   │   ├── controller/     # REST endpoints (files, conversions, health)
│   │   ├── service/        # Upload, POI inspection, conversion, PDFBox, history
│   │   ├── repository/     # Spring Data JPA repositories
│   │   ├── entity/         # UploadedFile & Conversion MySQL entities
│   │   ├── dto/            # Request/response records & DTOs
│   │   ├── config/         # Properties, Spring Security, CORS
│   │   ├── exception/      # Custom exceptions & GlobalExceptionHandler
│   │   ├── util/           # FileSecurityUtils, PageRangeParser
│   │   ├── converter/      # LibreOfficeDetector, LibreOfficeRunner, WorkbookPreprocessor, CsvToExcelConverter
│   │   └── ExcelPdfApplication.java
│   ├── src/main/resources/application.properties
│   ├── src/test/           # Unit & integration tests (actual LibreOffice + PDFBox)
│   ├── mvnw / mvnw.cmd     # Maven Wrapper
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/     # Navbar, Footer, DropzoneUpload, StatusBadge
│   │   ├── pages/          # LandingPage, DashboardPage, CustomizePage, ResultsPage, HistoryPage
│   │   ├── services/       # Axios API client & formatters
│   │   ├── hooks/          # useConversion hook
│   │   ├── layouts/        # MainLayout
│   │   ├── context/        # AppContext (theme & workflow state)
│   │   ├── App.jsx
│   │   └── main.jsx
│   └── package.json
├── .env.example
├── .gitignore
└── README.md
```

---

## Prerequisites

1. **Java 21+** (JDK 21 or newer)
2. **Node.js 18+ & npm**
3. **MySQL 8.x**
4. **LibreOffice** (required for actual Excel-to-PDF rendering)

---

## Installing LibreOffice (Cross-Platform)

The backend automatically detects `soffice` on Windows, Linux, and macOS. You can also explicitly set `LIBREOFFICE_PATH` in your environment.

### Windows 10 / Windows 11
Install using `winget` or download from [libreoffice.org](https://www.libreoffice.org/download/download-libreoffice/):
```powershell
winget install --id TheDocumentFoundation.LibreOffice --accept-package-agreements --accept-source-agreements
```
Default auto-detected path: `C:\Program Files\LibreOffice\program\soffice.exe`

### Linux (Ubuntu / Debian)
```bash
sudo apt-get update
sudo apt-get install -y libreoffice libreoffice-calc fonts-liberation
```
For RHEL / Fedora:
```bash
sudo dnf install -y libreoffice-calc libreoffice-headless
```
Default auto-detected path: `/usr/bin/soffice`

### macOS
Install using Homebrew or download from [libreoffice.org](https://www.libreoffice.org/download/download-libreoffice/):
```bash
brew install --cask libreoffice
```
Default auto-detected path: `/Applications/LibreOffice.app/Contents/MacOS/soffice`

---

## Database Setup (MySQL)

Ensure MySQL Server is running on `localhost:3306`. The JDBC URL in `application.properties` includes `createDatabaseIfNotExist=true`, so `excel_to_pdf` is created automatically on startup when using a privileged MySQL user, or you can create it manually:

```sql
CREATE DATABASE IF NOT EXISTS excel_to_pdf
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Configure database credentials via environment variables (see `.env.example`):

```powershell
# PowerShell example
$env:DB_HOST="localhost"
$env:DB_PORT="3306"
$env:DB_NAME="excel_to_pdf"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_password"
```

---

## Running Locally

### 1. Start the Spring Boot Backend
```powershell
cd excel-to-pdf/backend
./mvnw.cmd spring-boot:run
```
(On Linux/macOS, run `./mvnw spring-boot:run`.)

The backend starts on `http://localhost:8080`. Verify health at:
`GET http://localhost:8080/api/health`

### 2. Start the React Frontend
```powershell
cd excel-to-pdf/frontend
npm install
npm run dev
```
Open `http://localhost:5173` in your browser. Vite proxies `/api/*` requests directly to `http://localhost:8080`.

---

## Running Tests

```powershell
cd excel-to-pdf/backend
./mvnw.cmd test
```

The test suite covers:
- `.xlsx`, `.xls`, `.csv`, invalid file, and empty workbook uploads
- Worksheet inspection metadata
- Real LibreOffice headless conversions (single sheet isolation, multi-sheet combined PDF, individual sheet ZIP/previews, legacy `.xls`, `.csv`, large 2,000-row workbooks, concurrent conversions) verified with Apache PDFBox
- PDF preview, download, and conversion history CRUD + disk cleanup
- Missing LibreOffice (`503`) and conversion process timeout (`504`) error handling

---

## REST API Reference

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/files/upload` | Upload `.xlsx`, `.xls`, `.xlsm`, or `.csv` file (`multipart/form-data`, key `file`) |
| `GET` | `/api/files/{fileId}/workbook` | Inspect workbook metadata & worksheet list |
| `POST` | `/api/conversions/{fileId}/convert` | Convert selected worksheets with PDF customization options |
| `GET` | `/api/conversions/{conversionId}` | Fetch conversion details and status |
| `GET` | `/api/conversions/{conversionId}/preview` | Stream generated PDF inline (`?sheetIndex=N` for individual sheet PDFs) |
| `GET` | `/api/conversions/{conversionId}/download` | Download generated PDF or ZIP bundle (`?sheetIndex=N` for single sheet) |
| `GET` | `/api/conversions/history` | List all past conversions ordered by newest first |
| `DELETE` | `/api/conversions/history/{conversionId}` | Delete a conversion history record and its stored output files |
| `GET` | `/api/health` | Check API, MySQL connectivity, and LibreOffice availability |
