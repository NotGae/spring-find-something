package com.notgae.findsomething.utils;

import org.springframework.util.StringUtils;

import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class ImageUtils {

    private static final String[] IMAGE_EXTENSIONS = {
            ".jpg", ".jpeg", ".png", ".gif", ".webp"
    };

    /**
     * URL 유효성 검사
     */
    public static boolean isValidUrl(String url) {
        if (!StringUtils.hasText(url)) return false;

        try {
            new URL(url); // 형식만 검사
            return true;
        } catch (MalformedURLException e) {
            return false;
        }
    }

    /**
     * 이미지 확장자인지 검사
     */
    public static boolean isImageUrl(String url) {
        if (!StringUtils.hasText(url)) return false;

        String decoded = URLDecoder.decode(url, StandardCharsets.UTF_8);
        String lower = decoded.toLowerCase().trim();

        for (String ext : IMAGE_EXTENSIONS) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    /**
     * URL + 이미지 확장자 둘 다 검사
     */
    public static boolean isValidImage(String url) {
        return isValidUrl(url) && isImageUrl(url);
    }

    public static String getImageUrlKey(String url) {
        return url.split(".amazonaws.com/")[1];
    }
}

