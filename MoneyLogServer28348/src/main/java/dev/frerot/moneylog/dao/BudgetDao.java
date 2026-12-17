package dev.frerot.moneylog.dao;

import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

import dev.frerot.moneylog.model.Budget;
import dev.frerot.moneylog.util.HibernateUtil;

public class BudgetDao {

    public Budget save(Budget budget) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.persist(budget);
                tx.commit();
                return budget;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Budget update(Budget budget) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                Budget merged = session.merge(budget);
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
                Budget budget = session.find(Budget.class, id);
                if (budget != null) {
                    session.remove(budget);
                }
                tx.commit();
                return budget != null;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Optional<Budget> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "from Budget b join fetch b.category join fetch b.user where b.id = :id", Budget.class)
                    .setParameter("id", id)
                    .uniqueResultOptional();
        }
    }

    public List<Budget> findByUser(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "from Budget b join fetch b.category where b.user.id = :userId "
                    + "order by b.year desc, b.month desc, b.category.name", Budget.class)
                    .setParameter("userId", userId)
                    .getResultList();
        }
    }

    public Optional<Budget> findByUserCategoryMonth(Long userId, Long categoryId, int month, int year) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "from Budget b join fetch b.category where b.user.id = :userId "
                    + "and b.category.id = :categoryId and b.month = :month and b.year = :year", Budget.class)
                    .setParameter("userId", userId)
                    .setParameter("categoryId", categoryId)
                    .setParameter("month", month)
                    .setParameter("year", year)
                    .uniqueResultOptional();
        }
    }
}
