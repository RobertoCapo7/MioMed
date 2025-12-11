package com.telemedicina.MioMed.service;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import xyz.capybara.clamav.ClamavClient;
import xyz.capybara.clamav.commands.scan.result.ScanResult;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Service
public class SecurityService {
    private final Tika tika = new Tika();
    private static final long MAX_PDF_SIZE = 10 * 1024 * 1024;
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final Pattern FILENAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._()\\-]+$");
    private final ClamavClient clamavClient = new ClamavClient("localhost", 3310);

    public String calculateHash(byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            return null;
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(fileData);

            return HexFormat.of().formatHex(hashBytes);

        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Errore algoritmo SHA-256", e);
        }
    }

    public void validaPdf(MultipartFile file, String fieldName) {
        if (file.getSize() > MAX_PDF_SIZE) {
            long maxSizeInMb = MAX_PDF_SIZE / 1024 / 1024;
            throw new RuntimeException(
                    "Il file " + fieldName + " supera la dimensione massima di " + maxSizeInMb + "MB."
            );
        }

        String detectedType;

        try (InputStream inputStream = file.getInputStream()) {
            detectedType = tika.detect(inputStream, file.getOriginalFilename());
            scanFile(file);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la lettura del file PDF " + fieldName + ": " + e.getMessage());
        }

        if (!"application/pdf".equalsIgnoreCase(detectedType)) {
            throw new RuntimeException(
                    "Il file '" + fieldName + "' non è un PDF valido. (Tipo rilevato: " + detectedType + ")"
            );
        }
    }

    public void validaImmagine(MultipartFile file, String fieldName) {
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new RuntimeException(
                    "Il file " + fieldName + " supera la dimensione massima di " + (MAX_FILE_SIZE / 1024 / 1024) + "MB."
            );
        }

        String detectedType;

        try (InputStream inputStream = file.getInputStream()) {
            detectedType = tika.detect(inputStream, file.getOriginalFilename());
            scanFile(file);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la lettura del file " + fieldName + ": " + e.getMessage());
        }

        String lowerCaseDetectedType = detectedType.toLowerCase();

        boolean isJpeg = lowerCaseDetectedType.equals("image/jpeg") || lowerCaseDetectedType.equals("image/jpg");
        boolean isPng = lowerCaseDetectedType.equals("image/png");

        if (!isJpeg && !isPng) {
            throw new RuntimeException(
                    "Il file " + fieldName + " non è supportato. Atteso: JPG o PNG. Rilevato: " + detectedType
            );
        }
    }

    public void scanFile(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {

            ScanResult result = clamavClient.scan(inputStream);

            if (result instanceof ScanResult.VirusFound) {
                ScanResult.VirusFound found = (ScanResult.VirusFound) result;
                throw new SecurityException("MALWARE RILEVATO: " + found.getFoundViruses());
            }

        } catch (SecurityException e) {
            throw e;

        } catch (IOException e) {
            throw new RuntimeException("Errore lettura file", e);

        } catch (Exception e) {
            throw new RuntimeException("Errore comunicazione con ClamAV. Hai lanciato 'clamd' da terminale?", e);
        }
    }
    public String getValidFilename(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getOriginalFilename() == null) {
            throw new IllegalArgumentException("File vuoto o nullo");
        }

        String safeFilename = StringUtils.cleanPath(file.getOriginalFilename());

        if (safeFilename.contains("..")) {
            throw new SecurityException("Path traversal rilevato");
        }

        if (!FILENAME_PATTERN.matcher(safeFilename).matches()) {
            throw new IllegalArgumentException("Caratteri non validi nel nome file");
        }

        if (!safeFilename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Estensione non valida (richiesto PDF)");
        }

        return safeFilename;
    }
}
