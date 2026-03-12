package com.rnd.searchSystem.service;

import com.rnd.searchSystem.domain.Project;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    public byte[] exportProjectsToExcel(List<Project> projects) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("RND_Projects");

            // Header
            String[] headers = {
                    "Year",
                    "MinistryName",
                    "AgencyName",
                    "ProjectName",
                    "SubProjectName",
                    "FieldMainOrSub",
                    "ProgramType",
                    "Keywords",
                    "Summary",
                    "OriginalURL"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }

            int rowIdx = 1;
            for (Project p : projects) {
                Row row = sheet.createRow(rowIdx++);
                int col = 0;
                row.createCell(col++).setCellValue(p.getYear() != null ? p.getYear() : 0);
                row.createCell(col++).setCellValue(p.getMinistry() != null ? p.getMinistry().getName() : "");
                row.createCell(col++).setCellValue(p.getAgency() != null ? p.getAgency().getName() : "");
                row.createCell(col++).setCellValue(p.getProjectName() != null ? p.getProjectName() : "");
                row.createCell(col++).setCellValue(p.getSubprojectName() != null ? p.getSubprojectName() : "");
                row.createCell(col++).setCellValue(p.getField() != null ? p.getField().getName() : "");
                row.createCell(col++).setCellValue(p.getProgramType() != null ? p.getProgramType().getName() : "");
                row.createCell(col++).setCellValue(p.getKeywords() != null ? p.getKeywords() : "");
                row.createCell(col++).setCellValue(p.getSummary() != null ? p.getSummary() : "");
                row.createCell(col).setCellValue(p.getOriginalUrl() != null ? p.getOriginalUrl() : "");
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to export Excel", e);
        }
    }

    public byte[] exportProjectToPdf(Project project) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            // 한글을 지원하는 폰트를 리소스에서 로드
            try (InputStream fontStream = getClass().getResourceAsStream("/fonts/kor-font.ttf")) {
                if (fontStream == null) {
                    throw new IllegalStateException("Korean font resource not found: /fonts/kor-font.ttf");
                }
                PDFont font = PDType0Font.load(document, fontStream, true);

                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    float margin = 40;
                    float y = page.getMediaBox().getHeight() - margin;

                    y = writeLine(contentStream, font, "R&D Project Detail", margin, y, 14);
                    y -= 10;

                    y = writeLine(contentStream, font, "Project Code: " + nullToEmpty(project.getProjectCode()), margin, y, 10);
                    y = writeLine(contentStream, font, "Year: " + (project.getYear() != null ? project.getYear() : ""), margin, y, 10);
                    y = writeLine(contentStream, font, "Project Name: " + nullToEmpty(project.getProjectName()), margin, y, 10);
                    y = writeLine(contentStream, font, "Subproject Name: " + nullToEmpty(project.getSubprojectName()), margin, y, 10);
                    y = writeLine(contentStream, font, "Ministry: " + (project.getMinistry() != null ? project.getMinistry().getName() : ""), margin, y, 10);
                    y = writeLine(contentStream, font, "Agency: " + (project.getAgency() != null ? project.getAgency().getName() : ""), margin, y, 10);
                    y = writeLine(contentStream, font, "Field: " + (project.getField() != null ? project.getField().getName() : ""), margin, y, 10);
                    y = writeLine(contentStream, font, "Program Type: " + (project.getProgramType() != null ? project.getProgramType().getName() : ""), margin, y, 10);
                    y = writeLine(contentStream, font, "Keywords: " + nullToEmpty(project.getKeywords()), margin, y, 10);
                    y = writeLine(contentStream, font, "Original URL: " + nullToEmpty(project.getOriginalUrl()), margin, y, 10);

                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
                    String created = project.getCreatedAt() != null ? project.getCreatedAt().format(fmt) : "";
                    String updated = project.getUpdatedAt() != null ? project.getUpdatedAt().format(fmt) : "";
                    y = writeLine(contentStream, font, "Created At: " + created, margin, y, 10);
                    y = writeLine(contentStream, font, "Updated At: " + updated, margin, y, 10);

                    y -= 10;
                    y = writeMultiline(contentStream, font, "Summary: " + nullToEmpty(project.getSummary()), margin, y, 10, 80);
                }
            }

            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to export PDF", e);
        }
    }

    private float writeLine(PDPageContentStream cs, PDFont font, String text, float x, float y, int fontSize) throws IOException {
        cs.beginText();
        cs.setFont(font, fontSize);
        cs.newLineAtOffset(x, y);
        cs.showText(text != null ? text : "");
        cs.endText();
        return y - (fontSize + 4);
    }

    private float writeMultiline(PDPageContentStream cs, PDFont font, String text, float x, float y, int fontSize, int maxCharsPerLine) throws IOException {
        if (text == null) {
            return y;
        }
        String remaining = text;
        while (!remaining.isEmpty()) {
            int len = Math.min(maxCharsPerLine, remaining.length());
            String line = remaining.substring(0, len);
            remaining = remaining.substring(len);
            y = writeLine(cs, font, line, x, y, fontSize);
            if (y < 40) {
                break;
            }
        }
        return y;
    }

    private String nullToEmpty(String v) {
        return v != null ? v : "";
    }
}

