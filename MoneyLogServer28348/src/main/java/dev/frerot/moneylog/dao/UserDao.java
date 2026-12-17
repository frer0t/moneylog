package dev.frerot.moneylog.dao;

import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

import dev.frerot.moneylog.model.User;
import dev.frerot.moneylog.util.HibernateUtil;

public class UserDao {

    public User save(User user) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.persist(user);
                tx.commit();
                return user;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public User update(User user) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                User merged = session.merge(user);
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
                User user = session.find(User.class, id);
                if (user != null) {
                    session.remove(user);
                }
                tx.commit();
                return user != null;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Optional<User> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from User u left join fetch u.profile where u.id = :id", User.class)
                    .setParameter("id", id)
                    .uniqueResultOptional();
        }
    }

    public List<User> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from User u left join fetch u.profile order by u.username", User.class)
                    .getResultList();
        }
    }

    public Optional<User> findByUsername(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "from User u left join fetch u.profile where lower(u.username) = lower(:username)", User.class)
                    .setParameter("username", username)
                    .uniqueResultOptional();
        }
    }

    public Optional<User> findByEmail(String email) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "from User u left join fetch u.profile where lower(u.email) = lower(:email)", User.class)
                    .setParameter("email", email)
                    .uniqueResultOptional();
        }
    }

    public boolean existsByUsername(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select count(u) from User u where lower(u.username) = lower(:username)", Long.class)
                    .setParameter("username", username)
                    .getSingleResult() > 0;
        }
    }

    public boolean existsByEmail(String email) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "select count(u) from User u where lower(u.email) = lower(:email)", Long.class)
                    .setParameter("email", email)
                    .getSingleResult() > 0;
        }
    }
}
