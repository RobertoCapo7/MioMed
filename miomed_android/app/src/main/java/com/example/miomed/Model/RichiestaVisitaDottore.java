package com.example.miomed.Model;

import com.google.gson.annotations.SerializedName;

public class RichiestaVisitaDottore {
    @SerializedName("id")
    private Long id;
    @SerializedName("pazientName")
    private String pazientName;

    @SerializedName("pazientSurname")
    private String pazientSurname;

    @SerializedName("appointmentDate")
    private String appointmentDate;

    @SerializedName("stato")
    private String stato;

    public RichiestaVisitaDottore() {
    }

    public RichiestaVisitaDottore(Long id, String pazientName, String pazientSurname, String appointmentDate) {
        this.pazientName = pazientName;
        this.pazientSurname = pazientSurname;
        this.appointmentDate = appointmentDate;
    }

    public String getPazientName() {
        return pazientName;
    }

    public String getPazientSurname() {
        return pazientSurname;
    }

    public String getAppointmentDate() {
        return appointmentDate;
    }

    public Long getId() {
        return id;
    }

    public String getStato() {
        return stato;
    }
}