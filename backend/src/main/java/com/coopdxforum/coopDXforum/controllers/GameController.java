package com.coopdxforum.coopDXforum.controllers;

import com.coopdxforum.coopDXforum.models.dto.GameDTO;
import com.coopdxforum.coopDXforum.models.dto.GameRequest;
import com.coopdxforum.coopDXforum.models.dto.UserGameDTO;
import com.coopdxforum.coopDXforum.service.CurrentUser;
import com.coopdxforum.coopDXforum.service.GameService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping
    public List<GameDTO> getAllGames() {
        return gameService.getAllGames();
    }

    @GetMapping("/me")
    public List<UserGameDTO> getMyGames() {
        return gameService.getGamesByUser(CurrentUser.id());
    }

    @GetMapping("/me/participating")
    public List<GameDTO> getMyParticipatingGames() {
        return gameService.getParticipatingGames(CurrentUser.id());
    }

    @GetMapping("/me/participated")
    public List<GameDTO> getMyPreviouslyParticipatedGames() {
        return gameService.getPreviouslyParticipatedGames(CurrentUser.id());
    }

    @GetMapping("/{id}/code")
    public ResponseEntity<String> getGameCode(@PathVariable Integer id) {
        return ResponseEntity.ok(gameService.getGameCode(id, CurrentUser.id()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GameDTO> getGameById(@PathVariable Integer id) {
        return ResponseEntity.ok(gameService.getGameById(id));
    }

    @PostMapping
    public GameDTO createGame(@Valid @RequestBody GameRequest request) {
        return gameService.createGame(request, CurrentUser.id());
    }

    @PutMapping("/{id}")
    public ResponseEntity<GameDTO> updateGame(
            @PathVariable Integer id, @Valid @RequestBody GameRequest request) {
        return ResponseEntity.ok(gameService.updateGame(id, request, CurrentUser.id()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGame(@PathVariable Integer id) {
        gameService.deleteGame(id, CurrentUser.id());
        return ResponseEntity.noContent().build();
    }
}