package com.telemedicina.MioMed.controller;

import com.telemedicina.MioMed.config.KeycloakFactory;
import com.telemedicina.MioMed.dto.RegisterRequest;
import com.telemedicina.MioMed.model.Dottore;
import com.telemedicina.MioMed.repository.DottoreRepository;
import com.telemedicina.MioMed.repository.PazienteRepository;
import com.telemedicina.MioMed.model.Paziente;
import com.telemedicina.MioMed.service.AccountService;
import com.telemedicina.MioMed.service.PazienteService;
import com.telemedicina.MioMed.service.RegistrationService;
import org.keycloak.admin.client.Keycloak;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/users")
public class AccountController {

    @Autowired
    private KeycloakFactory keycloakFactory;
    @Autowired
    private PazienteRepository pazienteRepository;
    @Autowired
    private DottoreRepository dottoreRepository;
    @Autowired
    private RegistrationService registrationService;
    @Autowired
    private AccountService accountService;

    private static final String REALM_NAME = "mio_med";


    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody RegisterRequest request) {
        try {
            registrationService.registraPaziente(request);
            return ResponseEntity.ok("Registrazione completata con successo");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Errore: " + e.getMessage());
        }
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> deleteMyAccount(@AuthenticationPrincipal Jwt jwt) {
        try {
            String userId = jwt.getSubject();
            String email = jwt.getClaimAsString("email");

            if (email == null) {
                return ResponseEntity.status(400).body("Email non trovata nel token.");
            }

            boolean isDottore = dottoreRepository.getByEmail(email).isPresent();
            boolean isPaziente = !isDottore && pazienteRepository.findByEmail(email).isPresent();

            if (!isDottore && !isPaziente) {
                return ResponseEntity.status(404).body("Errore: Profilo utente non trovato nel database locale. Impossibile procedere.");
            }

            accountService.deleteAccount(email, isDottore);

            Keycloak keycloak = keycloakFactory.createClient();
            keycloak.realm(REALM_NAME).users().get(userId).remove();

            return ResponseEntity.ok("Account eliminato con successo.");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Errore eliminazione: " + e.getMessage());
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@AuthenticationPrincipal Jwt jwt) {
        try {
            String userId = jwt.getSubject();
            Keycloak keycloak = keycloakFactory.createClient();
            keycloak.realm(REALM_NAME).users().get(userId).logout();
            return ResponseEntity.ok("Logout effettuato con successo.");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Errore durante il logout su Keycloak: " + e.getMessage());
        }
    }

    @PostMapping("/reset-password-email")
    @PreAuthorize("hasAnyRole('default-roles-mio_med', 'dottore')")
    public ResponseEntity<Void> requestPasswordReset() {
        try {
            accountService.sendResetPasswordEmail();
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}