package com.hify.modules.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.common.util.PageHelper;
import com.hify.modules.demo.dto.DemoItemCreateReq;
import com.hify.modules.demo.dto.DemoItemResp;
import com.hify.modules.demo.dto.DemoItemUpdateReq;
import com.hify.modules.demo.entity.DemoItem;
import com.hify.modules.demo.mapper.DemoItemMapper;
import com.hify.modules.demo.service.DemoItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DemoItemServiceImpl implements DemoItemService {

    private final DemoItemMapper demoItemMapper;

    @Override
    public IPage<DemoItemResp> list(int page, int pageSize) {
        return demoItemMapper.selectPage(
                PageHelper.toPage(page, pageSize),
                new LambdaQueryWrapper<DemoItem>().orderByDesc(DemoItem::getCreatedAt)
        ).convert(this::toResp);
    }

    @Override
    public DemoItemResp getById(Long id) {
        DemoItem item = demoItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "DemoItem 不存在");
        }
        return toResp(item);
    }

    @Override
    public DemoItemResp create(DemoItemCreateReq req) {
        DemoItem item = new DemoItem();
        BeanUtils.copyProperties(req, item);
        demoItemMapper.insert(item);
        return toResp(item);
    }

    @Override
    public DemoItemResp update(Long id, DemoItemUpdateReq req) {
        DemoItem item = demoItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "DemoItem 不存在");
        }
        BeanUtils.copyProperties(req, item);
        demoItemMapper.updateById(item);
        return toResp(item);
    }

    @Override
    public void delete(Long id) {
        DemoItem item = demoItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "DemoItem 不存在");
        }
        demoItemMapper.deleteById(id);
    }

    private DemoItemResp toResp(DemoItem item) {
        DemoItemResp resp = new DemoItemResp();
        BeanUtils.copyProperties(item, resp);
        return resp;
    }
}
