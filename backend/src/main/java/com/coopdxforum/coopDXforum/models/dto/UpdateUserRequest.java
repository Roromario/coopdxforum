package com.coopdxforum.coopDXforum.models.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UpdateUserRequest {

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

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getGlobalName() { return globalName; }
    public void setGlobalName(String globalName) { this.globalName = globalName; }

    public String getPp() { return pp; }
    public void setPp(String pp) { this.pp = pp; }

    public String getMailAddress() { return mailAddress; }
    public void setMailAddress(String mailAddress) { this.mailAddress = mailAddress; }
}