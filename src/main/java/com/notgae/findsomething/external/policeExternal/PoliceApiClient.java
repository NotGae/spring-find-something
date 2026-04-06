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
import java.nio.charset.StandardCharsets; // ✅ 추가
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PoliceApiClient {

    @Value("${police.api.base-url}")
    private String baseUrl;

    @Value("${police.api.service-encoding-key}")
    private String serviceKey;

    private final RestClient restClient;

    /**
     * 주소(ADDR)로 습득물 조회
     * @param address 예: "서울특별시 종로구"
     */
    public List<PoliceItemDto> fetchItemsByAddress(String address, int pageNo, int numOfRows) {
        try {
            String encodedAddress = URLEncoder.encode(address, StandardCharsets.UTF_8);

            StringBuilder urlBuilder = new StringBuilder();
            urlBuilder.append(baseUrl);
            urlBuilder.append("?serviceKey=").append(serviceKey); // 이미 인코딩된 키 사용
            urlBuilder.append("&ADDR=").append(encodedAddress);
            urlBuilder.append("&numOfRows=").append(numOfRows);
            urlBuilder.append("&pageNo=").append(pageNo);

            URI uri = URI.create(urlBuilder.toString());
            log.info("URI: {}", uri);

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

    private List<PoliceItemDto> parseXml(String xml) {
        try {
            JAXBContext context = JAXBContext.newInstance(PoliceApiResponse.class);
            Unmarshaller unmarshaller = context.createUnmarshaller();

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