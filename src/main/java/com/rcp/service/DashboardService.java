package com.rcp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rcp.dto.DashboardDTO;
import com.rcp.entity.PurchaseOrder;
import com.rcp.entity.RiskResult;
import com.rcp.entity.Supplier;
import com.rcp.mapper.PurchaseOrderMapper;
import com.rcp.mapper.RiskResultMapper;
import com.rcp.mapper.SupplierMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final PurchaseOrderMapper orderMapper;
    private final RiskResultMapper riskResultMapper;
    private final SupplierMapper supplierMapper;

    public DashboardService(PurchaseOrderMapper orderMapper, RiskResultMapper riskResultMapper,
                            SupplierMapper supplierMapper) {
        this.orderMapper = orderMapper;
        this.riskResultMapper = riskResultMapper;
        this.supplierMapper = supplierMapper;
    }

    public DashboardDTO getDashboard() {
        DashboardDTO dto = new DashboardDTO();

        // 总订单数
        long totalOrders = orderMapper.selectCount(null);
        dto.setTotalOrders(totalOrders);

        // 风险订单（分数>30）
        List<RiskResult> riskResults = riskResultMapper.selectList(
            new LambdaQueryWrapper<RiskResult>().gt(RiskResult::getRiskScore, 30)
        );
        long riskOrders = riskResults.size();
        dto.setRiskOrders(riskOrders);

        // 风险率
        if (totalOrders > 0) {
            dto.setRiskRate(BigDecimal.valueOf(riskOrders * 100.0 / totalOrders)
                .setScale(2, RoundingMode.HALF_UP));
        } else {
            dto.setRiskRate(BigDecimal.ZERO);
        }

        // 待处理（中高风险但未处理）
        long pending = riskResultMapper.selectCount(
            new LambdaQueryWrapper<RiskResult>().gt(RiskResult::getRiskScore, 60)
        );
        dto.setPendingOrders(pending);

        // 风险趋势（近30天）
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 29; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            long dailyRisk = riskResultMapper.selectCount(
                new LambdaQueryWrapper<RiskResult>()
                    .gt(RiskResult::getRiskScore, 30)
                    .ge(RiskResult::getCreateTime, date.atStartOfDay())
                    .lt(RiskResult::getCreateTime, date.plusDays(1).atStartOfDay())
            );
            Map<String, Object> dayData = new LinkedHashMap<>();
            dayData.put("date", date.toString());
            dayData.put("count", dailyRisk);
            trend.add(dayData);
        }
        dto.setRiskTrend(trend);

        // 风险类型分布
        Map<String, Long> tagCount = new HashMap<>();
        for (RiskResult rr : riskResults) {
            if (rr.getRiskTags() != null) {
                for (String tag : rr.getRiskTags().split(",")) {
                    tag = tag.trim();
                    if (!tag.isEmpty()) {
                        tagCount.merge(tag, 1L, Long::sum);
                    }
                }
            }
        }
        List<Map<String, Object>> typeDist = tagCount.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .map(e -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", e.getKey());
                m.put("value", e.getValue());
                return m;
            }).collect(Collectors.toList());
        dto.setRiskTypeDist(typeDist);

        // 高风险供应商 Top10
        List<Map<String, Object>> topSuppliers = new ArrayList<>();
        Map<Long, Long> supplierRiskCount = new HashMap<>();
        for (RiskResult rr : riskResults) {
            PurchaseOrder po = orderMapper.selectById(rr.getOrderId());
            if (po != null) {
                supplierRiskCount.merge(po.getSupplierId(), 1L, Long::sum);
            }
        }
        supplierRiskCount.entrySet().stream()
            .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
            .limit(10)
            .forEach(e -> {
                Supplier s = supplierMapper.selectById(e.getKey());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("supplierName", s != null ? s.getName() : "未知");
                m.put("riskCount", e.getValue());
                m.put("creditLevel", s != null ? s.getCreditLevel() : "-");
                topSuppliers.add(m);
            });
        dto.setTopRiskSuppliers(topSuppliers);

        // 最近高风险预警
        List<Map<String, Object>> recentAlerts = new ArrayList<>();
        List<RiskResult> highRisks = riskResultMapper.selectList(
            new LambdaQueryWrapper<RiskResult>()
                .gt(RiskResult::getRiskScore, 60)
                .orderByDesc(RiskResult::getCreateTime)
                .last("LIMIT 10")
        );
        for (RiskResult rr : highRisks) {
            PurchaseOrder po = orderMapper.selectById(rr.getOrderId());
            Supplier s = po != null ? supplierMapper.selectById(po.getSupplierId()) : null;
            Map<String, Object> alert = new LinkedHashMap<>();
            alert.put("orderId", rr.getOrderId());
            alert.put("orderNo", po != null ? po.getOrderNo() : "");
            alert.put("supplierName", s != null ? s.getName() : "");
            alert.put("amount", po != null ? po.getAmount() : 0);
            alert.put("riskScore", rr.getRiskScore());
            alert.put("riskLevel", rr.getRiskLevel());
            alert.put("tags", rr.getRiskTags());
            recentAlerts.add(alert);
        }
        dto.setRecentAlerts(recentAlerts);

        return dto;
    }
}
