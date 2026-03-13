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

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.function.Function;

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

    /** 선택 목록을 테이블 형태의 PDF로 출력 (엑셀 다운로드와 동일하게 체크된 항목만) */
    public byte[] exportProjectsToPdf(List<Project> projects) {
        if (projects == null || projects.isEmpty()) {
            throw new IllegalArgumentException("Export list is empty");
        }
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream();
             InputStream fontStream = getClass().getResourceAsStream("/fonts/kor-font.ttf")) {

            if (fontStream == null) {
                throw new IllegalStateException("Korean font resource not found: /fonts/kor-font.ttf");
            }
            PDFont font = PDType0Font.load(document, fontStream, true);

            float margin = 40;
            float rowHeight = 16;
            float fontSize = 9;
            int rowsPerPage = 28;

            String[] headers = { "연도", "사업명", "부처", "전담기관", "분야", "사업유형" };
            float[] colWidths = { 36, 180, 85, 85, 70, 70 };
            Function<Project, String[]> row = p -> new String[] {
                    p.getYear() != null ? String.valueOf(p.getYear()) : "",
                    truncate(nullToEmpty(p.getProjectName()), 22),
                    truncate(p.getMinistry() != null ? p.getMinistry().getName() : "", 10),
                    truncate(p.getAgency() != null ? p.getAgency().getName() : "", 10),
                    truncate(p.getField() != null ? p.getField().getName() : "", 8),
                    truncate(p.getProgramType() != null ? p.getProgramType().getName() : "", 8)
            };

            int rowIndex = 0;
            float y = PDRectangle.A4.getHeight() - margin;
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(document, page);

            for (int i = 0; i < projects.size(); i++) {
                if (rowIndex == 0) {
                    y = PDRectangle.A4.getHeight() - margin;
                    drawListTableHeader(cs, font, margin, y, colWidths, headers, rowHeight, fontSize);
                    y -= rowHeight;
                }
                Project p = projects.get(i);
                drawListTableRow(cs, font, margin, y, colWidths, row.apply(p), rowHeight, fontSize);
                y -= rowHeight;
                rowIndex++;

                if (rowIndex >= rowsPerPage && i < projects.size() - 1) {
                    cs.close();
                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    cs = new PDPageContentStream(document, page);
                    rowIndex = 0;
                }
            }
            cs.close();

            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to export list PDF", e);
        }
    }

    private String truncate(String s, int maxChars) {
        if (s == null) return "";
        if (s.length() <= maxChars) return s;
        return s.substring(0, maxChars - 1) + "…";
    }

    private void drawListTableHeader(PDPageContentStream cs, PDFont font, float margin, float y, float[] colWidths, String[] headers, float rowHeight, float fontSize) throws IOException {
        float x = margin;
        cs.setNonStrokingColor(new Color(0.976f, 0.98f, 0.984f));
        cs.addRect(margin, y - rowHeight, colWidths[0] + colWidths[1] + colWidths[2] + colWidths[3] + colWidths[4] + colWidths[5], rowHeight);
        cs.fill();
        cs.setNonStrokingColor(new Color(75, 83, 99));
        for (int i = 0; i < headers.length; i++) {
            drawTextAt(cs, font, headers[i], x + 4, y - fontSize - 4, (int) fontSize);
            x += colWidths[i];
        }
    }

    private void drawListTableRow(PDPageContentStream cs, PDFont font, float margin, float y, float[] colWidths, String[] cells, float rowHeight, float fontSize) throws IOException {
        cs.setNonStrokingColor(Color.BLACK);
        float x = margin;
        for (int i = 0; i < cells.length; i++) {
            drawTextAt(cs, font, cells[i] != null ? cells[i] : "", x + 4, y - fontSize - 4, (int) fontSize);
            x += colWidths[i];
        }
    }

    public byte[] exportProjectToPdf(Project project) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDRectangle mediaBox = page.getMediaBox();
            float pageWidth = mediaBox.getWidth();
            float pageHeight = mediaBox.getHeight();

            try (InputStream fontStream = getClass().getResourceAsStream("/fonts/kor-font.ttf")) {
                if (fontStream == null) {
                    throw new IllegalStateException("Korean font resource not found: /fonts/kor-font.ttf");
                }
                PDFont font = PDType0Font.load(document, fontStream, true);

                try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                    float margin = 45;
                    float contentWidth = pageWidth - margin * 2;
                    float y = pageHeight - margin;

                    // 상단 헤더: 사업명 텍스트는 고정, 회색 박스만 위로 2mm
                    String title = formatProjectTitle(
                            nullToEmpty(project.getProjectName()),
                            nullToEmpty(project.getSubprojectName())
                    );
                    if (title.isEmpty()) title = "사업명";
                    float headerHeight = 32;
                    float headerTextY = y - 10;
                    float boxUpPt = 72f / 25.4f * 3f; // 3mm — 박스만 위로
                    cs.setNonStrokingColor(new Color(0.976f, 0.98f, 0.984f)); // #f9fafb
                    cs.addRect(0, headerTextY - 20 + boxUpPt, pageWidth, headerHeight);
                    cs.fill();
                    cs.setNonStrokingColor(new Color(75, 83, 99)); // #4b5563
                    drawTextAt(cs, font, title, margin, headerTextY, 12);
                    y = headerTextY - 36;

                    float labelWidth = 70;
                    // 정의 목록: 행마다 고정 높이 → 선이 항상 셀 하단에 맞음
                    y = drawDetailRow(cs, font, margin, y, labelWidth, contentWidth, "연도", project.getYear() != null ? String.valueOf(project.getYear()) : "-");
                    y = drawDetailRow(cs, font, margin, y, labelWidth, contentWidth, "부처", project.getMinistry() != null ? project.getMinistry().getName() : "-");
                    y = drawDetailRow(cs, font, margin, y, labelWidth, contentWidth, "전담기관", project.getAgency() != null ? project.getAgency().getName() : "-");
                    y = drawDetailRow(cs, font, margin, y, labelWidth, contentWidth, "연구분야", project.getField() != null ? project.getField().getName() : "-");
                    y = drawDetailRow(cs, font, margin, y, labelWidth, contentWidth, "사업유형", project.getProgramType() != null ? project.getProgramType().getName() : "-");
                    y = drawDetailRow(cs, font, margin, y, labelWidth, contentWidth, "키워드", nullToEmpty(project.getKeywords()).isEmpty() ? "-" : nullToEmpty(project.getKeywords()));

                    String summaryText = nullToEmpty(project.getSummary());
                    y = drawDetailRowMultiline(cs, font, margin, y, labelWidth, contentWidth, "요약", summaryText.isEmpty() ? "-" : summaryText);

                    y = drawDetailRow(cs, font, margin, y, labelWidth, contentWidth, "원문 링크", nullToEmpty(project.getOriginalUrl()).isEmpty() ? "-" : nullToEmpty(project.getOriginalUrl()));
                }
            }

            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to export PDF", e);
        }
    }

    private String formatProjectTitle(String main, String sub) {
        if (sub != null && !sub.isEmpty()) return main + " - " + sub;
        return main != null ? main : "";
    }

    // 상세 목록 행: 고정 행 높이로 선·글자 위치 일치
    private static final float ROW_FONT_SIZE = 10;
    private static final float FIXED_ROW_HEIGHT = 22f;      // 한 줄 행 높이 (pt)
    private static final float TEXT_OFFSET_FROM_ROW_TOP = 14f; // 행 상단에서 텍스트 baseline까지
    private static final float LINE_WIDTH = 0.5f;
    private static final float LINE_GRAY = 0.95f;
    private static final float VALUE_LINE_HEIGHT = 14f;     // 요약 여러 줄 시 줄 간격
    private static final float GAP_LAST_TEXT_TO_LINE = 8f;  // 마지막 글자~구분선 (일반 행과 동일)
    private static final int MAX_CHARS_PER_LINE = 52;

    /** 상세 화면 dl 한 행: 고정 높이 셀 — 텍스트는 위쪽, 구분선은 셀 하단에 고정 */
    private float drawDetailRow(PDPageContentStream cs, PDFont font, float margin, float rowTop, float labelWidth, float contentWidth, String label, String value) throws IOException {
        float baselineY = rowTop - TEXT_OFFSET_FROM_ROW_TOP;
        cs.setNonStrokingColor(new Color(75, 83, 99));
        drawTextAt(cs, font, label, margin, baselineY, ROW_FONT_SIZE);
        cs.setNonStrokingColor(Color.BLACK);
        String safeValue = value != null ? value : "-";
        if (safeValue.length() > MAX_CHARS_PER_LINE) safeValue = safeValue.substring(0, MAX_CHARS_PER_LINE - 3) + "...";
        drawTextAt(cs, font, safeValue, margin + labelWidth, baselineY, ROW_FONT_SIZE);

        float lineY = rowTop - FIXED_ROW_HEIGHT;
        drawHorizontalLine(cs, margin, margin + contentWidth, lineY, LINE_GRAY);
        return lineY;
    }

    /** 요약 등 여러 줄: 라벨과 첫 줄을 같은 baseline에 맞춤, 이어서 추가 줄 */
    private float drawDetailRowMultiline(PDPageContentStream cs, PDFont font, float margin, float rowTop, float labelWidth, float contentWidth, String label, String value) throws IOException {
        float baselineY = rowTop - TEXT_OFFSET_FROM_ROW_TOP;
        cs.setNonStrokingColor(new Color(75, 83, 99));
        drawTextAt(cs, font, label, margin, baselineY, ROW_FONT_SIZE);
        cs.setNonStrokingColor(Color.BLACK);
        // 요약 내용 첫 줄: 라벨 '요약'과 같은 높이(같은 baseline)
        float valueY = baselineY;
        float lastY = valueY;
        if (value != null && !value.isEmpty()) {
            String remaining = value;
            while (!remaining.isEmpty()) {
                int len = Math.min(MAX_CHARS_PER_LINE, remaining.length());
                String line = remaining.substring(0, len);
                remaining = remaining.substring(len);
                drawTextAt(cs, font, line, margin + labelWidth, valueY, ROW_FONT_SIZE);
                lastY = valueY;
                valueY -= VALUE_LINE_HEIGHT;
                if (valueY < 50) break;
            }
        } else {
            drawTextAt(cs, font, "-", margin + labelWidth, valueY, ROW_FONT_SIZE);
        }
        float lineY = lastY - GAP_LAST_TEXT_TO_LINE;
        drawHorizontalLine(cs, margin, margin + contentWidth, lineY, LINE_GRAY);
        return lineY;
    }

    private void drawHorizontalLine(PDPageContentStream cs, float x1, float x2, float y, float gray) throws IOException {
        cs.setStrokingColor(gray, gray, gray);
        cs.setLineWidth(LINE_WIDTH);
        cs.moveTo(x1, y);
        cs.lineTo(x2, y);
        cs.stroke();
    }

    private void drawTextAt(PDPageContentStream cs, PDFont font, String text, float x, float baselineY, float fontSize) throws IOException {
        cs.beginText();
        cs.setFont(font, fontSize);
        cs.newLineAtOffset(x, baselineY);
        if (text != null && !text.isEmpty()) cs.showText(text);
        cs.endText();
    }

    private String nullToEmpty(String v) {
        return v != null ? v : "";
    }
}

