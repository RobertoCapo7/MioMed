package com.telemedicina.MioMed.service;

import com.telemedicina.MioMed.config.KeycloakFactory;
import com.telemedicina.MioMed.model.Dottore;
import com.telemedicina.MioMed.model.RichiestaDottore;
import com.telemedicina.MioMed.repository.DottoreRepository;
import com.telemedicina.MioMed.repository.RichiestaDottoreRepository;
import jakarta.ws.rs.core.Response;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class DoctorService {

    @Autowired
    private RichiestaDottoreRepository requestRepository;

    @Autowired
    private DottoreRepository dottoreRepository;

    @Autowired
    private SecurityService securityService;

    @Autowired private KeycloakFactory keycloakFactory;

    private static final String REALM_NAME = "mio_med";
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
    private static final String PROVINCIA_REGEX = "^[A-Z]{2}$";
    private static final String NUMERO_ORDINE_REGEX = "^\\d+$";

    public void salvaRichiesta(String nome, String cognome, String indirizzo, String specializzazione,
                               String numeroOrdine, String provincia, String email,
                               MultipartFile documento, MultipartFile curriculum,
                               MultipartFile photo) throws IOException {

        if (nome == null || nome.trim().isEmpty()) throw new RuntimeException("Nome non valido");
        if (cognome == null || cognome.trim().isEmpty()) throw new RuntimeException("Cognome non valido");
        if (specializzazione == null || specializzazione.trim().isEmpty()) throw new RuntimeException("Specializzazione non valida");
        if (indirizzo == null || indirizzo.trim().isEmpty()) throw new RuntimeException("Indirizzo non valida");
        if (email == null || !Pattern.matches(EMAIL_REGEX, email)) {
            System.out.println(email);
            throw new RuntimeException("Email non valida");
        }
        if (numeroOrdine == null || !Pattern.matches(NUMERO_ORDINE_REGEX, numeroOrdine)) throw new RuntimeException("Numero ordine non valido");

        if (provincia == null) provincia = "";
        provincia = provincia.trim().toUpperCase();
        if (!Pattern.matches(PROVINCIA_REGEX, provincia)) throw new RuntimeException("Provincia non valida (es. MI)");

        if (documento == null || documento.isEmpty()) throw new RuntimeException("Manca Doc. Identità");
        securityService.validaPdf(documento, "Documento Identità");

        if (curriculum == null || curriculum.isEmpty()) throw new RuntimeException("Manca Curriculum");
        securityService.validaPdf(curriculum, "Curriculum");

        if (photo == null || photo.isEmpty()) throw new RuntimeException("Manca Foto profilo");
        securityService.validaImmagine(photo, "Foto Profilo");

        RichiestaDottore req = new RichiestaDottore();

        req.setNome(nome.trim());
        req.setCognome(cognome.trim());
        req.setSpecializzazione(specializzazione.trim());
        req.setEmail(email);
        req.setNumeroOrdine(numeroOrdine);
        req.setProvincia(provincia);
        req.setIndirizzo(indirizzo);

        String fileNameDocumento = securityService.getValidFilename(documento);
        req.setDocumentoName(fileNameDocumento);
        req.setDocumentoData(documento.getBytes());

        String fileNameCurriculum = securityService.getValidFilename(curriculum);
        req.setCurriculumName(fileNameCurriculum);
        req.setCurriculumData(curriculum.getBytes());

        req.setPhotoData(photo.getBytes());
        req.setStatus(RichiestaDottore.RequestStatus.PENDING);

        requestRepository.save(req);
    }


    public void approvaDottore(Long requestId) {
        Optional<RichiestaDottore> requestOptional = requestRepository.findById(requestId);

        if (!requestOptional.isPresent()) {
            throw new RuntimeException("Richiesta Dottore non trovata con ID: " + requestId);
        }

        RichiestaDottore req = requestOptional.get();
        String email = req.getEmail();
        String userId;
        Keycloak keycloak = keycloakFactory.createClient();
        List<UserRepresentation> existingUsers = keycloak.realm(REALM_NAME).users().search(email, true);
        boolean isNewUser = false;

        if (existingUsers != null && !existingUsers.isEmpty()) {
            userId = existingUsers.get(0).getId();
            System.out.println("Utente Keycloak già esistente. Aggiorno ruolo.");
        } else {
            isNewUser = true;
            userId = creaNuovoDottore(email);
            System.out.println("Nuovo utente Keycloak creato per il dottore.");
        }

        configuraRuoliDottore(userId, email);

        if (isNewUser) {
            inviaEmailAttivazione(userId, email);

            Dottore approvedDottore = new Dottore();

            approvedDottore.setNome(req.getNome());
            approvedDottore.setCognome(req.getCognome());
            approvedDottore.setSpecializzazione(req.getSpecializzazione());
            approvedDottore.setEmail(req.getEmail());
            approvedDottore.setIndirizzo(req.getIndirizzo());
            approvedDottore.setNumeroOrdine(req.getNumeroOrdine());
            approvedDottore.setProvincia(req.getProvincia());
            approvedDottore.setUserId(userId);
            approvedDottore.setPhotoData(req.getPhotoData());
            approvedDottore.setPhotoHash(securityService.calculateHash(req.getPhotoData()));
            approvedDottore.setCurriculumData(req.getCurriculumData());
            approvedDottore.setCurriculumHash(securityService.calculateHash(req.getCurriculumData()));

            dottoreRepository.save(approvedDottore);
            requestRepository.delete(req);

            System.out.println("Dottore approvato e registrato con successo: " + email);
        }
    }

    private void assignAttribute(String userId, String key, String value) {
        Keycloak keycloak = keycloakFactory.createClient();
        UserResource userResource = keycloak.realm(REALM_NAME).users().get(userId);
        UserRepresentation user = userResource.toRepresentation();

        Map<String, List<String>> attributes = user.getAttributes();
        if (attributes == null) {
            attributes = new HashMap<>();
            user.setAttributes(attributes);
        }

        attributes.put(key, Arrays.asList(value));
        userResource.update(user);

        UserRepresentation reloadedUser = keycloak.realm(REALM_NAME).users().get(userId).toRepresentation();
        if (reloadedUser.getAttributes() != null && reloadedUser.getAttributes().containsKey(key)) {
            System.out.println("DEBUG: Attributo salvato correttamente su Keycloak -> " + key + ": " + value);
        } else {
            System.err.println("ERRORE GRAVE: Keycloak ha ignorato l'update dell'attributo " + key);
        }
    }

    private void removeAttribute(String userId, String key) {
        Keycloak keycloak = keycloakFactory.createClient();
        UserResource userResource = keycloak.realm(REALM_NAME).users().get(userId);
        UserRepresentation user = userResource.toRepresentation();

        Map<String, List<String>> attributes = user.getAttributes();

        if (attributes == null || !attributes.containsKey(key)) {
            System.out.println("DEBUG: Tentativo di rimuovere attributo inesistente (" + key + "). Nessuna azione necessaria.");
            return;
        }
        attributes.remove(key);
        user.setAttributes(attributes);

        try {
            userResource.update(user);
        } catch (Exception e) {
            throw new RuntimeException("Errore durante la rimozione dell'attributo " + key, e);
        }

        UserRepresentation reloadedUser = keycloak.realm(REALM_NAME).users().get(userId).toRepresentation();

        boolean attributeExists = reloadedUser.getAttributes() != null && reloadedUser.getAttributes().containsKey(key);

        if (!attributeExists) {
            System.out.println("DEBUG: Attributo rimosso correttamente su Keycloak -> " + key);
        } else {
            System.err.println("ERRORE: Keycloak non ha rimosso l'attributo " + key + ". Controlla i permessi o la cache.");
        }
    }
    public List<Dottore> searchDoctors(String query) {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String searchPattern = "%" + query.trim().toLowerCase() + "%";

        return dottoreRepository.searchByKeyword(searchPattern);
    }

    private void deleteRole(String userId, String roleName) {
        RoleRepresentation role;
        Keycloak keycloak = keycloakFactory.createClient();
        try {
            role = keycloak.realm(REALM_NAME).roles().get(roleName).toRepresentation();
        } catch (Exception e) {
            throw new RuntimeException("Errore durante il recupero del ruolo '" + roleName + "'", e);
        }

        try {
            keycloak.realm(REALM_NAME)
                    .users().get(userId)
                    .roles().realmLevel()
                    .remove(Collections.singletonList(role));
        } catch (Exception e) {
            throw new RuntimeException("Errore durante la rimozione del ruolo '" + roleName + "' all'utente " + userId, e);
        }
    }

    private String creaNuovoDottore(String email) {
        UserRepresentation newUser = new UserRepresentation();
        newUser.setUsername(email);
        newUser.setEmail(email);
        newUser.setEnabled(true);
        newUser.setEmailVerified(true);
        newUser.setRequiredActions(Collections.singletonList("UPDATE_PASSWORD"));
        Keycloak keycloak = keycloakFactory.createClient();
        Response response = keycloak.realm(REALM_NAME).users().create(newUser);

        if (response.getStatus() == 201) {
            return CreatedResponseUtil.getCreatedId(response);
        } else {
            throw new RuntimeException("Errore creazione utente Keycloak: " + response.getStatus());
        }
    }

    private void configuraRuoliDottore(String userId, String email) {
        try {
            assignRole(userId, "dottore");
            assignAttribute(userId, "ruolo", "dottore");

            try {
                deleteRole(userId, "default-roles-mio_med");
            } catch (Exception e) {
            }
        } catch (Exception e) {
            throw new RuntimeException("Errore configurazione ruoli per " + email, e);
        }
    }

    private void inviaEmailAttivazione(String userId, String email) {
        try {
            Keycloak keycloak = keycloakFactory.createClient();
            UserResource userResource = keycloak.realm(REALM_NAME).users().get(userId);
            userResource.executeActionsEmail(Arrays.asList("UPDATE_PASSWORD"));
            System.out.println("Mail setup password inviata a: " + email);
            removeAttribute(userId, "dottore");
        } catch (Exception e) {
            System.err.println("ATTENZIONE: Errore invio mail password a " + email + ": " + e.getMessage());
        }
    }

    private void assignRole(String userId, String roleName) {
        RoleRepresentation role;
        Keycloak keycloak = keycloakFactory.createClient();
        try {
            role = keycloak.realm(REALM_NAME).roles().get(roleName).toRepresentation();
        } catch (Exception e) {
            throw new RuntimeException("Ruolo '" + roleName + "' non trovato su Keycloak", e);
        }
        keycloak.realm(REALM_NAME).users().get(userId).roles().realmLevel().add(Collections.singletonList(role));
    }

    public void rifiutaDottore(Long requestId) {
        RichiestaDottore req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Richiesta non trovata"));
        req.setStatus(RichiestaDottore.RequestStatus.REJECTED);
        requestRepository.save(req);
    }

    public List<RichiestaDottore> getRichiesteInAttesa() {
        return requestRepository.findByStatus(RichiestaDottore.RequestStatus.PENDING);
    }

    public Dottore getRichiesta(String email) {
        return dottoreRepository.getByEmail(email).orElseThrow(() -> new RuntimeException("Richiesta non trovata"));
    }
}