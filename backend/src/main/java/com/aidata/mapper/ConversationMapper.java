package com.aidata.mapper;

import com.aidata.entity.Conversation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {

    @Select("SELECT * FROM t_conversation WHERE user_id = #{userId} AND deleted = 0 ORDER BY created_at DESC")
    List<Conversation> selectByUserId(@Param("userId") Long userId);
}
