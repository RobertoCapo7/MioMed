package com.telemedicina.MioMed.controller;

import com.telemedicina.MioMed.dto.*;
import com.telemedicina.MioMed.model.*;
import com.telemedicina.MioMed.repository.*;
import com.telemedicina.MioMed.service.DoctorService;
import com.telemedicina.MioMed.service.RichiestaVisitaService;
import com.telemedicina.MioMed.service.SecurityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/doctors")
public class DottoreController {

    @Autowired
    private DoctorService doctorService;
    @Autowired
    private PazienteRepository pazienteRepository;
    @Autowired
    private RichiestaVisitaService richiestaVisitaService;
    @Autowired
    private DatiCliniciRepository clinicalRepository;
    @Autowired
    private SecurityService securityService;
    @Autowired
    private VisitaRepository richiestaVisitaRepo;
    @Autowired
    private PazienteDottoreRepository pazienteDottoreRepository;
    @Autowired
    private RefertoRepository refertoRepository;


    @PostMapping(value = "/request", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadRequest(
            @RequestParam("nome") String nome,
            @RequestParam("cognome") String cognome,
            @RequestParam("specializzazione") String specializzazione,
            @RequestParam("email") String email,
            @RequestParam("numeroOrdine") String numeroOrdine,
            @RequestParam("provincia") String provincia,
            @RequestParam("indirizzo") String indirizzo,
            @RequestPart("documento") MultipartFile documento,
            @RequestPart("curriculum") MultipartFile curriculum,
            @RequestPart("photo") MultipartFile photo
    ) {
        try {
            doctorService.salvaRichiesta(nome, cognome, specializzazione, email, numeroOrdine, provincia, indirizzo, documento, curriculum, photo);
            return ResponseEntity.ok("Richiesta inviata con successo");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Errore nel salvataggio: " + e.getMessage());
        }
    }


    @PostMapping("/cartella")
    @PreAuthorize("hasRole('dottore')")
    public ResponseEntity<?> getCartellaPaziente(@RequestBody RefertiListRequest request) {

        String codiceFiscale = request.getCodiceFiscale();

        if (codiceFiscale == null || codiceFiscale.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Il Codice Fiscale del paziente è richiesto nel corpo della richiesta.");
        }

        Paziente paziente = pazienteRepository.findByCodiceFiscale(codiceFiscale)
                .orElseThrow(() -> new RuntimeException("Paziente non trovato"));

        String emailDottore = getLoggedDoctorEmail();

        boolean isAssociato = pazienteDottoreRepository.existsByDottoreEmailAndCodiceFiscalePaziente(
                emailDottore, codiceFiscale);

        if (!isAssociato) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Errore: Non hai i permessi per visualizzare questo paziente.");
        }

        DatiClinici datiClinici = clinicalRepository.findById(codiceFiscale)
                .orElse(new DatiClinici());

        ClinicalDataDto dto = new ClinicalDataDto(
                paziente.getNome(),
                paziente.getCognome(),
                paziente.getCodiceFiscale(),
                paziente.getDataDiNascita().toString(),
                datiClinici.getAltezza(),
                datiClinici.getPeso(),
                datiClinici.getGruppoSanguigno(),
                datiClinici.getAllergie(),
                datiClinici.getFarmaci()
        );

        return ResponseEntity.ok(dto);
    }

    @GetMapping("/referto/download/{id}")
    @PreAuthorize("hasRole('dottore')")
    public ResponseEntity<byte[]> downloadReferto(@PathVariable("id") Long id) {
        String emailDottore = getLoggedDoctorEmail();

        Referto referto = refertoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File non trovato con ID: " + id));

        String calculatedHash = securityService.calculateHash(referto.getData());

        boolean isAssociato = pazienteDottoreRepository.existsByDottoreEmailAndCodiceFiscalePaziente(
                emailDottore, referto.getCodiceFiscale());

        if (!isAssociato) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
        }

