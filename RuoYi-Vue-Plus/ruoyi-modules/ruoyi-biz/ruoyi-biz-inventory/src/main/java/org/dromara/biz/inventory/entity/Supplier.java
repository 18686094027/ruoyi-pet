package org.dromara.biz.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("supplier")
public class Supplier extends BaseEntity {

    private String supplierName;
    private String supplierCode;
    private String contact;
    private String phone;
    private String address;
    private String bankName;
    private String bankAccount;
    private String email;
    private String remark;
    private Integer status;
}
