package com.school.common.query;

/** A single sort clause; multiple may be combined for multi-column sorting. */
public record SortInput(
        String field,
        SortDir direction
) {}