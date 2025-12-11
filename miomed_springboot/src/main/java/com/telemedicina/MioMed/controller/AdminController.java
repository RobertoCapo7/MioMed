package com.telemedicina.MioMed.controller;

import com.telemedicina.MioMed.dto.EmailRequest;
import com.telemedicina.MioMed.dto.ResponseRequestDoctor;
import com.telemedicina.MioMed.model.RichiestaDottore;
import com.telemedicina.MioMed.repository.RichiestaDottoreRepository;
import com.telemedicina.MioMed.service.DoctorService;
import com.telemedicina.MioMed.service.SecurityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin")
public class AdminController {
    @Autowired
    private DoctorService doctorService;
    @Autowired
    private RichiestaDottoreRepository richiestaDottoreRepository;

    @PostMapping("response_doctor_request")
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<?> approve(@RequestBody ResponseRequestDoctor request) {
        if (request.getId() == null) {
            return ResponseEntity.badRequest().body("ID richiesta mancante.");
        }

        if (Boolean.TRUE.equals(request.getApprove())) {
            doctorService.approvaDottore(request.getId());
            return ResponseEntity.ok("Dottore approvato e ruolo Keycloak assegnato!");
        } else {
            doctorService.rifiutaDottore(request.getId());
            return ResponseEntity.ok("Richiesta dottore rifiutata.");
        }
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<List<RichiestaDottore>> getPendingRequests() {
        return ResponseEntity.ok(doctorService.getRichiesteInAttesa());
    }

    @PostMapping("/documento")
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<byte[]> downloadDocumento(@RequestBody EmailRequest request) {

        String email = request.getEmail();

        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            RichiestaDottore doc = richiestaDottoreRepository.getByEmail(email);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getDocumentoName() + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(doc.getDocumentoData());

        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/curriculum")
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<byte[]> downloadCurriculumByEmail(@RequestBody EmailRequest request) {
        try {
            RichiestaDottore doc = richiestaDottoreRepository.getByEmail(request.getEmail());
            String filename = String.format("curriculum_%s_%s.pdf", doc.getCognome(), doc.getNome());

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, String.format("attachment; filename=\"%s\"", filename))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(doc.getCurriculumData());
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}