package dev.frerot.moneylog.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

import dev.frerot.moneylog.model.Tag;
import dev.frerot.moneylog.model.Transaction;
import dev.frerot.moneylog.model.TransactionType;
import dev.frerot.moneylog.util.HibernateUtil;

public class TransactionDao {

    private static final String FETCH_ALL =
            "select distinct t from Transaction t "
            + "join fetch t.account a "
            + "join fetch t.category "
            + "left join fetch t.tags ";

    public Transaction save(Transaction transaction) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.persist(transaction);
                tx.commit();
                return transaction;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Transaction update(Transaction transaction) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                Transaction merged = session.merge(transaction);
                tx.commit();
                return merged;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public boolean delete(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                Transaction transaction = session.find(Transaction.class, id);
                if (transaction != null) {
                    session.remove(transaction);
                }
                tx.commit();
                return transaction != null;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Optional<Transaction> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(FETCH_ALL + "join fetch a.owner where t.id = :id", Transaction.class)
                    .setParameter("id", id)
                    .uniqueResultOptional();
        }
    }

    public List<Transaction> findByUser(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    FETCH_ALL + "where a.owner.id = :userId order by t.date desc, t.id desc", Transaction.class)
                    .setParameter("userId", userId)
                    .getResultList();
        }
    }

    public List<Transaction> search(Long userId, LocalDate from, LocalDate to,
            Long accountId, Long categoryId, Long tagId) {
        StringBuilder hql = new StringBuilder(FETCH_ALL).append("where a.owner.id = :userId ");
        if (from != null) {
            hql.append("and t.date >= :from ");
        }
        if (to != null) {
            hql.append("and t.date <= :to ");
        }
        if (accountId != null) {
            hql.append("and a.id = :accountId ");
        }
        if (categoryId != null) {
            hql.append("and t.category.id = :categoryId ");
        }
        if (tagId != null) {
            hql.append("and :tag member of t.tags ");
        }
        hql.append("order by t.date desc, t.id desc");

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var query = session.createQuery(hql.toString(), Transaction.class)
                    .setParameter("userId", userId);
            if (from != null) {
                query.setParameter("from", from);
            }
            if (to != null) {
                query.setParameter("to", to);
            }
            if (accountId != null) {
                query.setParameter("accountId", accountId);
            }
            if (categoryId != null) {
                query.setParameter("categoryId", categoryId);
            }
            if (tagId != null) {
                query.setParameter("tag", session.getReference(Tag.class, tagId));
            }
            return query.getResultList();
        }
    }

    public BigDecimal sumExpenses(Long userId, Long categoryId, int month, int year) {
        LocalDate start = LocalDate.of(year, month, 1);
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select coalesce(sum(t.amount), 0) from Transaction t "
                    + "where t.account.owner.id = :userId and t.category.id = :categoryId "
                    + "and t.type = :type and t.date >= :start and t.date < :end", BigDecimal.class)
                    .setParameter("userId", userId)
                    .setParameter("categoryId", categoryId)
                    .setParameter("type", TransactionType.expense)
                    .setParameter("start", start)
                    .setParameter("end", start.plusMonths(1))
                    .getSingleResult();
        }
    }
}
