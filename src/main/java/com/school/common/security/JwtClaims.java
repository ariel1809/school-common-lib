package com.school.common.security;

import lombok.Builder;
import lombok.Value;

import java.util.Set;
import java.util.UUID;

@Value
@Builder
public class JwtClaims {
    UUID userId;
    String email;
    String fullName;
    Set<String> roles;
    Set<String> permissions;
    String tokenType;
}