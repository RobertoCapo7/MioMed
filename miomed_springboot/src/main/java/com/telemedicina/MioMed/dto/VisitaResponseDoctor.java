package com.telemedicina.MioMed.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Getter
@Setter
public class VisitaResponseDoctor {
    private Long id;
    private String pazientName;
    private String pazientSurname;
    private String appointmentDate;
    private String stato;

    public VisitaResponseDoctor(Long id, String pazientName, String pazientSurname, LocalDateTime appointmentDate, String stato) {
        this.id = id;
        this.pazientName = pazientName;
        this.pazientSurname = pazientSurname;
        this.stato = stato;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        this.appointmentDate = appointmentDate.format(formatter);

    }
}