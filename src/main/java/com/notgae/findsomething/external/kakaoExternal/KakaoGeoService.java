package com.notgae.findsomething.external.kakaoExternal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class KakaoGeoService {

    @Value("${kakao.api.key}")
    private String kakaoApiKey;

    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public Coordinate getCoordinateByAddress(String address) {
        try {
            String response = restClient.get()
                    .uri("https://dapi.kakao.com/v2/local/search/address.json?query={query}", address)
                    .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + kakaoApiKey)
                    .retrieve()
                    .body(String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode documents = root.path("documents");

            if (documents.isArray() && documents.size() > 0) {
                JsonNode firstResult = documents.get(0);
                double lng = firstResult.path("x").asDouble();
                double lat = firstResult.path("y").asDouble();
                log.info("✅ 주소 검색 성공 [{}]: {}, {}", address, lat, lng);

                return new Coordinate(lat, lng);
            }
        } catch (Exception e) {
            log.error("주소 변환 예외 발생 [{}]: {}", address, e.getMessage());
        }
        return null;
    }

    public void getCoordinateByPoliceAddress() {

        List<PoliceStationMarker> stations = policeStationMarkerRepository.findByLatitude(0.0);
        log.info("좌표 업데이트가 필요한 경찰서 수: {} 개", stations.size());

        for (PoliceStationMarker station : stations) {
            try {
                // 양끝 공백 제거
                String cleanAddress = station.getAddress().trim();

                // --- 1차 시도: 주소 검색 (address.json) ---
                String response = restClient.get()
                        .uri("https://dapi.kakao.com/v2/local/search/address.json?query={query}", cleanAddress)
                        .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + kakaoApiKey)
                        .retrieve()
                        .body(String.class);

                JsonNode root = objectMapper.readTree(response);
                JsonNode documents = root.path("documents");

                if (documents.isArray() && documents.size() > 0) {
                    JsonNode firstResult = documents.get(0);
                    double lng = firstResult.path("x").asDouble();
                    double lat = firstResult.path("y").asDouble();
                    log.info("✅ 주소 검색 성공 [{}]: {}, {}", cleanAddress, lat, lng);
                    station.updateCoordinate(lat, lng);
                    continue; // 성공했으므로 다음 경찰서로 넘어감
                }

                // --- 2차 시도: 주소 검색 실패 시 키워드/장소 검색 (keyword.json) ---
                // 카카오맵에 직접 "서울특별시 서울종로경찰서"라고 치는 것과 같은 효과
                String keywordQuery = station.getSido() + " " + station.getName();
                log.warn("⚠️ 주소 검색 결과 없음 [{}]. 키워드 검색 시도: [{}]", cleanAddress, keywordQuery);

                String keywordResponse = restClient.get()
                        .uri("https://dapi.kakao.com/v2/local/search/keyword.json?query={query}", keywordQuery)
                        .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + kakaoApiKey)
                        .retrieve()
                        .body(String.class);

                JsonNode keywordRoot = objectMapper.readTree(keywordResponse);
                JsonNode keywordDocs = keywordRoot.path("documents");

                if (keywordDocs.isArray() && keywordDocs.size() > 0) {
                    JsonNode firstPlace = keywordDocs.get(0);
                    double lng = firstPlace.path("x").asDouble();
                    double lat = firstPlace.path("y").asDouble();
                    log.info("🚀 키워드 검색으로 구출 성공 [{}]: {}, {}", keywordQuery, lat, lng);
                    station.updateCoordinate(lat, lng);
                } else {
                    log.error("❌ 최종 실패 (주소, 키워드 모두 없음): 주소={}, 이름={}", cleanAddress, station.getName());
                }

                // API Rate Limit (초당 요청 수 제한) 방지를 위해 50ms 대기
                Thread.sleep(50);

            } catch (Exception e) {
                log.error("주소 변환 예외 발생 [{}]: {}", station.getAddress(), e.getMessage());
            }
        }
    }

    @Transactional
    public void upgradeAllCoordinatesByKeyword() {
        // 1. 모든 경찰서 데이터를 가져옵니다.
        List<PoliceStationMarker> allStations = policeStationMarkerRepository.findAll();
        log.info("🚀 전체 경찰서 좌표 키워드 검색 업그레이드 시작: 총 {} 개", allStations.size());

        int updatedCount = 0;
        int skippedCount = 0;
        int failedCount = 0;

        for (PoliceStationMarker station : allStations) {
            try {
                // "시/도 + 경찰서명" 으로 무조건 키워드 검색
                String keywordQuery = station.getSido() + " " + station.getName();

                String keywordResponse = restClient.get()
                        .uri("https://dapi.kakao.com/v2/local/search/keyword.json?query={query}", keywordQuery)
                        .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + kakaoApiKey)
                        .retrieve()
                        .body(String.class);

                JsonNode keywordRoot = objectMapper.readTree(keywordResponse);
                JsonNode keywordDocs = keywordRoot.path("documents");

                if (keywordDocs.isArray() && keywordDocs.size() > 0) {
                    JsonNode firstPlace = keywordDocs.get(0);
                    double newLng = firstPlace.path("x").asDouble();
                    double newLat = firstPlace.path("y").asDouble();

                    // 2. 기존 좌표와 새 좌표 비교 (소수점 미세 오차를 고려하여 비교)
                    if (isCoordinateChanged(station.getLatitude(), station.getLongitude(), newLat, newLng)) {
                        log.info("🔄 좌표 정밀 업데이트 [{}]: 기존({}, {}) -> 변경({}, {})",
                                keywordQuery, station.getLatitude(), station.getLongitude(), newLat, newLng);

                        station.updateCoordinate(newLat, newLng);
                        updatedCount++;
                    } else {
                        // 좌표가 동일하면 스킵 (로그가 너무 길어질 수 있으니 필요시 주석 해제)
                        // log.info("⏩ 좌표 동일 (유지) [{}]", keywordQuery);
                        skippedCount++;
                    }
                } else {
                    log.warn("❌ 키워드 검색 결과 없음 (유지) [{}]", keywordQuery);
                    failedCount++;
                }

                // API Rate Limit (초당 요청 수 제한) 방지를 위해 대기
                Thread.sleep(50);

            } catch (Exception e) {
                log.error("업그레이드 중 예외 발생 [{}]: {}", station.getName(), e.getMessage());
                failedCount++;
            }
        }

        log.info("🏁 전체 좌표 업그레이드 완료! 🔄 변경됨: {}, ⏩ 유지됨: {}, ❌ 실패(유지): {}",
                updatedCount, skippedCount, failedCount);
    }

    // Double 타입의 미세한 부동소수점 오차를 무시하고 실제 의미 있는 변경인지 확인하는 헬퍼 메서드
    private boolean isCoordinateChanged(Double oldLat, Double oldLng, double newLat, double newLng) {
        if (oldLat == null || oldLng == null || oldLat == 0.0 || oldLng == 0.0) return true;
        // 오차 범위 약 1.1m (0.00001) 이상 차이가 날 때만 변경된 것으로 간주
        return Math.abs(oldLat - newLat) > 0.00001 || Math.abs(oldLng - newLng) > 0.00001;
    }
}
