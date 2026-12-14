package com.example.be.utils;

import com.example.be.core.common.dto.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;

import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Ultimate DRY Search & Pagination Utility.
 * Enforces page-size upper bounds (anti-DoS) and safe sort-property validation (anti-JPQL sort injection).
 */
public final class SearchUtils {

    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 200;
    private static final int MAX_SORT_LENGTH = 50;
    private static final String DEFAULT_SORT = "ngayTao";
    private static final Pattern SAFE_SORT_PROPERTY = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_.]*$");

    private SearchUtils() {}

    public static <T, R extends PageRequest> Page<T> execute(R request, Function<Pageable, Page<T>> repositoryCall) {
        return repositoryCall.apply(buildPageable(request));
    }

    public static int clampPageSize(Integer rawSize) {
        if (rawSize == null || rawSize <= 0) {
            return DEFAULT_SIZE;
        }
        return Math.min(rawSize, MAX_SIZE);
    }

    public static String sanitizeSortField(String rawSortBy, String fallbackSort) {
        String safeFallback = StringUtils.hasText(fallbackSort) ? fallbackSort : DEFAULT_SORT;
        if (!StringUtils.hasText(rawSortBy)) {
            return safeFallback;
        }
        String trimmed = rawSortBy.trim();
        if (trimmed.length() > MAX_SORT_LENGTH || !SAFE_SORT_PROPERTY.matcher(trimmed).matches() || trimmed.contains("..")) {
            return safeFallback;
        }
        return trimmed;
    }

    public static String sanitizeSortField(String rawSortBy, Set<String> allowlist, String fallbackSort) {
        String safeFallback = StringUtils.hasText(fallbackSort) ? fallbackSort : DEFAULT_SORT;
        String candidate = sanitizeSortField(rawSortBy, safeFallback);
        if (allowlist != null && !allowlist.isEmpty() && !allowlist.contains(candidate)) {
            return safeFallback;
        }
        return candidate;
    }

    public static Pageable buildPageable(PageRequest req) {
        int rawPage = (req.getPage() == null || req.getPage() < 0) ? 0 : req.getPage();
        int page = Math.max(rawPage, 0);
        int size = clampPageSize(req.getSize());

        String sortBy = sanitizeSortField(req.getSortBy(), DEFAULT_SORT);
        String sortDirStr = StringUtils.hasText(req.getSortDirection()) ? req.getSortDirection() : "desc";
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDirStr) ? Sort.Direction.ASC : Sort.Direction.DESC;

        return org.springframework.data.domain.PageRequest.of(page, size, Sort.by(dir, sortBy));
    }
}
