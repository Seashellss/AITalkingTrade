package com.aidata.mapper;

import com.aidata.entity.Listing;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ListingMapper extends BaseMapper<Listing> {

    @Select("SELECT * FROM t_listing WHERE conversation_id = #{conversationId} AND deleted = 0 LIMIT 1")
    Listing selectByConversationId(@Param("conversationId") Long conversationId);

    @Select("SELECT * FROM t_listing WHERE status = #{status} AND deleted = 0 ORDER BY published_at DESC, created_at DESC")
    List<Listing> selectByStatus(@Param("status") Integer status);

    @Select("SELECT * FROM t_listing WHERE seller_user_id = #{userId} AND deleted = 0 ORDER BY created_at DESC")
    List<Listing> selectBySellerUserId(@Param("userId") Long userId);
}
