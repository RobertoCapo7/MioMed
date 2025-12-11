package com.telemedicina.MioMed;

import com.telemedicina.MioMed.config.VaultManager;
import com.telemedicina.MioMed.model.AuditLog;
import com.telemedicina.MioMed.service.AuditService;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Backup {

    private final String dbName = "mio_med";
    private final String mysqldumpPath = "/usr/local/mysql/bin/mysqldump";
    private final String backupDir = "backup";

    private final AuditService auditService;
    private final String currentUserEmail;

    protected Backup(AuditService auditService, String currentUserEmail) {
        this.auditService = auditService;
        this.currentUserEmail = currentUserEmail;
    }

    protected void startScheduledBackup() {
        Timer timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                backupDatabase();
            }
        }, 0, 10 * 60 * 1000);
    }

    private void backupDatabase() {
        try {
            File dir = new File(backupDir);
            if (!dir.exists()) dir.mkdirs();

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String backupFile = backupDir + "/backup_" + timestamp + ".sql";
            String encryptedFile = backupFile + ".enc";

            System.out.println("Avvio Backup Database...");

            List<String> commands = Arrays.asList(
                    mysqldumpPath,
                    "-u" + VaultManager.getInstance().getSecret("user", "MySQL"),
                    "-p" + VaultManager.getInstance().getSecret("password", "MySQL"),
                    "--single-transaction",
                    "--routines",
                    "--triggers",
                    "--events",
                    "--result-file=" + backupFile,
                    dbName
            );

            ProcessBuilder pb = new ProcessBuilder(commands);
            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                System.out.println("Backup riuscito: " + backupFile);

                encryptBackupFile(backupFile, encryptedFile);

                Files.deleteIfExists(new File(backupFile).toPath());

                System.out.println("Backup cifrato con AES: " + encryptedFile);

                logAuditSuccess(encryptedFile);
            } else {
                System.err.println("Backup fallito. Codice uscita: " + exitCode);
                printError(process);
                logAuditFailure(exitCode);
            }

        } catch (Exception e) {
            e.printStackTrace();
            logAuditException(e);
        }
    }


    private void encryptBackupFile(String inputFile, String outputFile) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(VaultManager.getInstance().getSecret("AESKey", "Backup"));

        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");

        SecureRandom random = new SecureRandom();

        byte[] iv = new byte[12];
        random.nextBytes(iv);

        GCMParameterSpec spec = new GCMParameterSpec(128, iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        FileInputStream fis = new FileInputStream(inputFile);
        FileOutputStream fos = new FileOutputStream(outputFile);

        fos.write(iv);

        byte[] buffer = new byte[4096];
        int bytesRead;

        while ((bytesRead = fis.read(buffer)) != -1) {
            byte[] encrypted = cipher.update(buffer, 0, bytesRead);
            if (encrypted != null) fos.write(encrypted);
        }

        byte[] finalBytes = cipher.doFinal();
        fos.write(finalBytes);

        fis.close();
        fos.close();
    }

    private void logAuditSuccess(String encryptedFile) {
        auditService.logEvent(
                currentUserEmail,
                AuditLog.ActionType.CREAZIONE_RECORD,
                "BACKUP",
                null,
                "Backup MySQL cifrato con successo: " + encryptedFile,
                "localhost"
        );
    }

    private void logAuditFailure(int exitCode) {
        auditService.logEvent(
                currentUserEmail,
                AuditLog.ActionType.ERROR,
                "BACKUP",
                null,
                "Backup MySQL fallito. Codice uscita: " + exitCode,
                "localhost"
        );
    }

    private void logAuditException(Exception e) {
        auditService.logEvent(
                currentUserEmail,
                AuditLog.ActionType.ERROR,
                "BACKUP",
                null,
                "Eccezione durante backup MySQL: " + e.getMessage(),
                "localhost"
        );
    }

    private void printError(Process process) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.err.println(line);
            }
        }
    }

    public static void decryptFile(String inputFile, String outputFile) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(VaultManager.getInstance().getSecret("AESKey", "Backup"));

        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");

        FileInputStream fis = new FileInputStream(inputFile);

        byte[] iv = new byte[12];
        fis.read(iv);

        GCMParameterSpec spec = new GCMParameterSpec(128, iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        FileOutputStream fos = new FileOutputStream(outputFile);

        byte[] buffer = new byte[4096];
        int bytesRead;

        while ((bytesRead = fis.read(buffer)) != -1) {
            byte[] decrypted = cipher.update(buffer, 0, bytesRead);
            if (decrypted != null) fos.write(decrypted);
        }

        byte[] finalBytes = cipher.doFinal();
        fos.write(finalBytes);

        fis.close();
        fos.close();
    }
}