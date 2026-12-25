package org.dromara.biz.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_category")
public class ProductCategory extends BaseEntity {

    private Long parentId;

    private String categoryName;

    private String categoryIcon;

    private String categoryImage;

    private Integer categoryType;

    private Integer sort;

    private Integer status;
}
