package com.rcp.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class EfficiencyDTO {
    private BigDecimal avgPaymentCycle;        // average days from invoice to payment
    private BigDecimal optimizedCycle;         // GA optimized cycle
    private BigDecimal cashDiscountRate;       // current cash discount capture rate
    private BigDecimal optimizedDiscountRate;  // optimized rate
    private BigDecimal potentialSavings;       // potential savings amount
    private List<Map<String, Object>> bottleneckAnalysis; // process bottleneck data
    private List<Map<String, Object>> optimizationPlan;   // GA suggested payment plan
}
