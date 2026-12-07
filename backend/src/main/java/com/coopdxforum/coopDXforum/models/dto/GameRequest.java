package com.coopdxforum.coopDXforum.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class GameRequest {

    @NotBlank
    @Size(max = 255)
    private String type;

    @Size(max = 255)
    private String code;

    @NotNull
    private LocalDateTime dateStartGame;

    private LocalDateTime dateEndGame;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public LocalDateTime getDateStartGame() { return dateStartGame; }
    public void setDateStartGame(LocalDateTime dateStartGame) { this.dateStartGame = dateStartGame; }

    public LocalDateTime getDateEndGame() { return dateEndGame; }
    public void setDateEndGame(LocalDateTime dateEndGame) { this.dateEndGame = dateEndGame; }
}