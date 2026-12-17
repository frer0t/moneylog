package dev.frerot.moneylog.view;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

public enum Page {

    DASHBOARD("Dashboard", RemixiconAL.DASHBOARD_LINE, false),
    ACCOUNTS("Accounts", RemixiconMZ.WALLET_3_LINE, false),
    TRANSACTIONS("Transactions", RemixiconAL.ARROW_LEFT_RIGHT_LINE, false),
    BUDGETS("Budgets", RemixiconMZ.PIE_CHART_LINE, false),
    CATEGORIES("Categories", RemixiconMZ.PRICE_TAG_3_LINE, false),
    REPORTS("Reports", RemixiconAL.FILE_CHART_LINE, false),
    USERS("Users", RemixiconAL.GROUP_LINE, true),
    PROFILE("Profile", RemixiconMZ.USER_LINE, false);

    private final String label;
    private final Ikon icon;
    private final boolean adminOnly;

    Page(String label, Ikon icon, boolean adminOnly) {
        this.label = label;
        this.icon = icon;
        this.adminOnly = adminOnly;
    }

    public Ikon icon() {
        return icon;
    }

    public String label() {
        return label;
    }

    public boolean adminOnly() {
        return adminOnly;
    }
}
