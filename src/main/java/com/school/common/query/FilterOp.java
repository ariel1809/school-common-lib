package com.school.common.query;

/**
 * Comparison operators supported by the dynamic query engine.
 * The set is intentionally small and DB-agnostic; each maps to a JPA Criteria predicate
 * in {@link QuerySpecifications}.
 */
public enum FilterOp {
    EQ,
    NE,
    GT,
    GTE,
    LT,
    LTE,
    LIKE,
    STARTS,
    ENDS,
    IN,
    BETWEEN,
    IS_NULL,
    IS_NOT_NULL
}