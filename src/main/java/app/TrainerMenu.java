package app;

import services.TrainerService;
import util.BusinessRuleException;

import java.time.*;

public class TrainerMenu {
    private final Input in;
    private final TrainerService service = new TrainerService();

    public TrainerMenu(Input in) {
        this.in = in;
    }

    public void run() {
        service.trainers().forEach(System.out::println);
        try {
            long id = Long.parseLong(in.text("Trainer ID (0 to return): "));
            if (id == 0) return;
            if (service.trainers().stream().noneMatch(t -> t.getId() == id))
                throw new BusinessRuleException("Trainer not found.");
            while (true) {
                System.out.println("\n1. View availability\n2. Add availability\n3. Update availability\n4. View schedule\n5. Search assigned members\n0. Back");
                int c = in.choice("Choose: ", 0, 5);
                if (c == 0) return;
                try {
                    switch (c) {
                        case 1 -> service.availability(id).forEach(System.out::println);
                        case 2, 3 -> {
                            Long window = c == 3 ? Long.valueOf(in.text("Window ID: ")) : null;
                            int type = in.choice("1. Recurring 2. One-off: ", 1, 2);
                            Integer day = type == 1 ? in.choice("Day (Monday=1, Sunday=7): ", 1, 7) : null;
                            LocalDate date = type == 2 ? in.date("Date: ") : null;
                            service.saveAvailability(id, window, day, date, LocalTime.parse(in.text("Start (HH:mm): ")), LocalTime.parse(in.text("End (HH:mm): ")));
                            System.out.println("Availability saved.");
                        }
                        case 4 -> show(service.schedule(id));
                        case 5 -> show(service.lookup(id, in.text("Member name: ")));
                    }
                } catch (BusinessRuleException | DateTimeException | NumberFormatException e) {
                    System.out.println("! " + e.getMessage());
                }
            }
        } catch (BusinessRuleException | NumberFormatException e) {
            System.out.println("! " + e.getMessage());
        }
    }

    private void show(java.util.List<String> rows) {
        if (rows.isEmpty()) System.out.println("No matching records.");
        else rows.forEach(System.out::println);
    }
}
