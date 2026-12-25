package org.dromara.biz.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应状态码
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    // 成功
    SUCCESS(200, "操作成功"),

    // 客户端错误 4xx
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权"),
    FORBIDDEN(403, "禁止访问"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "方法不允许"),

    // 服务端错误 5xx
    INTERNAL_SERVER_ERROR(500, "服务器内部错误"),
    SERVICE_UNAVAILABLE(503, "服务不可用"),

    // 业务错误 1xxx
    PARAM_ERROR(1001, "参数错误"),
    DATA_NOT_EXIST(1002, "数据不存在"),
    DATA_ALREADY_EXIST(1003, "数据已存在"),
    DATA_STATUS_ERROR(1004, "数据状态异常"),

    // 用户相关 2xxx
    USER_NOT_EXIST(2001, "用户不存在"),
    USER_PASSWORD_ERROR(2002, "密码错误"),
    USER_ACCOUNT_DISABLED(2003, "账号已被禁用"),
    USER_PHONE_EXIST(2004, "手机号已被注册"),
    USER_LOGIN_EXPIRED(2005, "登录已过期"),

    // 会员相关 3xxx
    MEMBER_NOT_EXIST(3001, "会员不存在"),
    MEMBER_PHONE_EXIST(3002, "手机号已存在"),
    MEMBER_POINTS_NOT_ENOUGH(3003, "积分不足"),
    MEMBER_BALANCE_NOT_ENOUGH(3004, "余额不足"),
    MEMBER_CARD_EXPIRED(3005, "会员卡已过期"),

    // 商品相关 4xxx
    PRODUCT_NOT_EXIST(4001, "商品不存在"),
    PRODUCT_STOCK_NOT_ENOUGH(4002, "库存不足"),
    PRODUCT_OFF_SHELF(4003, "商品已下架"),
    SKU_NOT_EXIST(4004, "SKU不存在"),

    // 订单相关 5xxx
    ORDER_NOT_EXIST(5001, "订单不存在"),
    ORDER_STATUS_ERROR(5002, "订单状态异常"),
    ORDER_ALREADY_PAID(5003, "订单已支付"),
    ORDER_NOT_PAID(5004, "订单未支付"),

    // 支付相关 6xxx
    PAY_ERROR(6001, "支付失败"),
    PAY_TIMEOUT(6002, "支付超时"),

    // 库存相关 7xxx
    INVENTORY_NOT_ENOUGH(7001, "库存不足"),
    WAREHOUSE_NOT_EXIST(7002, "仓库不存在"),

    // 租户相关 8xxx
    TENANT_NOT_EXIST(8001, "租户不存在"),
    TENANT_DISABLED(8002, "租户已被禁用"),
    TENANT_EXPIRED(8003, "租户已过期");

    private final Integer code;
    private final String message;
}
