package com.rcp.controller;

import com.rcp.dto.ApiResponse;
import com.rcp.dto.OrderDetailDTO;
import com.rcp.entity.RiskResult;
import com.rcp.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String supplierName,
            @RequestParam(required = false) String riskLevel) {
        return ApiResponse.ok(orderService.pageWithRisk(page, size, supplierName, riskLevel));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderDetailDTO> detail(@PathVariable Long id) {
        OrderDetailDTO dto = orderService.getDetail(id);
        if (dto == null) return ApiResponse.error("订单不存在");
        return ApiResponse.ok(dto);
    }

    @PostMapping("/{id}/evaluate")
    public ApiResponse<RiskResult> evaluate(@PathVariable Long id) {
        RiskResult rr = orderService.evaluateRisk(id);
        if (rr == null) return ApiResponse.error("订单不存在");
        return ApiResponse.ok(rr);
    }

    @PostMapping("/evaluate-all")
    public ApiResponse<Map<String, Object>> evaluateAll() {
        int count = orderService.evaluateAllOrders();
        return ApiResponse.ok(Map.of("evaluated", count));
    }
}
