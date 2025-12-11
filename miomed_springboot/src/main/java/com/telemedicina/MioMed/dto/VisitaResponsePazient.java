package com.telemedicina.MioMed.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


@Getter
@Setter
public class VisitaResponsePazient {

    private String doctorName;
    private String doctorSurname;
    private String appointmentDate;
    private String status;

    public VisitaResponsePazient(String doctorName, String doctorSurname, LocalDateTime appointmentDate, String status) {
        this.doctorName = doctorName;
        this.doctorSurname = doctorSurname;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        this.appointmentDate = appointmentDate.format(formatter);

        this.status = status;
    }
}