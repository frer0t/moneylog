package dev.frerot.moneylog.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.hibernate.Session;

import jakarta.persistence.LockModeType;

import dev.frerot.moneylog.model.Account;
import dev.frerot.moneylog.model.Category;
import dev.frerot.moneylog.model.Tag;
import dev.frerot.moneylog.model.Transaction;
import dev.frerot.moneylog.enums.TransactionType;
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
                Account account = session.find(Account.class, transaction.getAccount().getId(),
                        LockModeType.PESSIMISTIC_WRITE);
                account.setBalance(account.getBalance().add(signedAmount(transaction)));
                transaction.setAccount(account);
                transaction.setCategory(session.find(Category.class, transaction.getCategory().getId()));
                transaction.setTags(loadTags(session, transaction.getTags()));
                session.persist(transaction);
                tx.commit();
                return transaction;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Transaction update(Transaction changes) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                Transaction existing = session.find(Transaction.class, changes.getId());
                Account oldAccount = session.find(Account.class, existing.getAccount().getId(),
                        LockModeType.PESSIMISTIC_WRITE);
                oldAccount.setBalance(oldAccount.getBalance().subtract(signedAmount(existing)));
                Account newAccount = session.find(Account.class, changes.getAccount().getId(),
                        LockModeType.PESSIMISTIC_WRITE);
                newAccount.setBalance(newAccount.getBalance().add(signedAmount(changes)));

                existing.setAmount(changes.getAmount());
                existing.setType(changes.getType());
                existing.setDate(changes.getDate());
                existing.setDescription(changes.getDescription());
                existing.setAccount(newAccount);
                existing.setCategory(session.find(Category.class, changes.getCategory().getId()));
                existing.getTags().clear();
                existing.getTags().addAll(loadTags(session, changes.getTags()));
                tx.commit();
                return existing;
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
                    Account account = session.find(Account.class, transaction.getAccount().getId(),
                            LockModeType.PESSIMISTIC_WRITE);
                    account.setBalance(account.getBalance().subtract(signedAmount(transaction)));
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

    public static BigDecimal signedAmount(Transaction transaction) {
        return transaction.getType() == TransactionType.income
                ? transaction.getAmount()
                : transaction.getAmount().negate();
    }

    private static Set<Tag> loadTags(Session session, Set<Tag> tags) {
        Set<Tag> loaded = new HashSet<>();
        for (Tag tag : tags) {
            loaded.add(session.find(Tag.class, tag.getId()));
        }
        return loaded;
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
