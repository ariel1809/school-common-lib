package com.school.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Authenticates downstream service requests using headers injected by the API gateway.
 * <p>
 * The gateway is the trust boundary: it validates the JWT, extracts claims and forwards
 * them as X-User-* headers. Downstream services should not be reachable directly from
 * the outside (kubernetes ClusterIP or docker internal network).
 */
@Slf4j
public class GatewayHeaderAuthFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest req,
                                    @NonNull HttpServletResponse res,
                                    @NonNull FilterChain chain)
            throws ServletException, IOException {
        Authentication existing = SecurityContextHolder.getContext().getAuthentication();
        if (existing != null && existing.isAuthenticated()) {
            chain.doFilter(req, res);
            return;
        }

        String userId = req.getHeader(SecurityHeaders.USER_ID);
        if (userId != null && !userId.isBlank()) {
            UUID id = parseUuid(userId);
            if (id == null) {
                log.warn("Discarding malformed {} header from {}", SecurityHeaders.USER_ID, req.getRemoteAddr());
            } else {
                String email = req.getHeader(SecurityHeaders.USER_EMAIL);
                String name = req.getHeader(SecurityHeaders.USER_NAME);
                Set<String> roles = parseCsv(req.getHeader(SecurityHeaders.USER_ROLES));
                Set<String> permissions = parseCsv(req.getHeader(SecurityHeaders.USER_PERMISSIONS));

                AuthenticatedUser user = AuthenticatedUser.builder()
                        .id(id)
                        .email(email)
                        .fullName(name)
                        .roles(roles)
                        .permissions(permissions)
                        .build();

                var authorities = Stream.concat(
                        roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r)),
                        permissions.stream().map(SimpleGrantedAuthority::new)
                ).collect(Collectors.toSet());

                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        chain.doFilter(req, res);
    }

    private static UUID parseUuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static Set<String> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}