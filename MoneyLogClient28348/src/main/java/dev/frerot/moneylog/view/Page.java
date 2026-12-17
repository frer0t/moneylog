package dev.frerot.moneylog.view;

public enum Page {

    DASHBOARD("Dashboard", false),
    ACCOUNTS("Accounts", false),
    TRANSACTIONS("Transactions", false),
    BUDGETS("Budgets", false),
    CATEGORIES("Categories", false),
    REPORTS("Reports", false),
    USERS("Users", true),
    PROFILE("Profile", false);

    private final String label;
    private final boolean adminOnly;

    Page(String label, boolean adminOnly) {
        this.label = label;
        this.adminOnly = adminOnly;
    }

    public String label() {
        return label;
    }

    public boolean adminOnly() {
        return adminOnly;
    }
}
