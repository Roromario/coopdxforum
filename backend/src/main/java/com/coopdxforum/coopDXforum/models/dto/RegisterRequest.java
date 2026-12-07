package com.coopdxforum.coopDXforum.models.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterRequest {

    @NotBlank
    @Size(min = 2, max = 32)
    private String nickname;

    @Size(max = 255)
    private String globalName;

    @Size(max = 255)
    private String pp;

    @NotBlank
    @Email
    @Size(max = 255)
    private String mailAddress;

    // 72 = limite de BCrypt (en octets, revérifiée dans AuthService).
    @NotBlank
    @Size(min = 8, max = 72)
    private String password;

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getGlobalName() { return globalName; }
    public void setGlobalName(String globalName) { this.globalName = globalName; }

    public String getPp() { return pp; }
    public void setPp(String pp) { this.pp = pp; }

    public String getMailAddress() { return mailAddress; }
    public void setMailAddress(String mailAddress) { this.mailAddress = mailAddress; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}