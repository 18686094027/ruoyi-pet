package org.dromara.biz.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_store")
public class SysStore extends BaseEntity {

    private String storeCode;

    private String storeName;

    private String phone;

    private String manager;

    private String address;

    private String openTime;

    private String closeTime;

    private String description;

    private Integer isMain;

    private Integer status;
}
