package com.mdtl.appforge.reporting.service.export;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

/** Simple landscape A4 PDF table (OpenPDF) with a repeating header row. */
@Component
public class PdfExporter {

    public byte[] export(TableView table) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 24, 24, 24, 24);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8);
            Font boldCell = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);

            Paragraph title = new Paragraph(table.title() == null ? "Report" : table.title(), titleFont);
            title.setSpacingAfter(8);
            doc.add(title);

            int cols = Math.max(table.header().size(), 1);
            PdfPTable t = new PdfPTable(cols);
            t.setWidthPercentage(100);
            t.setHeaderRows(1);
            for (int c = 0; c < cols; c++) {
                String h = c < table.header().size() ? table.header().get(c) : "";
                PdfPCell cell = new PdfPCell(new Phrase(h, headFont));
                cell.setBackgroundColor(new Color(230, 230, 230));
                t.addCell(cell);
            }
            for (TableView.Row row : table.rows()) {
                Font f = row.kind() == TableView.Kind.DATA ? cellFont : boldCell;
                for (int c = 0; c < cols; c++) {
                    String v = c < row.cells().size() ? row.cells().get(c) : "";
                    PdfPCell cell = new PdfPCell(new Phrase(v == null ? "" : v, f));
                    if (row.kind() == TableView.Kind.GROUP) {
                        cell.setBackgroundColor(new Color(245, 245, 245));
                    }
                    t.addCell(cell);
                }
            }
            if (table.header().isEmpty() && table.rows().isEmpty()) {
                t.addCell(new PdfPCell(new Phrase("No data", cellFont)));
            }
            doc.add(t);
        } catch (DocumentException e) {
            throw new IllegalStateException("PDF export failed", e);
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
        return out.toByteArray();
    }
}
