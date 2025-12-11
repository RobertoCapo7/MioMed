package com.telemedicina.MioMed.service;

import com.telemedicina.MioMed.dto.ClinicalData;
import com.telemedicina.MioMed.dto.UploadedFile;
import com.telemedicina.MioMed.model.*;
import com.telemedicina.MioMed.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PazienteService {
    @Autowired private DatiCliniciRepository clinicalRepo;
    @Autowired private RefertoRepository refertoRepo;
    @Autowired private PazienteRepository pazienteRepo;
    @Autowired private SecurityService securityService;
    @Autowired private RefertoRepository refertoRepository;

    public Paziente getPatientProfileData(String userId) {
        return pazienteRepo.findByKeycloakId(userId).orElse(null);
    }

    public void saveClinicalData(String codiceFiscale, ClinicalData data) {
        DatiClinici entity = clinicalRepo.findById(codiceFiscale)
                .orElse(new DatiClinici());
        entity.setCodiceFiscale(codiceFiscale);
        entity.setAltezza(data.altezza);
        entity.setPeso(data.peso);
        entity.setGruppoSanguigno(data.gruppoSanguigno);
        entity.setAllergie(data.allergie);
        entity.setFarmaci(data.farmaci);

        clinicalRepo.save(entity);
    }

    public DatiClinici getClinicalData(String codiceFiscale) {
        return clinicalRepo.findByCodiceFiscale(codiceFiscale);
    }


    public void uploadReferto(String codiceFiscale, MultipartFile file) throws IOException, RuntimeException {
        String safeFilename = securityService.getValidFilename(file);
        securityService.validaPdf(file, safeFilename);

        Referto upload = new Referto();
        upload.setCodiceFiscale(codiceFiscale);
        upload.setFileName(safeFilename);
        upload.setContentType("application/pdf");
        upload.setData(file.getBytes());
        upload.setFileHash(securityService.calculateHash(file.getBytes()));

        refertoRepo.save(upload);
    }

    public List<UploadedFile> getUploadedFiles(String codiceFiscale) {
        List<Referto> refertoEntities = refertoRepo.findByCodiceFiscaleOrderByUploadDateDesc(codiceFiscale);

        return refertoEntities.stream()
                .map(r -> new UploadedFile(
                        r.getId().toString(),
                        r.getFileName(),
                        r.getUploadDate().toLocalDate().toString()
                ))
                .collect(Collectors.toList());
    }

    public Referto downloadReferto(Long fileId, String userId) {
        Referto referto = refertoRepo.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Referto non trovato con ID: " + fileId));
        Paziente paziente = pazienteRepo.getReferenceById(userId);
        if (!referto.getCodiceFiscale().equals(paziente.getCodiceFiscale()))
            throw new RuntimeException("Accesso non autorizzato al referto. Il file non appartiene a questo utente.");

        return referto;
    }

    @Transactional
    public void deleteReferto(Long fileId, String codiceFiscale) {
        Referto referto = refertoRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Referto non trovato con ID: " + fileId));

        if (!referto.getCodiceFiscale().equals(codiceFiscale)) {
            throw new RuntimeException("Accesso non autorizzato. Il referto non appartiene a questo paziente.");
        }

        refertoRepository.delete(referto);
    }
}