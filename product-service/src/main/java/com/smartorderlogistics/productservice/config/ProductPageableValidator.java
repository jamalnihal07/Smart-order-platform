package com.smartorderlogistics.productservice.config;

import com.smartorderlogistics.productservice.exception.InvalidPaginationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ProductPageableValidator {

    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "sku",
            "name",
            "category",
            "price",
            "currency",
            "status",
            "createdAt",
            "updatedAt"
    );

    public void validate(
            Pageable pageable,
            Integer requestedPage,
            Integer requestedSize) {

        if (requestedPage != null && requestedPage < 0) {
            throw new InvalidPaginationException(
                    "Page number must not be negative."
            );
        }

        if (requestedSize != null &&
                (requestedSize < MIN_PAGE_SIZE ||
                 requestedSize > MAX_PAGE_SIZE)) {

            throw new InvalidPaginationException(
                    "Page size must be between " +
                    MIN_PAGE_SIZE +
                    " and " +
                    MAX_PAGE_SIZE +
                    "."
            );
        }

        if (pageable == null) {
            throw new InvalidPaginationException(
                    "Pagination information must not be null."
            );
        }

        if (pageable.getPageNumber() < 0) {
            throw new InvalidPaginationException(
                    "Page number must not be negative."
            );
        }

        int pageSize = pageable.getPageSize();

        if (pageSize < MIN_PAGE_SIZE ||
                pageSize > MAX_PAGE_SIZE) {

            throw new InvalidPaginationException(
                    "Page size must be between " +
                    MIN_PAGE_SIZE +
                    " and " +
                    MAX_PAGE_SIZE +
                    "."
            );
        }

        pageable.getSort()
                .forEach(order -> {

                    String property = order.getProperty();

                    if (!ALLOWED_SORT_FIELDS.contains(property)) {

                        throw new InvalidPaginationException(
                                "Sorting by field '" +
                                property +
                                "' is not supported."
                        );
                    }
                });
    }
}