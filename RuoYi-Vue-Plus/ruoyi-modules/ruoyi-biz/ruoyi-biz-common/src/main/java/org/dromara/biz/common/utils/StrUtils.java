package org.dromara.biz.common.utils;

import cn.hutool.core.util.StrUtil;

/**
 * 字符串工具类
 */
public class StrUtils extends StrUtil {

    /**
     * 判断是否为空或null
     */
    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * 判断是否不为空
     */
    public static boolean isNotBlank(String str) {
        return !isBlank(str);
    }
}
