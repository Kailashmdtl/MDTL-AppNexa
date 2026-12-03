package com.mdtl.appforge.reporting.service;

import com.mdtl.appforge.reporting.client.QueryResult;
import com.mdtl.appforge.reporting.constants.AggregateFunction;
import com.mdtl.appforge.reporting.constants.ColumnFormat;
import com.mdtl.appforge.reporting.dto.request.*;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;
import com.mdtl.appforge.reporting.service.export.CsvExporter;
import com.mdtl.appforge.reporting.service.export.PdfExporter;
import com.mdtl.appforge.reporting.service.export.TableView;
import com.mdtl.appforge.reporting.service.export.XlsxExporter;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class ExportersTest {

    @Test
    void csvEscapesPerRfc4180() {
        assertThat(CsvExporter.escape("plain")).isEqualTo("plain");
        assertThat(CsvExporter.escape("a,b")).isEqualTo("\"a,b\"");
        assertThat(CsvExporter.escape("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(CsvExporter.escape("line1\nline2")).isEqualTo("\"line1\nline2\"");
        assertThat(CsvExporter.escape(null)).isEmpty();
    }

    @Test
    void csvGuardsAgainstFormulaInjection() {
        assertThat(CsvExporter.escape("=SUM(A1:A2)")).isEqualTo("'=SUM(A1:A2)");
        assertThat(CsvExporter.escape("+1+cmd|' /C calc'!A0")).startsWith("'+");
        assertThat(CsvExporter.escape("-2+3")).isEqualTo("'-2+3");
        assertThat(CsvExporter.escape("@SUM(1)")).isEqualTo("'@SUM(1)");
        assertThat(CsvExporter.escape("=HYPERLINK(\"x\",\"y\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\",\"\"y\"\")\"");
        assertThat(CsvExporter.escape("-1,234.50")).isEqualTo("\"-1,234.50\"");
        assertThat(CsvExporter.escape("a=b")).isEqualTo("a=b");
    }

    @Test
    void csvDocumentHasBomHeaderRowsAndCrlf() {
        String csv = new String(new CsvExporter().export(TableView.of(sample())), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿Region,Amount\r\n");
        assertThat(csv).contains("'=evil(),");
        assertThat(csv).contains("Total,");
        assertThat(csv).endsWith("\r\n");
    }

    @Test
    void xlsxIsAValidWorkbook() throws Exception {
        byte[] bytes = new XlsxExporter().export(TableView.of(sample()));
        assertThat(bytes).isNotEmpty();
        assertThat(bytes[0]).isEqualTo((byte) 'P');
        assertThat(bytes[1]).isEqualTo((byte) 'K');
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet s = wb.getSheetAt(0);
            assertThat(s.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Region");
            assertThat(s.getRow(1).getCell(0).getStringCellValue()).isEqualTo("=evil()");
            assertThat(s.getLastRowNum()).isEqualTo(4);
        }
    }

    @Test
    void pdfIsNonEmptyPdf() {
        byte[] bytes = new PdfExporter().export(TableView.of(sample()));
        assertThat(bytes.length).isGreaterThan(500);
        assertThat(new String(bytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(new String(bytes, StandardCharsets.ISO_8859_1).trim()).endsWith("%%EOF");
    }

    @Test
    void groupedTableHasGroupAndSubtotalRows() {
        ReportDefinition def = new ReportDefinition(
                List.of(new ColumnConfig("region", "Region", null, true, 0),
                        new ColumnConfig("amount", "Amount", ColumnFormat.NUMBER, true, 1)),
                null, null, new GroupingConfig(List.of("region"),
                List.of(new AggregateConfig("amount", AggregateFunction.SUM, null))));
        ReportRunResponse run = new ReportEngine().run(1L, "G", def, data());
        TableView t = TableView.of(run);
        assertThat(t.rows()).extracting(TableView.Row::kind).containsExactly(
                TableView.Kind.GROUP, TableView.Kind.DATA, TableView.Kind.SUBTOTAL,
                TableView.Kind.GROUP, TableView.Kind.DATA, TableView.Kind.DATA, TableView.Kind.SUBTOTAL,
                TableView.Kind.TOTAL);
        assertThat(t.rows().get(7).cells()).containsExactly("Total", "35");
    }

    private static QueryResult data() {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(new LinkedHashMap<>(Map.of("region", "=evil()", "amount", 5)));
        rows.add(new LinkedHashMap<>(Map.of("region", "North", "amount", 10)));
        rows.add(new LinkedHashMap<>(Map.of("region", "North", "amount", 20)));
        return new QueryResult(List.of("region", "amount"), rows, 1);
    }

    private static ReportRunResponse sample() {
        ReportDefinition def = new ReportDefinition(
                List.of(new ColumnConfig("region", "Region", null, true, 0),
                        new ColumnConfig("amount", "Amount", ColumnFormat.CURRENCY, true, 1)),
                null, null, new GroupingConfig(null,
                List.of(new AggregateConfig("amount", AggregateFunction.SUM, null))));
        return new ReportEngine().run(1L, "Sales report", def, data());
    }
}
