package com.notgae.findsomething.utils;

import jakarta.servlet.http.HttpServletRequest;

public class HttpHeaderUtils {
    public static String getSafeReferer(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null) return "/";

        String contextPath = request.getContextPath();
        return referer.contains(contextPath) ? referer : "/";
    }
}
