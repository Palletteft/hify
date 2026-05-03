package com.hify.modules.demo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_demo_item")
public class DemoItem extends BaseEntity {

    private String name;

    private Integer status;
}
