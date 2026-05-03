package com.hify.modules.conversation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_chat_message")
public class ChatMessagePo extends BaseEntity {

    @TableField("session_id")
    private Long sessionId;

    private String role;

    private String content;

    @TableField("message_index")
    private Integer messageIndex;

    @TableField("token_count")
    private Integer tokenCount;

    @TableField("metadata_json")
    private String metadataJson;
}
