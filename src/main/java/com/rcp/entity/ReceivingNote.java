package com.rcp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("receiving_note")
public class ReceivingNote {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String noteNo;
    private Long orderId;
    private LocalDate receiveDate;
    private BigDecimal quantity;
    private BigDecimal amount;
    private String checker;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
