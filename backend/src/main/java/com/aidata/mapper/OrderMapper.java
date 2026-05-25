package com.aidata.mapper;

import com.aidata.entity.Order;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("SELECT * FROM t_order WHERE payment_no = #{paymentNo} AND deleted = 0 LIMIT 1")
    Order selectByPaymentNo(@Param("paymentNo") String paymentNo);
}
