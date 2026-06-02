package com.school.common.query;

import com.school.common.exception.BusinessException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Translates a {@link FilterGroup} tree into a JPA {@link Specification}, validating every
 * referenced field against a {@link FieldCatalog} and coercing string values to the attribute's
 * real Java type (enum, UUID, number, temporal...) discovered from the Criteria metamodel.
 */
public final class QuerySpecifications {

    private QuerySpecifications() {
    }

    /** Build a specification; returns an always-true spec when {@code group} is null/empty. */
    public static <T> Specification<T> build(FilterGroup group, FieldCatalog catalog) {
        return (root, query, cb) -> group == null ? cb.conjunction() : toPredicate(group, catalog, root, cb);
    }

    private static <T> Predicate toPredicate(FilterGroup group, FieldCatalog catalog,
                                             Root<T> root, CriteriaBuilder cb) {
        List<Predicate> parts = new ArrayList<>();
        if (group.conditions() != null) {
            for (FilterCondition c : group.conditions()) {
                parts.add(condition(c, catalog, root, cb));
            }
        }
        if (group.groups() != null) {
            for (FilterGroup g : group.groups()) {
                parts.add(toPredicate(g, catalog, root, cb));
            }
        }
        if (parts.isEmpty()) {
            return cb.conjunction();
        }
        Predicate[] arr = parts.toArray(new Predicate[0]);
        return group.op() == LogicOp.OR ? cb.or(arr) : cb.and(arr);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> Predicate condition(FilterCondition c, FieldCatalog catalog,
                                           Root<T> root, CriteriaBuilder cb) {
        if (c == null || c.field() == null || c.op() == null) {
            throw new BusinessException("INVALID_FILTER", "Filter condition requires a field and an operator");
        }
        FieldDef def = catalog.requireFilterable(c.field());
        Path<?> path = resolvePath(root, def.path());
        Class<?> javaType = path.getJavaType();

        switch (c.op()) {
            case IS_NULL:
                return cb.isNull(path);
            case IS_NOT_NULL:
                return cb.isNotNull(path);
            case LIKE:
            case STARTS:
            case ENDS: {
                String v = requireValue(c).toLowerCase();
                String pattern = switch (c.op()) {
                    case STARTS -> v + "%";
                    case ENDS -> "%" + v;
                    default -> "%" + v + "%";
                };
                return cb.like(cb.lower(path.as(String.class)), pattern);
            }
            case IN: {
                List<String> raws = c.values() != null && !c.values().isEmpty()
                        ? c.values()
                        : (c.value() != null ? List.of(c.value()) : List.of());
                if (raws.isEmpty()) {
                    return cb.disjunction(); // IN () matches nothing
                }
                CriteriaBuilder.In<Object> in = cb.in((Path<Object>) path);
                for (String raw : raws) {
                    in.value(coerce(raw, javaType, def.name()));
                }
                return in;
            }
            case BETWEEN: {
                List<String> raws = c.values();
                if (raws == null || raws.size() != 2) {
                    throw new BusinessException("INVALID_FILTER",
                            "BETWEEN requires exactly 2 values for field: " + def.name());
                }
                Comparable lo = (Comparable) coerce(raws.get(0), javaType, def.name());
                Comparable hi = (Comparable) coerce(raws.get(1), javaType, def.name());
                return cb.between(comparable(path), lo, hi);
            }
            default: {
                Object val = coerce(requireValue(c), javaType, def.name());
                return switch (c.op()) {
                    case EQ -> cb.equal(path, val);
                    case NE -> cb.notEqual(path, val);
                    case GT -> cb.greaterThan(comparable(path), (Comparable) val);
                    case GTE -> cb.greaterThanOrEqualTo(comparable(path), (Comparable) val);
                    case LT -> cb.lessThan(comparable(path), (Comparable) val);
                    case LTE -> cb.lessThanOrEqualTo(comparable(path), (Comparable) val);
                    default -> throw new BusinessException("UNSUPPORTED_OP",
                            "Unsupported operator: " + c.op());
                };
            }
        }
    }

    private static Path<?> resolvePath(Root<?> root, String dottedPath) {
        Path<?> path = root;
        for (String part : dottedPath.split("\\.")) {
            path = path.get(part);
        }
        return path;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Expression<Comparable> comparable(Path<?> path) {
        return (Expression<Comparable>) path;
    }

    private static String requireValue(FilterCondition c) {
        if (c.value() == null) {
            throw new BusinessException("INVALID_FILTER",
                    "Operator " + c.op() + " requires a value for field: " + c.field());
        }
        return c.value();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object coerce(String raw, Class<?> type, String field) {
        if (raw == null) {
            return null;
        }
        try {
            if (type == String.class) return raw;
            if (type == UUID.class) return UUID.fromString(raw);
            if (type.isEnum()) return Enum.valueOf((Class<? extends Enum>) type, raw);
            if (type == Integer.class || type == int.class) return Integer.valueOf(raw);
            if (type == Long.class || type == long.class) return Long.valueOf(raw);
            if (type == Short.class || type == short.class) return Short.valueOf(raw);
            if (type == Double.class || type == double.class) return Double.valueOf(raw);
            if (type == Float.class || type == float.class) return Float.valueOf(raw);
            if (type == BigDecimal.class) return new BigDecimal(raw);
            if (type == Boolean.class || type == boolean.class) return Boolean.valueOf(raw);
            if (type == LocalDate.class) return LocalDate.parse(raw);
            if (type == LocalDateTime.class) return LocalDateTime.parse(raw);
            if (type == Instant.class) return Instant.parse(raw);
            if (type == OffsetDateTime.class) return OffsetDateTime.parse(raw);
            return raw; // fall back to raw string for unmapped types
        } catch (IllegalArgumentException | java.time.format.DateTimeParseException ex) {
            throw new BusinessException("INVALID_FILTER_VALUE",
                    "Invalid value '" + raw + "' for field '" + field + "' (expected " + type.getSimpleName() + ")");
        }
    }
}
