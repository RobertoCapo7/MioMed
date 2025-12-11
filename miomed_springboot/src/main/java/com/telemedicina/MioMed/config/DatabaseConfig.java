package com.telemedicina.MioMed.config;

import com.telemedicina.MioMed.config.VaultManager;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import javax.sql.DataSource;

@Configuration
public class DatabaseConfig {

    @Bean
    protected DataSource dataSource() {
        System.out.println("Richiesta connessione DB... Interrogo Vault...");
        System.out.println("Credenziali DB ottenute. Creo il pool.");

        return DataSourceBuilder.create()
                .url("jdbc:mysql://127.0.0.1:3306/mio_med"
                        + "?useSSL=true"
                        + "&requireSSL=true"
                        + "&verifyServerCertificate=false")
                .driverClassName("com.mysql.cj.jdbc.Driver")
                .username(VaultManager.getInstance().getSecret("user", "MySQL"))
                .password(VaultManager.getInstance().getSecret("password", "MySQL"))
                .build();
    }
}