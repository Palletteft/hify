package com.hify.modules.demo.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hify.modules.demo.dto.DemoItemCreateReq;
import com.hify.modules.demo.dto.DemoItemResp;
import com.hify.modules.demo.dto.DemoItemUpdateReq;

public interface DemoItemService {

    IPage<DemoItemResp> list(int page, int pageSize);

    DemoItemResp getById(Long id);

    DemoItemResp create(DemoItemCreateReq req);

    DemoItemResp update(Long id, DemoItemUpdateReq req);

    void delete(Long id);
}
