package com.example.miomed.Model;

import com.google.gson.annotations.SerializedName;

public class Visita {
    @SerializedName("doctorName")
    private String nome;

    @SerializedName("doctorSurname")
    private String cognome;

    @SerializedName("appointmentDate")
    private String data;

    @SerializedName("status")
    private String statoApprovazione;

    public String getNome() {
        return nome;
    }

    public String getCognome() {
        return cognome;
    }

    public String getData() {
        return data;
    }

    public String getStatoApprovazione() {
        return statoApprovazione;
    }

    public String getNomeCompletoDottore() {
        return nome + " " + cognome;
    }
}