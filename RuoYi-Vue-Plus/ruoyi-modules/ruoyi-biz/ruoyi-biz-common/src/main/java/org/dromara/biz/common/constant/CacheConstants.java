package org.dromara.biz.common.constant;

/**
 * 缓存Key常量
 */
public interface CacheConstants {

    /** 缓存前缀 */
    String PREFIX = "pet:";

    /** 登录Token */
    String LOGIN_TOKEN = PREFIX + "login:token:";

    /** 用户信息 */
    String USER_INFO = PREFIX + "user:info:";

    /** 会员信息 */
    String MEMBER_INFO = PREFIX + "member:info:";

    /** 商品信息 */
    String PRODUCT_INFO = PREFIX + "product:info:";

    /** 库存信息 */
    String INVENTORY_INFO = PREFIX + "inventory:info:";

    /** 库存锁 */
    String INVENTORY_LOCK = PREFIX + "inventory:lock:";

    /** 分布式锁 */
    String LOCK_PREFIX = PREFIX + "lock:";

    /** 验证码 */
    String CAPTCHA = PREFIX + "captcha:";

    /** 短信验证码 */
    String SMS_CODE = PREFIX + "sms:code:";
}
