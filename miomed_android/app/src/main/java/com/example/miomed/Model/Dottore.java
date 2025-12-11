package com.example.miomed.Model;


import java.io.Serializable;

public class Dottore implements Serializable {
    private String nome;
    private String cognome;

    private String email;

    private String numeroOrdine;
    private String specializzazione;
    private String provincia;
    private String indirizzo;
    private String photoData;

    public Dottore(String nome, String cognome, String specializzazione, String indirizzo, String provincia, String photoData) {
        this.nome = nome;
        this.cognome = cognome;
        this.specializzazione = specializzazione;
        this.indirizzo = indirizzo;
        this.provincia = provincia;
        this.photoData = photoData;
    }

    public String getNome() { return nome; }

    public String getCognome() { return cognome; }
    public String getSpecializzazione() { return specializzazione; }
    public String getProvincia() { return provincia; }
    public String getPhotoData() { return photoData; }

    public String getEmail() { return email; }

    public String getIndirizzo() { return indirizzo; }

    public String getNumeroOrdine() { return numeroOrdine; }

    public String getNomeCompleto() { return nome + " " + cognome; }
}