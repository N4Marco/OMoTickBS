package com.n4marco.omotickbsserver;

import org.flywaydb.core.Flyway;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.sql.DataSource;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class OMoTickBsServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(OMoTickBsServerApplication.class, args);
    }

    @Bean(initMethod = "migrate")
    public Flyway flyway(DataSource dataSource) {
        System.out.println("🚀 ĐANG ÉP FLYWAY KHỞI ĐỘNG BẰNG TAY...");
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
    }

}
