package dev.frerot.moneylog.report;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

import dev.frerot.moneylog.util.Session;

public final class PdfExporter {

    private static final Color GREEN = new Color(0x2E9178);
    private static final Color SOFT = new Color(0xE7F4F0);
    private static final Color TEXT = new Color(0x1E1E2A);
    private static final Color MUTED = new Color(0x8B8B9E);
    private static final Color STRIPE = new Color(0xF8F8FB);
    private static final Color LINE = new Color(0xEBEBF2);
    private static final Color RED = new Color(0xE5484D);

    private PdfExporter() {
    }

    public static void export(Report report, Path file) throws IOException {
        Rectangle size = report.columns().size() > 6
                ? new Rectangle(PageSize.A4.getHeight(), PageSize.A4.getWidth())
                : PageSize.A4;
        Document document = new Document(size, 36, 36, 40, 48);
        try (OutputStream out = Files.newOutputStream(file)) {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new Footer(report.title()));
            document.addTitle("Money Log - " + report.title());
            document.addAuthor(Session.displayName());
            document.addCreator("Money Log");
            document.open();
            document.add(header());
            Paragraph title = new Paragraph(report.title(), font(Font.BOLD, 18, TEXT));
            title.setSpacingBefore(18);
            document.add(title);
            Paragraph period = new Paragraph(report.period(), font(Font.NORMAL, 10, MUTED));
            period.setSpacingAfter(14);
            document.add(period);
            if (!report.highlights().isEmpty()) {
                document.add(highlights(report));
            }
            document.add(table(report));
            if (report.rows().isEmpty()) {
                Paragraph empty = new Paragraph("No records for this period.", font(Font.NORMAL, 10, MUTED));
                empty.setAlignment(Element.ALIGN_CENTER);
                empty.setSpacingBefore(16);
                document.add(empty);
            }
            document.close();
        } catch (DocumentException e) {
            throw new IOException("Could not build the PDF: " + e.getMessage(), e);
        }
    }

    private static PdfPTable header() throws IOException, DocumentException {
        PdfPTable table = new PdfPTable(new float[] { 1, 1 });
        table.setWidthPercentage(100);
        PdfPCell brand = new PdfPCell();
        brand.setBorder(Rectangle.NO_BORDER);
        PdfPTable inner = new PdfPTable(new float[] { 26, 200 });
        inner.setTotalWidth(226);
        inner.setLockedWidth(true);
        inner.setHorizontalAlignment(Element.ALIGN_LEFT);
        PdfPCell logo = new PdfPCell();
        logo.setBorder(Rectangle.NO_BORDER);
        logo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        try (InputStream in = PdfExporter.class.getResourceAsStream("/images/logo-64.png")) {
            if (in != null) {
                Image image = Image.getInstance(in.readAllBytes());
                image.scaleAbsolute(22, 22);
                logo.addElement(image);
            }
        }
        inner.addCell(logo);
        PdfPCell name = new PdfPCell(new Phrase("Money Log", font(Font.BOLD, 14, TEXT)));
        name.setBorder(Rectangle.NO_BORDER);
        name.setVerticalAlignment(Element.ALIGN_MIDDLE);
        name.setPaddingLeft(6);
        inner.addCell(name);
        brand.addElement(inner);
        table.addCell(brand);

        PdfPCell meta = new PdfPCell();
        meta.setBorder(Rectangle.NO_BORDER);
        meta.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph who = new Paragraph(Session.displayName() + " (@" + Session.username() + ")",
                font(Font.BOLD, 9, TEXT));
        who.setAlignment(Element.ALIGN_RIGHT);
        Paragraph when = new Paragraph("Generated " + ReportFormat.stamp(), font(Font.NORMAL, 9, MUTED));
        when.setAlignment(Element.ALIGN_RIGHT);
        meta.addElement(who);
        meta.addElement(when);
        table.addCell(meta);

        PdfPCell rule = new PdfPCell();
        rule.setColspan(2);
        rule.setBorder(Rectangle.BOTTOM);
        rule.setBorderColor(LINE);
        rule.setFixedHeight(8);
        table.addCell(rule);
        return table;
    }

    private static PdfPTable highlights(Report report) {
        int count = report.highlights().size();
        PdfPTable table = new PdfPTable(count);
        table.setWidthPercentage(100);
        table.setSpacingAfter(16);
        for (Report.Highlight highlight : report.highlights()) {
            PdfPCell cell = new PdfPCell();
            cell.setBackgroundColor(SOFT);
            cell.setBorderColor(Color.WHITE);
            cell.setBorderWidth(3);
            cell.setPadding(9);
            cell.addElement(new Paragraph(highlight.label(), font(Font.NORMAL, 8.5f, MUTED)));
            cell.addElement(new Paragraph(highlight.value(), font(Font.BOLD, 12, TEXT)));
            table.addCell(cell);
        }
        return table;
    }

    private static PdfPTable table(Report report) throws DocumentException {
        int width = report.columns().size();
        float[] weights = new float[width];
        for (int i = 0; i < width; i++) {
            weights[i] = report.columns().get(i).weight();
        }
        PdfPTable table = new PdfPTable(weights);
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        for (Report.Column column : report.columns()) {
            PdfPCell cell = new PdfPCell(new Phrase(column.name(), font(Font.BOLD, 9, Color.WHITE)));
            cell.setBackgroundColor(GREEN);
            cell.setBorder(Rectangle.NO_BORDER);
            cell.setPadding(7);
            cell.setHorizontalAlignment(column.numeric() ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            table.addCell(cell);
        }
        for (int r = 0; r < report.rows().size(); r++) {
            addRow(table, report, report.rows().get(r), r % 2 == 1 ? STRIPE : Color.WHITE, false);
        }
        if (report.totals() != null) {
            addRow(table, report, report.totals(), SOFT, true);
        }
        return table;
    }

    private static void addRow(PdfPTable table, Report report, Object[] values, Color background, boolean total) {
        for (int c = 0; c < report.columns().size(); c++) {
            Report.Column column = report.columns().get(c);
            Object value = values[c];
            boolean negative = value instanceof BigDecimal decimal && decimal.signum() < 0
                    && column.kind() == Report.Kind.SIGNED_MONEY;
            Color color = negative ? RED : column.kind() == Report.Kind.SIGNED_MONEY && value != null ? GREEN : TEXT;
            PdfPCell cell = new PdfPCell(new Phrase(ReportFormat.display(value, column.kind()),
                    font(total ? Font.BOLD : Font.NORMAL, 9, color)));
            cell.setBackgroundColor(background);
            cell.setBorder(Rectangle.BOTTOM);
            cell.setBorderColor(LINE);
            cell.setPadding(6);
            cell.setHorizontalAlignment(column.numeric() ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            table.addCell(cell);
        }
    }

    private static Font font(int style, float size, Color color) {
        return new Font(Font.HELVETICA, size, style, color);
    }

    private static final class Footer extends PdfPageEventHelper {

        private final String title;

        Footer(String title) {
            this.title = title;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            Font small = font(Font.NORMAL, 8, MUTED);
            float y = document.bottom() - 22;
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                    new Phrase("Money Log  |  " + title, small), document.left(), y, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("Page " + writer.getPageNumber(), small), document.right(), y, 0);
        }
    }
}
