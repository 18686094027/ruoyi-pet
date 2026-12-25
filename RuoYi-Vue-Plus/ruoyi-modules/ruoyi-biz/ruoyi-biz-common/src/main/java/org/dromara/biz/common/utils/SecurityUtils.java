package org.dromara.biz.common.utils;

import cn.dev33.satoken.stp.StpUtil;
import org.dromara.biz.common.constant.CacheConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;

@Slf4j
public class SecurityUtils {

    public static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";
    public static final String ROLE_HQ_ADMIN = "HQ_ADMIN";
    public static final String ROLE_STORE_ADMIN = "STORE_ADMIN";
    public static final String ROLE_STORE_MANAGER = "STORE_MANAGER";
    public static final String ROLE_EMPLOYEE = "EMPLOYEE";

    public static Long getUserId() {
        try {
            Object extra = StpUtil.getExtra("userId");
            if (extra instanceof Number) {
                return ((Number) extra).longValue();
            }
            if (extra != null) {
                return Long.parseLong(extra.toString());
            }
        } catch (Exception e) {
            log.debug("getUserId failed", e);
        }
        return null;
    }

    public static Long getTenantId() {
        Object user = getCurrentUserObj();
        return user != null ? invokeLong(user, "getTenantId") : null;
    }

    public static Long getStoreId() {
        Object user = getCurrentUserObj();
        return user != null ? invokeLong(user, "getStoreId") : null;
    }

    public static Long getRoleId() {
        Object user = getCurrentUserObj();
        return user != null ? invokeLong(user, "getRoleId") : null;
    }

    public static String getRoleCode() {
        Object user = getCurrentUserObj();
        if (user != null) {
            String code = invokeString(user, "getRoleCode");
            if (code != null && !code.isEmpty()) return code;
        }
        Long roleId = getRoleId();
        return roleId != null ? RoleCodeMapper.getRoleCode(roleId) : null;
    }

    public static Object getCurrentUserObj() {
        try {
            Long userId = getUserId();
            if (userId == null) {
                return null;
            }
            RedisTemplate<String, Object> redisTemplate = SpringContextHolder.getBean("redisTemplate", RedisTemplate.class);
            return redisTemplate.opsForValue().get(CacheConstants.USER_INFO + userId);
        } catch (Exception e) {
            log.warn("getCurrentUserObj failed", e);
            return null;
        }
    }

    public static boolean isSuperAdmin() {
        return ROLE_SUPER_ADMIN.equals(getRoleCode());
    }

    public static boolean isHqOrAbove() {
        String code = getRoleCode();
        return ROLE_SUPER_ADMIN.equals(code) || ROLE_HQ_ADMIN.equals(code);
    }

    public static boolean isStoreLevel() {
        String code = getRoleCode();
        return ROLE_STORE_MANAGER.equals(code) || ROLE_EMPLOYEE.equals(code);
    }

    private static Long invokeLong(Object obj, String method) {
        try {
            java.lang.reflect.Method m = obj.getClass().getMethod(method);
            Object val = m.invoke(obj);
            return val != null ? ((Number) val).longValue() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String invokeString(Object obj, String method) {
        try {
            java.lang.reflect.Method m = obj.getClass().getMethod(method);
            Object val = m.invoke(obj);
            return val != null ? val.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
