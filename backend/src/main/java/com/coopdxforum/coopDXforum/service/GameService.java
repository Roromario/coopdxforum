package com.coopdxforum.coopDXforum.service;

import com.coopdxforum.coopDXforum.converters.GameConverter;
import com.coopdxforum.coopDXforum.models.dto.GameDTO;
import com.coopdxforum.coopDXforum.models.dto.GameRequest;
import com.coopdxforum.coopDXforum.models.dto.UserGameDTO;
import com.coopdxforum.coopDXforum.models.entities.Game;
import com.coopdxforum.coopDXforum.models.entities.Invitation;
import com.coopdxforum.coopDXforum.models.entities.User;
import com.coopdxforum.coopDXforum.repositories.GameRepository;
import com.coopdxforum.coopDXforum.repositories.InvitationRepository;
import com.coopdxforum.coopDXforum.repositories.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class GameService {

    private final GameRepository gameRepository;
    private final InvitationRepository invitationRepository;
    private final UserRepository userRepository;

    public GameService(
            GameRepository gameRepository,
            InvitationRepository invitationRepository,
            UserRepository userRepository) {
        this.gameRepository = gameRepository;
        this.invitationRepository = invitationRepository;
        this.userRepository = userRepository;
    }

    public List<GameDTO> getAllGames() {
        return gameRepository.findAll().stream()
                .map(GameConverter::toDTO)
                .collect(Collectors.toList());
    }

    public GameDTO getGameById(Integer id) {
        return GameConverter.toDTO(findGame(id));
    }

    /** Code de la partie : réservé à l'hôte et aux utilisateurs invités à un de ses événements. */
    public String getGameCode(Integer id, Integer currentUserId) {
        Game game = findGame(id);
        boolean isHost = game.getHostUser().getId().equals(currentUserId);
        if (!isHost && !invitationRepository.existsByUser_IdAndEvent_Game_Id(currentUserId, id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seuls l'hôte et les participants peuvent voir le code de la partie.");
        }
        return game.getCode();
    }

    public List<UserGameDTO> getGamesByUser(Integer userId) {
        List<Game> games = gameRepository.findAllGamesByUserId(userId);
        if (games.isEmpty()) {
            return List.of();
        }

        Map<Integer, Boolean> joinedByGameId = invitationRepository
                .findByUser_IdAndEvent_Game_IdIn(
                        userId,
                        games.stream().map(Game::getId).collect(Collectors.toList()))
                .stream()
                .collect(Collectors.toMap(
                        invitation -> invitation.getEvent().getGame().getId(),
                        Invitation::isJoined,
                        Boolean::logicalOr));

        return games.stream()
                .map(game -> {
                    UserGameDTO dto = new UserGameDTO();
                    dto.setGame(GameConverter.toDTO(game));
                    dto.setJoined(
                            game.getHostUser().getId().equals(userId)
                                    || joinedByGameId.getOrDefault(game.getId(), false));
                    return dto;
                })
                .collect(Collectors.toList());
    }

    public List<GameDTO> getParticipatingGames(Integer userId) {
        return gameRepository.findParticipatingGamesByUserId(userId, LocalDateTime.now()).stream()
                .map(GameConverter::toDTO)
                .collect(Collectors.toList());
    }

    public List<GameDTO> getPreviouslyParticipatedGames(Integer userId) {
        return gameRepository.findPreviouslyParticipatedGamesByUserId(userId, LocalDateTime.now()).stream()
                .map(GameConverter::toDTO)
                .collect(Collectors.toList());
    }

    /** L'hôte est toujours l'utilisateur authentifié (jamais lu dans le corps de la requête). */
    @Transactional
    public GameDTO createGame(GameRequest request, Integer hostUserId) {
        validateDates(request);
        Game game = new Game();
        game.setHostUser(findUser(hostUserId));
        applyGameDetails(game, request);
        return GameConverter.toDTO(gameRepository.save(game));
    }

    @Transactional
    public GameDTO updateGame(Integer id, GameRequest request, Integer currentUserId) {
        Game game = findGame(id);
        requireHost(game, currentUserId, "modifier");
        validateDates(request);
        applyGameDetails(game, request);
        return GameConverter.toDTO(gameRepository.save(game));
    }

    @Transactional
    public void deleteGame(Integer id, Integer currentUserId) {
        Game game = findGame(id);
        requireHost(game, currentUserId, "supprimer");
        gameRepository.delete(game);
    }

    private void applyGameDetails(Game game, GameRequest request) {
        game.setType(request.getType());
        game.setCode(request.getCode());
        game.setDateStartGame(request.getDateStartGame());
        game.setDateEndGame(request.getDateEndGame());
    }

    private void validateDates(GameRequest request) {
        LocalDateTime end = request.getDateEndGame();
        if (end != null && !end.isAfter(request.getDateStartGame())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "dateEndGame doit être postérieure à dateStartGame.");
        }
    }

    private void requireHost(Game game, Integer currentUserId, String action) {
        if (!game.getHostUser().getId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul l'hôte peut " + action + " cette partie.");
        }
    }

    private Game findGame(Integer id) {
        return gameRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found"));
    }

    private User findUser(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}