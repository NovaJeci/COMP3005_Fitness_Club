package services;

import models.*;
import org.hibernate.Session;
import util.BusinessRuleException;
import util.Tx;

import java.time.LocalDate;
import java.util.List;

public class MemberService {

    // ---------- Operation 1: User Registration ----------
    public Member registerMember(String firstName, String lastName, String email,
                                 String phone, LocalDate dob, Gender gender) {
        requireText(firstName, "First name");
        requireText(lastName, "Last name");
        validateEmail(email);
        if (dob == null || !dob.isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Date of birth must be in the past.");
        }
        String normalizedEmail = email.trim().toLowerCase();

        return Tx.execute(session -> {
            Long count = session.createQuery(
                            "select count(m) from Member m where m.email = :e", Long.class)
                    .setParameter("e", normalizedEmail)
                    .getSingleResult();
            if (count > 0) {
                throw new BusinessRuleException("A member with that email already exists.");
            }
            Member m = new Member(firstName.trim(), lastName.trim(), normalizedEmail, dob);
            m.setPhone(phone);
            m.setGender(gender);
            session.persist(m);
            return m;
        });
    }

    // Used by the login menu: a member "logs in" with their email.
    public Member findByEmail(String email) {
        String e = email == null ? "" : email.trim().toLowerCase();
        return Tx.execute(session ->
                session.createQuery("from Member m where m.email = :e", Member.class)
                        .setParameter("e", e)
                        .uniqueResultOptional()
                        .orElseThrow(() -> new BusinessRuleException("No member found with that email.")));
    }

    // ---------- Operation 2: Profile Management ----------
    // Pass null (or blank) for anything that should stay unchanged.
    public Member updateProfile(Long memberId, String firstName, String lastName,
                                String email, String phone, Gender gender) {
        return Tx.execute(session -> {
            Member m = findMember(session, memberId);
            if (isPresent(firstName)) m.setFirstName(firstName.trim());
            if (isPresent(lastName)) m.setLastName(lastName.trim());
            if (isPresent(email)) {
                validateEmail(email);
                String newEmail = email.trim().toLowerCase();
                Long taken = session.createQuery(
                                "select count(x) from Member x where x.email = :e and x.id <> :id", Long.class)
                        .setParameter("e", newEmail)
                        .setParameter("id", memberId)
                        .getSingleResult();
                if (taken > 0) {
                    throw new BusinessRuleException("That email is already used by another member.");
                }
                m.setEmail(newEmail);
            }
            if (phone != null) m.setPhone(phone.trim());
            if (gender != null) m.setGender(gender);
            return m; // no update call needed: Hibernate's dirty checking saves changes on commit
        });
    }

    // Replaces any active goal of the same type (the old one is kept as ABANDONED for history).
    public FitnessGoal setFitnessGoal(Long memberId, MetricType type,
                                      double targetValue, LocalDate targetDate) {
        validateMetricValue(type, targetValue);
        if (targetDate != null && !targetDate.isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Target date must be in the future.");
        }
        return Tx.execute(session -> {
            Member m = findMember(session, memberId);
            List<FitnessGoal> active = session.createQuery(
                            "from FitnessGoal g where g.member = :m and g.metricType = :t and g.status = :s",
                            FitnessGoal.class)
                    .setParameter("m", m)
                    .setParameter("t", type)
                    .setParameter("s", GoalStatus.ACTIVE)
                    .getResultList();
            active.forEach(g -> g.setStatus(GoalStatus.ABANDONED));
            FitnessGoal goal = new FitnessGoal(m, type, targetValue, targetDate);
            session.persist(goal);
            return goal;
        });
    }

    // ---------- Operation 3: Health History ----------
    // Always inserts a NEW row. Never updates an old one.
    public HealthMetric logHealthMetric(Long memberId, MetricType type, double value) {
        validateMetricValue(type, value);
        return Tx.execute(session -> {
            Member m = findMember(session, memberId);
            HealthMetric metric = new HealthMetric(m, type, value);
            session.persist(metric);
            return metric;
        });
    }

    // Newest first. Pass null for type to see all metric types.
    public List<HealthMetric> getHealthHistory(Long memberId, MetricType type) {
        return Tx.execute(session -> {
            findMember(session, memberId);
            String hql = "from HealthMetric h where h.member.id = :id"
                    + (type != null ? " and h.metricType = :t" : "")
                    + " order by h.recordedAt desc, h.id desc";
            var query = session.createQuery(hql, HealthMetric.class).setParameter("id", memberId);
            if (type != null) query.setParameter("t", type);
            return query.getResultList();
        });
    }

    // ---------- helpers ----------
    private Member findMember(Session session, Long memberId) {
        Member m = session.get(Member.class, memberId);
        if (m == null) throw new BusinessRuleException("No member with id " + memberId + ".");
        return m;
    }

    private boolean isPresent(String s) { return s != null && !s.isBlank(); }

    private void requireText(String s, String label) {
        if (!isPresent(s)) throw new BusinessRuleException(label + " is required.");
    }

    private void validateEmail(String email) {
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessRuleException("Please enter a valid email address.");
        }
    }

    private void validateMetricValue(MetricType type, double value) {
        if (value < type.getMin() || value > type.getMax()) {
            throw new BusinessRuleException(String.format("%s must be between %.0f and %.0f %s.",
                    type, type.getMin(), type.getMax(), type.getUnit()));
        }
    }

    public Member getMember(Long memberId) {
        return Tx.execute(session -> findMember(session, memberId));
    }

    public List<FitnessGoal> getActiveGoals(Long memberId) {
        return Tx.execute(session -> {
            findMember(session, memberId);
            return session.createQuery(
                            "from FitnessGoal g where g.member.id = :id and g.status = :s "
                                    + "order by g.startDate desc, g.id desc", FitnessGoal.class)
                    .setParameter("id", memberId)
                    .setParameter("s", GoalStatus.ACTIVE)
                    .getResultList();
        });
    }
}