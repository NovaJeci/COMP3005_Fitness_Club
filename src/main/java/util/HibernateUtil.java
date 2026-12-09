package util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public final class HibernateUtil {
    private static final SessionFactory SESSION_FACTORY = build();

    private HibernateUtil() {
    }

    private static SessionFactory build() {
        Properties db = new Properties();
        try (FileInputStream in = new FileInputStream("db.properties")) {
            db.load(in);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Missing db.properties in the project root. Copy db.properties.example and fill it in.", e);
        }
        Configuration cfg = new Configuration().configure();
        cfg.setProperty("hibernate.connection.url", db.getProperty("db.url"));
        cfg.setProperty("hibernate.connection.username", db.getProperty("db.user"));
        cfg.setProperty("hibernate.connection.password", db.getProperty("db.password"));
        return cfg.buildSessionFactory();
    }

    public static SessionFactory getSessionFactory() {
        return SESSION_FACTORY;
    }

    public static void shutdown() {
        SESSION_FACTORY.close();
    }
}