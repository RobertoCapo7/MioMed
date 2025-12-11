package com.telemedicina.MioMed.service;

import com.telemedicina.MioMed.config.KeycloakFactory;
import com.telemedicina.MioMed.dto.RegisterRequest;
import com.telemedicina.MioMed.model.Paziente;
import com.telemedicina.MioMed.repository.PazienteRepository;
import jakarta.ws.rs.core.Response;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;

@Service
public class RegistrationService {

    @Autowired
    private KeycloakFactory keycloakFactory;

    @Autowired
    private PazienteRepository pazienteRepository;

    private static final String REALM_NAME = "mio_med";

    @Transactional
    public void registraPaziente(RegisterRequest request) throws Exception {
        String nome = request.getFirstName().trim().toUpperCase();
        String cognome = request.getLastName().trim().toUpperCase();
        String cf = request.getFiscalCode().trim().toUpperCase();

        String nameRegex = "^[a-zA-Z\\s'àèìòùÀÈÌÒÙáéíóúÁÉÍÓÚ]+$";
        String cfRegex = "^[A-Z]{6}[0-9]{2}[A-Z][0-9]{2}[A-Z][0-9]{3}[A-Z]$";
        String passwordRegex = "^(?=.*[0-9])(?=.*[A-Z]).{8,}$";

        if (!nome.matches(nameRegex) || !cognome.matches(nameRegex)) {
            throw new Exception("Nome o Cognome contengono caratteri non validi");
        }

        if (!cf.matches(cfRegex)) {
            throw new Exception("Formato Codice Fiscale non valido");
        }

        if (!request.getPassword().matches(passwordRegex)) {
            throw new Exception("La password non è sicura (Serve: 8 caratteri, 1 Maiuscola, 1 Numero)");
        }

        LocalDate dataNascita;
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            dataNascita = LocalDate.parse(request.getBirthDate(), formatter);
        } catch (Exception e) {
            throw new Exception("Formato data non valido. Usa dd/MM/yyyy");
        }

        checkFiscalCodeCoherence(cf, nome, cognome, dataNascita);

        if (pazienteRepository.existsById(cf)) {
            throw new Exception("Paziente già registrato nel database locale (CF esistente)");
        }

        if (pazienteRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new Exception("Email già associata a un paziente nel database locale");
        }

        UserRepresentation user = new UserRepresentation();
        user.setUsername(request.getEmail());
        user.setEmail(request.getEmail());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEnabled(true);

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(request.getPassword());
        credential.setTemporary(false);

        user.setCredentials(Collections.singletonList(credential));

        Keycloak keycloak = keycloakFactory.createClient();
        UsersResource usersResource = keycloak.realm(REALM_NAME).users();
        Response response = usersResource.create(user);

        if (response == null) {
            throw new Exception("Errore sconosciuto durante la creazione utente su Keycloak");
        }

        try {
            int status = response.getStatus();

            switch (status) {
                case 201: {
                    String keycloakUserId = CreatedResponseUtil.getCreatedId(response);
                    System.out.println("Utente creato su Keycloak con ID: " + keycloakUserId);

                    try {
                        usersResource.get(keycloakUserId).executeActionsEmail(Collections.singletonList("VERIFY_EMAIL"));
                        System.out.println("Email di verifica inviata correttamente a: " + request.getEmail());
                    } catch (Exception e) {
                        System.err.println("ATTENZIONE: Impossibile inviare email di verifica. Errore: " + e.getMessage());
                    }

                    Paziente paziente = new Paziente(
                            cf,
                            keycloakUserId,
                            request.getFirstName(),
                            request.getLastName(),
                            dataNascita,
                            request.getEmail()
                    );

                    pazienteRepository.save(paziente);
                    break;
                }

                case 409:
                    throw new Exception("Utente già registrato su Keycloak");

                default:
                    throw new Exception("Errore Keycloak: HTTP " + status);
            }

        } finally {
            response.close();
        }
    }

    private void checkFiscalCodeCoherence(String cf, String nome, String cognome, LocalDate dataNascita) throws Exception {
        String calcCognome = calcolaCodiceCognome(cognome);
        if (!cf.startsWith(calcCognome)) {
            throw new Exception("Il Codice Fiscale non corrisponde al Cognome inserito");
        }

        String calcNome = calcolaCodiceNome(nome);
        if (!cf.substring(3, 6).equals(calcNome)) {
            throw new Exception("Il Codice Fiscale non corrisponde al Nome inserito");
        }

        String annoCF = cf.substring(6, 8);
        String annoAtteso = String.valueOf(dataNascita.getYear()).substring(2);
        if (!annoCF.equals(annoAtteso)) {
            throw new Exception("L'anno nel CF non corrisponde alla data di nascita");
        }

        char meseCF = cf.charAt(8);
        char meseAtteso = getLetteraMese(dataNascita.getMonthValue());
        if (meseCF != meseAtteso) {
            throw new Exception("Il mese nel CF non corrisponde alla data di nascita");
        }

        int giornoCF = Integer.parseInt(cf.substring(9, 11));
        int giornoNascita = dataNascita.getDayOfMonth();

        boolean isMaschio = (giornoCF == giornoNascita);
        boolean isFemmina = (giornoCF == (giornoNascita + 40));

        if (!isMaschio && !isFemmina) {
            throw new Exception("Il giorno nel CF non corrisponde alla data di nascita (Verifica Giorno o Sesso)");
        }
    }

    private String calcolaCodiceCognome(String s) {
        String cons = getConsonanti(s);
        String vocs = getVocali(s);
        String res = (cons + vocs + "XXX");
        return res.substring(0, 3);
    }

    private String calcolaCodiceNome(String s) {
        String cons = getConsonanti(s);
        String vocs = getVocali(s);

        if (cons.length() >= 4) {
            return "" + cons.charAt(0) + cons.charAt(2) + cons.charAt(3);
        } else {
            return (cons + vocs + "XXX").substring(0, 3);
        }
    }

    private String getConsonanti(String s) {
        return s.replaceAll("[^BCDFGHJKLMNPQRSTVWXYZ]", "");
    }

    private String getVocali(String s) {
        return s.replaceAll("[^AEIOU]", "");
    }

    private char getLetteraMese(int mese) {
        char[] codici = {'A', 'B', 'C', 'D', 'E', 'H', 'L', 'M', 'P', 'R', 'S', 'T'};
        if (mese >= 1 && mese <= 12) return codici[mese - 1];
        return 'X';
    }
}