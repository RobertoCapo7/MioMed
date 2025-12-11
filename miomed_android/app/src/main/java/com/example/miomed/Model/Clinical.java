package com.example.miomed.Model;

import com.google.gson.annotations.SerializedName;

public class Clinical {
    @SerializedName("nome")
    private String nome;

    @SerializedName("cognome")
    private String cognome;

    @SerializedName("codiceFiscale")
    private String codiceFiscale;

    @SerializedName("dataNascita")
    private String dataNascita;

    @SerializedName("altezza")
    private String altezza;

    @SerializedName("peso")
    private String peso;

    @SerializedName("gruppoSanguigno")
    private String gruppoSanguigno;

    @SerializedName("allergie")
    private String allergie;

    @SerializedName("farmaci")
    private String farmaci;

    public Clinical() {}

    public Clinical(String codiceFiscale) {
        this.codiceFiscale = codiceFiscale;
    }

    public String getNome() { return nome; }
    public String getCognome() { return cognome; }
    public String getCodiceFiscale() { return codiceFiscale; }
    public String getDataNascita() { return dataNascita; }
    public String getAltezza() { return altezza; }
    public String getPeso() { return peso; }
    public String getGruppoSanguigno() { return gruppoSanguigno; }
    public String getAllergie() { return allergie; }
    public String getFarmaci() { return farmaci; }
}