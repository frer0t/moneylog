package dev.frerot.moneylog.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.hibernate.Session;

import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.util.HibernateUtil;

public class ReportDao {

    public List<Object[]> monthlyTotals(Long userId, int year) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select extract(month from t.date), t.type, coalesce(sum(t.amount), 0), count(t) "
                    + "from Transaction t where t.account.owner.id = :userId "
                    + "and t.date >= :start and t.date < :end "
                    + "group by extract(month from t.date), t.type", Object[].class)
                    .setParameter("userId", userId)
                    .setParameter("start", LocalDate.of(year, 1, 1))
                    .setParameter("end", LocalDate.of(year + 1, 1, 1))
                    .getResultList();
        }
    }

    public List<Object[]> categoryTotals(Long userId, LocalDate from, LocalDate to, TransactionType type) {
        StringBuilder hql = new StringBuilder(
                "select c.id, c.name, c.icon, c.type, coalesce(sum(t.amount), 0), count(t) "
                + "from Transaction t join t.category c where t.account.owner.id = :userId ");
        if (from != null) {
            hql.append("and t.date >= :from ");
        }
        if (to != null) {
            hql.append("and t.date <= :to ");
        }
        if (type != null) {
            hql.append("and t.type = :type ");
        }
        hql.append("group by c.id, c.name, c.icon, c.type order by sum(t.amount) desc");
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var query = session.createQuery(hql.toString(), Object[].class).setParameter("userId", userId);
            if (from != null) {
                query.setParameter("from", from);
            }
            if (to != null) {
                query.setParameter("to", to);
            }
            if (type != null) {
                query.setParameter("type", type);
            }
            return query.getResultList();
        }
    }

    public List<Object[]> accountCounts() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select a.owner.id, count(a) from Account a group by a.owner.id",
                    Object[].class).getResultList();
        }
    }

    public List<Object[]> transactionTotals() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select t.account.owner.id, count(t), "
                    + "coalesce(sum(case when t.type = :income then t.amount else 0 end), 0), "
                    + "coalesce(sum(case when t.type = :expense then t.amount else 0 end), 0) "
                    + "from Transaction t group by t.account.owner.id", Object[].class)
                    .setParameter("income", TransactionType.income)
                    .setParameter("expense", TransactionType.expense)
                    .getResultList();
        }
    }

    public static BigDecimal decimal(Object value) {
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(String.valueOf(value));
    }

    public static long number(Object value) {
        return ((Number) value).longValue();
    }
}
