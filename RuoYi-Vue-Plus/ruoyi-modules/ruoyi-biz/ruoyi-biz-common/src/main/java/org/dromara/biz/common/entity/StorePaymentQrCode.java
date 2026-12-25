package org.dromara.biz.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.biz.common.base.BaseEntity;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("store_payment_qr_code")
public class StorePaymentQrCode extends BaseEntity {

    private Long configId;

    private Long storeId;

    private String qrName;

    private String qrCodeUrl;

    private Integer status;

    private Integer sortOrder;
}
