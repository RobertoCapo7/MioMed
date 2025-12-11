package com.example.miomed.Model;

import com.google.gson.annotations.SerializedName;

public class Paziente {
    @SerializedName("nome")
    private String nome;

    @SerializedName("cognome")
    private String cognome;

    @SerializedName("codiceFiscale")
    private String codiceFiscale;

    @SerializedName("email")
    private String email;

    @SerializedName("data_di_nascita")
    public String dataNascita;

    // Getter
    public String getNome() { return nome; }
    public String getCognome() { return cognome; }
    public String getCodiceFiscale() { return codiceFiscale; }
    public String getEmail() { return email; }
    public String getDataNascita() { return dataNascita; }
}