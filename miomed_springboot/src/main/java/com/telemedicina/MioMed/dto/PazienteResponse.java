package com.telemedicina.MioMed.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PazienteResponse {
    private String nome;
    private String cognome;
    private String codiceFiscale;
    private String email;
}