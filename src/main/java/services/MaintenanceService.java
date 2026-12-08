package services;

import jakarta.persistence.LockModeType;
import models.*;
import org.hibernate.Session;
import util.BusinessRuleException;
import util.Tx;

import java.time.LocalDateTime;
import java.util.List;

public class MaintenanceService {

    // Display available administrators.
    public List<Admin> getAdmins() {
        return Tx.execute(session ->
                session.createQuery(
                                "from Admin a order by a.id",
                                Admin.class)
                        .getResultList());
    }

    // Display equipment and its associated room.
    public List<Equipment> getEquipment() {
        return Tx.execute(session ->
                session.createQuery(
                                "from Equipment e join fetch e.room order by e.id",
                                Equipment.class)
                        .getResultList());
    }

    // Report a new maintenance issue.
    public MaintenanceLog reportIssue(Long equipmentId,
                                      Long adminId,
                                      String description) {

        if (description == null || description.isBlank()) {
            throw new BusinessRuleException(
                    "Issue description is required.");
        }

        if (description.trim().length() > 500) {
            throw new BusinessRuleException(
                    "Description cannot exceed 500 characters.");
        }

        return Tx.execute(session -> {
            Equipment equipment = lockEquipment(session, equipmentId);

            Admin admin = session.get(Admin.class, adminId);

            if (admin == null) {
                throw new BusinessRuleException(
                        "Administrator not found.");
            }

            MaintenanceLog log = new MaintenanceLog(
                    equipment, admin, description.trim());

            equipment.setStatus(EquipmentStatus.OUT_OF_SERVICE);

            session.persist(log);

            return log;
        });
    }

    // Begin repairing a reported issue.
    public MaintenanceLog startRepair(Long logId) {

        return Tx.execute(session -> {
            MaintenanceLog log = findLog(session, logId);

            Equipment equipment = lockEquipment(
                    session, log.getEquipment().getId());

            session.refresh(log);

            if (log.getStatus() != MaintenanceStatus.OPEN) {
                throw new BusinessRuleException(
                        "Only open maintenance issues can be started.");
            }

            log.setStatus(MaintenanceStatus.IN_PROGRESS);

            updateEquipmentStatus(session, equipment);

            return log;
        });
    }

    // Resolve an existing maintenance issue.
    public MaintenanceLog resolveIssue(Long logId) {

        return Tx.execute(session -> {
            MaintenanceLog log = findLog(session, logId);

            Equipment equipment = lockEquipment(
                    session, log.getEquipment().getId());

            session.refresh(log);

            if (log.getStatus() == MaintenanceStatus.RESOLVED) {
                throw new BusinessRuleException(
                        "This maintenance issue is already resolved.");
            }

            if (log.getStatus() != MaintenanceStatus.IN_PROGRESS) {
                throw new BusinessRuleException(
                        "Start the repair before resolving the issue.");
            }

            log.setStatus(MaintenanceStatus.RESOLVED);
            log.setResolvedAt(LocalDateTime.now());

            updateEquipmentStatus(session, equipment);

            return log;
        });
    }

    // Display maintenance history.
    public List<MaintenanceLog> getMaintenanceLogs() {

        return Tx.execute(session ->
                session.createQuery(
                                "from MaintenanceLog m "
                                        + "join fetch m.equipment "
                                        + "join fetch m.admin "
                                        + "order by m.reportedAt desc, m.id desc",
                                MaintenanceLog.class)
                        .getResultList());
    }

    // ---------- Helpers ----------

    private Equipment lockEquipment(Session session, Long id) {

        Equipment equipment = session.find(
                Equipment.class, id,
                LockModeType.PESSIMISTIC_WRITE);

        if (equipment == null) {
            throw new BusinessRuleException(
                    "Equipment with ID " + id + " was not found.");
        }

        return equipment;
    }

    private MaintenanceLog findLog(Session session, Long id) {

        MaintenanceLog log = session.get(MaintenanceLog.class, id);

        if (log == null) {
            throw new BusinessRuleException(
                    "Maintenance record with ID " + id + " was not found.");
        }

        return log;
    }

    private void updateEquipmentStatus(Session session,
                                       Equipment equipment) {

        session.flush();

        Long open = session.createQuery(
                        "select count(m) from MaintenanceLog m "
                                + "where m.equipment.id = :id "
                                + "and m.status = :status", Long.class)
                .setParameter("id", equipment.getId())
                .setParameter("status", MaintenanceStatus.OPEN)
                .getSingleResult();

        Long inProgress = session.createQuery(
                        "select count(m) from MaintenanceLog m "
                                + "where m.equipment.id = :id "
                                + "and m.status = :status", Long.class)
                .setParameter("id", equipment.getId())
                .setParameter("status", MaintenanceStatus.IN_PROGRESS)
                .getSingleResult();

        if (open > 0) {
            equipment.setStatus(EquipmentStatus.OUT_OF_SERVICE);
        } else if (inProgress > 0) {
            equipment.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
        } else {
            equipment.setStatus(EquipmentStatus.OPERATIONAL);
        }
    }
}

