package org.dromara.biz.common.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 租户实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_tenant")
public class SysTenant extends BaseEntity {

    /** 租户编码 */
    private String tenantCode;

    /** 租户名称 */
    private String tenantName;

    /** 上级租户ID */
    private Long parentId;

    /** 类型:1-总部 2-门店 */
    private Integer tenantType;

    /** Logo */
    private String logo;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactPhone;

    /** 省 */
    private String province;

    /** 市 */
    private String city;

    /** 区 */
    private String district;

    /** 详细地址 */
    private String address;

    /** 经度 */
    private BigDecimal longitude;

    /** 纬度 */
    private BigDecimal latitude;

    /** 营业时间 */
    private String businessHours;

    /** 简介 */
    private String description;

    /** 状态 */
    private Integer status;

    /** 营业状态:1-营业中 2-筹备中 3-已关闭 */
    private Integer openStatus;

    /** 开业时间 */
    private LocalDateTime openTime;

    /** 闭店时间 */
    private LocalDateTime closeTime;

    /** 到期时间 */
    private LocalDateTime expireTime;

    /** 创建人 */
    private Long createdBy;
}
