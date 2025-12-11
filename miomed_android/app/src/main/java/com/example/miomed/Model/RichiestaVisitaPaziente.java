package com.example.miomed.Model;

import com.google.gson.annotations.SerializedName;


public class RichiestaVisitaPaziente {
    @SerializedName("id")
    private Long id;

    @SerializedName("pazienteNome")
    private String pazienteNome;

    @SerializedName("pazienteCognome")
    private String pazienteCognome;

    @SerializedName("pazienteCodiceFiscale")
    private String codiceFiscale;

    @SerializedName("dataRichiesta")
    private String dataRichiesta;

    @SerializedName("stato")
    private String stato;

    public RichiestaVisitaPaziente() {
    }

    public Long getId() {
        return id;
    }

    public String getPazienteNome() {
        return pazienteNome != null ? pazienteNome : "Sconosciuto";
    }

    public String getPazienteCognome() {
        return pazienteCognome != null ? pazienteCognome : "";
    }

    public String getCodiceFiscale() {
        return codiceFiscale != null ? codiceFiscale : "N/D";
    }

    public String getDataRichiesta() {
        return dataRichiesta != null ? dataRichiesta : "N/D";
    }

    public String getStato() {
        return stato != null ? stato : "PENDING";
    }
}