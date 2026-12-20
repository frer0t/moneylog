package dev.frerot.moneylog.service;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import dev.frerot.moneylog.dto.ChatMessageDto;
import dev.frerot.moneylog.dto.ChatReplyDto;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface AiService extends Remote {

    ChatReplyDto chat(String token, List<ChatMessageDto> conversation)
            throws RemoteException, UnauthorizedAccessException, ValidationException;
}
