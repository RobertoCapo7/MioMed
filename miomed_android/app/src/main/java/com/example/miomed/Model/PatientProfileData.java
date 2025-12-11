package com.example.miomed.Model;

public class PatientProfileData {
    public String nome;
    public String cognome;
    public String codiceFiscale;
    public String dataNascita;

    public PatientProfileData(String nome, String cognome, String codiceFiscale, String dataNascita) {
        this.nome = nome;
        this.cognome = cognome;
        this.codiceFiscale = codiceFiscale;
        this.dataNascita = dataNascita;
    }

    public PatientProfileData() {}
}