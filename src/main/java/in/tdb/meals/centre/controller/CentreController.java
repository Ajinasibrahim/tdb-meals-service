package in.tdb.meals.centre.controller;

import in.tdb.meals.centre.contract.CentreResponse;
import in.tdb.meals.centre.contract.CreateCentreRequest;
import in.tdb.meals.centre.service.CentreService;
import in.tdb.meals.common.Response;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/centres")
@RequiredArgsConstructor
public class CentreController {

    private final CentreService centreService;

    @PostMapping
    public ResponseEntity<Response<CentreResponse>> createCentre(
            @Valid @RequestBody CreateCentreRequest request) {
        CentreResponse created = centreService.createCentre(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Response.of(created, "Centre created"));
    }

    @GetMapping
    public ResponseEntity<Response<List<CentreResponse>>> listCentres() {
        return ResponseEntity.ok(Response.of(centreService.listCentres(), "Centres fetched"));
    }
}
