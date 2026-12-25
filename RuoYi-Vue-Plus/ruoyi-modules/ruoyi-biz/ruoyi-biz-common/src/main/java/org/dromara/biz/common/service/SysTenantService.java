package org.dromara.biz.common.service;

import org.dromara.biz.common.base.BaseService;
import org.dromara.biz.common.entity.SysTenant;

/**
 * 租户服务接口
 */
public interface SysTenantService extends BaseService<SysTenant> {

    /**
     * 根据编码获取租户
     */
    SysTenant getByCode(String tenantCode);

    /**
     * 检查租户状态
     */
    void checkTenantStatus(Long tenantId);
}
