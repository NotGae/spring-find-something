package com.notgae.findsomething.external.policeExternal.dtos;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;

import java.util.Collections;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "response")
public record PoliceApiResponse(
        @XmlElement(name = "header") Header header,
        @XmlElement(name = "body") Body body
) {
    @XmlAccessorType(XmlAccessType.FIELD)
    public record Header(
            @XmlElement(name = "resultCode") String resultCode,
            @XmlElement(name = "resultMsg") String resultMsg
    ) {}

    @XmlAccessorType(XmlAccessType.FIELD)
    public record Body(
            @XmlElement(name = "items") Items items,
            @XmlElement(name = "numOfRows") int numOfRows,
            @XmlElement(name = "pageNo") int pageNo,
            @XmlElement(name = "totalCount") int totalCount
    ) {
        public List<PoliceItemDto> getItems() {
            return items != null && items.itemList() != null
                    ? items.itemList()
                    : Collections.emptyList();
        }
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    public record Items(
            @XmlElement(name = "item") List<PoliceItemDto> itemList
    ) {}
}