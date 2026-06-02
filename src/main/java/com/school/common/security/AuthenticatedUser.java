package com.school.common.security;

import lombok.Builder;
import lombok.Value;

import java.util.Set;
import java.util.UUID;

@Value
@Builder
public class AuthenticatedUser {
    UUID id;
    String email;
    String fullName;
    Set<String> roles;
    Set<String> permissions;

    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    public boolean hasPermission(String permission) {
        return permissions != null && permissions.contains(permission);
    }
}