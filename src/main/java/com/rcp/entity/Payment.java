package com.rcp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("payment")
public class Payment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String paymentNo;
    private Long orderId;
    private Long invoiceId;
    private BigDecimal amount;
    private LocalDate payDate;
    private String payMethod;       // 银行转账/现金/承兑汇票
    private String approver;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
