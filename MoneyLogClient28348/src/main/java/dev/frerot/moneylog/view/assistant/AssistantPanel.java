package dev.frerot.moneylog.view.assistant;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.controller.AssistantController;
import dev.frerot.moneylog.dto.ChatReplyDto;
import dev.frerot.moneylog.dto.TransactionDraftDto;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.BudgetExceededException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.util.AssistantHistory;
import dev.frerot.moneylog.util.AssistantHistory.CardState;
import dev.frerot.moneylog.util.AssistantHistory.Entry;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.ScrollablePanel;
import dev.frerot.moneylog.view.component.Ui;

/**
 * The Money Log assistant: a chat sidebar that floats over every page. It answers questions about the user's own
 * data and prepares transactions as cards the user confirms with Add.
 */
public class AssistantPanel extends JPanel {

    public static final int CARD_WIDTH = 400;
    public static final int SHADOW = 14;
    private static final int RADIUS = 24;
    private static final int BUBBLE_WIDTH = 268;
    private static final int MAX_MESSAGE = 1000;

    private static final String[] SUGGESTIONS = {
            "How much did I spend this month?",
            "Which budgets am I over?",
            "Compare my food spending with last month",
            "Add 3,500 moto to town from MoMo" };

    private final AssistantController controller = new AssistantController();
    private final Runnable onClose;
    private final Runnable onDataChanged;
    private final ScrollablePanel messages = new ScrollablePanel(null);
    private final JScrollPane scroll;
    private final JTextField input = Ui.textField("Ask a question or add a transaction");
    private final JButton send = iconButton(RemixiconMZ.SEND_PLANE_2_FILL, 15, Color.WHITE,
            "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0; margin:0,0,0,0; background:#2E9178;"
                    + "hoverBackground:#28836C; pressedBackground:#237561; disabledBackground:#A9D6CA",
            "Send");
    private boolean busy;
    private String error;
    private Timer typingTimer;

    public AssistantPanel(Runnable onClose, Runnable onDataChanged) {
        super(new BorderLayout());
        this.onClose = onClose;
        this.onDataChanged = onDataChanged;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(SHADOW, SHADOW, SHADOW, SHADOW));

