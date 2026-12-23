package in.tdb.meals.report.controller;

import in.tdb.meals.common.Response;
import in.tdb.meals.report.contract.DailyCollectionReportResponse;
import in.tdb.meals.report.service.DailyCollectionReportService;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/centres/{centreId}/reports")
@RequiredArgsConstructor
public class ReportController {

    private final DailyCollectionReportService reportService;

    @GetMapping("/daily-collection")
    public ResponseEntity<Response<DailyCollectionReportResponse>> getDailyCollectionReport(
            @PathVariable UUID centreId,
            @RequestParam(name = "date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate date) {
        return ResponseEntity.ok(
                Response.of(
                        reportService.getDailyCollectionReport(centreId, date),
                        "Daily collection report fetched"));
    }
}
