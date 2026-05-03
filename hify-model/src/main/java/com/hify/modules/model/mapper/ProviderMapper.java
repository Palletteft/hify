package com.hify.modules.model.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hify.modules.model.entity.ProviderPo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ProviderMapper extends BaseMapper<ProviderPo> {

    @Select("SELECT a.name FROM t_agent a " +
            "JOIN t_model_config m ON a.model_id = m.id " +
            "WHERE m.provider_id = #{providerId} AND a.deleted = 0 AND m.deleted = 0")
    List<String> findDependentAgentNames(@Param("providerId") Long providerId);
}
