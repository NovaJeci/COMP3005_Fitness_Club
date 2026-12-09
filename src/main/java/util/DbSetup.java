package util;

public class DbSetup {

    // Called once from Main after Hibernate has built the tables, before seeding.
    public static void run() {
        Tx.execute(session -> {
            session.createNativeMutationQuery(MEMBER_DASHBOARD_VIEW).executeUpdate();
            session.createNativeMutationQuery("""
                CREATE OR REPLACE FUNCTION prevent_room_overlap() RETURNS trigger AS $$
                BEGIN
                    IF NEW.status = 'SCHEDULED' THEN
                        PERFORM id FROM room WHERE id = NEW.room_id FOR UPDATE;
                        IF EXISTS (SELECT 1 FROM room_booking b WHERE b.room_id = NEW.room_id
                            AND b.id IS DISTINCT FROM NEW.id AND b.status = 'SCHEDULED'
                            AND b.start_time < NEW.end_time AND b.end_time > NEW.start_time) THEN
                            RAISE EXCEPTION 'Room is already booked during this time';
                        END IF;
                    END IF;
                    RETURN NEW;
                END;
                $$ LANGUAGE plpgsql
                """).executeUpdate();
            session.createNativeMutationQuery("DROP TRIGGER IF EXISTS room_overlap_guard ON room_booking").executeUpdate();
            session.createNativeMutationQuery("CREATE TRIGGER room_overlap_guard BEFORE INSERT OR UPDATE ON room_booking FOR EACH ROW EXECUTE FUNCTION prevent_room_overlap()").executeUpdate();
            // Person C: expression and scheduling indexes.
            session.createNativeMutationQuery("CREATE INDEX IF NOT EXISTS idx_member_lower_first_name ON member (LOWER(first_name) text_pattern_ops)").executeUpdate();
            session.createNativeMutationQuery("CREATE INDEX IF NOT EXISTS idx_member_lower_last_name ON member (LOWER(last_name) text_pattern_ops)").executeUpdate();
            session.createNativeMutationQuery("CREATE INDEX IF NOT EXISTS idx_room_booking_lookup ON room_booking (room_id, status, start_time, end_time)").executeUpdate();
            return null;
        });
    }

    // One row per member per metric type: latest reading + the active goal for that type.
    private static final String MEMBER_DASHBOARD_VIEW = """
        CREATE OR REPLACE VIEW member_dashboard_view AS
        SELECT COALESCE(l.member_id, g.member_id) || ':' || COALESCE(l.metric_type, g.metric_type) AS row_key,
               COALESCE(l.member_id, g.member_id)       AS member_id,
               COALESCE(l.metric_type, g.metric_type)   AS metric_type,
               l.metric_value                           AS latest_value,
               l.recorded_at                            AS latest_recorded_at,
               g.target_value                           AS target_value,
               g.target_date                            AS target_date
        FROM (SELECT DISTINCT ON (member_id, metric_type)
                     member_id, metric_type, metric_value, recorded_at
              FROM health_metric
              ORDER BY member_id, metric_type, recorded_at DESC, id DESC) l
        FULL JOIN (SELECT member_id, metric_type, target_value, target_date
                   FROM fitness_goal WHERE status = 'ACTIVE') g
               ON g.member_id = l.member_id AND g.metric_type = l.metric_type
        """;
}