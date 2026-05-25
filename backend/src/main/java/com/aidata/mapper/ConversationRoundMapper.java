package com.aidata.mapper;

import com.aidata.entity.ConversationRound;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ConversationRoundMapper extends BaseMapper<ConversationRound> {

    @Select("SELECT * FROM t_conversation_round WHERE conversation_id = #{conversationId} ORDER BY round_no ASC")
    List<ConversationRound> selectByConversationId(@Param("conversationId") Long conversationId);

    @Select("SELECT COUNT(1) FROM t_conversation_round WHERE conversation_id = #{conversationId}")
    Integer countByConversationId(@Param("conversationId") Long conversationId);
}
