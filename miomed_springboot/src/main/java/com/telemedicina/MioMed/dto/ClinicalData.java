package com.telemedicina.MioMed.dto;

public class ClinicalData {
    public String altezza;
    public String peso;
    public String gruppoSanguigno;
    public String allergie;
    public String farmaci;

    public ClinicalData() {
    }

    public ClinicalData(String altezza, String peso, String gruppoSanguigno, String allergie, String farmaci) {
        this.altezza = altezza;
        this.peso = peso;
        this.gruppoSanguigno = gruppoSanguigno;
        this.allergie = allergie;
        this.farmaci = farmaci;
    }
}