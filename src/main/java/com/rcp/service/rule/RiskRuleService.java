package com.rcp.service.rule;

import com.googlecode.aviator.AviatorEvaluator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 规则引擎服务 — 基于JSON规则配置 + Aviator表达式执行
 */
@Service
public class RiskRuleService {

    private static final Logger log = LoggerFactory.getLogger(RiskRuleService.class);

    // 规则定义（实际可从 rules/*.json 加载）
    private final List<Map<String, Object>> rules = new ArrayList<>();

    public RiskRuleService() {
        initRules();
    }

    private void initRules() {
        // 规则1：重复付款检测 — 同一发票出现多次付款
        rules.add(Map.of(
            "id", "R001",
            "name", "重复付款检测",
            "riskTag", "重复付款",
            "weight", 30.0,
            "description", "同一张发票对应多笔付款记录",
            "enabled", true
        ));

        // 规则2：价格偏离检测 — 采购金额偏离同类别均值3σ以上
        rules.add(Map.of(
            "id", "R002",
            "name", "价格偏离检测",
            "riskTag", "价格偏离",
            "weight", 25.0,
            "description", "采购单价偏离历史均价超过阈值",
            "enabled", true
        ));

        // 规则3：虚假采购检测 — 订单无对应入库记录
        rules.add(Map.of(
            "id", "R003",
            "name", "虚假采购检测",
            "riskTag", "虚假采购",
            "weight", 25.0,
            "description", "采购订单无对应入库单或供应商不可信",
            "enabled", true
        ));

        // 规则4：频率异常检测 — 单日同一供应商多笔付款
        rules.add(Map.of(
            "id", "R004",
            "name", "频率异常检测",
            "riskTag", "频率异常",
            "weight", 20.0,
            "description", "短时间同一供应商高频交易",
            "enabled", true
        ));
    }

    public List<Map<String, Object>> getAllRules() {
        return rules;
    }

    /**
     * 对单笔订单执行所有规则，返回触发的规则详情和加权得分
     */
    public RuleResult evaluate(Map<String, Object> orderContext) {
        RuleResult result = new RuleResult();
        List<Map<String, Object>> triggeredRules = new ArrayList<>();
        double totalScore = 0;

        for (Map<String, Object> rule : rules) {
            if (!(boolean) rule.get("enabled")) continue;
            String ruleId = (String) rule.get("id");

            try {
                RuleMatch match = evaluateRule(ruleId, orderContext);
                if (match.matched) {
                    double weightedScore = match.confidence * (double) rule.get("weight") / 100.0;
                    totalScore += weightedScore;

                    Map<String, Object> triggered = new LinkedHashMap<>();
                    triggered.put("ruleId", ruleId);
                    triggered.put("ruleName", rule.get("name"));
                    triggered.put("riskTag", rule.get("riskTag"));
                    triggered.put("confidence", match.confidence);
                    triggered.put("reason", match.reason);
                    triggeredRules.add(triggered);
                }
            } catch (Exception e) {
                log.warn("Rule {} evaluation failed: {}", ruleId, e.getMessage());
            }
        }

        // 归一化到 0-100
        result.score = Math.min(100, Math.round(totalScore * 100.0 / 30.0 * 100.0) / 100.0);
        result.triggeredRules = triggeredRules;
        result.riskTags = triggeredRules.stream()
            .map(r -> (String) r.get("riskTag"))
            .distinct()
            .toList();

        return result;
    }

    private RuleMatch evaluateRule(String ruleId, Map<String, Object> ctx) {
        return switch (ruleId) {
            case "R001" -> checkDuplicatePayment(ctx);
            case "R002" -> checkPriceDeviation(ctx);
            case "R003" -> checkFakePurchase(ctx);
            case "R004" -> checkFrequencyAnomaly(ctx);
            default -> new RuleMatch(false, 0, "未知规则");
        };
    }

    // R001: 重复付款 — 同一发票有多笔付款
    private RuleMatch checkDuplicatePayment(Map<String, Object> ctx) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> payments = (List<Map<String, Object>>) ctx.getOrDefault("payments", List.of());

        Set<Object> invoiceIds = new HashSet<>();
        int duplicateCount = 0;
        for (Map<String, Object> p : payments) {
            Object invId = p.get("invoiceId");
            if (invId != null && !invoiceIds.add(invId)) {
                duplicateCount++;
            }
        }

