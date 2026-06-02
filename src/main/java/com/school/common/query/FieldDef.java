package com.school.common.query;

import java.util.List;

/**
 * Describes one field a client may select, filter or sort on. The set of {@code FieldDef}s
 * registered for an entity (see {@link FieldCatalog}) is the security whitelist: any field
 * not declared here is rejected by the query engine, so sensitive columns are simply never
 * exposed.
 *
 * <p>This record doubles as the GraphQL {@code FieldMeta} type — the frontend reads it to
 * build the column selector and the filter builder dynamically.
 *
 * @param name           public field name (also the GraphQL/JSON key)
 * @param path           JPA attribute path (supports dot-nesting, e.g. {@code guardian.lastName})
 * @param type           logical type for UI rendering
 * @param label          i18n key the frontend resolves to a column header / filter label
 * @param defaultVisible whether the column shows by default before the user customizes
 * @param filterable     whether the field may appear in a filter condition
 * @param sortable       whether the field may be sorted on
 * @param enumOptions    allowed values when {@code type == ENUM}, otherwise {@code null}
 */
public record FieldDef(
        String name,
        String path,
        FieldType type,
        String label,
        boolean defaultVisible,
        boolean filterable,
        boolean sortable,
        List<String> enumOptions
) {

    // ----- concise factories (path defaults to name; filterable+sortable by default) -----

    public static FieldDef text(String name, String label, boolean defaultVisible) {
        return new FieldDef(name, name, FieldType.STRING, label, defaultVisible, true, true, null);
    }

    public static FieldDef number(String name, String label, boolean defaultVisible) {
        return new FieldDef(name, name, FieldType.NUMBER, label, defaultVisible, true, true, null);
    }

    public static FieldDef bool(String name, String label, boolean defaultVisible) {
        return new FieldDef(name, name, FieldType.BOOLEAN, label, defaultVisible, true, true, null);
    }

    public static FieldDef date(String name, String label, boolean defaultVisible) {
        return new FieldDef(name, name, FieldType.DATE, label, defaultVisible, true, true, null);
    }

    public static FieldDef dateTime(String name, String label, boolean defaultVisible) {
        return new FieldDef(name, name, FieldType.DATETIME, label, defaultVisible, true, true, null);
    }

    public static FieldDef uuid(String name, String label, boolean defaultVisible) {
        return new FieldDef(name, name, FieldType.UUID, label, defaultVisible, true, true, null);
    }

    public static FieldDef enumField(String name, String label, boolean defaultVisible, List<String> options) {
        return new FieldDef(name, name, FieldType.ENUM, label, defaultVisible, true, true, options);
    }

    /** The identifier column: visible and sortable, but not a useful filter target. */
    public static FieldDef id() {
        return new FieldDef("id", "id", FieldType.ID, "common.id", false, false, true, null);
    }

    // ----- fluent overrides (records are immutable, so these return copies) -----

    public FieldDef withPath(String newPath) {
        return new FieldDef(name, newPath, type, label, defaultVisible, filterable, sortable, enumOptions);
    }

    public FieldDef notFilterable() {
        return new FieldDef(name, path, type, label, defaultVisible, false, sortable, enumOptions);
    }

    public FieldDef notSortable() {
        return new FieldDef(name, path, type, label, defaultVisible, filterable, false, enumOptions);
    }
}