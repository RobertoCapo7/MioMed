package com.example.miomed.RequestResponse;

import java.io.Serializable;

public class VisitRequest implements Serializable {
    private String dottoreEmail;
    private String dataRichiesta;

    public VisitRequest(String dottoreEmail, String dataRichiesta) {
        this.dottoreEmail = dottoreEmail;
        this.dataRichiesta = dataRichiesta;
    }

    public String getDottoreEmail() { return dottoreEmail; }
    public String getDataRichiesta() { return dataRichiesta; }
}