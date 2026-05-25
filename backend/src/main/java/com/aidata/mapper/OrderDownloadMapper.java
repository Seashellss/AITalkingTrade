package com.aidata.mapper;

import com.aidata.entity.OrderDownload;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderDownloadMapper extends BaseMapper<OrderDownload> {

    @Select("SELECT COUNT(1) FROM t_order_download WHERE order_id = #{orderId}")
    Integer countByOrderId(@Param("orderId") Long orderId);
}
