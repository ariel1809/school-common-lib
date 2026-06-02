package com.school.common.security;

/**
 * Custom headers injected by the API gateway after successful JWT validation,
 * so downstream services don't need to re-parse the token.
 */
public final class SecurityHeaders {
    public static final String USER_ID = "X-User-Id";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_NAME = "X-User-Name";
    public static final String USER_ROLES = "X-User-Roles";
    public static final String USER_PERMISSIONS = "X-User-Permissions";
    public static final String REQUEST_ID = "X-Request-Id";

    private SecurityHeaders() {}
}