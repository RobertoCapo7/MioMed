package com.telemedicina.MioMed.controller;

import com.telemedicina.MioMed.dto.*;
import com.telemedicina.MioMed.model.*;
import com.telemedicina.MioMed.repository.DottoreRepository;
import com.telemedicina.MioMed.repository.PazienteRepository;
import com.telemedicina.MioMed.repository.VisitaRepository;
import com.telemedicina.MioMed.service.PazienteService;
import com.telemedicina.MioMed.service.SecurityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/profile")
public class PazienteController {

    @Autowired
    private PazienteService pazienteService;
    @Autowired
    private VisitaRepository visitaRepository;
    @Autowired
    private PazienteRepository pazienteRepository;
    @Autowired
    private DottoreRepository dottoreRepository;

    private String getUserId(Jwt jwt) {
        return jwt.getSubject();
    }


    @GetMapping("/personal/data")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<PatientProfileData> getPersonalData(@AuthenticationPrincipal Jwt jwt) {
        Paziente data = pazienteService.getPatientProfileData(getUserId(jwt));

        if (data == null) {
            return ResponseEntity.ok(new PatientProfileData());
        }

        String dataNascitaString = data.getDataDiNascita() != null ? data.getDataDiNascita().toString() : "";

        PatientProfileData dto = new PatientProfileData(
                data.getNome(),
                data.getCognome(),
                data.getCodiceFiscale(),
                dataNascitaString
        );
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/clinic/data")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<ClinicalData> getClinicData(@AuthenticationPrincipal Jwt jwt) {
        Paziente paziente = pazienteService.getPatientProfileData(getUserId(jwt));
        DatiClinici data = pazienteService.getClinicalData(paziente.getCodiceFiscale());

        if (data == null) {
            return ResponseEntity.ok(new ClinicalData());
        }

        ClinicalData dto = new ClinicalData(data.getAltezza(), data.getPeso(), data.getGruppoSanguigno(), data.getAllergie(), data.getFarmaci());
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/clinic/data")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<?> saveClinicData(@AuthenticationPrincipal Jwt jwt, @RequestBody ClinicalData data) {
        Paziente paziente = pazienteService.getPatientProfileData(getUserId(jwt));
        pazienteService.saveClinicalData(paziente.getCodiceFiscale(), data);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/files/{fileId}")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<?> deleteReferto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long fileId) {
        try {
            Paziente paziente = pazienteRepository.findByKeycloakId(getUserId(jwt))
                    .orElseThrow(() -> new RuntimeException("Errore: Nessun paziente trovato con questo Keycloak ID."));

            pazienteService.deleteReferto(fileId, paziente.getCodiceFiscale());

            return ResponseEntity.ok().build();

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Referto non trovato o accesso non autorizzato: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Errore durante l'eliminazione: " + e.getMessage());
        }
    }

    @GetMapping("/files")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<List<UploadedFile>> getFilesList(@AuthenticationPrincipal Jwt jwt) {
        Paziente paziente = pazienteRepository.findByKeycloakId(getUserId(jwt))
                .orElseThrow(() -> new RuntimeException("Errore: Nessun paziente trovato con questo Keycloak ID."));
        List<UploadedFile> files = pazienteService.getUploadedFiles(paziente.getCodiceFiscale());
        return ResponseEntity.ok(files);
    }

    @PostMapping(value = "/files/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<?> uploadReferto(@AuthenticationPrincipal Jwt jwt, @RequestPart("file") MultipartFile file) {
        try {
            Paziente paziente = pazienteRepository.findByKeycloakId(getUserId(jwt))
                    .orElseThrow(() -> new RuntimeException("Errore: Nessun paziente trovato con questo Keycloak ID."));
            pazienteService.uploadReferto(paziente.getCodiceFiscale(), file);
            return ResponseEntity.ok("File caricato con successo.");
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Errore di I/O durante l'upload.");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Errore interno del server");
        }
    }

