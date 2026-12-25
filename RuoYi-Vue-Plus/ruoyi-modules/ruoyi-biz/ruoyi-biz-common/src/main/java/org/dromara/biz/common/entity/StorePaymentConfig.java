package org.dromara.biz.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("store_payment_config")
public class StorePaymentConfig extends BaseEntity {

    private Long storeId;

    private Integer channel;

    private String mchId;

    private String appId;

    private String apiKeyEnc;

    private String subMchId;

    private String mchName;

    private Integer status;

    private Integer isDefault;

    private String qrCodeUrl;

    private String remark;
}
