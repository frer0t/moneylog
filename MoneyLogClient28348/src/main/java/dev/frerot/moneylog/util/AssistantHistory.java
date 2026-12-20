package dev.frerot.moneylog.util;

import java.util.ArrayList;
import java.util.List;

import dev.frerot.moneylog.dto.ChatMessageDto;
import dev.frerot.moneylog.dto.ChatReplyDto;
import dev.frerot.moneylog.dto.TransactionDraftDto;

/**
 * The assistant conversation for the logged-in user. It lives outside the windows so it survives switching pages,
 * and it is cleared on logout.
 */
public final class AssistantHistory {

    public enum CardState {
        PENDING, ADDED, DISCARDED
    }

    public static final class Entry {
        private final boolean fromUser;
        private final String text;
        private final ChatReplyDto reply;
        private CardState cardState = CardState.PENDING;

        private Entry(boolean fromUser, String text, ChatReplyDto reply) {
            this.fromUser = fromUser;
            this.text = text;
            this.reply = reply;
        }

        public boolean fromUser() {
            return fromUser;
        }

        public String text() {
            return text;
        }

        /** The assistant's reply, or null for the user's own messages. */
        public ChatReplyDto reply() {
            return reply;
        }

        public boolean hasCard() {
            return reply != null && reply.proposal() != null;
        }

        public CardState cardState() {
            return cardState;
        }

        public void setCardState(CardState state) {
            this.cardState = state;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static boolean open;

    private AssistantHistory() {
    }

    public static synchronized List<Entry> entries() {
        return List.copyOf(ENTRIES);
    }

    public static synchronized Entry addUser(String text) {
        Entry entry = new Entry(true, text, null);
        ENTRIES.add(entry);
        return entry;
    }

    public static synchronized Entry addAssistant(ChatReplyDto reply) {
        Entry entry = new Entry(false, reply.text(), reply);
        ENTRIES.add(entry);
        return entry;
    }

    public static synchronized boolean isOpen() {
        return open;
    }

    public static synchronized void setOpen(boolean value) {
        open = value;
    }

    public static synchronized void clear() {
        ENTRIES.clear();
        open = false;
    }

    /** The conversation as sent to the server, including what happened to each transaction card. */
    public static synchronized List<ChatMessageDto> conversation() {
        List<ChatMessageDto> messages = new ArrayList<>();
        for (Entry e : ENTRIES) {
            if (e.fromUser) {
                messages.add(ChatMessageDto.user(e.text));
                continue;
            }
            String text = e.text;
            if (e.hasCard()) {
                TransactionDraftDto d = e.reply.proposal();
                String state = switch (e.cardState) {
                    case PENDING -> "shown, not saved yet";
                    case ADDED -> "the user clicked Add, it is saved";
                    case DISCARDED -> "the user discarded it, nothing was saved";
                };
                text += "\n[Transaction card: " + d.type() + " " + d.amount().toPlainString() + " RWF, "
                        + (d.description() == null ? "" : d.description() + ", ") + e.reply.categoryName() + ", "
                        + e.reply.accountName() + ", " + d.date() + ". Status: " + state + ".]";
            }
            messages.add(ChatMessageDto.assistant(text));
        }
        return messages;
    }
}
