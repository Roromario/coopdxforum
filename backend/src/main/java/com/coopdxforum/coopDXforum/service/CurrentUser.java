package com.coopdxforum.coopDXforum.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

public final class CurrentUser {

    private CurrentUser() {}

    /** Id de l'utilisateur authentifié, lu dans le claim "sub" du JWT. */
    public static Integer id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return Integer.valueOf(jwt.getSubject());
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentification requise.");
    }
}