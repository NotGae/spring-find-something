package com.notgae.findsomething.external.policeExternal.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceStationInitService {

    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${kakao.api.key}")
    private String kakaoApiKey;

    /**
     * 초기화 실행 메서드 (컨트롤러에서 호출하거나 @PostConstruct 사용)
     * 파일은 src/main/resources/data/ 폴더 안에 있다고 가정합니다.
     */
    @Transactional
    public void initData() {
        // 1. 경찰서 데이터 로드 (police_main.csv)
        loadMainStations("data/police_main.csv");

        // 2. 지구대/파출소 데이터 로드 (police_sub.csv)
        loadSubStations("data/police_sub.csv");
    }

    // 파일 1: 경찰서 (탭 또는 콤마로 구분된다고 가정)
    // 형식: 경기도남부경찰청 | 경기도 수원시 | 수원남부경찰서 | 수원시 영통구 매봉로 52
    private void loadMainStations(String fileName) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream(fileName)), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                // 탭(\t) 또는 콤마(,)로 분리
                String[] data = line.split("\t|,");
                if (data.length < 4) continue;

                String name = data[2].trim();    // 수원남부경찰서
                String address = data[3].trim(); // 수원시 영통구...

                saveStation(name, "경찰서", address, null);
            }
        } catch (Exception e) {
            log.error("경찰서 데이터 로드 실패: {}", fileName, e);
        }
    }

    // 파일 2: 지구대/파출소
    // 형식: 1 | 서울청 | 서울중부 | 을지 | 지구대 | 02-2279-1908 | 서울특별시 중구 퇴계로49길 13
    private void loadSubStations(String fileName) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream(fileName)), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                String[] data = line.split("\t|,");
                if (data.length < 7) continue;

                String subName = data[3].trim(); // 을지
                String type = data[4].trim();    // 지구대
                String tel = data[5].trim();     // 02-...
                String address = data[6].trim(); // 서울특별시...

                // 이름 조합: "을지" + "지구대" -> "을지지구대"
                String fullName = subName + type;

                saveStation(fullName, type, address, tel);
            }
        } catch (Exception e) {
            log.error("지구대 데이터 로드 실패: {}", fileName, e);
        }
    }

    private void saveStation(String name, String type, String address, String tel) {
        // 중복 확인
        if (policeStationMarkerRepository.existsByName(name)) {
            log.info("이미 존재하는 관서: {}", name);
            return;
        }

        // 좌표 변환
        double[] coords = getCoordsFromAddress(address);
        if (coords == null) {
            log.warn("좌표 변환 실패 (저장 건너뜀): {} / {}", name, address);
            return;
        }
        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);
        Point point = geometryFactory.createPoint(new Coordinate(coords[0], coords[1])); // (경도, 위도) 순서 주의


        PoliceStationMarker station = PoliceStationMarker.builder()
                .name(name)
                .address(address)
                .tel(tel)
                .latitude(coords[0])
                .longitude(coords[1])
                .location(point)
                .build();

        policeStationMarkerRepository.save(station);
        log.info("저장 완료: {}", name);

        // API 호출 제한 고려 (너무 빠르면 차단될 수 있음)
        try { Thread.sleep(50); } catch (InterruptedException ignored) {}
    }

    // 카카오 API: 주소 -> 좌표 변환
    private double[] getCoordsFromAddress(String address) {
        try {
            RestClient restClient = restClientBuilder.build();
            String response = restClient.get()
                    .uri("https://dapi.kakao.com/v2/local/search/address.json?query=" + address)
                    .header("Authorization", "KakaoAK " + kakaoApiKey)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);
            JsonNode documents = root.path("documents");

            if (documents.isArray() && documents.size() > 0) {
                JsonNode first = documents.get(0);
                double lng = first.path("x").asDouble();
                double lat = first.path("y").asDouble();
                return new double[]{lat, lng};
            }
        } catch (Exception e) {
            log.error("좌표 변환 API 오류: {}", address, e);
        }
        return null;
    }
}