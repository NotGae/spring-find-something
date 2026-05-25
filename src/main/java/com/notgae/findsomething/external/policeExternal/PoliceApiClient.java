package com.notgae.findsomething.external.policeExternal;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceApiResponse;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PoliceApiClient {

    // Thread-safe한 XmlMapper 싱글톤 인스턴스 사용
    private static final XmlMapper XML_MAPPER = XmlMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .build();

    private final RestClient restClient;

    @Value("${police.api.base-url}")
    private String baseUrl;

    @Value("${police.api.sync-base-url}")
    private String syncBaseUrl;

    @Value("${police.api.service-encoding-key}")
    private String serviceKey;

    public List<PoliceItemDto> fetchItemsByAddress(String address, int pageNo, int numOfRows) {
        try {
            String encodedAddress = URLEncoder.encode(address, StandardCharsets.UTF_8);
            String uriStr = baseUrl + "?serviceKey=" + serviceKey +
                    "&DEP_PLACE=" + encodedAddress +
                    "&numOfRows=" + numOfRows +
                    "&pageNo=" + pageNo;

            String xmlResponse = restClient.get()
                    .uri(URI.create(uriStr))
                    .accept(MediaType.APPLICATION_XML)
                    .retrieve()
                    .body(String.class);

            return parseXml(xmlResponse);
        } catch (Exception e) {
            log.error("위치 기반 조회 실패 (address: {})", address, e);
            return Collections.emptyList();
        }
    }

    public List<PoliceItemDto> fetchItemsByPeriod(String startYmd, String endYmd, int pageNo, int numOfRows) {
        try {
            String uriStr = syncBaseUrl + "?serviceKey=" + serviceKey +
                    "&START_YMD=" + startYmd +
                    "&END_YMD=" + endYmd +
                    "&numOfRows=" + numOfRows +
                    "&pageNo=" + pageNo;

            String xmlResponse = restClient.get()
                    .uri(URI.create(uriStr))
                    .accept(MediaType.APPLICATION_XML)
                    .retrieve()
                    .body(String.class);

            return parseXml(xmlResponse);
        } catch (Exception e) {
            log.error("기간 기반 전국 조회 실패 (기간: {} ~ {})", startYmd, endYmd, e);
            return Collections.emptyList();
        }
    }

    private List<PoliceItemDto> parseXml(String xml) {
        try {
            PoliceApiResponse response = XML_MAPPER.readValue(xml, PoliceApiResponse.class);
            return (response != null && response.body() != null)
                    ? response.body().getItems()
                    : Collections.emptyList();
        } catch (Exception e) {
            log.error("XML 파싱 오류", e);
            return Collections.emptyList();
        }
    }
}