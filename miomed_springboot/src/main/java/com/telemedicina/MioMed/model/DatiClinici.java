package com.telemedicina.MioMed.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "dati_clinici")
@Data
public class DatiClinici {

    @Id
    @Column(name = "codice_fiscale", length = 16)
    private String codiceFiscale;

    private String altezza;
    private String peso;
    private String gruppoSanguigno;

    @Column(columnDefinition = "TEXT")
    private String allergie;

    @Column(columnDefinition = "TEXT")
    private String farmaci;
}