package dev.frerot.moneylog.dao;

import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

import dev.frerot.moneylog.model.Category;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.util.HibernateUtil;

public class CategoryDao {

    public Category save(Category category) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.persist(category);
                tx.commit();
                return category;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Category update(Category category) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                Category merged = session.merge(category);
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
                Category category = session.find(Category.class, id);
                if (category != null) {
                    session.remove(category);
                }
                tx.commit();
                return category != null;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Optional<Category> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return Optional.ofNullable(session.find(Category.class, id));
        }
    }

    public List<Category> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Category c order by c.type, c.name", Category.class)
                    .getResultList();
        }
    }

    public Optional<Category> findByName(String name) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Category c where lower(c.name) = lower(:name)", Category.class)
                    .setParameter("name", name)
                    .uniqueResultOptional();
        }
    }

    public List<Category> findByType(CategoryType type) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Category c where c.type = :type order by c.name", Category.class)
                    .setParameter("type", type)
                    .getResultList();
        }
    }

    public long countTransactions(Long categoryId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select count(t) from Transaction t where t.category.id = :categoryId", Long.class)
                    .setParameter("categoryId", categoryId)
                    .getSingleResult();
        }
    }

    public long countBudgets(Long categoryId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select count(b) from Budget b where b.category.id = :categoryId", Long.class)
                    .setParameter("categoryId", categoryId)
                    .getSingleResult();
        }
    }
}
