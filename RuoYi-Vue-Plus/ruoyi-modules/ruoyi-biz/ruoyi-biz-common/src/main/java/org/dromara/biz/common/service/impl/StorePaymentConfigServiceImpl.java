package org.dromara.biz.common.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.common.entity.StorePaymentConfig;
import org.dromara.biz.common.mapper.StorePaymentConfigMapper;
import org.dromara.biz.common.service.StorePaymentConfigService;
import org.springframework.stereotype.Service;

@Service
public class StorePaymentConfigServiceImpl extends ServiceImpl<StorePaymentConfigMapper, StorePaymentConfig> implements StorePaymentConfigService {
}
