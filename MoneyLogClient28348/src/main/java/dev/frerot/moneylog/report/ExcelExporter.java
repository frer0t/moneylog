package dev.frerot.moneylog.report;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import dev.frerot.moneylog.util.Session;

public final class ExcelExporter {

    private static final byte[] GREEN = { (byte) 0x2E, (byte) 0x91, (byte) 0x78 };
    private static final byte[] SOFT = { (byte) 0xE7, (byte) 0xF4, (byte) 0xF0 };

    private ExcelExporter() {
    }

    public static void export(Report report, Path file) throws IOException {
        try (XSSFWorkbook book = new XSSFWorkbook(); OutputStream out = Files.newOutputStream(file)) {
            Sheet sheet = book.createSheet(safeName(report.title()));
            int width = report.columns().size();

            Font titleFont = book.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            CellStyle title = book.createCellStyle();
            title.setFont(titleFont);
            Font mutedFont = book.createFont();
            mutedFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            CellStyle muted = book.createCellStyle();
            muted.setFont(mutedFont);

            Font headerFont = book.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            XSSFCellStyle header = book.createCellStyle();
            header.setFont(headerFont);
            header.setFillForegroundColor(new XSSFColor(GREEN, null));
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String money = "#,##0.00;[Red]-#,##0.00";
            CellStyle text = bordered(book.createCellStyle());
            CellStyle number = bordered(book.createCellStyle());
            number.setDataFormat(book.createDataFormat().getFormat(money));
            CellStyle count = bordered(book.createCellStyle());
            count.setDataFormat(book.createDataFormat().getFormat("#,##0"));
            CellStyle percent = bordered(book.createCellStyle());
            percent.setDataFormat(book.createDataFormat().getFormat("0.0%"));
            Font boldFont = book.createFont();
            boldFont.setBold(true);
            XSSFCellStyle totalText = book.createCellStyle();
            totalText.setFont(boldFont);
            totalText.setFillForegroundColor(new XSSFColor(SOFT, null));
            totalText.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            XSSFCellStyle totalNumber = book.createCellStyle();
            totalNumber.cloneStyleFrom(totalText);
            totalNumber.setDataFormat(book.createDataFormat().getFormat(money));
            XSSFCellStyle totalPercent = book.createCellStyle();
            totalPercent.cloneStyleFrom(totalText);
            totalPercent.setDataFormat(book.createDataFormat().getFormat("0.0%"));

            int r = 0;
            cell(sheet.createRow(r++), 0, "Money Log - " + report.title(), title);
            cell(sheet.createRow(r++), 0, report.period() + "  |  " + Session.displayName() + "  |  Generated "
                    + ReportFormat.stamp(), muted);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, Math.max(0, width - 1)));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, Math.max(0, width - 1)));
            r++;
            for (Report.Highlight highlight : report.highlights()) {
                Row row = sheet.createRow(r++);
                cell(row, 0, highlight.label(), muted);
                cell(row, 1, highlight.value(), totalText);
            }
            if (!report.highlights().isEmpty()) {
                r++;
            }

            Row head = sheet.createRow(r++);
            for (int c = 0; c < width; c++) {
                Report.Column column = report.columns().get(c);
                cell(head, c, column.name(), header);
            }
            int firstData = r;
            for (Object[] values : report.rows()) {
                Row row = sheet.createRow(r++);
                for (int c = 0; c < width; c++) {
                    Report.Kind kind = report.columns().get(c).kind();
                    write(row, c, values[c], kind, kind == Report.Kind.NUMBER ? count
                            : kind == Report.Kind.PERCENT ? percent
                                    : report.columns().get(c).numeric() ? number : text);
                }
            }
            if (report.totals() != null) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < width; c++) {
                    Report.Kind kind = report.columns().get(c).kind();
                    write(row, c, report.totals()[c], kind, kind == Report.Kind.PERCENT ? totalPercent
                            : report.columns().get(c).numeric() && kind != Report.Kind.NUMBER ? totalNumber : totalText);
                }
            }
            sheet.createFreezePane(0, firstData);
            for (int c = 0; c < width; c++) {
                sheet.autoSizeColumn(c);
                sheet.setColumnWidth(c, Math.min(255 * 60, sheet.getColumnWidth(c) + 768));
            }
            book.write(out);
        }
    }

    private static CellStyle bordered(CellStyle style) {
        style.setBorderBottom(BorderStyle.HAIR);
        style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        return style;
    }

    private static void write(Row row, int column, Object value, Report.Kind kind, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        if (value == null) {
            return;
        }
        if (kind == Report.Kind.PERCENT && value instanceof Number n) {
            cell.setCellValue(n.doubleValue() / 100);
        } else if (value instanceof BigDecimal decimal) {
            cell.setCellValue(decimal.doubleValue());
        } else if (value instanceof Number n && kind != Report.Kind.TEXT) {
            cell.setCellValue(n.doubleValue());
        } else {
            cell.setCellValue(ReportFormat.display(value, kind));
        }
    }

    private static Cell cell(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
        return cell;
    }

    private static String safeName(String name) {
        String cleaned = name.replaceAll("[\\\\/?*\\[\\]:]", " ");
        return cleaned.length() > 31 ? cleaned.substring(0, 31) : cleaned;
    }
}
