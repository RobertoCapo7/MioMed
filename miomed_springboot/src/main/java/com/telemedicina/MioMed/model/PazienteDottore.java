package com.telemedicina.MioMed.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pazienti_dottori")
@Getter
@Setter
public class PazienteDottore {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String dottoreEmail;

    @Column(nullable = false)
    private String codiceFiscalePaziente;

    public PazienteDottore() {}

    public PazienteDottore(String dottoreEmail, String codiceFiscalePaziente) {
        this.dottoreEmail = dottoreEmail;
        this.codiceFiscalePaziente = codiceFiscalePaziente;
    }
}