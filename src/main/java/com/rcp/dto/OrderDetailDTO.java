package com.rcp.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
public class OrderDetailDTO {
    // Order info
    private Long orderId;
    private String orderNo;
    private String supplierName;
    private String employeeName;
    private String deptName;
    private BigDecimal amount;
    private LocalDate orderDate;
    private String status;

    // Risk info
    private BigDecimal riskScore;
    private String riskLevel;
    private List<String> riskTags;
    private Map<String, Object> ruleDetail;
    private Map<String, Object> modelDetail;

    // Related documents
    private List<Map<String, Object>> receivingNotes;
    private List<Map<String, Object>> invoices;
    private List<Map<String, Object>> payments;
    private Map<String, Object> contract;

    // Related orders (for graph/association display)
    private List<Map<String, Object>> relatedOrders;
}
