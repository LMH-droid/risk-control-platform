package com.rcp.service.stream;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rcp.entity.PurchaseOrder;
import com.rcp.entity.RiskResult;
import com.rcp.entity.Supplier;
import com.rcp.mapper.PurchaseOrderMapper;
import com.rcp.mapper.RiskResultMapper;
import com.rcp.mapper.SupplierMapper;
import com.rcp.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 实时流模拟服务 — 使用 Spring WebFlux SSE 推送模拟实时交易预警
 */
@Service
public class StreamService {

    private static final Logger log = LoggerFactory.getLogger(StreamService.class);

    private final PurchaseOrderMapper orderMapper;
    private final RiskResultMapper riskResultMapper;
    private final SupplierMapper supplierMapper;
    private final OrderService orderService;

    private final Random random = new Random(100);

    public StreamService(PurchaseOrderMapper orderMapper, RiskResultMapper riskResultMapper,
                         SupplierMapper supplierMapper, OrderService orderService) {
        this.orderMapper = orderMapper;
        this.riskResultMapper = riskResultMapper;
        this.supplierMapper = supplierMapper;
        this.orderService = orderService;
    }

    /**
     * 模拟实时交易流 — 每2-5秒生成一条模拟交易并评分，高风险交易推送预警
     */
    public Flux<Map<String, Object>> simulateStream() {
        return Flux.interval(Duration.ofSeconds(2))
            .map(seq -> generateAndEvaluate())
            .filter(Objects::nonNull);
    }

    private Map<String, Object> generateAndEvaluate() {
        try {
            // 选择一笔真实订单进行"实时"评估
            long totalOrders = orderMapper.selectCount(null);
            if (totalOrders == 0) return null;

            long randomId = 1 + random.nextLong(totalOrders);
            PurchaseOrder po = orderMapper.selectById(randomId);
            if (po == null) po = orderMapper.selectById(1L);
            if (po == null) return null;

            Supplier supplier = supplierMapper.selectById(po.getSupplierId());
            RiskResult rr = riskResultMapper.selectOne(
                new LambdaQueryWrapper<RiskResult>().eq(RiskResult::getOrderId, po.getId())
            );

            Map<String, Object> alert = new LinkedHashMap<>();
            alert.put("timestamp", LocalDateTime.now().toString());
            alert.put("orderId", po.getId());
            alert.put("orderNo", po.getOrderNo());
            alert.put("supplierName", supplier != null ? supplier.getName() : "未知");
            alert.put("amount", po.getAmount());
            alert.put("category", po.getCategory());

            if (rr != null && rr.getRiskScore().doubleValue() > 60) {
                alert.put("type", "HIGH_RISK");
                alert.put("riskScore", rr.getRiskScore());
                alert.put("riskLevel", rr.getRiskLevel());
                alert.put("tags", rr.getRiskTags());
                alert.put("message", "高风险交易预警: " + rr.getRiskTags());
            } else if (rr != null && rr.getRiskScore().doubleValue() > 30) {
                alert.put("type", "MEDIUM_RISK");
                alert.put("riskScore", rr.getRiskScore());
                alert.put("riskLevel", rr.getRiskLevel());
                alert.put("message", "中风险交易提醒");
            } else {
                alert.put("type", "NORMAL");
                alert.put("riskScore", rr != null ? rr.getRiskScore() : BigDecimal.ZERO);
                alert.put("riskLevel", "低风险");
                alert.put("message", "交易正常通过");
            }

            return alert;
        } catch (Exception e) {
            log.warn("Stream simulation error: {}", e.getMessage());
            return Map.of("timestamp", LocalDateTime.now().toString(), "type", "SYSTEM",
                "message", "系统心跳");
        }
    }
}
