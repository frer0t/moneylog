package dev.frerot.moneylog.service;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import dev.frerot.moneylog.dto.CategoryTotalDto;
import dev.frerot.moneylog.dto.MonthSummaryDto;
import dev.frerot.moneylog.dto.UserActivityDto;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface ReportService extends Remote {

    List<MonthSummaryDto> monthlySummary(String token, int year)
            throws RemoteException, UnauthorizedAccessException, ValidationException;

    List<CategoryTotalDto> categoryTotals(String token, LocalDate from, LocalDate to, TransactionType type)
            throws RemoteException, UnauthorizedAccessException, ValidationException;

    List<UserActivityDto> userActivity(String token) throws RemoteException, UnauthorizedAccessException;
}
