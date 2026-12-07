package com.coopdxforum.coopDXforum.service;

import com.coopdxforum.coopDXforum.converters.UserConverter;
import com.coopdxforum.coopDXforum.models.dto.PublicUserDTO;
import com.coopdxforum.coopDXforum.models.dto.UpdateUserRequest;
import com.coopdxforum.coopDXforum.models.dto.UserDTO;
import com.coopdxforum.coopDXforum.models.entities.User;
import com.coopdxforum.coopDXforum.repositories.GameRepository;
import com.coopdxforum.coopDXforum.repositories.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final GameRepository gameRepository;

    public UserService(UserRepository userRepository, GameRepository gameRepository) {
        this.userRepository = userRepository;
        this.gameRepository = gameRepository;
    }

    public List<PublicUserDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserConverter::toPublicDTO)
                .collect(Collectors.toList());
    }

    public PublicUserDTO getUserById(Integer id) {
        return userRepository.findById(id)
                .map(UserConverter::toPublicDTO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional
    public UserDTO updateUser(Integer id, Integer currentUserId, UpdateUserRequest request) {
        requireSelf(id, currentUserId, "modifier");
        User user = findUser(id);

        String mail = request.getMailAddress().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByNicknameAndIdNot(request.getNickname(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce pseudo est déjà utilisé.");
        }
        if (userRepository.existsByMailAddressIgnoreCaseAndIdNot(mail, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse mail est déjà utilisée.");
        }

        user.setNickname(request.getNickname());
        user.setGlobalName(request.getGlobalName());
        user.setPp(request.getPp());
        user.setMailAddress(mail);
        try {
            return UserConverter.toDTO(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pseudo ou adresse mail déjà utilisé.");
        }
    }

    @Transactional
    public void deleteUser(Integer id, Integer currentUserId) {
        requireSelf(id, currentUserId, "supprimer");
        User user = findUser(id);
        if (gameRepository.existsByHostUser_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Supprimez d'abord vos parties avant de supprimer votre compte.");
        }
        userRepository.delete(user);
    }

    private User findUser(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void requireSelf(Integer id, Integer currentUserId, String action) {
        if (!id.equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Vous ne pouvez " + action + " que votre propre compte.");
        }
    }
}