package com.coopdxforum.coopDXforum.models.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class EventRequest {

    // Requis à la création, non modifiable ensuite.
    private Integer gameId;

    @Size(max = 255)
    private String description;

    @NotNull
    private Short status;

    public Integer getGameId() { return gameId; }
    public void setGameId(Integer gameId) { this.gameId = gameId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Short getStatus() { return status; }
    public void setStatus(Short status) { this.status = status; }
}