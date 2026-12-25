package org.dromara.biz.order.vo;

import org.dromara.biz.order.entity.Order;
import org.dromara.biz.order.entity.OrderItem;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class OrderVO extends Order {

    private String memberName;
    private String memberPhone;
    private String memberNickname;
    private List<OrderItem> items;
}
