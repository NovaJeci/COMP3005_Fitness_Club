package app;

import models.*;
import services.MaintenanceService;
import util.BusinessRuleException;
import services.BillingService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import services.RoomBookingService;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class AdminMenu {

    private final Input in;
    private final MaintenanceService maintenance =
            new MaintenanceService();

    private final BillingService billing =
            new BillingService();

    private final RoomBookingService roomBooking =
            new RoomBookingService();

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
            System.out.println("2. Billing and Payments");
            System.out.println("3. Room Booking");
            System.out.println("0. Return to Main Menu");

            int choice = in.choice("Choose: ", 0, 3);

            switch (choice) {
                case 1 -> maintenanceMenu(adminId);
                case 2 -> billingMenu(adminId);
                case 3 -> roomBookingMenu();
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


    private void billingMenu(Long adminId) {

        boolean running = true;

        while (running) {

            System.out.println("\n=== Billing and Payments ===");
            System.out.println("1. Generate Invoice");
            System.out.println("2. View All Invoices");
            System.out.println("3. View Invoice Details");
            System.out.println("4. Record Payment");
            System.out.println("0. Back");

            int choice = in.choice("Choose: ", 0, 4);

            try {
                switch (choice) {

                    case 1 -> generateInvoice(adminId);

                    case 2 -> showInvoices();

                    case 3 -> {
                        showInvoices();

                        Long invoiceId =
                                readId("Invoice ID: ");

                        showInvoiceDetails(invoiceId);
                    }

                    case 4 -> recordPayment();

                    case 0 -> running = false;
                }

            } catch (BusinessRuleException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void generateInvoice(Long adminId) {

        System.out.println("\n--- Available Members ---");

        billing.getMembers().forEach(System.out::println);

        Long memberId = readId("Member ID: ");

        LocalDate dueDate =
                in.date("Due date (yyyy-mm-dd): ");

        int count = in.choice(
                "Number of line items (1-20): ", 1, 20);

        List<BillingService.LineItemInput> items =
                new ArrayList<>();

        for (int i = 0; i < count; i++) {

            System.out.println("\n--- Line Item " + (i + 1) + " ---");

            String description =
                    in.text("Description: ");

            int quantity = in.choice(
                    "Quantity: ", 1, 10000);

            BigDecimal price =
                    readMoney("Unit price: $");

            items.add(new BillingService.LineItemInput(
                    description, quantity, price));
        }

        Invoice invoice = billing.generateInvoice(
                memberId, adminId, dueDate, items);

        System.out.println("\nInvoice generated successfully!");

        showInvoiceDetails(invoice.getId());
    }

    private void showInvoices() {

        System.out.println("\n--- Invoices ---");

        List<Invoice> invoices = billing.getInvoices();

        if (invoices.isEmpty()) {
            System.out.println("No invoices found.");
            return;
        }

        invoices.forEach(invoice ->
                System.out.println(invoice
                        + ", member="
                        + invoice.getMember().getFirstName()
                        + " "
                        + invoice.getMember().getLastName()));
    }

    private void showInvoiceDetails(Long invoiceId) {

        BillingService.InvoiceDetails details =
                billing.getInvoiceDetails(invoiceId);

        System.out.println("\n--- Invoice Details ---");

        System.out.println(details.invoice());

        System.out.println("\nLine Items:");

        details.items().forEach(System.out::println);

        System.out.println("\nPayments:");

        if (details.payments().isEmpty()) {
            System.out.println("No payments recorded.");
        } else {
            details.payments().forEach(System.out::println);
        }

        System.out.println("\nInvoice total: $"
                + details.invoice().getTotalAmount());

        System.out.println("Outstanding balance: $"
                + details.outstandingBalance());

        System.out.println("Invoice status: "
                + details.invoice().getStatus());
    }

    private void recordPayment() {

        showInvoices();

        Long invoiceId = readId("Invoice ID: ");

        showInvoiceDetails(invoiceId);

        BigDecimal amount =
                readMoney("Payment amount: $");

        System.out.println("\nPayment Method");
        System.out.println("1. Cash");
        System.out.println("2. Card");
        System.out.println("3. E-transfer");

        String method = switch (
                in.choice("Choose: ", 1, 3)) {

            case 1 -> "CASH";
            case 2 -> "CARD";
            default -> "E_TRANSFER";
        };

        System.out.println("\nSimulated Payment Outcome");
        System.out.println("1. Successful");
        System.out.println("2. Failed");

        boolean successful =
                in.choice("Choose: ", 1, 2) == 1;

        BillingService.PaymentResult result =
                billing.recordPayment(
                        invoiceId, amount, method, successful);

        System.out.println("\nPayment recorded: "
                + result.payment());

        System.out.println("Invoice status: "
                + result.invoiceStatus());

        System.out.println("Outstanding balance: $"
                + result.outstandingBalance());
    }

    private BigDecimal readMoney(String prompt) {

        try {
            return new BigDecimal(in.text(prompt));

        } catch (NumberFormatException e) {
            throw new BusinessRuleException(
                    "Please enter a valid monetary amount.");
        }
    }


    private void roomBookingMenu() {

        boolean running = true;

        while (running) {

            System.out.println("\n=== Room Booking ===");
            System.out.println("1. View All Rooms");
            System.out.println("2. Check Room Availability");
            System.out.println("3. Create Room Booking");
            System.out.println("4. View All Bookings");
            System.out.println("5. Cancel Room Booking");
            System.out.println("0. Back");

            int choice = in.choice("Choose: ", 0, 5);

            try {

                switch (choice) {

                    case 1 -> showRooms();

                    case 2 -> checkRoomAvailability();

                    case 3 -> createRoomBooking();

                    case 4 -> showRoomBookings();

                    case 5 -> {
                        showRoomBookings();

                        Long bookingId =
                                readId("Booking ID: ");

                        roomBooking.cancelBooking(bookingId);

                        System.out.println(
                                "Room booking cancelled successfully.");
                    }

                    case 0 -> running = false;
                }

            } catch (BusinessRuleException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void showRooms() {

        System.out.println("\n--- Available Facilities ---");

        List<Room> rooms = roomBooking.getRooms();

        if (rooms.isEmpty()) {
            System.out.println("No rooms found.");
            return;
        }

        rooms.forEach(System.out::println);
    }

    private void checkRoomAvailability() {

        LocalDateTime start =
                readDateTime("Start time (yyyy-mm-dd HH:mm): ");

        LocalDateTime end =
                readDateTime("End time (yyyy-mm-dd HH:mm): ");

        List<Room> available =
                roomBooking.getAvailableRooms(start, end);

        System.out.println("\n--- Available Rooms ---");

        if (available.isEmpty()) {
            System.out.println(
                    "No rooms available during this time.");
            return;
        }

        available.forEach(System.out::println);
    }

    private void createRoomBooking() {

        showRooms();

        Long roomId = readId("Room ID: ");

        LocalDateTime start =
                readDateTime("Start time (yyyy-mm-dd HH:mm): ");

        LocalDateTime end =
                readDateTime("End time (yyyy-mm-dd HH:mm): ");

        RoomBooking booking =
                roomBooking.createBooking(roomId, start, end);

        System.out.println("Room booked successfully!");
        System.out.println("Booking ID: " + booking.getId());
        System.out.println("Start time: " + booking.getStartTime());
        System.out.println("End time: " + booking.getEndTime());
        System.out.println("Status: " + booking.getStatus());
    }

    private void showRoomBookings() {

        System.out.println("\n--- Room Booking History ---");

        List<RoomBooking> bookings = roomBooking.getBookings();

        if (bookings.isEmpty()) {
            System.out.println("No room bookings found.");
            return;
        }

        bookings.forEach(b ->
                System.out.println(
                        "Booking ID: " + b.getId()
                                + ", Room: " + b.getRoom().getName()
                                + ", Start: " + b.getStartTime()
                                + ", End: " + b.getEndTime()
                                + ", Status: " + b.getStatus()));
    }

    private LocalDateTime readDateTime(String prompt) {

        while (true) {

            try {
                return LocalDateTime.parse(
                        in.text(prompt).replace(' ', 'T'));

            } catch (DateTimeParseException e) {

                System.out.println(
                        "Use yyyy-mm-dd HH:mm, "
                                + "for example 2026-12-10 10:00.");
            }
        }
    }


}
