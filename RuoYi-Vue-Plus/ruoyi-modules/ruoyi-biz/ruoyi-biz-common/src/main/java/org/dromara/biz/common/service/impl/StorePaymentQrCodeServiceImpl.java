package org.dromara.biz.common.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.common.entity.StorePaymentQrCode;
import org.dromara.biz.common.mapper.StorePaymentQrCodeMapper;
import org.dromara.biz.common.service.StorePaymentQrCodeService;
import org.springframework.stereotype.Service;

@Service
public class StorePaymentQrCodeServiceImpl extends ServiceImpl<StorePaymentQrCodeMapper, StorePaymentQrCode> implements StorePaymentQrCodeService {
}
