
package com.telemedicina.MioMed.model;

import jakarta.persistence.*; // O javax.persistence per versioni più vecchie
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "visite")
@Setter
@Getter
public class Visita {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String dottoreEmail;

    @Column(nullable = false)
    private String dataRichiesta;

    @Column(nullable = false, length = 16)
    private String codiceFiscale;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatoRichiesta stato = StatoRichiesta.IN_ATTESA;
}

