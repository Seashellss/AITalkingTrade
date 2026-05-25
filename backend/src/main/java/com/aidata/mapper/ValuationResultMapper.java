package com.aidata.mapper;

import com.aidata.entity.ValuationResult;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ValuationResultMapper extends BaseMapper<ValuationResult> {

    @Select("SELECT * FROM t_valuation_result WHERE conversation_id = #{conversationId}")
    ValuationResult selectByConversationId(@Param("conversationId") Long conversationId);

    @Select({
            "<script>",
            "SELECT * FROM t_valuation_result",
            "WHERE conversation_id IN",
            "<foreach collection='conversationIds' item='conversationId' open='(' separator=',' close=')'>",
            "#{conversationId}",
            "</foreach>",
            "</script>"
    })
    List<ValuationResult> selectByConversationIds(@Param("conversationIds") List<Long> conversationIds);
}
