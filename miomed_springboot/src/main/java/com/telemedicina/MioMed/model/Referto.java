package com.telemedicina.MioMed.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "referti")
@Data
public class Referto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codice_fiscale", nullable = false)
    private String codiceFiscale;

    @Column(name = "file_name", length = 100, nullable = false)
    private String fileName;

    private String contentType;

    private LocalDateTime uploadDate = LocalDateTime.now();

    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] data;

    @Column(name = "file_hash")
    private String fileHash;

    public Referto() {}
}