package org.dromara.biz.common.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.dromara.biz.common.utils.SecurityUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
public class StoreContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        try {
            Long storeId = SecurityUtils.getStoreId();
            if (storeId != null) {
                StoreHandler.setStoreId(storeId);
            }
            Long tenantId = SecurityUtils.getTenantId();
            if (tenantId != null) {
                TenantHandler.setTenantId(tenantId);
            }
        } catch (Exception e) {
            log.warn("StoreContextInterceptor preHandle failed", e);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        StoreHandler.clear();
        TenantHandler.clear();
    }
}
