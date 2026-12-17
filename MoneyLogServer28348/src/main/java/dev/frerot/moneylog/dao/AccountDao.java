package dev.frerot.moneylog.dao;

import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

import dev.frerot.moneylog.model.Account;
import dev.frerot.moneylog.util.HibernateUtil;

public class AccountDao {

    public Account save(Account account) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.persist(account);
                tx.commit();
                return account;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Account update(Account account) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                Account merged = session.merge(account);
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
                Account account = session.find(Account.class, id);
                if (account != null) {
                    session.remove(account);
                }
                tx.commit();
                return account != null;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Optional<Account> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Account a join fetch a.owner where a.id = :id", Account.class)
                    .setParameter("id", id)
                    .uniqueResultOptional();
        }
    }

    public List<Account> findByOwner(Long ownerId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Account a where a.owner.id = :ownerId order by a.name", Account.class)
                    .setParameter("ownerId", ownerId)
                    .getResultList();
        }
    }

    public Optional<Account> findByOwnerAndName(Long ownerId, String name) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "from Account a where a.owner.id = :ownerId and lower(a.name) = lower(:name)", Account.class)
                    .setParameter("ownerId", ownerId)
                    .setParameter("name", name)
                    .uniqueResultOptional();
        }
    }

    public long countTransactions(Long accountId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select count(t) from Transaction t where t.account.id = :accountId", Long.class)
                    .setParameter("accountId", accountId)
                    .getSingleResult();
        }
    }
}
