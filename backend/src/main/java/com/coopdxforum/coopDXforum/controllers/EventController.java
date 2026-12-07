package com.coopdxforum.coopDXforum.controllers;

import com.coopdxforum.coopDXforum.models.dto.EventDTO;
import com.coopdxforum.coopDXforum.models.dto.EventRequest;
import com.coopdxforum.coopDXforum.service.CurrentUser;
import com.coopdxforum.coopDXforum.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public List<EventDTO> getAllEvents() {
        return eventService.getAllEvents();
    }

    /** Événements des parties que j'héberge. */
    @GetMapping("/me")
    public List<EventDTO> getMyEvents() {
        return eventService.getEventsByHost(CurrentUser.id());
    }

    @GetMapping("/game-type/{type}")
    public List<EventDTO> getEventsByGameType(@PathVariable String type) {
        return eventService.getEventsByGameType(type);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventDTO> getEventById(@PathVariable Integer id) {
        return ResponseEntity.ok(eventService.getEventById(id));
    }

    @PostMapping
    public EventDTO createEvent(@Valid @RequestBody EventRequest request) {
        return eventService.createEvent(request, CurrentUser.id());
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventDTO> updateEvent(
            @PathVariable Integer id, @Valid @RequestBody EventRequest request) {
        return ResponseEntity.ok(eventService.updateEvent(id, request, CurrentUser.id()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable Integer id) {
        eventService.deleteEvent(id, CurrentUser.id());
        return ResponseEntity.noContent().build();
    }
}