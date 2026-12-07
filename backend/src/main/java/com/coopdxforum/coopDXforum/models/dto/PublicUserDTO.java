package com.coopdxforum.coopDXforum.models.dto;

public class PublicUserDTO {

    private Integer id;
    private String nickname;
    private String globalName;
    private String pp;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getGlobalName() { return globalName; }
    public void setGlobalName(String globalName) { this.globalName = globalName; }

    public String getPp() { return pp; }
    public void setPp(String pp) { this.pp = pp; }
}