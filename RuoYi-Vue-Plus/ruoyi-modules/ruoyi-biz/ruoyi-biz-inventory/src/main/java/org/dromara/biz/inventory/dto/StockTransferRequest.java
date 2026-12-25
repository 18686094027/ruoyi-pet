package org.dromara.biz.inventory.dto;

import lombok.Data;
import org.dromara.biz.inventory.entity.StockTransferDetail;

import java.util.List;

@Data
public class StockTransferRequest {

    private String transferNo;

    private Long fromWarehouseId;

    private Long toWarehouseId;

    private Long fromStoreId;

    private Long toStoreId;

    private Integer status;

    private String remark;

    private List<StockTransferDetail> details;
}
