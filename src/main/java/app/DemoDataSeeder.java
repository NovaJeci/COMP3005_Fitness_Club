package app;

import models.*;
import org.hibernate.Session;
import util.Tx;
import util.BusinessRuleException;
import services.PTService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Additional representative data for a clean demonstration database. */
public final class DemoDataSeeder {
    private DemoDataSeeder() {}

    public static void seed() {
        Tx.run(s -> {
            Admin admin = s.createQuery("from Admin a where a.email = :e", Admin.class)
                    .setParameter("e", "admin@fitnessclub.example").getSingleResult();
            if (count(s, "Admin") == 1) {
                seedAdmin(s, "Jordan", "Reed", "jordan@fitnessclub.example");
                seedAdmin(s, "Casey", "Wong", "casey@fitnessclub.example");
            }
            if (count(s, "Room") == 1) {
                seedRoom(s, "Studio", 15, "STUDIO");
                seedRoom(s, "Training Room", 8, "PT");
            }
            if (count(s, "Trainer") == 2 && s.createQuery("from Trainer t where t.email = :e", Trainer.class).setParameter("e", "robin@fitnessclub.example").uniqueResult() == null) {
                s.persist(new Trainer("Robin", "Singh", "robin@fitnessclub.example", "Mobility"));
            }
            List<Member> members = s.createQuery("from Member m order by m.id", Member.class).setMaxResults(3).list();
            if (count(s, "MaintenanceLog") == 0) {
                List<Equipment> equipment = s.createQuery("from Equipment e order by e.id", Equipment.class).setMaxResults(3).list();
                String[] issues = {"Previous belt inspection", "Pedal adjustment required", "Handle replacement in progress"};
                for (int i = 0; i < equipment.size(); i++) {
                    Equipment e = equipment.get(i);
                    MaintenanceLog log = new MaintenanceLog(e, admin, issues[i]);
                    log.setReportedAt(LocalDateTime.now().minusDays(2));
                    if (i == 0) {
                        log.setStatus(MaintenanceStatus.RESOLVED);
                        log.setResolvedAt(LocalDateTime.now().minusDays(1));
                    } else if (i == 1) {
                        e.setStatus(EquipmentStatus.OUT_OF_SERVICE);
                    } else {
                        log.setStatus(MaintenanceStatus.IN_PROGRESS);
                        e.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
                    }
                    s.persist(log);
                }
            }
            if (count(s, "Invoice") == 0) {
                for (int i = 0; i < members.size(); i++) {
                    BigDecimal total = new BigDecimal("50.00");
                    Invoice invoice = new Invoice(members.get(i), admin, LocalDate.now(), LocalDate.now().plusDays(30), total);
                    s.persist(invoice);
                    s.persist(new InvoiceLineItem(invoice, "Monthly Membership", 1, total));
                    if (i == 0) {
                        s.persist(new Payment(invoice, total, "CARD", PaymentStatus.COMPLETED, LocalDateTime.now()));
                        invoice.setStatus(InvoiceStatus.PAID);
                    } else if (i == 1) {
                        s.persist(new Payment(invoice, new BigDecimal("20.00"), "CARD", PaymentStatus.COMPLETED, LocalDateTime.now()));
                        invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
                    } else {
                        s.persist(new Payment(invoice, total, "CARD", PaymentStatus.FAILED, null));
                    }
                }
            }
        });
        seedPtData();
    }

    private record PtSeed(Long trainerId, Long roomId, List<Long> memberIds) {}

    private static void seedPtData() {
        PtSeed data = Tx.execute(s -> {
            if (count(s, "PTSession") != 0) return null;
            Trainer trainer = s.createQuery("from Trainer t where t.email = :email", Trainer.class)
                    .setParameter("email", "jamie@fitnessclub.example").uniqueResult();
            Room room = s.createQuery("from Room r where r.name = :name", Room.class)
                    .setParameter("name", "Training Room").uniqueResult();
            if (trainer == null || room == null) return null;
            List<Long> ids = s.createQuery("select m.id from Member m order by m.id", Long.class).setMaxResults(3).list();
            return new PtSeed(trainer.getId(), room.getId(), ids);
        });
        if (data == null) return;
        PTService service = new PTService();
        for (int i = 0; i < data.memberIds().size(); i++) {
            try {
                service.book(data.memberIds().get(i), data.trainerId(), data.roomId(), LocalDate.now().plusDays(1).atTime(9 + i, 0));
            } catch (BusinessRuleException e) {
                // Do not overwrite existing schedules just to insert demonstration data.
                System.out.println("Skipped sample PT session: " + e.getMessage());
            }
        }
    }

    private static void seedAdmin(Session s, String first, String last, String email) {
        if (s.createQuery("from Admin a where a.email = :email", Admin.class).setParameter("email", email).uniqueResult() == null)
            s.persist(new Admin(first, last, email));
    }

    private static void seedRoom(Session s, String name, int capacity, String type) {
        if (s.createQuery("from Room r where r.name = :name", Room.class).setParameter("name", name).uniqueResult() == null)
            s.persist(new Room(name, capacity, type));
    }

    private static long count(Session s, String entity) {
        return s.createQuery("select count(e) from " + entity + " e", Long.class).getSingleResult();
    }
}
