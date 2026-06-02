package com.school.common.query;

import java.util.List;

/**
 * Recursive filter tree. A group combines its own {@link #conditions()} and nested
 * {@link #groups()} with the boolean operator {@link #op()} (AND/OR), enabling
 * arbitrary user-built expressions such as {@code (a AND b) OR (c AND d)}.
 */
public record FilterGroup(
        LogicOp op,
        List<FilterCondition> conditions,
        List<FilterGroup> groups
) {}