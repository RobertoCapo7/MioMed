package com.telemedicina.MioMed;

import com.telemedicina.MioMed.config.VaultManager;
import com.telemedicina.MioMed.service.AuditService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.Scanner;

@SpringBootApplication
public class MioMedApplication {

    public static void main(String[] args) {
        System.setProperty("java.net.preferIPv4Stack", "true");

        System.out.println("=========================================");
        System.out.println("   MioMed            ");
        System.out.println("=========================================");

        Scanner scanner = new Scanner(System.in);
        int tentativiRimasti = 3;
        boolean connesso = false;

        while (tentativiRimasti > 0) {
            System.out.print("\nInserisci il token del vault (Tentativi rimasti: " + tentativiRimasti + "): ");
            String token = scanner.nextLine().trim();

            if (token.isEmpty()) {
                System.out.println("Il token non può essere vuoto");
                continue;
            }

            try {
                VaultManager.getInstance().init(token);

                System.out.println("Vault Connesso. Il sistema è pronto.");
                connesso = true;
                break;

            } catch (Exception e) {
                tentativiRimasti--;
                System.err.println("Token non valido o errore connessione.");
                if (tentativiRimasti == 0) {
                    System.out.println("\nTROPPI TENTATIVI FALLITI.");
                } else {
                    System.out.println("Riprova.");
                }
            }
        }

        if (!connesso) {
            System.out.println("SYSTEM SHUTDOWN...");
            System.exit(1);
        }

        SpringApplication.run(MioMedApplication.class, args);
    }

    @Bean
    public CommandLineRunner avviaBackup(AuditService auditService) {
        return args -> {
            String adminEmail = "admin@miomed.it";
            Backup backup = new Backup(auditService, adminEmail);
            backup.startScheduledBackup();
            System.out.println("Backup automatico MySQL attivato");
        };
    }
}