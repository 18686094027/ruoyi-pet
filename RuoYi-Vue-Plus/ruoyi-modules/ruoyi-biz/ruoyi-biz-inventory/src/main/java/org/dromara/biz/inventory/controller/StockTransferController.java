package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.biz.inventory.dto.StockTransferRequest;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockIn;
import org.dromara.biz.inventory.entity.StockOut;
import org.dromara.biz.inventory.entity.StockTransfer;
import org.dromara.biz.inventory.entity.StockTransferDetail;
import org.dromara.biz.inventory.entity.Warehouse;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.mapper.StockInMapper;
import org.dromara.biz.inventory.mapper.StockOutMapper;
import org.dromara.biz.inventory.mapper.StockTransferDetailMapper;
import org.dromara.biz.inventory.mapper.StockTransferMapper;
import org.dromara.biz.inventory.mapper.WarehouseMapper;
import org.dromara.biz.inventory.support.StoreScope;
import org.dromara.biz.product.entity.Product;
import org.dromara.biz.product.service.ProductService;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "库存调拨")
@RestController
@RequestMapping("/stock-transfer")
@RequiredArgsConstructor
public class StockTransferController {

    private final StockTransferMapper transferMapper;
    private final StockTransferDetailMapper detailMapper;
    private final InventoryMapper inventoryMapper;
    private final WarehouseMapper warehouseMapper;
    private final StockInMapper stockInMapper;
    private final StockOutMapper stockOutMapper;
    private final ProductService productService;
    private final SysUserMapper userMapper;
    private final StoreScope storeScope;

