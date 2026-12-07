
package app;

import models.*;
import services.MaintenanceService;
import util.BusinessRuleException;

public class AdminMenu {

    private final Input in;
    private final MaintenanceService maintenance =
            new MaintenanceService();

    public AdminMenu(Input in) {
        this.in = in;
    }

    public void run() {

        AdminDataSeeder.seedFacilities();

        System.out.println("\n=== Administrator Selection ===");

        maintenance.getAdmins().forEach(System.out::println);

        Long adminId;

        try {
            adminId = readId("Enter administrator ID: ");

            if (maintenance.getAdmins().stream()
                    .noneMatch(a -> a.getId().equals(adminId))) {

                throw new BusinessRuleException(
                        "Administrator not found.");
            }

        } catch (BusinessRuleException e) {
            System.out.println(e.getMessage());
            return;
        }

        boolean running = true;

        while (running) {

            System.out.println("\n=== Admin Menu ===");
            System.out.println("1. Equipment Maintenance");
            System.out.println("0. Return to Main Menu");

            int choice = in.choice("Choose: ", 0, 1);

            switch (choice) {
                case 1 -> maintenanceMenu(adminId);
                case 0 -> running = false;
            }
        }
    }

    private void maintenanceMenu(Long adminId) {

        boolean running = true;

        while (running) {

            System.out.println("\n=== Equipment Maintenance ===");
            System.out.println("1. View Equipment");
            System.out.println("2. Report an Issue");
            System.out.println("3. Start Repair");
            System.out.println("4. Resolve Issue");
            System.out.println("5. View Maintenance History");
            System.out.println("0. Back");

            int choice = in.choice("Choose: ", 0, 5);

            try {
                switch (choice) {

                    case 1 -> showEquipment();

                    case 2 -> {
                        showEquipment();

                        Long equipmentId =
                                readId("Equipment ID: ");

                        String description =
                                in.text("Issue description: ");

                        MaintenanceLog log =
                                maintenance.reportIssue(
                                        equipmentId,
                                        adminId,
                                        description);

                        System.out.println("Issue reported: " + log);
                    }

                    case 3 -> {
                        showMaintenanceLogs();

                        Long logId =
                                readId("Maintenance record ID: ");

                        System.out.println("Repair started: "
                                + maintenance.startRepair(logId));
                    }

                    case 4 -> {
                        showMaintenanceLogs();

                        Long logId =
                                readId("Maintenance record ID: ");

                        System.out.println("Issue resolved: "
                                + maintenance.resolveIssue(logId));
                    }

                    case 5 -> showMaintenanceLogs();

                    case 0 -> running = false;
                }

            } catch (BusinessRuleException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void showEquipment() {

        System.out.println("\n--- Equipment ---");

        maintenance.getEquipment().forEach(e ->
                System.out.println(e
                        + ", room=" + e.getRoom().getName()));
    }

    private void showMaintenanceLogs() {

        System.out.println("\n--- Maintenance History ---");

        var logs = maintenance.getMaintenanceLogs();

        if (logs.isEmpty()) {
            System.out.println("No maintenance records found.");
            return;
        }

        logs.forEach(log ->
                System.out.println(log
                        + ", equipment="
                        + log.getEquipment().getName()));
    }

    private Long readId(String prompt) {

        try {
            long id = Long.parseLong(in.text(prompt));

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {
            throw new BusinessRuleException(
                    "Please enter a valid positive ID.");
        }
    }
}
