package org.dromara.biz.common.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.ResultCode;
import org.dromara.biz.common.entity.SysTenant;
import org.dromara.biz.common.mapper.SysTenantMapper;
import org.dromara.biz.common.service.SysTenantService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 租户服务实现
 */
@Slf4j
@Service
public class SysTenantServiceImpl extends ServiceImpl<SysTenantMapper, SysTenant> implements SysTenantService {

    @Override
    public SysTenant getByCode(String tenantCode) {
        return getOne(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getTenantCode, tenantCode));
    }

    @Override
    public void checkTenantStatus(Long tenantId) {
        SysTenant tenant = getById(tenantId);
        if (tenant == null) {
            throw new BusinessException(ResultCode.TENANT_NOT_EXIST);
        }
        if (tenant.getStatus() != 1) {
            throw new BusinessException(ResultCode.TENANT_DISABLED);
        }
        if (tenant.getExpireTime() != null && tenant.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.TENANT_EXPIRED);
        }
    }
}
