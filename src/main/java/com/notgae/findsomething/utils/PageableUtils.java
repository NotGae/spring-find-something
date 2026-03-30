package com.notgae.findsomething.utils;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public class PageableUtils {

    private PageableUtils() {
        // 유틸 클래스이므로 인스턴스 생성 방지
    }

    // Sort를 DB 컬럼명(snake_case)으로 변환
    public static Pageable mapSortToDatabaseColumns(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) return pageable;

        Sort mappedSort = Sort.by(pageable.getSort().stream()
                .map(order -> new Sort.Order(
                        order.getDirection(),
                        camelToSnake(order.getProperty())
                ))
                .toList());

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), mappedSort);
    }

    // camelCase -> snake_case 변환
    private static String camelToSnake(String str) {
        return str.replaceAll("([a-z])([A-Z]+)", "$1_$2").toLowerCase();
    }
}
