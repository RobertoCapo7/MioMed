package com.telemedicina.MioMed.dto;

public class RegisterRequest {

    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private String fiscalCode;
    private String birthDate;
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getFiscalCode() { return fiscalCode; }
    public String getBirthDate() { return birthDate; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public void setEmail(String email) { this.email = email; }
    public void setPassword(String password) { this.password = password; }
    public void setFiscalCode(String fiscalCode) { this.fiscalCode = fiscalCode; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }
}