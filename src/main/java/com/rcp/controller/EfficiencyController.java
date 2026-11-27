package com.rcp.controller;

import com.rcp.dto.ApiResponse;
import com.rcp.dto.EfficiencyDTO;
import com.rcp.service.EfficiencyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/efficiency")
public class EfficiencyController {

    private final EfficiencyService efficiencyService;

    public EfficiencyController(EfficiencyService efficiencyService) {
        this.efficiencyService = efficiencyService;
    }

    @GetMapping
    public ApiResponse<EfficiencyDTO> getEfficiency() {
        return ApiResponse.ok(efficiencyService.getEfficiency());
    }
}
