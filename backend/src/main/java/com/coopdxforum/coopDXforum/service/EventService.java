package com.coopdxforum.coopDXforum.service;

import com.coopdxforum.coopDXforum.converters.EventConverter;
import com.coopdxforum.coopDXforum.models.dto.EventDTO;
import com.coopdxforum.coopDXforum.models.dto.EventRequest;
import com.coopdxforum.coopDXforum.models.entities.Event;
import com.coopdxforum.coopDXforum.models.entities.Game;
import com.coopdxforum.coopDXforum.repositories.EventRepository;
import com.coopdxforum.coopDXforum.repositories.GameRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final GameRepository gameRepository;

    public EventService(EventRepository eventRepository, GameRepository gameRepository) {
        this.eventRepository = eventRepository;
        this.gameRepository = gameRepository;
    }

    public List<EventDTO> getAllEvents() {
        return eventRepository.findAll().stream()
                .map(EventConverter::toDTO)
                .collect(Collectors.toList());
    }

    /** Événements des parties dont l'utilisateur est l'hôte. */
    public List<EventDTO> getEventsByHost(Integer userId) {
        return eventRepository.findByGame_HostUser_Id(userId).stream()
                .map(EventConverter::toDTO)
                .collect(Collectors.toList());
    }

    public List<EventDTO> getEventsByGameType(String type) {
        return eventRepository.findByGame_Type(type).stream()
                .map(EventConverter::toDTO)
                .collect(Collectors.toList());
    }

    public EventDTO getEventById(Integer id) {
        return EventConverter.toDTO(findEvent(id));
    }

    @Transactional
    public EventDTO createEvent(EventRequest request, Integer currentUserId) {
        if (request.getGameId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "gameId is required");
        }
        Game game = gameRepository.findById(request.getGameId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found"));
        requireHost(game, currentUserId, "créer un événement pour");

        Event event = new Event();
        event.setGame(game);
        event.setDescription(request.getDescription());
        event.setStatus(request.getStatus());
        event.setCreatedAt(LocalDateTime.now());
        return EventConverter.toDTO(eventRepository.save(event));
    }

    @Transactional
    public EventDTO updateEvent(Integer id, EventRequest request, Integer currentUserId) {
        Event event = findEvent(id);
        requireHost(event.getGame(), currentUserId, "modifier les événements de");
        if (request.getGameId() != null && !request.getGameId().equals(event.getGame().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "gameId n'est pas modifiable.");
        }
        event.setDescription(request.getDescription());
        event.setStatus(request.getStatus());
        return EventConverter.toDTO(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Integer id, Integer currentUserId) {
        Event event = findEvent(id);
        requireHost(event.getGame(), currentUserId, "supprimer les événements de");
        eventRepository.delete(event);
    }

    private void requireHost(Game game, Integer currentUserId, String action) {
        if (!game.getHostUser().getId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul l'hôte peut " + action + " cette partie.");
        }
    }

    private Event findEvent(Integer id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }
}