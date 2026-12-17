package dev.frerot.moneylog.dao;

import java.util.Optional;

import org.hibernate.Session;

import dev.frerot.moneylog.model.OtpCode;
import dev.frerot.moneylog.util.HibernateUtil;

public class OtpDao {

    public OtpCode save(OtpCode otpCode) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.persist(otpCode);
                tx.commit();
                return otpCode;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public Optional<OtpCode> findLatestUnused(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "from OtpCode o where o.user.id = :userId and o.used = false order by o.expiresAt desc",
                    OtpCode.class)
                    .setParameter("userId", userId)
                    .setMaxResults(1)
                    .uniqueResultOptional();
        }
    }

    public void markUsed(Long otpId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                session.createMutationQuery("update OtpCode o set o.used = true where o.id = :id")
                        .setParameter("id", otpId)
                        .executeUpdate();
                tx.commit();
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public int markAllUsed(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var tx = session.beginTransaction();
            try {
                int updated = session.createMutationQuery(
                        "update OtpCode o set o.used = true where o.user.id = :userId and o.used = false")
                        .setParameter("userId", userId)
                        .executeUpdate();
                tx.commit();
                return updated;
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }
}
