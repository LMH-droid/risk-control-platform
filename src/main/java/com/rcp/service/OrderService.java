package com.rcp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rcp.dto.OrderDetailDTO;
import com.rcp.entity.*;
import com.rcp.mapper.*;
import com.rcp.service.model.RiskModelService;
import com.rcp.service.rule.RiskRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final PurchaseOrderMapper orderMapper;
    private final SupplierMapper supplierMapper;
    private final ReceivingNoteMapper receivingMapper;
    private final InvoiceMapper invoiceMapper;
    private final PaymentMapper paymentMapper;
    private final ContractMapper contractMapper;
    private final EmployeeMapper employeeMapper;
    private final RiskResultMapper riskResultMapper;
    private final RiskRuleService ruleService;
    private final RiskModelService modelService;

    public OrderService(PurchaseOrderMapper orderMapper, SupplierMapper supplierMapper,
                        ReceivingNoteMapper receivingMapper, InvoiceMapper invoiceMapper,
                        PaymentMapper paymentMapper, ContractMapper contractMapper,
                        EmployeeMapper employeeMapper, RiskResultMapper riskResultMapper,
                        RiskRuleService ruleService, RiskModelService modelService) {
        this.orderMapper = orderMapper;
        this.supplierMapper = supplierMapper;
        this.receivingMapper = receivingMapper;
        this.invoiceMapper = invoiceMapper;
        this.paymentMapper = paymentMapper;
        this.contractMapper = contractMapper;
        this.employeeMapper = employeeMapper;
        this.riskResultMapper = riskResultMapper;
        this.ruleService = ruleService;
        this.modelService = modelService;
    }

    /**
     * 分页查询订单列表（带风险分数）
     */
    public Map<String, Object> pageWithRisk(int page, int size, String supplierName, String riskLevel) {
        Page<PurchaseOrder> pageParam = new Page<>(page, size);
        var wrapper = new LambdaQueryWrapper<PurchaseOrder>().orderByDesc(PurchaseOrder::getOrderDate);
        Page<PurchaseOrder> result = orderMapper.selectPage(pageParam, wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (PurchaseOrder po : result.getRecords()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", po.getId());
            item.put("orderNo", po.getOrderNo());
            item.put("amount", po.getAmount());
            item.put("orderDate", po.getOrderDate());
            item.put("status", po.getStatus());
            item.put("category", po.getCategory());

            // 供应商
            Supplier s = supplierMapper.selectById(po.getSupplierId());
            if (s != null) {
                item.put("supplierName", s.getName());
                item.put("supplierCreditLevel", s.getCreditLevel());

                // 过滤条件
                if (supplierName != null && !supplierName.isBlank()
                    && !s.getName().contains(supplierName)) {
                    continue;
                }
            }

            // 员工
            Employee e = employeeMapper.selectById(po.getEmployeeId());
            item.put("employeeName", e != null ? e.getName() : "");

            // 风险评分
            RiskResult rr = riskResultMapper.selectOne(
                new LambdaQueryWrapper<RiskResult>().eq(RiskResult::getOrderId, po.getId())
            );
            if (rr != null) {
                item.put("riskScore", rr.getRiskScore());
                item.put("riskLevel", rr.getRiskLevel());
                item.put("riskTags", rr.getRiskTags());
            } else {
                item.put("riskScore", 0);
                item.put("riskLevel", "未评估");
                item.put("riskTags", "");
            }

            // 风险等级过滤
            if (riskLevel != null && !riskLevel.isBlank()) {
                String currentLevel = (String) item.get("riskLevel");
                if (currentLevel == null || !currentLevel.contains(riskLevel)) {
                    continue;
                }
            }

            records.add(item);
        }

        Map<String, Object> pageResult = new LinkedHashMap<>();
        pageResult.put("records", records);
        pageResult.put("total", result.getTotal());
        pageResult.put("page", page);
        pageResult.put("size", size);
        return pageResult;
    }

    /**
     * 获取订单详情（含全链路数据和风险分析）
     */
    public OrderDetailDTO getDetail(Long orderId) {
        PurchaseOrder po = orderMapper.selectById(orderId);
        if (po == null) return null;

        OrderDetailDTO dto = new OrderDetailDTO();
        dto.setOrderId(po.getId());
        dto.setOrderNo(po.getOrderNo());
        dto.setAmount(po.getAmount());
        dto.setOrderDate(po.getOrderDate());
        dto.setStatus(po.getStatus());

        // 供应商
        Supplier supplier = supplierMapper.selectById(po.getSupplierId());
        if (supplier != null) {
            dto.setSupplierName(supplier.getName());
        }

        // 员工 & 部门
        Employee emp = employeeMapper.selectById(po.getEmployeeId());
        if (emp != null) dto.setEmployeeName(emp.getName());

        // 关联单据
        List<Map<String, Object>> receivingList = new ArrayList<>();
        receivingMapper.selectList(
            new LambdaQueryWrapper<ReceivingNote>().eq(ReceivingNote::getOrderId, orderId)
        ).forEach(rn -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("noteNo", rn.getNoteNo());
            m.put("receiveDate", rn.getReceiveDate());
            m.put("amount", rn.getAmount());
            m.put("checker", rn.getChecker());
            receivingList.add(m);
        });
        dto.setReceivingNotes(receivingList);

        List<Map<String, Object>> invoiceList = new ArrayList<>();
        invoiceMapper.selectList(
            new LambdaQueryWrapper<Invoice>().eq(Invoice::getOrderId, orderId)
        ).forEach(inv -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("invoiceNo", inv.getInvoiceNo());
            m.put("invoiceDate", inv.getInvoiceDate());
            m.put("amount", inv.getAmount());
            m.put("taxAmount", inv.getTaxAmount());
            m.put("status", inv.getStatus());
            invoiceList.add(m);
        });
        dto.setInvoices(invoiceList);

        List<Map<String, Object>> paymentList = new ArrayList<>();
        paymentMapper.selectList(
            new LambdaQueryWrapper<Payment>().eq(Payment::getOrderId, orderId)
        ).forEach(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("paymentNo", p.getPaymentNo());
            m.put("amount", p.getAmount());
            m.put("payDate", p.getPayDate());
            m.put("payMethod", p.getPayMethod());
            m.put("approver", p.getApprover());
            m.put("invoiceId", p.getInvoiceId());
            m.put("orderId", p.getOrderId());
            paymentList.add(m);
        });
        dto.setPayments(paymentList);

        // 合同
        Contract contract = contractMapper.selectOne(
            new LambdaQueryWrapper<Contract>().eq(Contract::getSupplierId, po.getSupplierId())
        );
        if (contract != null) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("contractNo", contract.getContractNo());
            cm.put("amount", contract.getAmount());
            cm.put("signDate", contract.getSignDate());
            cm.put("expireDate", contract.getExpireDate());
            dto.setContract(cm);
        }

        // 风险结果
        RiskResult rr = riskResultMapper.selectOne(
            new LambdaQueryWrapper<RiskResult>().eq(RiskResult::getOrderId, orderId)
        );
        if (rr != null) {
            dto.setRiskScore(rr.getRiskScore());
            dto.setRiskLevel(rr.getRiskLevel());
            dto.setRiskTags(rr.getRiskTags() != null ? List.of(rr.getRiskTags().split(",")) : List.of());
        }

        return dto;
    }

    /**
     * 对指定订单执行风险评分（规则引擎 + 模型引擎）
     */
    public RiskResult evaluateRisk(Long orderId) {
        PurchaseOrder po = orderMapper.selectById(orderId);
        if (po == null) return null;

        Supplier supplier = supplierMapper.selectById(po.getSupplierId());
        if (supplier == null) return null;

        // 构建上下文
        Map<String, Object> ctx = new LinkedHashMap<>();
        ctx.put("orderId", orderId);
        ctx.put("amount", po.getAmount());
        ctx.put("orderDate", po.getOrderDate());
        ctx.put("supplierId", supplier.getId());
        ctx.put("supplierStatus", supplier.getStatus());
        ctx.put("supplierRegisterDate", supplier.getRegisterDate());
        ctx.put("creditLevel", supplier.getCreditLevel());
        ctx.put("category", po.getCategory());

        // 入库单
        List<ReceivingNote> receivingNotes = receivingMapper.selectList(
            new LambdaQueryWrapper<ReceivingNote>().eq(ReceivingNote::getOrderId, orderId)
        );
        ctx.put("receivingNotes", receivingNotes);
        ctx.put("hasReceiving", !receivingNotes.isEmpty());

        // 付款记录
        List<Payment> payments = paymentMapper.selectList(
            new LambdaQueryWrapper<Payment>().eq(Payment::getOrderId, orderId)
        );
        ctx.put("payments", payments);
        ctx.put("paymentCount", payments.size());

        // 供应商成立天数
        if (supplier.getRegisterDate() != null) {
            ctx.put("supplierAgeDays", ChronoUnit.DAYS.between(supplier.getRegisterDate(), LocalDate.now()));
        } else {
            ctx.put("supplierAgeDays", 365);
        }

        // 价格偏离（同类订单均值对比）
        Double avgAmount = orderMapper.selectList(
            new LambdaQueryWrapper<PurchaseOrder>()
                .eq(PurchaseOrder::getCategory, po.getCategory())
        ).stream().filter(o -> !o.getId().equals(orderId))
         .mapToDouble(o -> o.getAmount().doubleValue()).average().orElse(0);
        ctx.put("categoryAvgAmount", avgAmount);
        if (avgAmount > 0) {
            ctx.put("priceDeviation", (po.getAmount().doubleValue() - avgAmount) / avgAmount);
        } else {
            ctx.put("priceDeviation", 0.0);
        }

        // 同供应商当日订单数
        long sameDayCount = orderMapper.selectCount(
            new LambdaQueryWrapper<PurchaseOrder>()
                .eq(PurchaseOrder::getSupplierId, po.getSupplierId())
                .eq(PurchaseOrder::getOrderDate, po.getOrderDate())
        );
        ctx.put("sameSupplierDayCount", (int) sameDayCount);

        // 供应商-采购员组合出现次数
        long comboCount = orderMapper.selectCount(
            new LambdaQueryWrapper<PurchaseOrder>()
                .eq(PurchaseOrder::getSupplierId, po.getSupplierId())
                .eq(PurchaseOrder::getEmployeeId, po.getEmployeeId())
        );
        ctx.put("supplierEmployeeComboCount", (int) comboCount);

        // 星期
        if (po.getOrderDate() != null) {
            ctx.put("dayOfWeek", po.getOrderDate().getDayOfWeek().name());
        }

        // 执行规则引擎
        RiskRuleService.RuleResult ruleResult = ruleService.evaluate(ctx);
        // 执行模型引擎
        RiskModelService.IntegratedResult modelResult = modelService.integrate(ctx);

        // 综合评分：规则40% + 模型60%
        double finalScore = ruleResult.score * 0.4 + modelResult.finalScore * 0.6;
        finalScore = Math.round(finalScore * 100.0) / 100.0;

        String level;
        if (finalScore >= 80) level = "严重风险";
        else if (finalScore >= 60) level = "高风险";
        else if (finalScore >= 30) level = "中风险";
        else level = "低风险";

        // 合并风险标签
        Set<String> allTags = new LinkedHashSet<>(ruleResult.riskTags);
        if (modelResult.xgBoost.score() > 50) allTags.add("模型异常");
        if (modelResult.isolationForest.score() > 50) allTags.add("孤立点");
        if (modelResult.associationRules.score() > 50) allTags.add("关联异常");

        // 保存或更新风险结果
        RiskResult existing = riskResultMapper.selectOne(
            new LambdaQueryWrapper<RiskResult>().eq(RiskResult::getOrderId, orderId)
        );
        RiskResult rr = existing != null ? existing : new RiskResult();
        rr.setOrderId(orderId);
        rr.setRiskScore(BigDecimal.valueOf(finalScore));
        rr.setRiskLevel(level);
        rr.setRiskTags(String.join(",", allTags));
        rr.setRuleDetail(toJson(ruleResult));
        rr.setModelDetail(toJson(modelResult));
        rr.setEvaluateTime(java.time.LocalDateTime.now());

        if (existing != null) {
            riskResultMapper.updateById(rr);
        } else {
            riskResultMapper.insert(rr);
        }

        log.info("Order {} risk score: {} ({})", po.getOrderNo(), finalScore, level);
        return rr;
    }

    /**
     * 批量评估所有订单风险
     */
    public int evaluateAllOrders() {
        List<PurchaseOrder> orders = orderMapper.selectList(null);
        int count = 0;
        for (PurchaseOrder po : orders) {
            try {
                evaluateRisk(po.getId());
                count++;
            } catch (Exception e) {
                log.error("Failed to evaluate order {}: {}", po.getId(), e.getMessage());
            }
        }
        log.info("Evaluated {} orders", count);
        return count;
    }

    public List<Map<String, Object>> getAllReceivingNotes(Long orderId) {
        List<Map<String, Object>> list = new ArrayList<>();
        receivingMapper.selectList(
            new LambdaQueryWrapper<ReceivingNote>().eq(ReceivingNote::getOrderId, orderId)
        ).forEach(rn -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("noteNo", rn.getNoteNo());
            m.put("amount", rn.getAmount());
            m.put("receiveDate", rn.getReceiveDate());
            list.add(m);
        });
        return list;
    }

    public List<Map<String, Object>> getAllInvoices(Long orderId) {
        List<Map<String, Object>> list = new ArrayList<>();
        invoiceMapper.selectList(
            new LambdaQueryWrapper<Invoice>().eq(Invoice::getOrderId, orderId)
        ).forEach(inv -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("invoiceNo", inv.getInvoiceNo());
            m.put("amount", inv.getAmount());
            m.put("invoiceDate", inv.getInvoiceDate());
            list.add(m);
        });
        return list;
    }

    public List<Map<String, Object>> getAllPayments(Long orderId) {
        List<Map<String, Object>> list = new ArrayList<>();
        paymentMapper.selectList(
            new LambdaQueryWrapper<Payment>().eq(Payment::getOrderId, orderId)
        ).forEach(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("paymentNo", p.getPaymentNo());
            m.put("amount", p.getAmount());
            m.put("payDate", p.getPayDate());
            m.put("invoiceId", p.getInvoiceId());
            list.add(m);
        });
        return list;
    }

    private String toJson(Object obj) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
