package dev.frerot.moneylog.service.impl;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.frerot.moneylog.dao.ReportDao;
import dev.frerot.moneylog.dao.UserDao;
import dev.frerot.moneylog.dto.CategoryTotalDto;
import dev.frerot.moneylog.dto.MonthSummaryDto;
import dev.frerot.moneylog.dto.UserActivityDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.model.User;
import dev.frerot.moneylog.service.ReportService;
import dev.frerot.moneylog.util.SessionManager;
import dev.frerot.moneylog.util.Validator;

public class ReportServiceImpl extends UnicastRemoteObject implements ReportService {

    private static final long serialVersionUID = 1L;

    private final transient ReportDao reportDao = new ReportDao();
    private final transient UserDao userDao = new UserDao();

    public ReportServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public List<MonthSummaryDto> monthlySummary(String token, int year)
            throws UnauthorizedAccessException, ValidationException {
        SessionManager.UserSession session = SessionManager.require(token);
        int checked = Validator.year(year);
        BigDecimal[][] totals = new BigDecimal[12][2];
        long[] counts = new long[12];
        for (Object[] row : reportDao.monthlyTotals(session.userId(), checked)) {
            int month = (int) ReportDao.number(row[0]) - 1;
            int slot = row[1] == TransactionType.income ? 0 : 1;
            totals[month][slot] = ReportDao.decimal(row[2]);
            counts[month] += ReportDao.number(row[3]);
        }
        List<MonthSummaryDto> months = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            months.add(new MonthSummaryDto(checked, i + 1,
                    totals[i][0] == null ? BigDecimal.ZERO : totals[i][0],
                    totals[i][1] == null ? BigDecimal.ZERO : totals[i][1], counts[i]));
        }
        return months;
    }

    @Override
    public List<CategoryTotalDto> categoryTotals(String token, LocalDate from, LocalDate to, TransactionType type)
            throws UnauthorizedAccessException, ValidationException {
        SessionManager.UserSession session = SessionManager.require(token);
        Validator.dateRange(from, to);
        return reportDao.categoryTotals(session.userId(), from, to, type).stream()
                .map(row -> new CategoryTotalDto((Long) row[0], (String) row[1], (String) row[2],
                        (CategoryType) row[3], ReportDao.decimal(row[4]), ReportDao.number(row[5])))
                .toList();
    }

    @Override
    public List<UserActivityDto> userActivity(String token) throws UnauthorizedAccessException {
        SessionManager.requireAdmin(token);
        Map<Long, Long> accounts = new HashMap<>();
        for (Object[] row : reportDao.accountCounts()) {
            accounts.put((Long) row[0], ReportDao.number(row[1]));
        }
        Map<Long, Object[]> activity = new HashMap<>();
        for (Object[] row : reportDao.transactionTotals()) {
            activity.put((Long) row[0], row);
        }
        List<UserActivityDto> users = new ArrayList<>();
        for (User user : userDao.findAll()) {
            Object[] row = activity.get(user.getId());
            users.add(new UserActivityDto(user.getId(), user.getUsername(),
                    user.getProfile() == null ? null : user.getProfile().getFullName(), user.getEmail(),
                    user.getRole(), user.isActive(), user.getCreatedAt(), accounts.getOrDefault(user.getId(), 0L),
                    row == null ? 0 : ReportDao.number(row[1]),
                    row == null ? BigDecimal.ZERO : ReportDao.decimal(row[2]),
                    row == null ? BigDecimal.ZERO : ReportDao.decimal(row[3])));
        }
        return users;
    }
}
