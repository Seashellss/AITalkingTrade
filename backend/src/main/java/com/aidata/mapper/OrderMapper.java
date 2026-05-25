package com.aidata.mapper;

import com.aidata.entity.Order;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("SELECT * FROM t_order WHERE payment_no = #{paymentNo} AND deleted = 0 LIMIT 1")
    Order selectByPaymentNo(@Param("paymentNo") String paymentNo);

    @Update("UPDATE t_order SET status = 2, updated_at = NOW() " +
            "WHERE status = 0 AND expires_at IS NOT NULL AND expires_at < NOW() AND deleted = 0")
    int markPendingExpired();
}
