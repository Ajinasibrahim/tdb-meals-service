package in.tdb.meals.common;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious) {

    public static <T> PageResponse<T> from(Page<?> pageMeta, List<T> content) {
        return new PageResponse<>(
                content,
                pageMeta.getNumber(),
                pageMeta.getSize(),
                pageMeta.getTotalElements(),
                pageMeta.getTotalPages(),
                pageMeta.hasNext(),
                pageMeta.hasPrevious());
    }
}
