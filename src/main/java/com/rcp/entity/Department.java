package com.rcp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("department")
public class Department {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Long parentId;

    private String manager;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
