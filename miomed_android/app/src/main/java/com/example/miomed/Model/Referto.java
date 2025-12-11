package com.example.miomed.Model;

import com.google.gson.annotations.SerializedName;

public class Referto {

    @SerializedName("id")
    private Long id;

    @SerializedName("nomeFile")
    private String nomeFile;

    @SerializedName("dataCaricamento")
    private String dataCaricamento;

    @SerializedName("tipoFile")
    private String tipoFile;

    public Referto() {}

    public Long getId() { return id; }
    public String getNomeFile() { return nomeFile; }
    public String getDataCaricamento() { return dataCaricamento; }
    public String getTipoFile() { return tipoFile; }
}