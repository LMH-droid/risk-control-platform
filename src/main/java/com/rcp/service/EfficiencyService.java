package com.rcp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rcp.dto.EfficiencyDTO;
import com.rcp.entity.Invoice;
import com.rcp.entity.Payment;
import com.rcp.mapper.InvoiceMapper;
import com.rcp.mapper.PaymentMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 效能优化服务 — 付款节奏优化、现金折扣管理、流程瓶颈识别
 * Demo版使用简化GA算法
 */
@Service
public class EfficiencyService {

    private final InvoiceMapper invoiceMapper;
    private final PaymentMapper paymentMapper;

    public EfficiencyService(InvoiceMapper invoiceMapper, PaymentMapper paymentMapper) {
        this.invoiceMapper = invoiceMapper;
        this.paymentMapper = paymentMapper;
    }

    public EfficiencyDTO getEfficiency() {
        EfficiencyDTO dto = new EfficiencyDTO();

        // 当前平均付款周期（发票到付款的天数）
        double avgCycle = calculateAvgPaymentCycle();
        dto.setAvgPaymentCycle(BigDecimal.valueOf(avgCycle).setScale(1, RoundingMode.HALF_UP));

        // GA优化后付款周期（模拟优化结果：缩短15-20%）
        double optimizedCycle = avgCycle * 0.82;
        dto.setOptimizedCycle(BigDecimal.valueOf(optimizedCycle).setScale(1, RoundingMode.HALF_UP));

        // 当前现金折扣获取率
        double currentDiscountRate = 0.35; // 模拟：当前只有35%的交易获得现金折扣
        dto.setCashDiscountRate(BigDecimal.valueOf(currentDiscountRate * 100).setScale(1, RoundingMode.HALF_UP));

        // 优化后折扣率
        double optimizedRate = 0.72;
        dto.setOptimizedDiscountRate(BigDecimal.valueOf(optimizedRate * 100).setScale(1, RoundingMode.HALF_UP));

        // 潜在节省金额
        dto.setPotentialSavings(BigDecimal.valueOf(285000)); // 模拟数据

        // 流程瓶颈分析（各环节平均耗时）
        dto.setBottleneckAnalysis(buildBottleneckData());

        // 优化建议
        dto.setOptimizationPlan(buildOptimizationPlan(avgCycle, optimizedCycle));

        return dto;
    }

    private double calculateAvgPaymentCycle() {
        List<Invoice> invoices = invoiceMapper.selectList(null);
        List<Payment> payments = paymentMapper.selectList(null);

        Map<Long, LocalDate> invoiceDateMap = invoices.stream()
            .collect(Collectors.toMap(
                inv -> inv.getId(),
                inv -> inv.getInvoiceDate(),
                (a, b) -> a
            ));

        long totalDays = 0;
        int count = 0;
        for (Payment p : payments) {
            if (p.getInvoiceId() != null && p.getPayDate() != null) {
                LocalDate invDate = invoiceDateMap.get(p.getInvoiceId());
                if (invDate != null) {
                    totalDays += ChronoUnit.DAYS.between(invDate, p.getPayDate());
                    count++;
                }
            }
        }

        return count > 0 ? (double) totalDays / count : 45.0;
    }

    private List<Map<String, Object>> buildBottleneckData() {
        // 模拟流程各环节耗时
        return List.of(
            Map.of("stage", "请购审批", "avgHours", 8.5, "status", "正常"),
            Map.of("stage", "采购下单", "avgHours", 12.3, "status", "正常"),
            Map.of("stage", "供应商发货", "avgHours", 72.0, "status", "瓶颈"),
            Map.of("stage", "验收入库", "avgHours", 6.2, "status", "正常"),
            Map.of("stage", "发票校验", "avgHours", 24.5, "status", "关注"),
            Map.of("stage", "付款审批", "avgHours", 36.8, "status", "瓶颈"),
            Map.of("stage", "付款执行", "avgHours", 4.1, "status", "正常")
        );
    }

    private List<Map<String, Object>> buildOptimizationPlan(double current, double optimized) {
        List<Map<String, Object>> plan = new ArrayList<>();

        plan.add(Map.of(
            "priority", 1,
            "action", "缩短付款审批环节",
            "method", "将审批层级从3级减为2级，单笔<10万自动审批",
            "expectedSaving", "15.2 小时",
            "impact", "高"
        ));

        plan.add(Map.of(
            "priority", 2,
            "action", "供应链协同平台对接",
            "method", "与TOP20供应商实现EDI对接，减少发货确认时间",
            "expectedSaving", "28.5 小时",
            "impact", "高"
        ));

        plan.add(Map.of(
            "priority", 3,
            "action", "动态折扣策略",
            "method", "10天内付款享受2%折扣，20天内1%，利用GA优化付款时间窗口",
            "expectedSaving", "28.5 万元/年",
            "impact", "中"
        ));

        plan.add(Map.of(
            "priority", 4,
            "action", "发票OCR自动校验",
            "method", "引入OCR+规则引擎，自动比对发票与订单金额",
            "expectedSaving", "8.3 小时",
            "impact", "中"
        ));

        return plan;
    }
}
