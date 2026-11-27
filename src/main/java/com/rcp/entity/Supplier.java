package com.rcp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("supplier")
public class Supplier {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String category;        // 供应商类别：原材料、办公用品、设备等
    private String creditLevel;     // 信用等级：A/B/C/D
    private LocalDate registerDate; // 注册日期
    private String address;
    private String contactPerson;
    private String contactPhone;
    private String bankAccount;
    private Integer status;         // 0-正常 1-黑名单 2-观察中

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
