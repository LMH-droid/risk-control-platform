package com.rcp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("contract")
public class Contract {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String contractNo;

    private Long supplierId;

    private BigDecimal amount;

    private LocalDate signDate;

    private LocalDate expireDate;

    private String terms;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
