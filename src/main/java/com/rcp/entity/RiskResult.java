package com.rcp.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("risk_result")
public class RiskResult {

    @TableId
    private Long id;

    private Long orderId;

    private BigDecimal riskScore;

    private String riskLevel;

    private String riskTags;

    private String ruleDetail;

    private String modelDetail;

    private LocalDateTime evaluateTime;

    private LocalDateTime createTime;
}
