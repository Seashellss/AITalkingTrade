package com.aidata.mapper;

import com.aidata.entity.PurchaseIntent;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PurchaseIntentMapper extends BaseMapper<PurchaseIntent> {

    @Select("SELECT * FROM t_purchase_intent WHERE seller_user_id = #{userId} AND deleted = 0 ORDER BY created_at DESC")
    List<PurchaseIntent> selectBySellerUserId(@Param("userId") Long userId);
}
