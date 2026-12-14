package com.geopetrolitixai.fs0.tdengine;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

@Configuration
public class TdengineSchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(TdengineSchemaInitializer.class);

    @Value("${fs0.tdengine.url}")
    private String url;

    @Value("${fs0.tdengine.username}")
    private String username;

    @Value("${fs0.tdengine.password}")
    private String password;

    @Bean
    ApplicationRunner initTdengineSchema() {
        return args -> {
            try {
                Class.forName("com.taosdata.jdbc.rs.RestfulDriver");            } catch (ClassNotFoundException e) {
                log.warn("TDengine JDBC driver not found — skipping schema init");
                return;
            }
            try (Connection conn = DriverManager.getConnection(url, username, password);
                 Statement st = conn.createStatement()) {

                // 1. Super tabla: producción diaria
                st.execute("""
                    CREATE STABLE IF NOT EXISTS well_production_daily (
                        ts            TIMESTAMP,
                        oil_bbl       DOUBLE,
                        gas_mscf      DOUBLE,
                        water_bbl     DOUBLE,
                        bhp_psi       DOUBLE,
                        whp_psi       DOUBLE,
                        choke_64ths   DOUBLE
                    ) TAGS (
                        tenant_id     NCHAR(64),
                        asset_id      NCHAR(64),
                        well_id       NCHAR(64),
                        phase         NCHAR(16),
                        location      NCHAR(64)
                    )
                    """);

                // 2. Super tabla: alta frecuencia (vibración/temperatura ESP, presiones)
                st.execute("""
                    CREATE STABLE IF NOT EXISTS high_freq_production (
                        ts            TIMESTAMP,
                        value         DOUBLE,
                        quality       INT
                    ) TAGS (
                        tenant_id     NCHAR(64),
                        asset_id      NCHAR(64),
                        well_id       NCHAR(64),
                        sensor_tag    NCHAR(64),
                        location      NCHAR(64)
                    )
                    """);

                // 3. Super tabla: log de generación sintética
                st.execute("""
                    CREATE STABLE IF NOT EXISTS synthetic_generation_log (
                        ts              TIMESTAMP,
                        wells_written   INT,
                        series_written  BIGINT,
                        latency_ms      BIGINT
                    ) TAGS (
                        generation_run_id NCHAR(64),
                        asset_id          NCHAR(64)
                    )
                    """);

                log.info("TDengine schema verificado: well_production_daily, high_freq_production, synthetic_generation_log");
            } catch (Exception e) {
                log.error("Error initializing TDengine schema", e);
                throw new IllegalStateException("TDengine schema init failed", e);
            }
        };
    }
}