package com.school.common.query;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a validated {@link Pageable} from the dynamic-query {@link PageInput} / {@link SortInput}s,
 * clamping page size and rejecting sorts on non-sortable fields via the {@link FieldCatalog}.
 */
public final class QueryRequests {

    /** Hard cap mirroring the existing REST controllers ({@code Math.min(size, 200)}). */
    public static final int MAX_SIZE = 200;
    public static final int DEFAULT_SIZE = 20;

    private QueryRequests() {
    }

    public static Pageable pageable(PageInput page, List<SortInput> sort,
                                    FieldCatalog catalog, Sort defaultSort) {
        int p = (page != null && page.page() != null) ? Math.max(0, page.page()) : 0;
        int s = (page != null && page.size() != null)
                ? Math.min(Math.max(1, page.size()), MAX_SIZE)
                : DEFAULT_SIZE;
        return PageRequest.of(p, s, resolveSort(sort, catalog, defaultSort));
    }

    public static Sort resolveSort(List<SortInput> sort, FieldCatalog catalog, Sort defaultSort) {
        if (sort == null || sort.isEmpty()) {
            return defaultSort;
        }
        List<Sort.Order> orders = new ArrayList<>();
        for (SortInput si : sort) {
            FieldDef def = catalog.requireSortable(si.field());
            Sort.Direction dir = si.direction() == SortDir.DESC ? Sort.Direction.DESC : Sort.Direction.ASC;
            orders.add(new Sort.Order(dir, def.path()));
        }
        return Sort.by(orders);
    }
}