        messages.setLayout(new BoxLayout(messages, BoxLayout.Y_AXIS));
        messages.setOpaque(false);
        messages.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        scroll = Ui.scroll(messages);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Theme.SURFACE, Theme.BORDER, RADIUS);
        card.add(header(), BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(footer(), BorderLayout.SOUTH);
        add(card);

        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onClose.run();
            }
        });
        render();
    }

    /** The round button that opens the assistant. */
    public static JButton launcher() {
        JButton button = iconButton(RemixiconMZ.MAGIC_FILL, 22, Color.WHITE,
                "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0; margin:0,0,0,0; background:#2E9178;"
                        + "hoverBackground:#28836C; pressedBackground:#237561",
                "Money assistant");
        button.setPreferredSize(new Dimension(56, 56));
        return button;
    }

    public void focusInput() {
        SwingUtilities.invokeLater(input::requestFocusInWindow);
    }

    @Override
    protected void paintComponent(Graphics g) {
        // A soft drop shadow so the sidebar reads as floating above the page.
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (int i = SHADOW; i > 0; i--) {
            g2.setColor(new Color(30, 30, 42, 3));
            int inset = SHADOW - i;
            g2.fillRoundRect(inset, inset + 4, getWidth() - inset * 2, getHeight() - inset * 2 - 4,
                    RADIUS + i * 2, RADIUS + i * 2);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    // ---------------------------------------------------------------- layout

    private JComponent header() {
        RoundedPanel badge = new RoundedPanel(new GridBagLayout(), Theme.PRIMARY_SOFT, null, 12);
        badge.setPreferredSize(new Dimension(38, 38));
        badge.add(new JLabel(Ui.icon(RemixiconMZ.MAGIC_LINE, 18, Theme.PRIMARY)));

        JLabel title = Ui.heading("Money assistant");
        JLabel subtitle = Ui.label("Answers from your own data", Font.PLAIN, 12f, Theme.MUTED);
        JPanel titles = Ui.transparent(new GridBagLayout());
        titles.add(Ui.column(2, title, subtitle));

        JButton newChat = iconButton(RemixiconAL.CHAT_NEW_LINE, 17, Theme.MUTED, ghostStyle(), "New conversation");
        newChat.addActionListener(e -> {
            if (!busy) {
                AssistantHistory.clear();
                AssistantHistory.setOpen(true);
                error = null;
                render();
                focusInput();
            }
        });
        JButton close = iconButton(RemixiconAL.CLOSE_LINE, 18, Theme.MUTED, ghostStyle(), "Close (Esc)");
        close.addActionListener(e -> onClose.run());

        JPanel left = Ui.flow(FlowLayout.LEFT, 12, badge, titles);
        JPanel right = Ui.transparent(new GridBagLayout());
        right.add(Ui.flow(FlowLayout.RIGHT, 2, newChat, close));

        JPanel header = Ui.transparent(new BorderLayout());
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(16, 18, 14, 12)));
        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JComponent footer() {
        // FlatLaf stretches a trailing component to the field's full height, so the button sits in a holder
        // that keeps it a fixed 32 x 32 circle, centred vertically.
        Dimension size = new Dimension(32, 32);
        send.setPreferredSize(size);
        send.setMinimumSize(size);
        send.setMaximumSize(size);
        JPanel sendHolder = Ui.transparent(new GridBagLayout());
        sendHolder.setPreferredSize(new Dimension(38, 32));
        sendHolder.add(send);
        send.addActionListener(e -> submit(input.getText()));
        input.addActionListener(e -> submit(input.getText()));
        input.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_COMPONENT, sendHolder);

        JLabel note = Ui.label("AI can make mistakes. Check each card before adding.", Font.PLAIN, 11.5f,
                Theme.MUTED);
        note.setHorizontalAlignment(JLabel.CENTER);

        JPanel footer = Ui.transparent(new BorderLayout(0, 8));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 16, 14, 16)));
        footer.add(input, BorderLayout.CENTER);
        footer.add(note, BorderLayout.SOUTH);
        return footer;
    }

    private void render() {
        messages.removeAll();
        List<Entry> entries = AssistantHistory.entries();
        if (entries.isEmpty() && !busy && error == null) {
            messages.add(emptyState());
        }
        for (Entry entry : entries) {
            if (entry.fromUser()) {
                messages.add(row(bubble(escape(entry.text()), Theme.PRIMARY, Color.WHITE), true));
            } else {
                messages.add(row(bubble(format(entry.text()), Theme.BACKGROUND, Theme.TEXT), false));
                if (entry.hasCard()) {
                    messages.add(Box.createVerticalStrut(8));
                    messages.add(row(card(entry), false));
                }
            }
            messages.add(Box.createVerticalStrut(12));
        }
        if (busy) {
            messages.add(row(typing(), false));
        } else if (typingTimer != null) {
            typingTimer.stop();
            typingTimer = null;
        }
        if (error != null) {
            messages.add(row(bubble(escape(error), Theme.DANGER_SOFT, Theme.DANGER), false));
        }
        messages.revalidate();
        messages.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = scroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private JComponent emptyState() {
        RoundedPanel badge = new RoundedPanel(new GridBagLayout(), Theme.PRIMARY_SOFT, null, 16);
        badge.setPreferredSize(new Dimension(52, 52));
        badge.add(new JLabel(Ui.icon(RemixiconMZ.MAGIC_LINE, 24, Theme.PRIMARY)));
        JPanel badgeRow = Ui.flow(FlowLayout.LEFT, 0, badge);

        String name = Session.displayName() == null ? "" : Session.displayName().trim().split("\\s+")[0];
        JLabel hello = Ui.label("Hi" + (name.isEmpty() ? "" : " " + name) + ", how can I help?", Font.BOLD, 17f,
                Theme.TEXT);
        JLabel intro = Ui.muted(html("Ask about your balances, spending and budgets. Or tell me about a "
                + "transaction and I'll prepare it for you to add.", 300));

        JLabel tryLabel = Ui.label("TRY ASKING", Font.BOLD, 10.5f, Theme.MUTED);
        JPanel chips = Ui.transparent(null);
        chips.setLayout(new BoxLayout(chips, BoxLayout.Y_AXIS));
        for (String suggestion : SUGGESTIONS) {
            JButton chip = new JButton(suggestion, Ui.icon(RemixiconAL.CHAT_3_LINE, 14, Theme.PRIMARY));
            chip.setFont(Theme.font(Font.PLAIN, 13f));
            chip.setIconTextGap(9);
            chip.setHorizontalAlignment(JButton.LEFT);
            chip.putClientProperty(FlatClientProperties.STYLE,
                    "arc:12; borderWidth:1; borderColor:#E3E3EC; background:#FFFFFF; foreground:#1E1E2A;"
                            + "hoverBackground:#F4F6F5; pressedBackground:#EBEDEC; focusWidth:0; innerFocusWidth:0;"
                            + "margin:9,12,9,12");
            chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            chip.setAlignmentX(Component.LEFT_ALIGNMENT);
            chip.setMaximumSize(new Dimension(Integer.MAX_VALUE, chip.getPreferredSize().height));
            chip.addActionListener(e -> submit(suggestion));
            chips.add(chip);
            chips.add(Box.createVerticalStrut(8));
        }

        JPanel column = Ui.transparent(null);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[] { badgeRow, hello, intro, tryLabel, chips }) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        column.add(Box.createVerticalStrut(8));
        column.add(badgeRow);
        column.add(Box.createVerticalStrut(14));
        column.add(hello);
        column.add(Box.createVerticalStrut(6));
        column.add(intro);
        column.add(Box.createVerticalStrut(22));
        column.add(tryLabel);
        column.add(Box.createVerticalStrut(10));
        column.add(chips);
        return row(column, BorderLayout.CENTER);
    }

    /** A full-width row that holds its content on one side and never grows taller than it needs. */
    private static JComponent row(JComponent content, boolean right) {
        return row(content, right ? BorderLayout.EAST : BorderLayout.WEST);
    }

    private static JComponent row(JComponent content, String side) {
        JPanel row = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(content, side);
        return row;
    }

    private static JComponent bubble(String html, Color background, Color foreground) {
        RoundedPanel bubble = new RoundedPanel(new BorderLayout(), background, null, 16);
        bubble.setBorder(BorderFactory.createEmptyBorder(9, 13, 9, 13));
        JLabel label = new JLabel();
        label.setFont(Theme.font(Font.PLAIN, 13f));
        label.setForeground(foreground);
        String plain = html.replaceAll("<[^>]+>", "");
        boolean wide = html.contains("<br>") || label.getFontMetrics(label.getFont()).stringWidth(plain) > BUBBLE_WIDTH;
        label.setText(wide ? html(html, BUBBLE_WIDTH) : "<html>" + html + "</html>");
        bubble.add(label);
        return bubble;
    }

    private JComponent typing() {
        JLabel label = Ui.label("Thinking", Font.PLAIN, 13f, Theme.MUTED);
        RoundedPanel bubble = new RoundedPanel(new BorderLayout(), Theme.BACKGROUND, null, 16);
        bubble.setBorder(BorderFactory.createEmptyBorder(9, 13, 9, 13));
        bubble.add(label);
        if (typingTimer != null) {
            typingTimer.stop();
        }
        int[] dots = { 0 };
        typingTimer = new Timer(400, e -> {
            dots[0] = (dots[0] + 1) % 4;
            label.setText("Thinking" + ".".repeat(dots[0]));
        });
        typingTimer.start();
        return bubble;
    }

    // ---------------------------------------------------------------- transaction card

    private JComponent card(Entry entry) {
        ChatReplyDto reply = entry.reply();
        TransactionDraftDto d = reply.proposal();
        boolean income = d.type() == TransactionType.income;

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), Theme.SURFACE, Theme.BORDER, 16);
        card.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel top = Ui.transparent(new BorderLayout());
        top.add(Ui.pill(income ? "Income" : "Expense", income ? Theme.INCOME : Theme.EXPENSE,
                income ? Theme.INCOME_SOFT : Theme.EXPENSE_SOFT), BorderLayout.WEST);
        JPanel dateHolder = Ui.transparent(new GridBagLayout());
        dateHolder.add(Ui.label(Formats.date(d.date()), Font.PLAIN, 12.5f, Theme.MUTED));
        top.add(dateHolder, BorderLayout.EAST);

        JLabel amount = Ui.label(Formats.money(d.amount()), Font.BOLD, 20f, income ? Theme.INCOME : Theme.TEXT);
        JLabel description = Ui.label(d.description() == null ? reply.categoryName() : d.description(), Font.BOLD,
                13.5f, Theme.TEXT);
        JLabel meta = Ui.label(reply.categoryName() + "  ·  " + reply.accountName(), Font.PLAIN, 12.5f, Theme.MUTED);
        JPanel details = Ui.column(4, amount, description, meta);
        if (d.tags() != null && !d.tags().isEmpty()) {
            details = Ui.column(4, amount, description, meta,
                    Ui.label("#" + String.join("   #", d.tags()), Font.PLAIN, 12f, Theme.PRIMARY));
        }

        card.add(Ui.column(10, top, details), BorderLayout.CENTER);
        card.add(cardActions(entry), BorderLayout.SOUTH);
        JPanel holder = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(BUBBLE_WIDTH + 26, super.getPreferredSize().height);
            }
        };
        holder.setOpaque(false);
        holder.add(card);
        return holder;
    }

    private JComponent cardActions(Entry entry) {
        switch (entry.cardState()) {
            case ADDED -> {
                JLabel done = Ui.label("Added to your transactions", Font.BOLD, 12.5f, Theme.INCOME);
                done.setIcon(Ui.icon(RemixiconAL.CHECKBOX_CIRCLE_LINE, 16, Theme.INCOME));
                done.setIconTextGap(6);
                return done;
            }
            case DISCARDED -> {
                return Ui.label("Discarded", Font.PLAIN, 12.5f, Theme.MUTED);
            }
            default -> {
                JButton add = Ui.primaryButton("Add");
                JButton discard = Ui.secondaryButton("Discard");
                add.addActionListener(e -> addTransaction(entry, add, false));
                discard.addActionListener(e -> {
                    entry.setCardState(CardState.DISCARDED);
                    render();
                });
                return Ui.row(8, add, discard);
            }
        }
    }

    private void addTransaction(Entry entry, JButton source, boolean force) {
        TransactionDraftDto draft = entry.reply().proposal();
        Async.run(source, () -> controller.add(draft, force), saved -> {
            entry.setCardState(CardState.ADDED);
            error = null;
            render();
            onDataChanged.run();
        }, e -> {
            if (e instanceof BudgetExceededException && !force) {
                String message = e.getMessage().replace(" Save it anyway?", "");
                if (Dialogs.confirm(this, message + "\n\nSave it anyway?")) {
                    addTransaction(entry, source, true);
                }
                return;
            }
            Dialogs.error(this, e);
        });
    }

    // ---------------------------------------------------------------- sending

    private void submit(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty() || busy) {
            return;
        }
        if (text.length() > MAX_MESSAGE) {
            error = "Messages must be at most " + MAX_MESSAGE + " characters.";
            render();
            return;
        }
        AssistantHistory.addUser(text);
        input.setText("");
        error = null;
        setBusy(true);
        render();
        Async.run(null, () -> controller.send(AssistantHistory.conversation()), reply -> {
            AssistantHistory.addAssistant(reply);
            setBusy(false);
            render();
            focusInput();
        }, e -> {
            setBusy(false);
            if (e instanceof UnauthorizedAccessException) {
                render();
                Dialogs.error(this, e);
                return;
            }
            error = Dialogs.friendly(e);
            render();
            focusInput();
        });
    }

    private void setBusy(boolean value) {
        busy = value;
        input.setEnabled(!value);
        send.setEnabled(!value);
    }

    // ---------------------------------------------------------------- helpers

    private static JButton iconButton(Ikon ikon, int size, Color color, String style, String tooltip) {
        JButton button = new JButton(Ui.icon(ikon, size, color));
        button.setToolTipText(tooltip);
        button.putClientProperty(FlatClientProperties.STYLE, style);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusable(false);
        return button;
    }

    private static String ghostStyle() {
        return "arc:10; borderWidth:0; focusWidth:0; innerFocusWidth:0; margin:7,7,7,7; background:#FFFFFF;"
                + "hoverBackground:#F1F1F5; pressedBackground:#E8E8EF";
    }

    private static String html(String body, int width) {
        return "<html><body style='width:" + width + "px'>" + body + "</body></html>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    /** Renders the assistant's light formatting: **bold** and "- " bullets. */
    private static String format(String text) {
        StringBuilder out = new StringBuilder();
        String[] lines = text.strip().split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = escape(lines[i].strip());
            if (line.startsWith("- ") || line.startsWith("* ")) {
                line = "&nbsp;•&nbsp; " + line.substring(2);
            }
            line = line.replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>");
            out.append(line);
            if (i < lines.length - 1) {
                out.append("<br>");
            }
        }
        return out.toString();
    }
}
