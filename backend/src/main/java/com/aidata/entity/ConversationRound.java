package com.aidata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_conversation_round")
public class ConversationRound {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private Integer roundNo;
    private String role;
    private String content;
    private LocalDateTime createdAt;
}
