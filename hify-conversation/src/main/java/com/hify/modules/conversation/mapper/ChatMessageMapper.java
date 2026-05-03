package com.hify.modules.conversation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hify.modules.conversation.entity.ChatMessagePo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ChatMessageMapper extends BaseMapper<ChatMessagePo> {

    @Select("SELECT * FROM t_chat_message " +
            "WHERE session_id = #{sessionId} AND deleted = 0 " +
            "ORDER BY message_index DESC LIMIT #{limit}")
    List<ChatMessagePo> selectHistory(@Param("sessionId") Long sessionId, @Param("limit") int limit);
}
