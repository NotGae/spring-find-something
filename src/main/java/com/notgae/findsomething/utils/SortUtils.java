package com.notgae.findsomething.utils;

import org.springframework.data.domain.Sort;

public class SortUtils {

    public static String buildSortClause(Sort sort, String alias) {
        if (sort.isUnsorted() || sort.get().noneMatch(order -> true)) {
            return alias + ".created_at DESC";
        }

        StringBuilder orderBy = new StringBuilder();
        for (Sort.Order order : sort) {
            String property = order.getProperty();
            String direction = order.getDirection().toString();
            String fullProperty = alias + "." + property;

            orderBy.append(fullProperty).append(" ").append(direction).append(", ");
        }

        // 마지막 쉼표 제거
        orderBy.setLength(orderBy.length() - 2);
        return orderBy.toString();
    }
}
