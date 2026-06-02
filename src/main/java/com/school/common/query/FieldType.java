package com.school.common.query;

/**
 * Logical type of a queryable field, used by the frontend to render the right
 * filter control (text box, number range, date picker, enum dropdown...).
 * It is metadata for the UI only — actual value coercion in the backend is driven
 * by the JPA attribute's real Java type, not by this enum.
 */
public enum FieldType {
    STRING,
    NUMBER,
    BOOLEAN,
    DATE,
    DATETIME,
    ENUM,
    UUID,
    ID
}