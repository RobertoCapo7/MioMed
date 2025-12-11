package com.telemedicina.MioMed.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "richieste_dottori")
@Data
@Getter
@Setter
public class RichiestaDottore {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String cognome;
    private String specializzazione;
    private String email;
    private String numeroOrdine;
    private String provincia;
    private String indirizzo;
    private String documentoName;
    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] documentoData;

    private String curriculumName;
    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] curriculumData;

    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] photoData;

    @Enumerated(EnumType.STRING)
    private RequestStatus status;

    public enum RequestStatus {
        PENDING,
        APPROVED,
        REJECTED
    }
}