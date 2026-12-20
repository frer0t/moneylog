package dev.frerot.moneylog.controller;

import java.util.List;

import dev.frerot.moneylog.dto.ChatMessageDto;
import dev.frerot.moneylog.dto.ChatReplyDto;
import dev.frerot.moneylog.dto.TransactionDraftDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;

public class AssistantController {

    public ChatReplyDto send(List<ChatMessageDto> conversation) throws Exception {
        return ServerConnection.ai().chat(Session.token(), conversation);
    }

    /** Saves a proposed transaction through the normal transaction service, with all of its checks. */
    public TransactionDto add(TransactionDraftDto draft, boolean force) throws Exception {
        TransactionDto transaction = new TransactionDto(null, draft.amount(), draft.type(), draft.date(),
                draft.description(), draft.accountId(), null, draft.categoryId(), null, draft.tags());
        return ServerConnection.transactions().create(Session.token(), transaction, force);
    }
}
