package com.coopdxforum.coopDXforum.controllers;

import com.coopdxforum.coopDXforum.models.dto.LoginRequest;
import com.coopdxforum.coopDXforum.models.dto.RefreshTokenRequest;
import com.coopdxforum.coopDXforum.models.dto.RegisterRequest;
import com.coopdxforum.coopDXforum.models.dto.TokenResponse;
import com.coopdxforum.coopDXforum.models.dto.UserDTO;
import com.coopdxforum.coopDXforum.service.AuthService;
import com.coopdxforum.coopDXforum.service.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDTO register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request.getRefreshToken());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(CurrentUser.id(), request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserDTO me() {
        return authService.me(CurrentUser.id());
    }
}