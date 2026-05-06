package com.notgae.findsomething.marker;

import com.notgae.findsomething.dtos.SliceResponse;
import com.notgae.findsomething.marker.dtos.MarkerResponse;
import com.notgae.findsomething.marker.dtos.PoliceItemResponse;
import com.notgae.findsomething.marker.service.MarkerQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MarkerController.class)
class MarkerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MarkerQueryService markerQueryService;

    @Test
    @WithMockUser // 인증 통과용
    @DisplayName("지도 영역 검색 API 호출 시 markers 배열 형태의 JSON을 반환한다")
    void getMarkers_ReturnsMarkersJson() throws Exception {
        // given
        MarkerResponse mockResponse = MarkerResponse.builder()
                .id("1")
                .name("테스트 마커")
                .type("police")
                .position(new MarkerResponse.Position(37.0, 127.0))
                .build();

        when(markerQueryService.getMarkersWithinBounds(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(List.of(mockResponse));

        // when & then
        mockMvc.perform(get("/api/markers")
                        .param("swLat", "37.0")
                        .param("swLng", "126.0")
                        .param("neLat", "38.0")
                        .param("neLng", "127.0")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markers").isArray())
                .andExpect(jsonPath("$.markers[0].id").value("1"))
                .andExpect(jsonPath("$.markers[0].type").value("police"));
    }

    @Test
    @WithMockUser
    @DisplayName("경찰서 상세 분실물 API 호출 시 items 배열 형태의 JSON을 반환한다")
    void getPoliceItems_ReturnsItemsJson() throws Exception {
        // given
        PoliceItemResponse mockItem = PoliceItemResponse.builder()
                .id("100")
                .name("검은 지갑")
                .location("서울중부경찰서")
                .build();

        // 예시: List.of(...) 대신 SliceResponse 객체를 생성해서 리턴하도록 수정
        when(markerQueryService.getPoliceItems(anyLong(), anyInt(), anyInt()))
                .thenReturn(new SliceResponse<>(List.of(mockItem), true));

        // when & then
        mockMvc.perform(get("/api/markers/police/{markerId}/items", 2L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items[0].name").value("검은 지갑"))
                .andExpect(jsonPath("$.items[0].location").value("서울중부경찰서"));
    }
}