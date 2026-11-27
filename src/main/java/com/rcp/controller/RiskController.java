package com.rcp.controller;

import com.rcp.dto.ApiResponse;
import com.rcp.service.rule.RiskRuleService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/risk")
public class RiskController {

    private final RiskRuleService ruleService;

    public RiskController(RiskRuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping("/rules")
    public ApiResponse<List<Map<String, Object>>> getRules() {
        return ApiResponse.ok(ruleService.getAllRules());
    }
}
