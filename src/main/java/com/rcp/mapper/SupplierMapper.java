package com.rcp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rcp.entity.Supplier;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import java.util.Map;

@Mapper
public interface SupplierMapper extends BaseMapper<Supplier> {

    @Select("SELECT s.*, COUNT(po.id) as order_count, SUM(po.amount) as total_amount " +
            "FROM supplier s LEFT JOIN purchase_order po ON s.id = po.supplier_id " +
            "GROUP BY s.id ORDER BY total_amount DESC")
    List<Map<String, Object>> selectWithOrderStats();
}
