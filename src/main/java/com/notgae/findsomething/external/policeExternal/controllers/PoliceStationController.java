package com.notgae.findsomething.external.policeExternal.controllers;

import com.notgae.findsomething.external.policeExternal.services.PoliceStationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequiredArgsConstructor
@RequestMapping("/api/polices")
public class PoliceStationController {

//    private final PoliceStationInitService policeStationInitService;
    private final PoliceStationQueryService policeStationQueryService;

//    @GetMapping("/search")
//    public ResponseEntity<Page<PoliceStationResponse>> getShelters(
//            PoliceStationSearchRequest request
//    ) {
//        return ResponseEntity.ok(policeStationQueryService.searchStations(request));
//    }

//    @GetMapping("/{id}/items")
//    public ResponseEntity<List<PoliceItemDto>> getStationItems(
//            @PathVariable Long id,
//            @RequestParam(defaultValue = "1") int page,
//            @RequestParam(defaultValue = "10") int size
//    ) {
//        return ResponseEntity.ok(policeStationQueryService.getPoliceStationItems(id, page, size));
//    }
}
