package com.example.miomed.RequestResponse;

public class DoctorRequest {
    private Long id;
    private String nome;
    private String cognome;
    private String specializzazione;
    private String email;
    private String numeroOrdine;
    private String indirizzo;
    private String provincia;
    private String status;
    private String photoData;

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getNumeroOrdine() { return numeroOrdine; }
    public String getProvincia() { return provincia; }
    public String getStatus() { return status; }
    public String getNome() { return nome; }
    public String getCognome() { return cognome; }
    public String getSpecializzazione() { return specializzazione; }
    public String getIndirizzo() { return indirizzo; }

    public String getPhotoData() {
        return photoData;
    }
}