package com.coopdxforum.coopDXforum.models.dto;

import jakarta.validation.constraints.NotNull;

public class InvitationRequest {

    // Le joueur invité (pas l'identité de l'appelant, qui vient du token).
    @NotNull
    private Integer userId;

    @NotNull
    private Integer eventId;

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public Integer getEventId() { return eventId; }
    public void setEventId(Integer eventId) { this.eventId = eventId; }
}