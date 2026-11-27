package com.rcp.service.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * 多算法融合引擎 — Demo 版使用启发式规则模拟模型推理
 * 生产环境可替换为 JPMML-Evaluator 加载 PMML 模型文件
 */
@Service
public class RiskModelService {

    private static final Logger log = LoggerFactory.getLogger(RiskModelService.class);

    private final Random random = new Random(42); // 固定种子，保证可复现

    /**
     * XGBoost 模拟 — 监督学习检测已知风险模式
     * 输入特征：订单金额、供应商信用等级、入库状态、付款次数、价格偏离度
     */
    public ModelResult evaluateXgBoost(Map<String, Object> features) {
        double score = 0;
        List<String> reasons = new ArrayList<>();

        // 特征1：供应商信用等级
        String creditLevel = (String) features.getOrDefault("creditLevel", "C");
        if ("D".equals(creditLevel)) {
            score += 25;
            reasons.add("供应商信用等级为D");
        } else if ("C".equals(creditLevel)) {
            score += 10;
        }

        // 特征2：是否有入库记录
        boolean hasReceiving = (boolean) features.getOrDefault("hasReceiving", true);
        if (!hasReceiving) {
            score += 30;
            reasons.add("缺少入库记录");
        }

        // 特征3：价格偏离度
        double priceDeviation = toDouble(features.get("priceDeviation"));
        if (priceDeviation > 0.5) {
            score += 20;
            reasons.add(String.format("价格偏离均值 %.0f%%", priceDeviation * 100));
        } else if (priceDeviation > 0.3) {
            score += 10;
            reasons.add(String.format("价格偏离均值 %.0f%%", priceDeviation * 100));
        }

        // 特征4：付款次数（同一订单）
        int paymentCount = toInt(features.get("paymentCount"), 1);
        if (paymentCount > 2) {
            score += 15;
            reasons.add("同一订单付款次数异常:" + paymentCount);
        }

        // 特征5：供应商成立时长
        int supplierAgeDays = toInt(features.get("supplierAgeDays"), 365);
        if (supplierAgeDays < 30) {
            score += 20;
            reasons.add("供应商成立不足30天");
        } else if (supplierAgeDays < 90) {
            score += 10;
            reasons.add("供应商成立不足90天");
        }

        score = Math.min(100, score + random.nextDouble() * 5); // 加少量随机噪声
        return new ModelResult("XGBoost", Math.round(score * 100.0) / 100.0, reasons);
    }

    /**
     * 孤立森林模拟 — 无监督学习检测异常交易
     * 通过多维特征异常程度判断
     */
    public ModelResult evaluateIsolationForest(Map<String, Object> features) {
        double anomalyScore = 0;
        List<String> reasons = new ArrayList<>();

        double amount = toDouble(features.get("amount"));

        // 金额异常：过高或过低
        if (amount > 200000) {
            anomalyScore += 20;
            reasons.add("交易金额异常偏高");
        } else if (amount < 500 && amount > 0) {
            anomalyScore += 10;
            reasons.add("交易金额异常偏低（可能拆分）");
        }

        // 金额刚好卡在审批阈值之下（如 49800 接近 50000）
        if (amount > 45000 && amount < 50000) {
            anomalyScore += 25;
            reasons.add("金额接近审批阈值，疑似故意拆分");
        }

        // 供应商+采购员组合的异常频率
        int comboCount = toInt(features.get("supplierEmployeeComboCount"), 1);
        if (comboCount > 4) {
            anomalyScore += 20;
            reasons.add("供应商-采购员组合交易频率异常:" + comboCount);
        }

        // 周末/节假日交易
        String dayOfWeek = (String) features.getOrDefault("dayOfWeek", "");
        if ("SATURDAY".equals(dayOfWeek) || "SUNDAY".equals(dayOfWeek)) {
            anomalyScore += 10;
            reasons.add("非工作日交易");
        }

        anomalyScore = Math.min(100, anomalyScore + random.nextDouble() * 5);
        return new ModelResult("IsolationForest", Math.round(anomalyScore * 100.0) / 100.0, reasons);
    }

    /**
     * 关联规则模拟 — 发现供应商-采购员-部门之间的隐蔽关联
     */
    public ModelResult evaluateAssociationRules(Map<String, Object> features) {
        double score = 0;
        List<String> reasons = new ArrayList<>();

        int comboCount = toInt(features.get("supplierEmployeeComboCount"), 1);
        boolean sameDeptMultiSupplier = (boolean) features.getOrDefault("sameDeptMultiSupplier", false);
        boolean relatedSupplierPattern = (boolean) features.getOrDefault("relatedSupplierPattern", false);

        if (comboCount > 4) {
            score += 30;
            reasons.add(String.format("供应商-采购员出现 %d 次强关联", comboCount));
        }

        if (sameDeptMultiSupplier) {
            score += 20;
            reasons.add("同一部门向多家关联供应商采购");
        }

        if (relatedSupplierPattern) {
            score += 25;
            reasons.add("供应商之间存在关联关系（相同联系电话/银行账号）");
        }

        score = Math.min(100, score + random.nextDouble() * 3);
        return new ModelResult("AssociationRules", Math.round(score * 100.0) / 100.0, reasons);
    }

    /**
     * 集成评分：加权融合三个模型的输出
     * XGBoost权重0.4, 孤立森林权重0.35, 关联规则权重0.25
     */
    public IntegratedResult integrate(Map<String, Object> features) {
        ModelResult xgb = evaluateXgBoost(features);
        ModelResult iforest = evaluateIsolationForest(features);
        ModelResult ar = evaluateAssociationRules(features);

        double fusedScore = xgb.score * 0.4 + iforest.score * 0.35 + ar.score * 0.25;

        IntegratedResult result = new IntegratedResult();
        result.finalScore = Math.round(fusedScore * 100.0) / 100.0;
        result.finalLevel = scoreToLevel(result.finalScore);
        result.xgBoost = xgb;
        result.isolationForest = iforest;
        result.associationRules = ar;
        result.modelScores = Map.of(
            "xgBoost", xgb.score,
            "isolationForest", iforest.score,
            "associationRules", ar.score
        );
        return result;
    }

    private String scoreToLevel(double score) {
        if (score >= 80) return "严重风险";
        if (score >= 60) return "高风险";
        if (score >= 30) return "中风险";
        return "低风险";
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

    public record ModelResult(String modelName, double score, List<String> reasons) {}

    public static class IntegratedResult {
        public double finalScore;
        public String finalLevel;
        public ModelResult xgBoost;
        public ModelResult isolationForest;
        public ModelResult associationRules;
        public Map<String, Double> modelScores;
    }
}
