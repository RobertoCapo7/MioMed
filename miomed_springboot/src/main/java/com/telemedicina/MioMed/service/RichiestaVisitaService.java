package com.telemedicina.MioMed.service;

import com.telemedicina.MioMed.dto.ActionRequest;
import com.telemedicina.MioMed.model.PazienteDottore;
import com.telemedicina.MioMed.model.StatoRichiesta;
import com.telemedicina.MioMed.model.Visita;
import com.telemedicina.MioMed.repository.PazienteRepository;
import com.telemedicina.MioMed.repository.VisitaRepository;
import com.telemedicina.MioMed.repository.PazienteDottoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.springframework.http.HttpStatus.*;

@Service
public class RichiestaVisitaService {

    @Autowired
    private PazienteDottoreRepository pazienteDottoreRepository;
    @Autowired
    private VisitaRepository visitaRepository;
    @Autowired
    private PazienteRepository pazienteRepository;
    @Autowired
    private EmailService emailService;

    private String getLoggedDoctorEmail() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication instanceof JwtAuthenticationToken) {
            JwtAuthenticationToken jwtToken = (JwtAuthenticationToken) authentication;
            Map<String, Object> attributes = jwtToken.getTokenAttributes();

            System.out.println("Attributi Token: " + attributes);

            String email = (String) attributes.get("email");

            if (email == null || email.isEmpty()) {
                email = (String) attributes.get("preferred_username");
            }

            return email;
        }

        throw new RuntimeException("Impossibile recuperare l'email dal token JWT!");
    }

    private String getLoggedDoctorFullName() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication instanceof JwtAuthenticationToken) {
            JwtAuthenticationToken jwtToken = (JwtAuthenticationToken) authentication;
            Map<String, Object> attributes = jwtToken.getTokenAttributes();

            String nome = (String) attributes.get("given_name");
            String cognome = (String) attributes.get("family_name");

            if (nome != null && cognome != null) {
                return nome + " " + cognome;
            }

            String fullName = (String) attributes.get("name");
            if (fullName != null) {
                return fullName;
            }

            return (String) attributes.getOrDefault("preferred_username", "Dottore");
        }

        return "Dottore";
    }

    public Visita updateRichiestaStatus(Long richiestaId, ActionRequest action) {
        Visita richiesta = visitaRepository.findById(richiestaId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Richiesta non trovata con ID: " + richiestaId));

        String loggedEmail = getLoggedDoctorEmail();
        String loggedDoctorFullName = getLoggedDoctorFullName();

        if (!richiesta.getDottoreEmail().equals(loggedEmail)) {
            throw new ResponseStatusException(FORBIDDEN, "Non hai i permessi per modificare questa richiesta.");
        }

        StatoRichiesta nuovoStato;
        try {
            nuovoStato = StatoRichiesta.valueOf(action.getAction().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(BAD_REQUEST, "Stato non valido: " + action.getAction());
        }

        if (richiesta.getStato() == StatoRichiesta.ACCETTATA || richiesta.getStato() == StatoRichiesta.RIFIUTATA) {
            throw new ResponseStatusException(BAD_REQUEST, "Questa richiesta è già stata processata.");
        }


        var pazienteOpt = pazienteRepository.findByCodiceFiscale(richiesta.getCodiceFiscale());
        String emailPaziente = pazienteOpt.isPresent() ? pazienteOpt.get().getEmail() : null;

        String oggettoEmail = null;
        String testoEmail = null;

        if (nuovoStato == StatoRichiesta.ACCETTATA) {
            boolean esisteGia = pazienteDottoreRepository.existsByDottoreEmailAndCodiceFiscalePaziente(
                    richiesta.getDottoreEmail(),
                    richiesta.getCodiceFiscale()
            );

            if (!esisteGia) {
                PazienteDottore nuovaAssociazione = new PazienteDottore(
                        richiesta.getDottoreEmail(),
                        richiesta.getCodiceFiscale()
                );
                pazienteDottoreRepository.save(nuovaAssociazione);
            }

            oggettoEmail = "Conferma Appuntamento MioMed";
            testoEmail = "Gentile Paziente,\n\nIl Dott. " + loggedDoctorFullName + " ha ACCETTATO la tua richiesta di visita per la data: " + richiesta.getDataRichiesta() + ".\n\nCordiali saluti,\nTeam MioMed";
        }

        else if (nuovoStato == StatoRichiesta.RIFIUTATA) {
            oggettoEmail = "Aggiornamento Appuntamento MioMed";
            testoEmail = "Gentile Paziente,\n\nCi dispiace informarti che il Dott. " + loggedDoctorFullName + " non ha potuto accettare la tua richiesta di visita per la data: " + richiesta.getDataRichiesta() + ".\n\nTi invitiamo a selezionare un'altra data o un altro specialista.\n\nCordiali saluti,\nTeam MioMed";
        }

        if (emailPaziente != null && oggettoEmail != null) {
            try {
                emailService.sendEmail(emailPaziente, oggettoEmail, testoEmail);
                System.out.println("Email inviata con successo a: " + emailPaziente);
            } catch (Exception e) {
                System.err.println("Errore durante l'invio dell'email: " + e.getMessage());
            }
        } else {
            System.err.println("Impossibile inviare email: Paziente non trovato o email mancante per CF: " + richiesta.getCodiceFiscale());
        }

        richiesta.setStato(nuovoStato);
        return visitaRepository.save(richiesta);
    }
}