    @GetMapping("/files/{fileId}/download")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<byte[]> downloadReferto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long fileId) {
        try {
            Paziente paziente = pazienteRepository.findByKeycloakId(getUserId(jwt))
                    .orElseThrow(() -> new RuntimeException("Errore: Nessun paziente trovato con questo Keycloak ID."));
            Referto referto = pazienteService.downloadReferto(fileId, paziente.getCodiceFiscale());

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + referto.getFileName() + "\"")
                    .contentType(MediaType.parseMediaType(referto.getContentType()))
                    .body(referto.getData());

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage().getBytes());
        }
    }

    @PostMapping("/prenota")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<?> createRequest(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody VisitRequest visitRequest) {
        Paziente paziente = pazienteService.getPatientProfileData(getUserId(jwt));

        if (paziente == null || paziente.getCodiceFiscale() == null || paziente.getCodiceFiscale().isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Profilo paziente non trovato o Codice Fiscale mancante.");
        }

        String pazienteCodiceFiscale = paziente.getCodiceFiscale();
        String dataRichiesta = visitRequest.getDataRichiesta();

        List<Visita> richiestePendenti = visitaRepository.findByCodiceFiscaleAndStato(pazienteCodiceFiscale, StatoRichiesta.IN_ATTESA);

        if (!richiestePendenti.isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Esiste già una richiesta di visita in fase di approvazione (PENDING). Attendere la risposta prima di inviarne un'altra.");
        }

        List<Visita> richiesteConflittoData = visitaRepository.findByCodiceFiscaleAndDataRichiesta(
                pazienteCodiceFiscale, dataRichiesta);

        if (!richiesteConflittoData.isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Esiste già una richiesta di visita per la data e ora specificate (" + dataRichiesta + "). Si prega di scegliere un altro orario.");
        }

        Visita nuovaRichiesta = new Visita();
        nuovaRichiesta.setDottoreEmail(visitRequest.getDottoreEmail());
        nuovaRichiesta.setDataRichiesta(dataRichiesta); // Usa la data recuperata
        nuovaRichiesta.setCodiceFiscale(pazienteCodiceFiscale);

        Visita richiestaSalvata = visitaRepository.save(nuovaRichiesta);

        return ResponseEntity.status(HttpStatus.CREATED).body(richiestaSalvata);
    }

    @GetMapping("/visite")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<List<VisitaResponsePazient>> getVisitePaziente(@AuthenticationPrincipal Jwt jwt) {
        String pazienteCodiceFiscale = getCodiceFiscaleOrFail(jwt);
        List<Visita> richiesteVisite = visitaRepository.findByCodiceFiscale(pazienteCodiceFiscale);

        List<VisitaResponsePazient> visiteResponse = richiesteVisite.stream()
                .map(this::mapToVisitaResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(visiteResponse);
    }

    private VisitaResponsePazient mapToVisitaResponse(Visita richiesta) {
        Dottore dottore = dottoreRepository.getByEmail(richiesta.getDottoreEmail())
                .orElseThrow(() -> {
                    String errorMessage = String.format(
                            "Violazione Integrità Dati: Dottore con email '%s' non trovato per la Richiesta ID %d.",
                            richiesta.getDottoreEmail(),
                            richiesta.getId()
                    );
                    return new DataIntegrityViolationException(errorMessage);
                });

        LocalDateTime appointmentDate;

        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        DateTimeFormatter dateOnlyFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        try {
            appointmentDate = LocalDateTime.parse(richiesta.getDataRichiesta(), dateTimeFormatter);

        } catch (DateTimeParseException e1) {
            try {
                LocalDate localDate = LocalDate.parse(richiesta.getDataRichiesta(), dateOnlyFormatter);
                appointmentDate = localDate.atStartOfDay();

            } catch (DateTimeParseException e2) {
                throw new RuntimeException(
                        String.format("Errore critico parsing data ('%s') per la Richiesta ID %d. Formato atteso: 'dd/MM/yyyy HH:mm' oppure 'dd/MM/yyyy'",
                                richiesta.getDataRichiesta(), richiesta.getId()),
                        e2
                );
            }
        }

        return new VisitaResponsePazient(
                dottore.getNome(),
                dottore.getCognome(),
                appointmentDate,
                richiesta.getStato().name()
        );
    }

    private String getCodiceFiscaleOrFail(Jwt jwt) {
        Paziente paziente = pazienteService.getPatientProfileData(getUserId(jwt));

        if (paziente == null || paziente.getCodiceFiscale() == null || paziente.getCodiceFiscale().isEmpty()) {
            throw new RuntimeException("Profilo paziente non trovato o Codice Fiscale mancante.");
        }
        return paziente.getCodiceFiscale();
    }
}