    @Operation(summary = "调拨单分页查询")
    @SaCheckPermission("biz:stock-transfer:query")
    @GetMapping("/page")
    public R<PageResult<StockTransfer>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long fromWarehouseId,
            @RequestParam(required = false) Long toWarehouseId) {

        Page<StockTransfer> page = pageQuery.build();
        LambdaQueryWrapper<StockTransfer> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(StockTransfer::getTransferNo, keyword);
        if (status != null) wrapper.eq(StockTransfer::getStatus, status);
        if (fromWarehouseId != null) wrapper.eq(StockTransfer::getFromWarehouseId, fromWarehouseId);
        if (toWarehouseId != null) wrapper.eq(StockTransfer::getToWarehouseId, toWarehouseId);
        applyStoreScope(wrapper);
        wrapper.orderByDesc(StockTransfer::getCreatedAt);

        Page<StockTransfer> result = transferMapper.selectPage(page, wrapper);
        fillWarehouseName(result.getRecords());
        fillOperatorName(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "发起调拨")
    @SaCheckPermission("biz:stock-transfer:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<String> save(@RequestBody StockTransferRequest req) {
        if (req.getFromWarehouseId() == null) throw new BusinessException("请选择源仓库");
        if (req.getToWarehouseId() == null) throw new BusinessException("请选择目标仓库");
        if (Objects.equals(req.getFromWarehouseId(), req.getToWarehouseId())) {
            throw new BusinessException("源仓库与目标仓库不能相同");
        }
        if (req.getDetails() == null || req.getDetails().isEmpty()) {
            throw new BusinessException("请至少添加一个调拨商品");
        }

        Warehouse fromWarehouse = storeScope.requireOwnedWarehouse(req.getFromWarehouseId());
        Warehouse toWarehouse = storeScope.requireOwnedWarehouse(req.getToWarehouseId());

        StockTransfer transfer = new StockTransfer();
        transfer.setTransferNo(StringUtils.hasText(req.getTransferNo())
                ? req.getTransferNo() : "DB" + System.currentTimeMillis());
        transfer.setStatus(req.getStatus() != null ? req.getStatus() : 0);
        transfer.setFromWarehouseId(req.getFromWarehouseId());
        transfer.setToWarehouseId(req.getToWarehouseId());
        transfer.setFromWarehouseName(fromWarehouse.getWarehouseName());
        transfer.setToWarehouseName(toWarehouse.getWarehouseName());
        transfer.setFromStoreId(fromWarehouse.getStoreId());
        transfer.setToStoreId(toWarehouse.getStoreId());
        transfer.setRemark(req.getRemark());
        fillOperator(transfer);

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalItems = 0;
        for (StockTransferDetail d : req.getDetails()) {
            if (d.getProductId() == null) throw new BusinessException("调拨商品不能为空");
            if (d.getQuantity() == null || d.getQuantity() <= 0) throw new BusinessException("调拨数量必须大于0");
            Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getWarehouseId, req.getFromWarehouseId())
                    .eq(Inventory::getProductId, d.getProductId())
                    .eq(d.getSkuId() != null, Inventory::getSkuId, d.getSkuId())
                    .last("limit 1"));
            int available = inv != null && inv.getQuantity() != null ? inv.getQuantity() : 0;
            if (available < d.getQuantity()) {
                throw new BusinessException("源仓库库存不足：" + (StringUtils.hasText(d.getProductName())
                        ? d.getProductName() : "商品#" + d.getProductId())
                        + "，可用 " + available + " 件，需调拨 " + d.getQuantity() + " 件");
            }
            if (d.getCostPrice() == null && inv != null) d.setCostPrice(inv.getCostPrice());
            if (!StringUtils.hasText(d.getProductName())) {
                Product product = productService.getById(d.getProductId());
                if (product != null) d.setProductName(product.getProductName());
            }
            BigDecimal amount = d.getCostPrice() != null
                    ? d.getCostPrice().multiply(BigDecimal.valueOf(d.getQuantity()))
                    : BigDecimal.ZERO;
            d.setAmount(amount);
            totalAmount = totalAmount.add(amount);
            totalItems++;
        }
        transfer.setTotalItems(totalItems);
        transfer.setTotalAmount(totalAmount);
        transferMapper.insert(transfer);

        for (StockTransferDetail d : req.getDetails()) {
            d.setId(null);
            d.setTransferId(transfer.getId());
            detailMapper.insert(d);
        }
        return R.ok(transfer.getTransferNo());
    }

    @Operation(summary = "调拨明细列表")
    @SaCheckPermission("biz:stock-transfer:query")
    @GetMapping("/{id}/details")
    public R<List<StockTransferDetail>> details(@PathVariable Long id) {
        requireTransfer(id);
        List<StockTransferDetail> details = detailMapper.selectList(new LambdaQueryWrapper<StockTransferDetail>()
                .eq(StockTransferDetail::getTransferId, id));
        Set<Long> missingNameIds = details.stream()
                .filter(d -> !StringUtils.hasText(d.getProductName()) && d.getProductId() != null)
                .map(StockTransferDetail::getProductId)
                .collect(Collectors.toSet());
        if (!missingNameIds.isEmpty()) {
            Map<Long, String> names = loadProductNames(missingNameIds);
            details.forEach(d -> {
                if (!StringUtils.hasText(d.getProductName())) {
                    d.setProductName(names.get(d.getProductId()));
                }
            });
        }
        return R.ok(details);
    }

    @Operation(summary = "确认调拨(出库)")
    @SaCheckPermission("biz:stock-transfer:confirm")
    @PostMapping("/{id}/confirm-out")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> confirmOut(@PathVariable Long id) {
        StockTransfer transfer = requireTransfer(id);
        if (transfer.getStatus() == null || transfer.getStatus() != 0) throw new BusinessException("当前状态不能确认出库");
        if (transfer.getFromWarehouseId() == null) throw new BusinessException("调拨单未关联源仓库");

        List<StockTransferDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<StockTransferDetail>().eq(StockTransferDetail::getTransferId, id));
        if (details.isEmpty()) throw new BusinessException("调拨单暂无明细，无法出库");

        for (StockTransferDetail d : details) {
            if (d.getQuantity() == null || d.getQuantity() <= 0) throw new BusinessException("调拨数量异常，无法出库");
            Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getWarehouseId, transfer.getFromWarehouseId())
                    .eq(Inventory::getProductId, d.getProductId())
                    .eq(d.getSkuId() != null, Inventory::getSkuId, d.getSkuId())
                    .last("limit 1"));
            int available = inv != null && inv.getQuantity() != null ? inv.getQuantity() : 0;
            if (inv == null || available < d.getQuantity()) {
                throw new BusinessException("源仓库库存不足：" + (StringUtils.hasText(d.getProductName())
                        ? d.getProductName() : "商品#" + d.getProductId())
                        + "，可用 " + available + " 件，需出库 " + d.getQuantity() + " 件");
            }
            int affected = inventoryMapper.update(null, new LambdaUpdateWrapper<Inventory>()
                    .eq(Inventory::getId, inv.getId())
                    .ge(Inventory::getQuantity, d.getQuantity())
                    .setDecrBy(Inventory::getQuantity, d.getQuantity()));
            if (affected == 0) throw new BusinessException("出库失败，库存已被变更，请刷新后重试");
        }

        createStockOutRecords(transfer, details);

        transfer.setStatus(1);
        transfer.setTransferTime(LocalDateTime.now());
        transferMapper.updateById(transfer);
        return R.ok();
    }

    @Operation(summary = "确认收货(入库)")
    @SaCheckPermission("biz:stock-transfer:confirm")
    @PostMapping("/{id}/confirm-in")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> confirmIn(@PathVariable Long id) {
        StockTransfer transfer = requireTransfer(id);
        if (transfer.getStatus() == null || transfer.getStatus() != 1) throw new BusinessException("当前状态不能确认收货");
        if (transfer.getToWarehouseId() == null) throw new BusinessException("调拨单未关联目标仓库");

        List<StockTransferDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<StockTransferDetail>().eq(StockTransferDetail::getTransferId, id));
        if (details.isEmpty()) throw new BusinessException("调拨单暂无明细，无法入库");

        LocalDateTime now = LocalDateTime.now();
        for (StockTransferDetail d : details) {
            if (d.getQuantity() == null || d.getQuantity() <= 0) throw new BusinessException("调拨数量异常，无法入库");
            Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getWarehouseId, transfer.getToWarehouseId())
                    .eq(Inventory::getProductId, d.getProductId())
                    .eq(d.getSkuId() != null, Inventory::getSkuId, d.getSkuId())
                    .last("limit 1"));
            if (inv != null) {
                inventoryMapper.update(null, new LambdaUpdateWrapper<Inventory>()
                        .eq(Inventory::getId, inv.getId())
                        .setIncrBy(Inventory::getQuantity, d.getQuantity()));
            } else {
                Inventory created = new Inventory();
                created.setWarehouseId(transfer.getToWarehouseId());
                created.setProductId(d.getProductId());
                created.setSkuId(d.getSkuId());
                created.setQuantity(d.getQuantity());
                created.setWarningQty(10);
                created.setCostPrice(d.getCostPrice() != null ? d.getCostPrice() : BigDecimal.ZERO);
                inventoryMapper.insert(created);
            }
            d.setReceiveTime(now);
            detailMapper.updateById(d);
        }

        createStockInRecords(transfer, details);

        transfer.setStatus(2);
        transfer.setReceiveTime(now);
        transferMapper.updateById(transfer);
        return R.ok();
    }

    @Operation(summary = "取消调拨")
    @SaCheckPermission("biz:stock-transfer:cancel")
    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        StockTransfer transfer = requireTransfer(id);
        if (transfer.getStatus() == null || transfer.getStatus() != 0) throw new BusinessException("仅待出库的调拨单可取消");
        transfer.setStatus(3);
        transferMapper.updateById(transfer);
        return R.ok();
    }

    @Operation(summary = "删除调拨单")
    @SaCheckPermission("biz:stock-transfer:remove")
    @DeleteMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@PathVariable Long id) {
        StockTransfer transfer = requireTransfer(id);
        if (transfer.getStatus() != null && transfer.getStatus() != 3 && transfer.getStatus() != 0) {
            throw new BusinessException("已出库或已完成的调拨单不可删除");
        }
        transferMapper.deleteById(id);
        detailMapper.delete(new LambdaQueryWrapper<StockTransferDetail>().eq(StockTransferDetail::getTransferId, id));
        return R.ok();
    }

    private void createStockOutRecords(StockTransfer transfer, List<StockTransferDetail> details) {
        Map<Long, String> names = resolveMissingNames(details);
        String remark = buildTransferRemark(transfer);
        for (int i = 0; i < details.size(); i++) {
            StockTransferDetail d = details.get(i);
            StockOut out = new StockOut();
            out.setOrderNo(buildOrderNo("CK", transfer.getTransferNo(), details.size(), i));
            out.setWarehouseId(transfer.getFromWarehouseId());
            out.setProductId(d.getProductId());
            out.setProductName(StringUtils.hasText(d.getProductName()) ? d.getProductName() : names.get(d.getProductId()));
            out.setSkuId(d.getSkuId());
            out.setQuantity(d.getQuantity());
            out.setUnitPrice(d.getCostPrice());
            out.setTotalAmount(d.getAmount());
            out.setOutType(2);
            out.setRelationType("transfer");
            out.setRelationId(transfer.getId());
            out.setOperatorId(transfer.getOperatorId());
            out.setOperatorName(transfer.getOperatorName());
            out.setStatus(1);
            out.setRemark(remark);
            stockOutMapper.insert(out);
        }
    }

    private void createStockInRecords(StockTransfer transfer, List<StockTransferDetail> details) {
        Map<Long, String> names = resolveMissingNames(details);
        String remark = buildTransferRemark(transfer);
        for (int i = 0; i < details.size(); i++) {
            StockTransferDetail d = details.get(i);
            StockIn in = new StockIn();
            in.setOrderNo(buildOrderNo("RK", transfer.getTransferNo(), details.size(), i));
            in.setWarehouseId(transfer.getToWarehouseId());
            in.setProductId(d.getProductId());
            in.setProductName(StringUtils.hasText(d.getProductName()) ? d.getProductName() : names.get(d.getProductId()));
            in.setSkuId(d.getSkuId());
            in.setQuantity(d.getQuantity());
            in.setUnitPrice(d.getCostPrice());
            in.setTotalAmount(d.getAmount());
            in.setInType(2);
            in.setRelationType("transfer");
            in.setRelationId(transfer.getId());
            in.setOperatorId(transfer.getOperatorId());
            in.setOperatorName(transfer.getOperatorName());
            in.setStatus(1);
            in.setRemark(remark);
            stockInMapper.insert(in);
        }
    }

    private String buildOrderNo(String prefix, String transferNo, int total, int index) {
        String base = prefix + (StringUtils.hasText(transferNo) ? transferNo : String.valueOf(System.currentTimeMillis()));
        return total > 1 ? base + "-" + (index + 1) : base;
    }

    private String buildTransferRemark(StockTransfer transfer) {
        String from = StringUtils.hasText(transfer.getFromWarehouseName())
                ? transfer.getFromWarehouseName() : "源仓库";
        String to = StringUtils.hasText(transfer.getToWarehouseName())
                ? transfer.getToWarehouseName() : "目标仓库";
        return "仓库调拨：" + from + " → " + to + "（调拨单 " + transfer.getTransferNo() + "）";
    }

    private Map<Long, String> resolveMissingNames(List<StockTransferDetail> details) {
        Set<Long> missingIds = details.stream()
                .filter(d -> !StringUtils.hasText(d.getProductName()) && d.getProductId() != null)
                .map(StockTransferDetail::getProductId)
                .collect(Collectors.toSet());
        return missingIds.isEmpty() ? Collections.emptyMap() : loadProductNames(missingIds);
    }

    private void applyStoreScope(LambdaQueryWrapper<StockTransfer> wrapper) {
        List<Long> deptIds = storeScope.visibleDeptIds();
        if (deptIds == null) return;
        if (deptIds.isEmpty()) {
            wrapper.apply("1 = 0");
            return;
        }
        wrapper.and(w -> w.in(StockTransfer::getFromStoreId, deptIds)
                .or().in(StockTransfer::getToStoreId, deptIds));
    }

    private StockTransfer requireTransfer(Long id) {
        StockTransfer transfer = transferMapper.selectById(id);
        if (transfer == null) throw new BusinessException("调拨单不存在");
        if (!storeScope.coversDept(transfer.getFromStoreId()) && !storeScope.coversDept(transfer.getToStoreId())) {
            throw new BusinessException("该调拨单不属于当前部门管辖范围，无权操作");
        }
        return transfer;
    }

    private void fillOperator(StockTransfer transfer) {
        Long userId = SecurityUtils.getUserId();
        transfer.setOperatorId(userId);
        String operatorName = null;
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();
            }
        }
        transfer.setOperatorName(operatorName != null ? operatorName : "系统");
    }

    private void fillWarehouseName(List<StockTransfer> records) {
        if (records == null || records.isEmpty()) return;
        Set<Long> warehouseIds = records.stream()
                .flatMap(r -> java.util.stream.Stream.of(r.getFromWarehouseId(), r.getToWarehouseId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (warehouseIds.isEmpty()) return;
        Map<Long, String> nameMap = warehouseMapper.selectList(new LambdaQueryWrapper<Warehouse>()
                        .in(Warehouse::getId, warehouseIds))
                .stream()
                .collect(Collectors.toMap(Warehouse::getId,
                        w -> StringUtils.hasText(w.getWarehouseName()) ? w.getWarehouseName() : "未知仓库",
                        (a, b) -> a));
        records.forEach(r -> {
            if (!StringUtils.hasText(r.getFromWarehouseName())) {
                r.setFromWarehouseName(nameMap.getOrDefault(r.getFromWarehouseId(), "未知仓库"));
            }
            if (!StringUtils.hasText(r.getToWarehouseName())) {
                r.setToWarehouseName(nameMap.getOrDefault(r.getToWarehouseId(), "未知仓库"));
            }
        });
    }

    private void fillOperatorName(List<StockTransfer> records) {
        if (records == null || records.isEmpty()) return;
        Set<Long> userIds = records.stream()
                .filter(r -> !StringUtils.hasText(r.getOperatorName()) && r.getOperatorId() != null)
                .map(StockTransfer::getOperatorId)
                .collect(Collectors.toSet());
        Map<Long, String> nameMap = Collections.emptyMap();
        if (!userIds.isEmpty()) {
            nameMap = userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(SysUser::getUserId,
                            u -> StringUtils.hasText(u.getNickName()) ? u.getNickName() : u.getUserName(),
                            (a, b) -> a));
        }
        Map<Long, String> finalNameMap = nameMap;
        records.forEach(r -> {
            if (!StringUtils.hasText(r.getOperatorName())) {
                r.setOperatorName(r.getOperatorId() == null
                        ? "系统" : finalNameMap.getOrDefault(r.getOperatorId(), "系统"));
            }
        });
    }

    private Map<Long, String> loadProductNames(Set<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) return Collections.emptyMap();
        return productService.listByIds(productIds).stream()
                .filter(p -> p.getId() != null)
                .collect(Collectors.toMap(Product::getId,
                        p -> StringUtils.hasText(p.getProductName()) ? p.getProductName() : "未知商品",
                        (a, b) -> a));
    }
}
