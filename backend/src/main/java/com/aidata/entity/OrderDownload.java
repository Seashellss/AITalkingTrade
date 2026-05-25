package com.aidata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_order_download")
public class OrderDownload {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long buyerUserId;
    private LocalDateTime downloadedAt;
    private String ip;
    private String userAgent;
}
