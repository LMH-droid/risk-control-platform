package com.rcp.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class DashboardDTO {
    private long totalOrders;
    private long riskOrders;
    private BigDecimal riskRate;
    private long pendingOrders;
    private List<Map<String, Object>> riskTrend;       // daily risk counts
    private List<Map<String, Object>> riskTypeDist;     // risk tag distribution
    private List<Map<String, Object>> topRiskSuppliers; // top 10 risky suppliers
    private List<Map<String, Object>> recentAlerts;     // latest high-risk orders
}
