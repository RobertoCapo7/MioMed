package com.telemedicina.MioMed.service;

import com.telemedicina.MioMed.config.KeycloakFactory;
import com.telemedicina.MioMed.model.Paziente;
import com.telemedicina.MioMed.repository.*;
import jakarta.transaction.Transactional;
import org.keycloak.admin.client.Keycloak;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class AccountService {
    @Autowired private PazienteRepository pazienteRepository;
    @Autowired private DatiCliniciRepository datiCliniciRepository;
    @Autowired private RefertoRepository refertoRepository;
    @Autowired private VisitaRepository visitaRepository;
    @Autowired private PazienteDottoreRepository pazienteDottoreRepository;
    @Autowired private DottoreRepository dottoreRepository;
    @Autowired private KeycloakFactory keycloakFactory;

    @Transactional
    public void deleteAccount(String email, boolean isDottore) {

        if (isDottore) {
            System.out.println("🧹 Cancellazione dati DOTTORE...");
            pazienteDottoreRepository.deleteByDottoreEmail(email);
            visitaRepository.deleteByDottoreEmail(email);
            dottoreRepository.deleteByEmail(email);

        } else {
            Paziente paziente = pazienteRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Errore critico: Paziente perso durante la transazione."));

            String cf = paziente.getCodiceFiscale();

            datiCliniciRepository.deleteByCodiceFiscale(cf);
            refertoRepository.deleteByCodiceFiscale(cf);
            visitaRepository.deleteByCodiceFiscale(cf);
            pazienteDottoreRepository.deleteByCodiceFiscalePaziente(cf);

            pazienteRepository.delete(paziente);
        }
    }

    public void sendResetPasswordEmail() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        String userId = jwt.getClaimAsString("sub");

        Keycloak keycloak = keycloakFactory.createClient();
        keycloak.realm("mio_med")
                .users()
                .get(userId)
                .executeActionsEmail(Collections.singletonList("UPDATE_PASSWORD"));
    }
}