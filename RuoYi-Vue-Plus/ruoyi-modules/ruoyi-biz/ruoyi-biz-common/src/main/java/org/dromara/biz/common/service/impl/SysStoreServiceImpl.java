package org.dromara.biz.common.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.common.entity.SysStore;
import org.dromara.biz.common.mapper.SysStoreMapper;
import org.dromara.biz.common.service.SysStoreService;
import org.springframework.stereotype.Service;

@Service
public class SysStoreServiceImpl extends ServiceImpl<SysStoreMapper, SysStore> implements SysStoreService {
}
