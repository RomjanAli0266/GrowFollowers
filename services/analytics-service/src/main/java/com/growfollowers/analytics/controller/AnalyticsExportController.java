
package com.growfollowers.analytics.controller;

import com.growfollowers.analytics.service.AnalyticsExportService;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsExportController {

    private final AnalyticsExportService analyticsExportService;

    public AnalyticsExportController(
            AnalyticsExportService analyticsExportService
    ) {
        this.analyticsExportService = analyticsExportService;
    }

    // Validate date parameters
    private void validateDates(
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        if ((startDate == null && endDate != null)
                || (startDate != null && endDate == null)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both startDate and endDate are required"
            );
        }

        if (startDate != null && startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "startDate cannot be after endDate"
            );
        }
    }

    // ==========================================
    // GENERAL CSV EXPORT
    // ==========================================

    @GetMapping("/export/csv")
    public void exportAnalyticsCsv(
            @AuthenticationPrincipal Long userId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            HttpServletResponse response
    ) throws IOException {

        validateDates(startDate, endDate);

        String csv;

        if (startDate == null) {
            csv = analyticsExportService
                    .exportUserAnalyticsToCsv(userId);
        } else {
            csv = analyticsExportService.exportUserAnalyticsToCsv(
                    userId, startDate, endDate
            );
        }

        response.setContentType("text/csv");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        response.setHeader(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=growfollowers-analytics.csv"
        );

        response.getWriter().write(csv);
        response.getWriter().flush();
    }

    // ==========================================
    // GENERAL EXCEL EXPORT
    // ==========================================

    @GetMapping("/export/excel")
    public void exportAnalyticsExcel(
            @AuthenticationPrincipal Long userId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            HttpServletResponse response
    ) throws IOException {

        validateDates(startDate, endDate);

        byte[] excelFile;

        if (startDate == null) {
            excelFile =
                    analyticsExportService.exportUserAnalyticsToExcel(userId);
        } else {
            excelFile = analyticsExportService.exportUserAnalyticsToExcel(
                    userId, startDate, endDate
            );
        }

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        );

        response.setHeader(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=growfollowers-analytics.xlsx"
        );

        response.setContentLength(excelFile.length);

        response.getOutputStream().write(excelFile);
        response.getOutputStream().flush();
    }

    // ==========================================
    // GENERAL PDF EXPORT
    // ==========================================

    @GetMapping("/export/pdf")
    public void exportAnalyticsPdf(
            @AuthenticationPrincipal Long userId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            HttpServletResponse response
    ) throws IOException {

        validateDates(startDate, endDate);

        byte[] pdfFile;

        if (startDate == null) {
            pdfFile =
                    analyticsExportService.exportUserAnalyticsToPdf(userId);
        } else {
            pdfFile = analyticsExportService.exportUserAnalyticsToPdf(
                    userId, startDate, endDate
            );
        }

        response.setContentType("application/pdf");

        response.setHeader(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=growfollowers-analytics.pdf"
        );

        response.setContentLength(pdfFile.length);

        response.getOutputStream().write(pdfFile);
        response.getOutputStream().flush();
    }

    // ==========================================
    // ACCOUNT-SPECIFIC CSV EXPORT
    // ==========================================

    @GetMapping("/export/account/{socialAccountId}/csv")
    public void exportAccountAnalyticsCsv(
            @AuthenticationPrincipal Long userId,

            @PathVariable Long socialAccountId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            HttpServletResponse response
    ) throws IOException {

        validateDates(startDate, endDate);

        String csv;

        if (startDate == null) {
            csv = analyticsExportService.exportAccountAnalyticsToCsv(
                    userId, socialAccountId
            );
        } else {
            csv = analyticsExportService.exportAccountAnalyticsToCsv(
                    userId, socialAccountId, startDate, endDate
            );
        }

        response.setContentType("text/csv");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        response.setHeader(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=growfollowers-account-"
                        + socialAccountId + ".csv"
        );

        response.getWriter().write(csv);
        response.getWriter().flush();
    }

    // ==========================================
    // ACCOUNT-SPECIFIC EXCEL EXPORT
    // ==========================================

    @GetMapping("/export/account/{socialAccountId}/excel")
    public void exportAccountAnalyticsExcel(
            @AuthenticationPrincipal Long userId,

            @PathVariable Long socialAccountId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            HttpServletResponse response
    ) throws IOException {

        validateDates(startDate, endDate);

        byte[] excelFile;

        if (startDate == null) {
            excelFile = analyticsExportService.exportAccountAnalyticsToExcel(
                    userId, socialAccountId
            );
        } else {
            excelFile = analyticsExportService.exportAccountAnalyticsToExcel(
                    userId, socialAccountId, startDate, endDate
            );
        }

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        );

        response.setHeader(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=growfollowers-account-"
                        + socialAccountId + ".xlsx"
        );

        response.setContentLength(excelFile.length);

        response.getOutputStream().write(excelFile);
        response.getOutputStream().flush();
    }

    // ==========================================
    // ACCOUNT-SPECIFIC PDF EXPORT
    // ==========================================

    @GetMapping("/export/account/{socialAccountId}/pdf")
    public void exportAccountAnalyticsPdf(
            @AuthenticationPrincipal Long userId,

            @PathVariable Long socialAccountId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            HttpServletResponse response
    ) throws IOException {

        validateDates(startDate, endDate);

        byte[] pdfFile;

        if (startDate == null) {
            pdfFile = analyticsExportService.exportAccountAnalyticsToPdf(
                    userId, socialAccountId
            );
        } else {
            pdfFile = analyticsExportService.exportAccountAnalyticsToPdf(
                    userId, socialAccountId, startDate, endDate
            );
        }

        response.setContentType("application/pdf");

        response.setHeader(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=growfollowers-account-"
                        + socialAccountId + ".pdf"
        );

        response.setContentLength(pdfFile.length);

        response.getOutputStream().write(pdfFile);
        response.getOutputStream().flush();
    }
}
