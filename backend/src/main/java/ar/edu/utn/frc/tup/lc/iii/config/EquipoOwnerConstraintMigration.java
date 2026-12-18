package ar.edu.utn.frc.tup.lc.iii.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class EquipoOwnerConstraintMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    public EquipoOwnerConstraintMigration(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Override public void run(ApplicationArguments args){
        Integer exists;
        try { exists=jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='equipos' AND index_name='uk_equipo_nombre'",Integer.class); }
        catch (Exception unsupportedSchema){ return; }
        if(exists!=null&&exists>0)jdbc.execute("ALTER TABLE equipos DROP INDEX uk_equipo_nombre");
    }
}
