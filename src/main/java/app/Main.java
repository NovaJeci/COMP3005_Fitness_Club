package app;

import models.Member;
import org.hibernate.Session;
import org.hibernate.Transaction;
import util.HibernateUtil;
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            Member m = new Member("Test", "User",
                    "test" + System.currentTimeMillis() + "@example.com", LocalDate.of(2000, 1, 1));
            session.persist(m);
            tx.commit();
            System.out.println("Saved: " + m);
        } finally {
            HibernateUtil.shutdown();
        }
    }
}