package org.dromara.biz.common.base;

import com.baomidou.mybatisplus.spring.service.IService;

/**
 * 基础Service接口
 */
public interface BaseService<T> extends IService<T> {

    /**
     * 获取当前租户ID
     */
    default Long getCurrentTenantId() {
        return org.dromara.biz.common.config.TenantHandler.getTenantId();
    }
}
