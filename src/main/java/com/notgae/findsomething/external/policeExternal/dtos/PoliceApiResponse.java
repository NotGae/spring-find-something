package com.notgae.findsomething.external.policeExternal.dtos;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.Collections;
import java.util.List;

@JacksonXmlRootElement(localName = "response")
public record PoliceApiResponse(
        @JacksonXmlProperty(localName = "header") Header header,
        @JacksonXmlProperty(localName = "body") Body body
) {
    public record Header(
            @JacksonXmlProperty(localName = "resultCode") String resultCode,
            @JacksonXmlProperty(localName = "resultMsg") String resultMsg
    ) {}

    public record Body(
            @JacksonXmlProperty(localName = "items") Items items,
            @JacksonXmlProperty(localName = "numOfRows") int numOfRows,
            @JacksonXmlProperty(localName = "pageNo") int pageNo,
            @JacksonXmlProperty(localName = "totalCount") int totalCount
    ) {
        public List<PoliceItemDto> getItems() {
            return items != null && items.itemList() != null
                    ? items.itemList()
                    : Collections.emptyList();
        }
    }

    public record Items(
            @JacksonXmlElementWrapper(useWrapping = false)
            @JacksonXmlProperty(localName = "item")
            List<PoliceItemDto> itemList
    ) {}
}
