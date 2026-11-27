package util;

import org.hibernate.Session;
import org.hibernate.Transaction;
import java.util.function.Consumer;
import java.util.function.Function;

public final class Tx {
    private Tx() {}

    public static <T> T execute(Function<Session, T> work) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                T result = work.apply(session);
                tx.commit();
                return result;
            } catch (RuntimeException e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }
        }
    }

    public static void run(Consumer<Session> work) {
        execute(session -> { work.accept(session); return null; });
    }
}