        if (duplicateCount > 0) {
            return new RuleMatch(true, 0.9, String.format("发现 %d 笔发票存在重复付款", duplicateCount));
        }
        return new RuleMatch(false, 0, null);
    }

    // R002: 价格偏离 — 订单金额偏离该类别均值
    private RuleMatch checkPriceDeviation(Map<String, Object> ctx) {
        Object amountObj = ctx.get("amount");
        Object avgAmountObj = ctx.get("categoryAvgAmount");
        if (amountObj == null || avgAmountObj == null) return new RuleMatch(false, 0, null);

        double amount = toDouble(amountObj);
        double avgAmount = toDouble(avgAmountObj);
        if (avgAmount <= 0) return new RuleMatch(false, 0, null);

        double deviation = (amount - avgAmount) / avgAmount;
        if (deviation > 0.5) { // 超过均值50%
            double conf = Math.min(0.95, 0.5 + deviation * 0.5);
            return new RuleMatch(true, conf,
                String.format("采购金额 %.2f 偏离类别均值 %.2f，偏差 %.0f%%", amount, avgAmount, deviation * 100));
        }
        return new RuleMatch(false, 0, null);
    }

    // R003: 虚假采购 — 订单无入库记录 或 供应商风险
    private RuleMatch checkFakePurchase(Map<String, Object> ctx) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> receivingNotes = (List<Map<String, Object>>) ctx.getOrDefault("receivingNotes", List.of());

        int supplierStatus = toInt(ctx.get("supplierStatus"), 0);
        Object registerDateObj = ctx.get("supplierRegisterDate");
        boolean hasReceiving = !receivingNotes.isEmpty();

        double conf = 0;
        StringBuilder reason = new StringBuilder();

        // 供应商在黑名单
        if (supplierStatus == 1) {
            conf = Math.max(conf, 0.9);
            reason.append("供应商在黑名单中; ");
        }
        // 供应商在观察期
        if (supplierStatus == 2) {
            conf = Math.max(conf, 0.5);
            reason.append("供应商处于观察期; ");
        }
        // 新注册供应商(< 90天)
        if (registerDateObj != null) {
            try {
                LocalDate regDate = LocalDate.parse(registerDateObj.toString().substring(0, 10));
                long days = ChronoUnit.DAYS.between(regDate, LocalDate.now());
                if (days < 90) {
                    conf = Math.max(conf, 0.6);
                    reason.append(String.format("供应商注册仅 %d 天; ", days));
                }
            } catch (Exception ignored) {}
        }
        // 无入库记录
        if (!hasReceiving) {
            conf = Math.max(conf, 0.7);
            reason.append("订单无对应入库记录; ");
        }

        if (conf > 0) {
            return new RuleMatch(true, conf, reason.toString().trim());
        }
        return new RuleMatch(false, 0, null);
    }

    // R004: 频率异常 — 同供应商单日多笔
    private RuleMatch checkFrequencyAnomaly(Map<String, Object> ctx) {
        Object sameDayCountObj = ctx.get("sameSupplierDayCount");
        int count = toInt(sameDayCountObj, 0);

        if (count >= 5) {
            return new RuleMatch(true, 0.9, String.format("同一供应商单日 %d 笔交易，涉嫌拆分绕审批", count));
        }
        if (count >= 3) {
            return new RuleMatch(true, 0.5, String.format("同一供应商单日 %d 笔交易，需关注", count));
        }
        return new RuleMatch(false, 0, null);
    }

    private double toDouble(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof BigDecimal bd) return bd.doubleValue();
        if (obj instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(obj.toString()); } catch (Exception e) { return 0; }
    }

    private int toInt(Object obj, int def) {
        if (obj == null) return def;
        if (obj instanceof Number n) return n.intValue();
        try { return Integer.parseInt(obj.toString()); } catch (Exception e) { return def; }
    }

    // ---- Inner classes ----

    public static class RuleResult {
        public double score;
        public List<Map<String, Object>> triggeredRules = List.of();
        public List<String> riskTags = List.of();
    }

    private record RuleMatch(boolean matched, double confidence, String reason) {}
}
