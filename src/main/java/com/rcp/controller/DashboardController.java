package com.rcp.controller;

import com.rcp.dto.ApiResponse;
import com.rcp.dto.DashboardDTO;
import com.rcp.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<DashboardDTO> getDashboard() {
        return ApiResponse.ok(dashboardService.getDashboard());
    }
}
