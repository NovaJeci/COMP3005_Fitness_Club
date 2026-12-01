package app;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class Input {
    private final Scanner scanner = new Scanner(System.in);

    public String text(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public int choice(String prompt, int min, int max) {
        while (true) {
            String s = text(prompt);
            try {
                int n = Integer.parseInt(s);
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException ignored) { }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    public double decimal(String prompt) {
        while (true) {
            try {
                return Double.parseDouble(text(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    public LocalDate date(String prompt) {
        while (true) {
            try {
                return LocalDate.parse(text(prompt));
            } catch (DateTimeParseException e) {
                System.out.println("Use the format yyyy-mm-dd, for example 2000-01-31.");
            }
        }
    }

    // Blank input returns null.
    public LocalDate dateOrNull(String prompt) {
        while (true) {
            String s = text(prompt);
            if (s.isEmpty()) return null;
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("Use the format yyyy-mm-dd, or press Enter to skip.");
            }
        }
    }

    public <E extends Enum<E>> E pick(String title, E[] values) {
        System.out.println(title + ":");
        for (int i = 0; i < values.length; i++) {
            System.out.println("  " + (i + 1) + ". " + values[i]);
        }
        return values[choice("Choose: ", 1, values.length) - 1];
    }

    // Blank input returns null.
    public <E extends Enum<E>> E pickOrSkip(String title, E[] values) {
        System.out.println(title + ":");
        for (int i = 0; i < values.length; i++) {
            System.out.println("  " + (i + 1) + ". " + values[i]);
        }
        System.out.println("  (press Enter to skip)");
        while (true) {
            String s = text("Choose: ");
            if (s.isEmpty()) return null;
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= values.length) return values[n - 1];
            } catch (NumberFormatException ignored) { }
            System.out.println("Please enter a number from 1 to " + values.length + ", or press Enter to skip.");
        }
    }
}