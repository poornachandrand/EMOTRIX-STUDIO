package com.emotrix.controller;

import com.emotrix.report.StudentWellBeingReportService;
import com.emotrix.security.CurrentUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/report")
public class ReportController {
    private final StudentWellBeingReportService reports;
    private final CurrentUser current;

    public ReportController(StudentWellBeingReportService reports, CurrentUser current) { this.reports = reports; this.current = current; }

    @GetMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(Authentication a) {
        byte[] body = reports.buildPdf(current.require(a));
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=emotrix-report.pdf").body(body);
    }
}
