package org.dromara.biz.common.utils;

import java.util.HashMap;
import java.util.Map;

public class RoleCodeMapper {

    private static final Map<Long, String> ID_TO_CODE = new HashMap<>();
    private static final Map<String, Long> CODE_TO_ID = new HashMap<>();

    static {
        register(1L, "SUPER_ADMIN");
        register(2L, "HQ_ADMIN");
        register(3L, "STORE_ADMIN");
        register(4L, "STORE_MANAGER");
        register(5L, "EMPLOYEE");
    }

    private static void register(Long id, String code) {
        ID_TO_CODE.put(id, code);
        CODE_TO_ID.put(code, id);
    }

    public static String getRoleCode(Long roleId) {
        return ID_TO_CODE.get(roleId);
    }

    public static Long getRoleId(String code) {
        return CODE_TO_ID.get(code);
    }
}
