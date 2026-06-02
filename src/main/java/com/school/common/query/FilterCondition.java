package com.school.common.query;

import java.util.List;

/**
 * A single leaf predicate: {@code field op value(s)}.
 * <ul>
 *   <li>scalar operators (EQ, NE, GT, LIKE...) use {@link #value()}</li>
 *   <li>IN / BETWEEN use {@link #values()}</li>
 *   <li>IS_NULL / IS_NOT_NULL ignore both</li>
 * </ul>
 */
public record FilterCondition(
        String field,
        FilterOp op,
        String value,
        List<String> values
) {}