package util;

public class DbSetup {

    // Called once from Main after Hibernate has built the tables, before seeding.
    public static void run() {
        Tx.execute(session -> {
            session.createNativeMutationQuery(MEMBER_DASHBOARD_VIEW).executeUpdate();
            // Person B adds the room_booking overlap trigger here.
            // Person C adds the lower(name) index here.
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