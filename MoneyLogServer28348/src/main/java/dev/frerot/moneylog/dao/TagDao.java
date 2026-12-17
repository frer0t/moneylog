package dev.frerot.moneylog.dao;

import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

import dev.frerot.moneylog.model.Tag;
import dev.frerot.moneylog.util.HibernateUtil;

public class TagDao {

    public Tag save(Tag tag) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.persist(tag);
                tx.commit();
                return tag;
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
                Tag tag = session.find(Tag.class, id);
                if (tag != null) {
                    session.remove(tag);
                }
                tx.commit();
                return tag != null;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Optional<Tag> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return Optional.ofNullable(session.find(Tag.class, id));
        }
    }

    public List<Tag> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Tag t order by t.name", Tag.class).getResultList();
        }
    }

    public Optional<Tag> findByName(String name) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Tag t where lower(t.name) = lower(:name)", Tag.class)
                    .setParameter("name", name.trim())
                    .uniqueResultOptional();
        }
    }

    public Tag findOrCreate(String name) {
        String clean = name.trim().toLowerCase();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                Tag tag = session.createQuery("from Tag t where t.name = :name", Tag.class)
                        .setParameter("name", clean)
                        .uniqueResultOptional()
                        .orElse(null);
                if (tag == null) {
                    tag = new Tag(clean);
                    session.persist(tag);
                }
                tx.commit();
                return tag;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }
}
