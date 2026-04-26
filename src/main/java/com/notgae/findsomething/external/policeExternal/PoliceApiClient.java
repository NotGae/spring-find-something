package com.notgae.findsomething.external.policeExternal;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceApiResponse;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.StringReader;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PoliceApiClient {

    // ✅ JAXBContext 싱글턴 (핵심)
    private static final JAXBContext JAXB_CONTEXT;

    static {
        try {
            JAXB_CONTEXT = JAXBContext.newInstance(PoliceApiResponse.class);
        } catch (Exception e) {
            throw new RuntimeException("JAXBContext 초기화 실패", e);
        }
    }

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

            String uriStr = baseUrl +
                    "?serviceKey=" + serviceKey +
                    "&DEP_PLACE=" + encodedAddress +
                    "&numOfRows=" + numOfRows +
                    "&pageNo=" + pageNo;

            URI uri = URI.create(uriStr);

            String xmlResponse = restClient.get()
                    .uri(uri)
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
            // 파라미터로 받은 날짜 (yyyyMMdd 형식)를 사용하여 호출
            String uriStr = syncBaseUrl +
                    "?serviceKey=" + serviceKey +
                    "&START_YMD=" + startYmd +
                    "&END_YMD=" + endYmd +
                    "&numOfRows=" + numOfRows +
                    "&pageNo=" + pageNo;

            URI uri = URI.create(uriStr);

            String xmlResponse = restClient.get()
                    .uri(uri)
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
            // ❗ Unmarshaller는 매번 생성 (thread-safe 아님)
            Unmarshaller unmarshaller = JAXB_CONTEXT.createUnmarshaller();

            PoliceApiResponse response =
                    (PoliceApiResponse) unmarshaller.unmarshal(new StringReader(xml));

            if (response == null || response.getBody() == null) {
                return Collections.emptyList();
            }

            return response.getBody().getItems();

        } catch (Exception e) {
            log.error("XML 파싱 오류", e);
            return Collections.emptyList();
        }
    }
}