package com.telemedicina.MioMed.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Setter
@Getter
@Entity
@Table(name = "pazienti")
public class Paziente {

    @Id
    @Column(name = "codice_fiscale", length = 16)
    private String codiceFiscale;

    @Column(name = "keycloak_id", unique = true, nullable = false)
    private String keycloakId;

    @Column(name = "nome", length = 100, nullable = false)
    private String nome;

    @Column(name = "cognome", length = 100, nullable = false)
    private String cognome;

    @Column(name = "data_di_nascita", nullable = false)
    private LocalDate dataDiNascita;

    @Column(name = "email", length = 255, unique = true)
    @Email
    private String email;

    public Paziente() {
    }

    public Paziente(String codiceFiscale, String keycloakId, String nome, String cognome, LocalDate dataDiNascita, String email) {
        this.codiceFiscale = codiceFiscale;
        this.keycloakId = keycloakId;
        this.nome = nome;
        this.cognome = cognome;
        this.dataDiNascita = dataDiNascita;
        this.email = email;
    }
}