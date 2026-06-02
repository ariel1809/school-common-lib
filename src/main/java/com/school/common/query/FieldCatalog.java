package com.school.common.query;

import com.school.common.exception.BusinessException;

import java.util.*;

/**
 * Immutable registry of the fields an entity exposes to the dynamic query engine.
 * <p>
 * Acts as the security whitelist: {@link #requireFilterable(String)} and
 * {@link #requireSortable(String)} reject any field that is unknown or not permitted,
 * preventing arbitrary attribute traversal (e.g. {@code passwordHash}) or path injection.
 * <p>
 * Each service declares one catalog per queryable entity, typically as a {@code static final}
 * constant, then hands it to {@link QuerySpecifications} and {@link QueryRequests}.
 */
public final class FieldCatalog {

    private final Map<String, FieldDef> byName;
    private final List<FieldDef> ordered;

    private FieldCatalog(List<FieldDef> defs) {
        Map<String, FieldDef> map = new LinkedHashMap<>();
        for (FieldDef d : defs) {
            map.put(d.name(), d);
        }
        this.byName = Map.copyOf(map);
        this.ordered = List.copyOf(defs);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** All declared fields, in registration order — this is what the {@code fields} GraphQL query returns. */
    public List<FieldDef> fields() {
        return ordered;
    }

    public FieldDef requireFilterable(String name) {
        FieldDef def = require(name);
        if (!def.filterable()) {
            throw new BusinessException("FIELD_NOT_FILTERABLE", "Field is not filterable: " + name);
        }
        return def;
    }

    public FieldDef requireSortable(String name) {
        FieldDef def = require(name);
        if (!def.sortable()) {
            throw new BusinessException("FIELD_NOT_SORTABLE", "Field is not sortable: " + name);
        }
        return def;
    }

    private FieldDef require(String name) {
        FieldDef def = byName.get(name);
        if (def == null) {
            throw new BusinessException("UNKNOWN_FIELD", "Unknown queryable field: " + name);
        }
        return def;
    }

    public static final class Builder {
        private final List<FieldDef> defs = new ArrayList<>();

        public Builder field(FieldDef def) {
            defs.add(def);
            return this;
        }

        public Builder fields(FieldDef... defs) {
            Collections.addAll(this.defs, defs);
            return this;
        }

        public FieldCatalog build() {
            return new FieldCatalog(defs);
        }
    }
}
