package com.mymart.admin.controller;

import com.mymart.admin.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin business reports (Excel download). Aggregates data from
 * product, order, user and category services via Feign.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Reports", description = "Admin business report downloads (Excel)")
public class ReportController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reportService;

	@GetMapping("/download/{reportType}")
    @Operation(summary = "Download a business report as Excel (.xlsx)")
    public ResponseEntity<byte[]> download(@PathVariable String reportType,
                                           @RequestParam(required = false) String startDate,
                                           @RequestParam(required = false) String endDate) {
        byte[] data = reportService.generateReport(reportType, startDate, endDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + reportType + "_report.xlsx\"")
                .contentType(XLSX)
                .body(data);
    }
}
