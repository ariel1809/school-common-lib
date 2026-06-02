package com.school.common.query;

/** Zero-based pagination request. Both fields are nullable; defaults are applied by {@link QueryRequests}. */
public record PageInput(
        Integer page,
        Integer size
) {}