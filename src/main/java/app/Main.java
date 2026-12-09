package app;

import util.HibernateUtil;
import util.DbSetup;

import java.util.logging.Level;
import java.util.logging.Logger;

public class Main {
    // Keep a reference so the logging level is not garbage collected.
    private static final Logger HIBERNATE_LOG = Logger.getLogger("org.hibernate");

    public static void main(String[] args) {
        HIBERNATE_LOG.setLevel(Level.WARNING);   // hides the INFO lines
        Input in = new Input();
        try {
            System.out.println("Connecting to the database, please wait...");
            HibernateUtil.getSessionFactory();   // start Hibernate now, not mid-registration
            System.out.println("Connected.");

            DbSetup.run();

            System.out.println("Seeding data...");
            DataSeeder.seedMemberData();
            AdminDataSeeder.seedFacilities();
            TrainerDataSeeder.seed();
            DataSeeder.seedClassData();
            DemoDataSeeder.seed();
            System.out.println("Seed data complete.");

            boolean running = true;
            while (running) {
                System.out.println("\n=== Health and Fitness Club ===");
                System.out.println("1. Member");
                System.out.println("2. Trainer");
                System.out.println("3. Admin");
                System.out.println("0. Exit");
                switch (in.choice("Choose your role: ", 0, 3)) {
                    case 1 -> new MemberMenu(in).run();
                    case 2 -> new TrainerMenu(in).run();
                    case 3 -> new AdminMenu(in).run();
                    case 0 -> running = false;
                }
            }
            System.out.println("Goodbye!");
        } finally {
            HibernateUtil.shutdown();
        }
    }
}