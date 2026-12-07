package com.coopdxforum.coopDXforum.service;

import com.coopdxforum.coopDXforum.converters.InvitationConverter;
import com.coopdxforum.coopDXforum.models.dto.InvitationDTO;
import com.coopdxforum.coopDXforum.models.dto.InvitationRequest;
import com.coopdxforum.coopDXforum.models.entities.Event;
import com.coopdxforum.coopDXforum.models.entities.Invitation;
import com.coopdxforum.coopDXforum.models.entities.User;
import com.coopdxforum.coopDXforum.repositories.EventRepository;
import com.coopdxforum.coopDXforum.repositories.InvitationRepository;
import com.coopdxforum.coopDXforum.repositories.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class InvitationService {

    private final InvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;

    public InvitationService(
            InvitationRepository invitationRepository,
            UserRepository userRepository,
            EventRepository eventRepository) {
        this.invitationRepository = invitationRepository;
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
    }

    /** Invitations reçues + invitations envoyées pour les parties que l'utilisateur héberge. */
    public List<InvitationDTO> getInvitationsVisibleTo(Integer currentUserId) {
        return invitationRepository.findAllVisibleToUser(currentUserId).stream()
                .map(InvitationConverter::toDTO)
                .collect(Collectors.toList());
    }

    public List<InvitationDTO> getUpcomingInvitations(Integer currentUserId) {
        return invitationRepository
                .findByUser_IdAndEvent_Game_DateStartGameAfter(currentUserId, LocalDateTime.now()).stream()
                .map(InvitationConverter::toDTO)
                .collect(Collectors.toList());
    }

    public InvitationDTO getInvitationById(Integer id, Integer currentUserId) {
        Invitation invitation = findInvitation(id);
        if (!isInvitee(invitation, currentUserId) && !isHost(invitation.getEvent(), currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous n'avez pas accès à cette invitation.");
        }
        return InvitationConverter.toDTO(invitation);
    }

    @Transactional
    public InvitationDTO createInvitation(InvitationRequest request, Integer currentUserId) {
        Event event = findEvent(request.getEventId());
        requireHost(event, currentUserId, "inviter des joueurs");
        User invitee = findUser(request.getUserId());
        if (invitationRepository.existsByUser_IdAndEvent_Id(invitee.getId(), event.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet utilisateur est déjà invité à cet événement.");
        }

        Invitation invitation = new Invitation();
        invitation.setUser(invitee);
        invitation.setEvent(event);
        return saveInvitation(invitation);
    }

    @Transactional
    public InvitationDTO updateInvitation(Integer id, InvitationRequest request, Integer currentUserId) {
        Invitation invitation = findInvitation(id);
        requireHost(invitation.getEvent(), currentUserId, "modifier cette invitation");
        Event event = findEvent(request.getEventId());
        requireHost(event, currentUserId, "modifier cette invitation");
        User user = findUser(request.getUserId());

        boolean changed = !invitation.getUser().getId().equals(user.getId())
                || !invitation.getEvent().getId().equals(event.getId());
        if (changed) {
            if (invitationRepository.existsByUser_IdAndEvent_Id(user.getId(), event.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet utilisateur est déjà invité à cet événement.");
            }
            invitation.setJoined(false);
        }
        invitation.setUser(user);
        invitation.setEvent(event);
        return saveInvitation(invitation);
    }

    /** Seul l'invité peut dire qu'il a rejoint (ou quitté) la partie. */
    @Transactional
    public InvitationDTO updateJoinedStatus(Integer id, boolean joined, Integer currentUserId) {
        Invitation invitation = invitationRepository.findByIdWithEventAndGame(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        if (!isInvitee(invitation, currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul l'invité peut modifier son statut de participation.");
        }
        if (joined) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime gameStart = invitation.getEvent().getGame().getDateStartGame();
            LocalDateTime gameEnd = invitation.getEvent().getGame().getDateEndGame();

            if (now.isBefore(gameStart)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Game has not started yet");
            }
            if (gameEnd != null && !now.isBefore(gameEnd)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Game has already ended");
            }
        }
        invitation.setJoined(joined);
        return InvitationConverter.toDTO(invitationRepository.save(invitation));
    }

    /** L'invité peut décliner, l'hôte peut retirer l'invitation. */
    @Transactional
    public void deleteInvitation(Integer id, Integer currentUserId) {
        Invitation invitation = findInvitation(id);
        if (!isInvitee(invitation, currentUserId) && !isHost(invitation.getEvent(), currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seuls l'invité et l'hôte peuvent supprimer cette invitation.");
        }
        invitationRepository.delete(invitation);
    }

    private InvitationDTO saveInvitation(Invitation invitation) {
        try {
            return InvitationConverter.toDTO(invitationRepository.saveAndFlush(invitation));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet utilisateur est déjà invité à cet événement.");
        }
    }

    private boolean isInvitee(Invitation invitation, Integer userId) {
        return invitation.getUser().getId().equals(userId);
    }

    private boolean isHost(Event event, Integer userId) {
        return event.getGame().getHostUser().getId().equals(userId);
    }

    private void requireHost(Event event, Integer currentUserId, String action) {
        if (!isHost(event, currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul l'hôte de la partie peut " + action + ".");
        }
    }

    private Invitation findInvitation(Integer id) {
        return invitationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
    }

    private Event findEvent(Integer eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    private User findUser(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}