        if (calculatedHash == null || !calculatedHash.equals(referto.getFileHash())) {
            return ResponseEntity.internalServerError().build();
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + referto.getFileName() + "\"")
                .contentType(MediaType.parseMediaType(referto.getContentType()))
                .body(referto.getData());
    }

    @PostMapping(value = "/referto/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('dottore')")
    public ResponseEntity<?> uploadRefertoPerPaziente(
            @RequestParam("file") MultipartFile file,
            @RequestParam("codiceFiscale") String codiceFiscalePaziente) {

        try {
            String filename = securityService.getValidFilename(file);

            String emailDottore = getLoggedDoctorEmail();

            boolean isAssociato = pazienteDottoreRepository.existsByDottoreEmailAndCodiceFiscalePaziente(
                    emailDottore, codiceFiscalePaziente);

            if (!isAssociato) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Errore: Non sei autorizzato a caricare referti per questo paziente.");
            }

            securityService.validaPdf(file, filename);

            Referto referto = new Referto();
            referto.setCodiceFiscale(codiceFiscalePaziente);
            referto.setFileName(filename);
            referto.setContentType("application/pdf");
            referto.setData(file.getBytes());
            referto.setFileHash(securityService.calculateHash(file.getBytes()));

            refertoRepository.save(referto);

            return ResponseEntity.ok("Referto caricato e inviato al paziente con successo.");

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

    @PostMapping("/referti")
    @PreAuthorize("hasRole('dottore')")
    public ResponseEntity<?> getListaRefertiPaziente(@RequestBody RefertiListRequest request) {
        String codiceFiscale = request.getCodiceFiscale();

        if (codiceFiscale == null || codiceFiscale.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Il Codice Fiscale del paziente è richiesto nel corpo della richiesta.");
        }

        String emailDottore = getLoggedDoctorEmail();

        boolean isAssociato = pazienteDottoreRepository.existsByDottoreEmailAndCodiceFiscalePaziente(
                emailDottore, codiceFiscale);

        if (!isAssociato) {
            return ResponseEntity.status(403).body("Non autorizzato a vedere i referti di questo paziente.");
        }

        List<Referto> referti = refertoRepository.findByCodiceFiscaleOrderByUploadDateDesc(codiceFiscale);

        List<RefertoDto> responseList = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        for (Referto ref : referti) {

            String dataFormattata = "N/D";
            if (ref.getUploadDate() != null) {
                dataFormattata = ref.getUploadDate().format(formatter);
            }

            responseList.add(new RefertoDto(
                    ref.getId(),
                    ref.getFileName()
            ));
        }

        return ResponseEntity.ok(responseList);
    }



    @GetMapping("/pazienti")
    @PreAuthorize("hasRole('dottore')")
    public ResponseEntity<List<PazienteResponse>> getPazientiAssociati() {
        String emailDottore = getLoggedDoctorEmail();

        List<PazienteDottore> associazioni = pazienteDottoreRepository.findByDottoreEmail(emailDottore);
        List<PazienteResponse> response = new ArrayList<>();

        for (PazienteDottore assoc : associazioni) {
            pazienteRepository.findByCodiceFiscale(assoc.getCodiceFiscalePaziente())
                    .ifPresent(p -> {
                        response.add(new PazienteResponse(
                                p.getNome(),
                                p.getCognome(),
                                p.getCodiceFiscale(),
                                p.getEmail()
                        ));
                    });
        }

        return ResponseEntity.ok(response);
    }


    private String getLoggedDoctorEmail() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication instanceof JwtAuthenticationToken) {
            JwtAuthenticationToken jwtToken = (JwtAuthenticationToken) authentication;
            Map<String, Object> attributes = jwtToken.getTokenAttributes();

            String email = (String) attributes.get("email");

            if (email == null || email.isEmpty()) {
                email = (String) attributes.get("preferred_username");
            }

            if (email != null) {
                return email;
            }
        }

        throw new RuntimeException("Errore: Impossibile recuperare l'email dal Token JWT.");
    }

    @PostMapping("/curriculum")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<byte[]> downloadCurriculumByEmail(@RequestBody EmailRequest request) {
        try {
            Dottore doc = doctorService.getRichiesta(request.getEmail());
            String calculatedCurriculumHash = securityService.calculateHash(doc.getCurriculumData());
            String calculatedPhotoHash = securityService.calculateHash(doc.getPhotoData());

            boolean curriculumCorrupted = doc.getCurriculumHash() != null
                    && !doc.getCurriculumHash().equals(calculatedCurriculumHash);

            boolean photoCorrupted = doc.getPhotoHash() != null
                    && !doc.getPhotoHash().equals(calculatedPhotoHash);

            if (curriculumCorrupted || photoCorrupted) {
                return ResponseEntity.internalServerError().build();
            }
            String filename = String.format("curriculum_%s_%s.pdf", doc.getCognome(), doc.getNome());

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, String.format("attachment; filename=\"%s\"", filename))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(doc.getCurriculumData());
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("visite/{id}/action")
    @PreAuthorize("hasRole('dottore')")
    public ResponseEntity<Visita> updateRichiesta(
            @PathVariable("id") Long richiestaId,
            @RequestBody ActionRequest actionRequest) {

        Visita updatedRichiesta = richiestaVisitaService.updateRichiestaStatus(richiestaId, actionRequest);

        return ResponseEntity.ok(updatedRichiesta);
    }

    @GetMapping("/visite")
    @PreAuthorize("hasRole('dottore')")
    public ResponseEntity<List<VisitaResponseDoctor>> getRichiestePendenti(@AuthenticationPrincipal Jwt jwt) {
        String emailDottore = jwt.getClaimAsString("email");
        List<Visita> richiesteVisite = richiestaVisitaRepo.findByDottoreEmail(emailDottore);

        List<VisitaResponseDoctor> responseList = richiesteVisite.stream()
                .map(richiesta -> {
                    Paziente paziente = pazienteRepository.findByCodiceFiscale(richiesta.getCodiceFiscale()).orElse(null);

                    LocalDateTime dataOraVisita;

                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

                    try {
                        dataOraVisita = LocalDateTime.parse(richiesta.getDataRichiesta(), formatter);
                    } catch (java.time.format.DateTimeParseException e) {
                        throw new RuntimeException(
                                String.format("Errore parsing data ('%s') ID %d. Atteso: dd/MM/yyyy HH:mm",
                                        richiesta.getDataRichiesta(), richiesta.getId()), e);
                    }

                    return new VisitaResponseDoctor(
                            richiesta.getId(),
                            paziente.getNome(),
                            paziente.getCognome(),
                            dataOraVisita,
                            richiesta.getStato().toString()
                    );
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(responseList);
    }


    @GetMapping("/search")
    @PreAuthorize("hasRole('default-roles-mio_med')")
    public ResponseEntity<List<Dottore>> searchDoctors(
            @RequestParam(value = "query", required = false, defaultValue = "") String query) {

        try {
            List<Dottore> dottores = doctorService.searchDoctors(query);
            return ResponseEntity.ok(dottores);
        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}