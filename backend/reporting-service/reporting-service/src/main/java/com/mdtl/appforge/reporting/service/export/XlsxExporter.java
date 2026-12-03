package com.mdtl.appforge.reporting.service.export;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Streaming XLSX (Apache POI SXSSF). Every cell is written as a string cell, so nothing is ever evaluated as a formula.
 */
@Component
public class XlsxExporter {

    private static final int MAX_CELL = 32_767;

    public byte[] export(TableView table) {
        try (SXSSFWorkbook wb = new SXSSFWorkbook(200); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String name = table.title() == null || table.title().isBlank() ? "Report" : table.title();
            SXSSFSheet sheet = wb.createSheet(WorkbookUtil.createSafeSheetName(name));
            sheet.trackAllColumnsForAutoSizing();

            Font bold = wb.createFont();
            bold.setBold(true);
            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFont(bold);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle boldStyle = wb.createCellStyle();
            boldStyle.setFont(bold);

            int r = 0;
            Row header = sheet.createRow(r++);
            for (int c = 0; c < table.header().size(); c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(clip(table.header().get(c)));
                cell.setCellStyle(headerStyle);
            }
            for (TableView.Row row : table.rows()) {
                Row xr = sheet.createRow(r++);
                for (int c = 0; c < row.cells().size(); c++) {
                    Cell cell = xr.createCell(c);
                    cell.setCellValue(clip(row.cells().get(c)));
                    if (row.kind() != TableView.Kind.DATA) {
                        cell.setCellStyle(boldStyle);
                    }
                }
            }
            sheet.createFreezePane(0, 1);
            for (int c = 0; c < table.header().size(); c++) {
                sheet.autoSizeColumn(c);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("XLSX export failed", e);
        }
    }

    private static String clip(String v) {
        if (v == null) {
            return "";
        }
        return v.length() > MAX_CELL ? v.substring(0, MAX_CELL) : v;
    }
}
