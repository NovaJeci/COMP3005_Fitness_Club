package app;

import models.*;
import services.MemberService;
import util.BusinessRuleException;
import util.HibernateUtil;

import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        Input in = new Input();
        try {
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