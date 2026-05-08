package com.aidata.mapper;

import com.aidata.entity.ValuationResult;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ValuationResultMapper extends BaseMapper<ValuationResult> {

    @Select("SELECT * FROM valuation_result WHERE conversation_id = #{conversationId}")
    ValuationResult selectByConversationId(@Param("conversationId") Long conversationId);
}
