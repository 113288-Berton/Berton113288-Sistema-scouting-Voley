package ar.edu.utn.frc.tup.lc.iii.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Allows new contacts to omit the old evaluation while retaining historical values. */
@Component
public class ScoutingEvaluationMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public ScoutingEvaluationMigration(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override public void run(ApplicationArguments args) {
        String product = jdbc.execute((org.springframework.jdbc.core.ConnectionCallback<String>) c -> c.getMetaData().getDatabaseProductName());
        if (!"MySQL".equalsIgnoreCase(product)) return;
        String nullable = jdbc.queryForObject("SELECT IS_NULLABLE FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='acciones' AND column_name='evaluacion_id'", String.class);
        if ("NO".equalsIgnoreCase(nullable)) jdbc.execute("ALTER TABLE acciones MODIFY COLUMN evaluacion_id BIGINT NULL");
    }
}
