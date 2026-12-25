package org.dromara.biz.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 支付方式枚举
 */
@Getter
@AllArgsConstructor
public enum PayType {

    WECHAT(1, "微信支付"),
    ALIPAY(2, "支付宝"),
    CASH(3, "现金"),
    MEMBER_CARD(4, "会员卡"),
    OTHER(5, "其他"),
    QR_CODE(6, "收款码");

    private final Integer code;
    private final String desc;

    public static PayType getByCode(Integer code) {
        for (PayType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
