package dev.frerot.moneylog.report;

import java.util.List;

public record Report(
        String title,
        String period,
        List<Column> columns,
        List<Object[]> rows,
        Object[] totals,
        List<Highlight> highlights) {

    public enum Kind {
        TEXT, MONEY, SIGNED_MONEY, NUMBER, PERCENT, DATE
    }

    public record Column(String name, Kind kind, float weight) {

        public boolean numeric() {
            return kind != Kind.TEXT && kind != Kind.DATE;
        }
    }

    public record Highlight(String label, String value) {
    }
}
