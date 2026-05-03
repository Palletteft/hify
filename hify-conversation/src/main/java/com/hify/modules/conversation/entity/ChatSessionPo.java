package com.hify.modules.conversation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_chat_session")
public class ChatSessionPo extends BaseEntity {

    private String title;

    @TableField("agent_id")
    private Long agentId;

    @TableField("knowledge_id")
    private Long knowledgeId;

    @TableField("workflow_id")
    private Long workflowId;

    @TableField("user_id")
    private String userId;

    private String status;

    @TableField("last_message_at")
    private LocalDateTime lastMessageAt;
}
