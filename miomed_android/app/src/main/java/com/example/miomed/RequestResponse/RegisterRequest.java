package com.example.miomed.RequestResponse;

public class RegisterRequest {
    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private String fiscalCode;
    private String birthDate;

    public RegisterRequest(String firstName, String lastName, String email, String password, String fiscalCode, String birthDate) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.password = password;
        this.fiscalCode = fiscalCode;
        this.birthDate = birthDate;
    }
}