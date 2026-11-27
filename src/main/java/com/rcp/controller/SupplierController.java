package com.rcp.controller;

import com.rcp.dto.ApiResponse;
import com.rcp.entity.Supplier;
import com.rcp.mapper.SupplierMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierMapper supplierMapper;

    public SupplierController(SupplierMapper supplierMapper) {
        this.supplierMapper = supplierMapper;
    }

    @GetMapping
    public ApiResponse<List<Supplier>> list() {
        return ApiResponse.ok(supplierMapper.selectList(null));
    }

    @GetMapping("/risk-stats")
    public ApiResponse<List<Map<String, Object>>> riskStats() {
        return ApiResponse.ok(supplierMapper.selectWithOrderStats());
    }
}
