package com.telemedicina.MioMed.model;

import jakarta.persistence.*;
import lombok.Data;


@Entity
@Table(name = "dottori")
@Data
public class Dottore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", unique = true, nullable = false)
    private String userId;

    private String nome;
    private String cognome;
    private String specializzazione;

    @Column(unique = true)
    private String email;

    private String numeroOrdine;
    private String provincia;
    private String indirizzo;

    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] curriculumData;

    @Column(name = "curriculum_hash")
    private String curriculumHash;

    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] photoData;

    @Column(name = "photo_hash")
    private String photoHash;

}