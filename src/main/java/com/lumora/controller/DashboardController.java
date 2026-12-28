package com.lumora.controller;

import com.lumora.service.DashboardService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService dashboard;

    @GetMapping
    public DashboardService.Snapshot snapshot(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) Long storeId) {
        LocalDate end = to == null ? LocalDate.now() : to;
        return dashboard.snapshot(from == null ? end.minusDays(29) : from, end, storeId);
    }
}
