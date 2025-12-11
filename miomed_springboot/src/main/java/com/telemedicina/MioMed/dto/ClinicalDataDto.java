package com.telemedicina.MioMed.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClinicalDataDto {
    private String nome;
    private String cognome;
    private String codiceFiscale;
    private String dataNascita;
    private String altezza;
    private String peso;
    private String gruppoSanguigno;
    private String allergie;
    private String farmaci;
}