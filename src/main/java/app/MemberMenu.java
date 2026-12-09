package app;

import models.*;
import services.ClassRegistrationService;
import services.DashboardService;
import services.MemberService;
import util.BusinessRuleException;

import java.time.LocalDate;
import java.util.List;

public class MemberMenu {
    private final Input in;
    private final MemberService service = new MemberService();
    private final DashboardService dashboard = new DashboardService();
    private final ClassRegistrationService classService = new ClassRegistrationService();

    public MemberMenu(Input in) {
        this.in = in;
    }

    // ---------- Entry: register or log in ----------
    public void run() {
        while (true) {
            System.out.println("\n--- Member Portal ---");
            System.out.println("1. Register as a new member");
            System.out.println("2. Log in with my email");
            System.out.println("0. Back");
            int c = in.choice("Choose: ", 0, 2);
            if (c == 0) return;

            Long memberId = (c == 1) ? register() : login();
            if (memberId != null) memberHome(memberId);
        }
    }

    private Long register() {
        System.out.println("\n-- Register --");
        String first = in.text("First name: ");
        String last = in.text("Last name: ");
        String email = in.text("Email: ");
        String phone = in.text("Phone (optional): ");
        LocalDate dob = in.date("Date of birth (yyyy-mm-dd): ");
        Gender gender = in.pickOrSkip("Gender (optional)", Gender.values());
        try {
            Member m = service.registerMember(first, last, email, nullIfBlank(phone), dob, gender);
            System.out.println("Welcome, " + m.getFirstName() + "! Your member ID is " + m.getId() + ".");
            return m.getId();
        } catch (BusinessRuleException e) {
            System.out.println("! " + e.getMessage());
            return null;
        }
    }

    private Long login() {
        String email = in.text("Email: ");
        try {
            Member m = service.findByEmail(email);
            System.out.println("Welcome back, " + m.getFirstName() + "!");
            return m.getId();
        } catch (BusinessRuleException e) {
            System.out.println("! " + e.getMessage());
            return null;
        }
    }

    // ---------- Main member menu ----------
    private void memberHome(Long memberId) {
        while (true) {
            System.out.println("\n--- Member Menu ---");
            System.out.println("1. View my profile");
            System.out.println("2. Update my profile");
            System.out.println("3. Set a fitness goal");
            System.out.println("4. Log a health metric");
            System.out.println("5. View my health history");
            System.out.println("6. Dashboard");
            System.out.println("7. Browse upcoming classes");
            System.out.println("8. Register for a class");
            System.out.println("9. Personal training");
            System.out.println("0. Log out");
            switch (in.choice("Choose: ", 0, 9)) {
                case 1 -> attempt(() -> viewProfile(memberId));
                case 2 -> attempt(() -> updateProfile(memberId));
                case 3 -> attempt(() -> setGoal(memberId));
                case 4 -> attempt(() -> logMetric(memberId));
                case 5 -> attempt(() -> viewHistory(memberId));
                case 6 -> attempt(() -> showDashboard(memberId));
                case 7 -> attempt(() -> browseClasses());
                case 9 -> new PTMenu(in).run(memberId);
                case 8 -> attempt(() -> registerForClass(memberId));
                case 0 -> {
                    return;
                }
            }
        }
    }

    private void viewProfile(Long memberId) {
        Member m = service.getMember(memberId);
        System.out.println("\n-- My Profile --");
        System.out.println("Name:   " + m.getFirstName() + " " + m.getLastName());
        System.out.println("Email:  " + m.getEmail());
        System.out.println("Phone:  " + (m.getPhone() == null ? "-" : m.getPhone()));
        System.out.println("Born:   " + m.getDateOfBirth());
        System.out.println("Gender: " + (m.getGender() == null ? "-" : m.getGender()));
        List<FitnessGoal> goals = service.getActiveGoals(memberId);
        System.out.println("Active goals:");
        if (goals.isEmpty()) System.out.println("  (none yet)");
        goals.forEach(g -> System.out.println("  " + g));
    }

