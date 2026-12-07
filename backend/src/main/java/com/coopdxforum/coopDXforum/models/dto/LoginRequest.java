package com.coopdxforum.coopDXforum.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class LoginRequest {

    @NotBlank
    @Size(max = 255)
    private String mailAddress;

    @NotBlank
    @Size(max = 72)
    private String password;

    public String getMailAddress() { return mailAddress; }
    public void setMailAddress(String mailAddress) { this.mailAddress = mailAddress; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}