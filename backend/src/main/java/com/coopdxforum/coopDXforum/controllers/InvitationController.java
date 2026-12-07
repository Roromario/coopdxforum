package com.coopdxforum.coopDXforum.controllers;

import com.coopdxforum.coopDXforum.models.dto.InvitationDTO;
import com.coopdxforum.coopDXforum.models.dto.InvitationRequest;
import com.coopdxforum.coopDXforum.models.dto.JoinedStatusDTO;
import com.coopdxforum.coopDXforum.service.CurrentUser;
import com.coopdxforum.coopDXforum.service.InvitationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/invitations")
public class InvitationController {

    private final InvitationService invitationService;

    public InvitationController(InvitationService invitationService) {
        this.invitationService = invitationService;
    }

    /** Mes invitations reçues + celles envoyées pour mes parties. */
    @GetMapping
    public List<InvitationDTO> getMyInvitations() {
        return invitationService.getInvitationsVisibleTo(CurrentUser.id());
    }

    @GetMapping("/me/upcoming")
    public List<InvitationDTO> getMyUpcomingInvitations() {
        return invitationService.getUpcomingInvitations(CurrentUser.id());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvitationDTO> getInvitationById(@PathVariable Integer id) {
        return ResponseEntity.ok(invitationService.getInvitationById(id, CurrentUser.id()));
    }

    @PostMapping
    public InvitationDTO createInvitation(@Valid @RequestBody InvitationRequest request) {
        return invitationService.createInvitation(request, CurrentUser.id());
    }

    @PutMapping("/{id}")
    public ResponseEntity<InvitationDTO> updateInvitation(
            @PathVariable Integer id, @Valid @RequestBody InvitationRequest request) {
        return ResponseEntity.ok(invitationService.updateInvitation(id, request, CurrentUser.id()));
    }

    @PutMapping("/{id}/joined")
    public ResponseEntity<InvitationDTO> updateJoinedStatus(
            @PathVariable Integer id, @Valid @RequestBody JoinedStatusDTO update) {
        return ResponseEntity.ok(
                invitationService.updateJoinedStatus(id, update.getJoined(), CurrentUser.id()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInvitation(@PathVariable Integer id) {
        invitationService.deleteInvitation(id, CurrentUser.id());
        return ResponseEntity.noContent().build();
    }
}