package org.dromara.biz.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 商品实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product")
public class Product extends BaseEntity {

    /** 所属店铺(部门)ID */
    private Long storeId;

    /** 分类ID */
    private Long categoryId;

    /** 品牌ID */
    private Long brandId;

    /** 商品名称 */
    private String productName;

    /** 商品编码 */
    private String productCode;

    /** 条形码 */
    private String barcode;

    /** 类型 */
    private Integer productType;

    /** 主图 */
    private String mainImage;

    /** 商品图片 */
    private String images;

    /** 视频 */
    private String video;

    /** 商品简介 */
    private String description;

    /** 商品详情 */
    private String detail;

    /** 单位 */
    private String unit;

    /** 规格类型 */
    private Integer specType;

    /** 销售价 */
    private BigDecimal price;

    /** 会员价 */
    private BigDecimal memberPrice;

    /** 原价 */
    private BigDecimal originalPrice;

    /** 成本价 */
    private BigDecimal costPrice;

    /** 库存 */
    private Integer stock;

    /** 销量 */
    private Integer sales;

    /** 虚拟销量 */
    private Integer virtualSales;

    /** 库存预警值 */
    private Integer warningStock;

    /** 重量 */
    private BigDecimal weight;

    /** 排序 */
    private Integer sort;

    /** 状态 */
    private Integer status;

    /** 是否热销 */
    private Integer isHot;

    /** 是否新品 */
    private Integer isNew;

    /** 是否推荐 */
    private Integer isRecommend;

    @TableField(exist = false)
    private String storeName;

    @TableField(exist = false)
    private String categoryName;

    @TableField(exist = false)
    private String productTypeName;

    @TableField(exist = false)
    private String statusName;
}
