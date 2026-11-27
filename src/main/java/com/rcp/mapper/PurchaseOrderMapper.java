package com.rcp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rcp.entity.PurchaseOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import java.util.Map;

@Mapper
public interface PurchaseOrderMapper extends BaseMapper<PurchaseOrder> {

    @Select("SELECT po.*, s.name as supplier_name, e.name as employee_name, d.name as dept_name, " +
            "rr.risk_score, rr.risk_level, rr.risk_tags " +
            "FROM purchase_order po " +
            "LEFT JOIN supplier s ON po.supplier_id = s.id " +
            "LEFT JOIN employee e ON po.employee_id = e.id " +
            "LEFT JOIN department d ON po.dept_id = d.id " +
            "LEFT JOIN risk_result rr ON po.id = rr.order_id " +
            "ORDER BY po.order_date DESC")
    List<Map<String, Object>> selectWithDetails();

    @Select("SELECT po.*, s.name as supplier_name, e.name as employee_name, d.name as dept_name, " +
            "rr.risk_score, rr.risk_level, rr.risk_tags, rr.rule_detail, rr.model_detail " +
            "FROM purchase_order po " +
            "LEFT JOIN supplier s ON po.supplier_id = s.id " +
            "LEFT JOIN employee e ON po.employee_id = e.id " +
            "LEFT JOIN department d ON po.dept_id = d.id " +
            "LEFT JOIN risk_result rr ON po.id = rr.order_id " +
            "WHERE po.id = #{orderId}")
    Map<String, Object> selectDetailById(Long orderId);
}
