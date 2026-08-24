package com.notgae.findsomething.external.policeExternal.dtos;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PoliceApiResponseTest {

    private final XmlMapper xmlMapper = XmlMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .build();

    @Test
    void mapsPoliceApiItemsAndRenamedFields() throws Exception {
        String xml = """
                <response>
                    <header>
                        <resultCode>00</resultCode>
                        <resultMsg>NORMAL SERVICE.</resultMsg>
                    </header>
                    <body>
                        <items>
                            <item>
                                <atcId>F2026082300001889</atcId>
                                <fdPrdtNm>휴대폰</fdPrdtNm>
                                <fdSbjt>검정색 휴대폰</fdSbjt>
                                <depPlace>마곡지구대</depPlace>
                                <prdtClNm>휴대폰</prdtClNm>
                                <fdYmd>2026-08-23</fdYmd>
                                <fdFilePathImg>https://example.com/item.jpg</fdFilePathImg>
                                <clrNm>검정</clrNm>
                                <fdLat>37.0</fdLat>
                                <fdLnt>127.0</fdLnt>
                            </item>
                            <item>
                                <atcId>F2026082300001884</atcId>
                                <fdPrdtNm>지갑</fdPrdtNm>
                                <depPlace>만수지구대</depPlace>
                                <fdYmd>2026-08-23</fdYmd>
                            </item>
                        </items>
                        <numOfRows>1000</numOfRows>
                        <pageNo>1</pageNo>
                        <totalCount>160446</totalCount>
                    </body>
                </response>
                """;

        PoliceApiResponse response = xmlMapper.readValue(xml, PoliceApiResponse.class);
        List<PoliceItemDto> items = response.body().getItems();

        assertThat(response.header().resultCode()).isEqualTo("00");
        assertThat(response.body().totalCount()).isEqualTo(160446);
        assertThat(items).hasSize(2);
        assertThat(items.get(0).atcId()).isEqualTo("F2026082300001889");
        assertThat(items.get(0).prdtNm()).isEqualTo("휴대폰");
        assertThat(items.get(0).depPlace()).isEqualTo("마곡지구대");
        assertThat(items.get(0).categoryName()).isEqualTo("휴대폰");
    }
}
