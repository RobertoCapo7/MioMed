package com.telemedicina.MioMed.dto;

import java.io.Serializable;
import jakarta.validation.constraints.Email; // Usato per la validazione automatica (se usi Spring Validation)
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class VisitRequest implements Serializable {

    @NotBlank(message = "L'email del dottore è obbligatoria.")
    @Email(message = "Il formato dell'email non è valido.")
    private String dottoreEmail;

    @NotBlank(message = "La data richiesta è obbligatoria.")
    private String dataRichiesta;


    public VisitRequest() {}

    public VisitRequest(String dottoreEmail, String dataRichiesta) {
        this.dottoreEmail = dottoreEmail;
        this.dataRichiesta = dataRichiesta;
    }

    public String getDottoreEmail() {
        return dottoreEmail;
    }

    public String getDataRichiesta() {
        return dataRichiesta;
    }

}