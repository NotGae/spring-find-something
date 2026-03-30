package com.notgae.findsomething.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

public class JsonUtils {
    private static final ObjectMapper mapper = new ObjectMapper();

    public static List<String> jsonToStringList(String str) {
        List<String> strList = new ArrayList<>();
        try {
            if (str != null && !str.isEmpty()) {
                strList = mapper.readValue(str, new TypeReference<List<String>>() {});
            }
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("잘못된 형식입니다.");
        }
        return strList;
    }
    public static List<Long> jsonToLongList(String str) {
        List<Long> nums = new ArrayList<>();
        try {
            if (str != null && !str.isEmpty()) {
                nums = mapper.readValue(str, new TypeReference<List<Long>>() {});
            }
        } catch (Exception e) {
            throw new IllegalArgumentException(e.getMessage());
        }
        return nums;
    }
}