    private void updateProfile(Long memberId) {
        System.out.println("\n-- Update Profile (press Enter to keep the current value) --");
        String first = in.text("New first name: ");
        String last = in.text("New last name: ");
        String email = in.text("New email: ");
        String phone = in.text("New phone: ");
        Gender gender = in.pickOrSkip("New gender", Gender.values());
        service.updateProfile(memberId, nullIfBlank(first), nullIfBlank(last),
                nullIfBlank(email), nullIfBlank(phone), gender);
        System.out.println("Profile updated.");
    }

    private void setGoal(Long memberId) {
        System.out.println("\n-- Set a Fitness Goal --");
        MetricType type = in.pick("Goal type", MetricType.values());
        double target = in.decimal("Target value (" + type.getUnit() + "): ");
        LocalDate by = in.dateOrNull("Target date (yyyy-mm-dd, or Enter for none): ");
        FitnessGoal goal = service.setFitnessGoal(memberId, type, target, by);
        System.out.println("Goal saved: " + goal);
    }

    private void logMetric(Long memberId) {
        System.out.println("\n-- Log a Health Metric --");
        MetricType type = in.pick("Metric", MetricType.values());
        double value = in.decimal("Value (" + type.getUnit() + "): ");
        HealthMetric metric = service.logHealthMetric(memberId, type, value);
        System.out.println("Logged: " + metric);
    }

    private void viewHistory(Long memberId) {
        System.out.println("\n-- Health History --");
        MetricType type = in.pickOrSkip("Which metric?", MetricType.values());
        List<HealthMetric> history = service.getHealthHistory(memberId, type);
        if (history.isEmpty()) {
            System.out.println("No entries yet.");
            return;
        }
        history.forEach(h -> System.out.println("  " + h));
    }

    // ---------- Dashboard (reads the member_dashboard_view through Hibernate) ----------
    private void showDashboard(Long memberId) {
        Member m = service.getMember(memberId);
        System.out.println("\n=== Dashboard: " + m.getFirstName() + " " + m.getLastName() + " ===");
        List<MemberDashboardRow> rows = dashboard.getDashboard(memberId);
        if (rows.isEmpty()) {
            System.out.println("No metrics or goals yet.");
        }
        for (MemberDashboardRow r : rows) {
            String latest = r.getLatestValue() == null
                    ? "no reading"
                    : r.getLatestValue() + " " + r.getMetricType().getUnit()
                    + " (" + r.getLatestRecordedAt().toLocalDate() + ")";
            String goal = r.getTargetValue() == null
                    ? "no active goal"
                    : "goal " + r.getTargetValue()
                    + (r.getTargetDate() == null ? "" : " by " + r.getTargetDate());
            System.out.println("  " + r.getMetricType() + ": " + latest + " | " + goal);
        }
        System.out.println("  Classes attended: " + dashboard.getPastClassCount(memberId));
        List<GroupClass> upcoming = dashboard.getUpcomingClasses(memberId);
        System.out.println("  Upcoming classes: " + (upcoming.isEmpty() ? "none" : ""));
        upcoming.forEach(c -> System.out.println("    " + c));
        //System.out.println("  Upcoming PT sessions: (added once PTSession exists)");
        List<String> pt = dashboard.getUpcomingPtSessions(memberId);
        System.out.println("  Upcoming PT sessions: " + (pt.isEmpty() ? "none" : ""));
        pt.forEach(s -> System.out.println("    " + s));
    }

    // ---------- Group classes ----------
    private void browseClasses() {
        List<Object[]> rows = classService.listUpcomingClasses();
        System.out.println("\n-- Upcoming Classes --");
        if (rows.isEmpty()) {
            System.out.println("No upcoming classes.");
            return;
        }
        for (Object[] r : rows) {
            GroupClass c = (GroupClass) r[0];
            System.out.println("  [" + c.getId() + "] " + c
                    + "  (" + r[1] + "/" + c.getCapacity() + " spots taken)");
        }
    }

    private void registerForClass(Long memberId) {
        browseClasses();
        int classId = in.choice("Class ID to join (0 to cancel): ", 0, 100000);
        if (classId == 0) return;
        classService.registerForClass(memberId, (long) classId);
        System.out.println("You're registered!");
    }

    // ---------- helpers ----------
    private void attempt(Runnable action) {
        try {
            action.run();
        } catch (BusinessRuleException e) {
            System.out.println("! " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("! Unexpected error: " + e);
        }
    }

    private String nullIfBlank(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}