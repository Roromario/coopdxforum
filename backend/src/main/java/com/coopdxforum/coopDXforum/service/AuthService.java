package com.coopdxforum.coopDXforum.service;

import com.coopdxforum.coopDXforum.converters.UserConverter;
import com.coopdxforum.coopDXforum.models.dto.LoginRequest;
import com.coopdxforum.coopDXforum.models.dto.RegisterRequest;
import com.coopdxforum.coopDXforum.models.dto.TokenResponse;
import com.coopdxforum.coopDXforum.models.dto.UserDTO;
import com.coopdxforum.coopDXforum.models.entities.RefreshToken;
import com.coopdxforum.coopDXforum.models.entities.User;
import com.coopdxforum.coopDXforum.repositories.RefreshTokenRepository;
import com.coopdxforum.coopDXforum.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Duration refreshTtl;
    // Hash factice : login() fait toujours un BCrypt, même si le mail n'existe pas.
    private final String dummyHash;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.jwt.refresh-ttl-days}") long refreshTtlDays) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTtl = Duration.ofDays(refreshTtlDays);
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional
    public UserDTO register(RegisterRequest request) {
        if (tooLongForBcrypt(request.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mot de passe est trop long.");
        }
        String mail = normalizeMail(request.getMailAddress());
        if (userRepository.existsByNickname(request.getNickname())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce pseudo est déjà utilisé.");
        }
        if (userRepository.existsByMailAddressIgnoreCase(mail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse mail est déjà utilisée.");
        }

        User user = new User();
        user.setNickname(request.getNickname());
        user.setGlobalName(request.getGlobalName());
        user.setPp(request.getPp());
        user.setMailAddress(mail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        try {
            return UserConverter.toDTO(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            // Inscription concurrente : la contrainte UNIQUE a tranché.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pseudo ou adresse mail déjà utilisé.");
        }
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByMailAddressIgnoreCase(normalizeMail(request.getMailAddress()))
                .orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean passwordOk = !tooLongForBcrypt(request.getPassword())
                && passwordEncoder.matches(request.getPassword(), hash);
        if (user == null || !passwordOk) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides.");
        }
        user.setLastConnection(LocalDateTime.now());
        return buildTokens(user);
    }

    // noRollbackFor : la révocation en cas de réutilisation doit être validée
    // en base même si on termine par une 401.
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(TokenHasher.sha256(rawRefreshToken))
                .orElseThrow(AuthService::invalidRefreshToken);
        User user = stored.getUser();

        if (stored.isRevoked()) {
            // Token déjà consommé présenté une 2e fois : vol probable, on révoque tout.
            refreshTokenRepository.revokeAllByUserId(user.getId());
            throw invalidRefreshToken();
        }
        if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw invalidRefreshToken();
        }

        stored.setRevoked(true); // rotation : un refresh token ne sert qu'une fois
        return buildTokens(user);
    }

    @Transactional
    public void logout(Integer userId, String rawRefreshToken) {
        refreshTokenRepository.findByTokenHash(TokenHasher.sha256(rawRefreshToken))
                .filter(token -> token.getUser().getId().equals(userId))
                .ifPresent(token -> token.setRevoked(true));
    }

    public UserDTO me(Integer userId) {
        return userRepository.findById(userId)
                .map(UserConverter::toDTO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }

    private TokenResponse buildTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId());
        String refreshToken = issueRefreshToken(user);
        return new TokenResponse(accessToken, refreshToken, "Bearer", jwtService.getAccessTtlSeconds());
    }

    private String issueRefreshToken(User user) {
        String raw = TokenHasher.generateOpaqueToken();
        LocalDateTime now = LocalDateTime.now();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(TokenHasher.sha256(raw));
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(refreshTtl));
        token.setRevoked(false);
        refreshTokenRepository.save(token);

        return raw; // seule fois où le token en clair existe côté serveur
    }

    private static ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token invalide ou expiré.");
    }

    private static String normalizeMail(String mail) {
        return mail.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean tooLongForBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }
}