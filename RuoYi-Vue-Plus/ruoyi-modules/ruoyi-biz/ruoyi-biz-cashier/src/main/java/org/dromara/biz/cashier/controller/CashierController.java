package org.dromara.biz.cashier.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockRecord;
import org.dromara.biz.inventory.entity.Warehouse;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.mapper.StockRecordMapper;
import org.dromara.biz.inventory.mapper.WarehouseMapper;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.cashier.entity.CashierOrder;
import org.dromara.biz.cashier.entity.CashierOrderItem;
import org.dromara.biz.cashier.mapper.CashierOrderItemMapper;
import org.dromara.biz.cashier.mapper.CashierOrderMapper;
import org.dromara.biz.common.entity.SysStore;
import org.dromara.biz.common.entity.StorePaymentConfig;
import org.dromara.biz.common.entity.StorePaymentQrCode;
import org.dromara.biz.common.enums.PayType;
import org.dromara.biz.common.mapper.SysStoreMapper;
import org.dromara.biz.common.service.StorePaymentConfigService;
import org.dromara.biz.common.service.StorePaymentQrCodeService;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.biz.live.entity.LivePet;
import org.dromara.biz.live.entity.LiveSaleOrder;
import org.dromara.biz.live.mapper.LivePetMapper;
import org.dromara.biz.live.mapper.LiveSaleOrderMapper;
import org.dromara.biz.member.entity.Member;
import org.dromara.biz.member.entity.MemberStoreAccount;
import org.dromara.biz.member.service.MemberService;
import org.dromara.biz.order.entity.Order;
import org.dromara.biz.order.entity.OrderItem;
import org.dromara.biz.order.mapper.OrderItemMapper;
import org.dromara.biz.order.service.OrderService;
import org.dromara.biz.product.entity.Product;
import org.dromara.biz.product.entity.ProductCategory;
import org.dromara.biz.product.mapper.ProductCategoryMapper;
import org.dromara.biz.product.service.ProductService;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "收银台接口")
@RestController
@RequestMapping("/cashier")
@RequiredArgsConstructor
public class CashierController {

    private final MemberService memberService;
    private final ProductService productService;
    private final CashierOrderMapper orderMapper;
    private final CashierOrderItemMapper itemMapper;
    private final OrderService orderService;
    private final OrderItemMapper orderItemMapper;
    private final LivePetMapper livePetMapper;
    private final LiveSaleOrderMapper liveSaleOrderMapper;
    private final SysUserMapper userMapper;
    private final DeptStoreScope deptStoreScope;
    private final ProductCategoryMapper categoryMapper;
    private final SysStoreMapper storeMapper;
    private final StorePaymentConfigService storePaymentConfigService;
    private final StorePaymentQrCodeService storePaymentQrCodeService;
    private final InventoryMapper inventoryMapper;
    private final StockRecordMapper stockRecordMapper;
    private final WarehouseMapper warehouseMapper;

    private static final Map<Integer, String> PRODUCT_TYPE_NAMES = Map.of(1, "实物商品", 2, "服务商品", 3, "虚拟商品", 4, "套餐");

    /** 收银台项目类型: 1-商品 2-服务 5-活体 */
    private static final int ITEM_TYPE_LIVE = 5;

    /** 收银类型: 4-活体销售 */
    private static final int ORDER_TYPE_LIVE = 4;

    /** 支付方式: 4-会员卡 */
    private static final int PAY_TYPE_MEMBER_CARD = 4;

    @Operation(summary = "会员搜索")
    @SaCheckPermission("biz:cashier:query")
    @GetMapping("/member/search")
    public R<PageResult<Member>> searchMember(
            @RequestParam(required = false) String keyword,
            PageQuery pageQuery) {
        LambdaQueryWrapper<Member> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Member::getNickname, keyword).or().like(Member::getPhone, keyword).or().like(Member::getRealName, keyword));
        }
        List<Long> storeIds = deptStoreScope.visibleStoreIds();
        if (storeIds != null) {
            if (storeIds.isEmpty()) {
                return R.ok(PageResult.of(List.of(), 0L, 1L, pageQuery.getPageSize().longValue()));
            }
            String inClause = storeIds.stream().map(String::valueOf).collect(Collectors.joining(","));
            wrapper.inSql(Member::getId,
                "SELECT a.member_id FROM member_store_account a WHERE a.store_id IN (" + inClause + ")");
        }
        wrapper.orderByDesc(Member::getCreatedAt);
        Page<Member> result = memberService.page(pageQuery.build(), wrapper);

        List<Long> memberIds = result.getRecords().stream().map(Member::getId).collect(Collectors.toList());
        if (!memberIds.isEmpty()) {
            Long currentStore = deptStoreScope.resolveStoreId(null);
            List<MemberStoreAccount> accounts = memberService.listStoreAccountsByMemberIds(memberIds, currentStore);
            Map<Long, MemberStoreAccount> accountMap = accounts.stream()
                    .collect(Collectors.toMap(MemberStoreAccount::getMemberId, a -> a, (a, b) -> a));
            for (Member m : result.getRecords()) {
                MemberStoreAccount acc = accountMap.get(m.getId());
                m.setBalance(acc != null && acc.getBalance() != null ? acc.getBalance() : BigDecimal.ZERO);
            }
        }
        result.getRecords().forEach(this::desensitize);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "商品列表(商品/服务)")
    @SaCheckPermission("biz:cashier:query")
    @GetMapping("/product/list")
    public R<PageResult<Product>> productList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer productType,
            PageQuery pageQuery) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(Product::getProductName, keyword);
        if (productType != null) wrapper.eq(Product::getProductType, productType);
        wrapper.eq(Product::getStatus, 1);
        deptStoreScope.applyScope(wrapper, Product::getStoreId);
        wrapper.orderByDesc(Product::getCreatedAt);
        Page<Product> result = productService.page(pageQuery.build(), wrapper);
        fillProductDisplayNames(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "活体列表(在库可售)")
    @SaCheckPermission("biz:cashier:query")
    @GetMapping("/live/list")
    public R<List<LivePet>> liveList(@RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<LivePet> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(LivePet::getPetNo, keyword)
                    .or().like(LivePet::getPetName, keyword)
                    .or().like(LivePet::getBreed, keyword));
        }
        wrapper.eq(LivePet::getStockStatus, 1);
        deptStoreScope.applyScope(wrapper, LivePet::getStoreId);
        wrapper.orderByDesc(LivePet::getCreatedAt);
        return R.ok(livePetMapper.selectList(wrapper));
    }

    @Operation(summary = "挂单列表")
    @SaCheckPermission("biz:cashier:query")
    @GetMapping("/hang/list")
    public R<List<Map<String, Object>>> hangList() {
        LambdaQueryWrapper<CashierOrder> hangWrapper = new LambdaQueryWrapper<CashierOrder>()
                .eq(CashierOrder::getStatus, -1);
        deptStoreScope.applyScope(hangWrapper, CashierOrder::getStoreId);
        hangWrapper.orderByDesc(CashierOrder::getCreatedAt);
        List<CashierOrder> hangs = orderMapper.selectList(hangWrapper);
        List<Long> orderIds = hangs.stream().map(CashierOrder::getId).collect(Collectors.toList());
        List<CashierOrderItem> items = orderIds.isEmpty() ? List.of() : itemMapper.selectList(new LambdaQueryWrapper<CashierOrderItem>()
                .in(CashierOrderItem::getCashierId, orderIds));
        Map<Long, List<CashierOrderItem>> itemMap = items.stream()
                .collect(Collectors.groupingBy(CashierOrderItem::getCashierId));
        List<Long> memberIds = hangs.stream().map(CashierOrder::getMemberId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, Member> memberMap = memberIds.isEmpty() ? new HashMap<>() : memberService.listByIds(memberIds).stream()
                .collect(Collectors.toMap(Member::getId, m -> { desensitize(m); return m; }, (a, b) -> a));
        List<Map<String, Object>> result = hangs.stream().map(o -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", o.getId());
            m.put("orderNo", o.getOrderNo());
            m.put("memberId", o.getMemberId());
            Member member = memberMap.get(o.getMemberId());
            m.put("memberName", member != null ? (member.getNickname() != null ? member.getNickname() : member.getRealName()) : null);
            m.put("memberPhone", member != null ? member.getPhone() : null);
            m.put("orderType", o.getOrderType());
            m.put("totalAmount", o.getTotalAmount());
            m.put("createdAt", o.getCreatedAt());
            List<CashierOrderItem> its = itemMap.getOrDefault(o.getId(), List.of());
            m.put("items", its);
            m.put("itemCount", its.stream().mapToInt(it -> it.getQuantity() == null ? 0 : it.getQuantity()).sum());
            return m;
        }).collect(Collectors.toList());
        return R.ok(result);
    }

    @Operation(summary = "保存挂单")
    @SaCheckPermission("biz:cashier:add")
    @PostMapping("/hang")
    @Transactional(rollbackFor = Exception.class)
    public R<Long> saveHang(@RequestBody HangRequest req) {
        CashierOrder order = new CashierOrder();
        order.setOrderNo("GD" + System.currentTimeMillis());
        order.setMemberId(req.memberId);
        order.setStoreId(deptStoreScope.resolveStoreId(null));
        order.setOrderType(req.orderType != null ? req.orderType : 1);
        order.setTotalAmount(req.totalAmount != null ? req.totalAmount : BigDecimal.ZERO);
        order.setPayAmount(req.totalAmount != null ? req.totalAmount : BigDecimal.ZERO);
        order.setStatus(-1);
        order.setRemark(req.remark);
        orderMapper.insert(order);
        if (req.items != null && !req.items.isEmpty()) {
            for (HangItem it : req.items) {
                CashierOrderItem item = new CashierOrderItem();
                item.setCashierId(order.getId());
                item.setItemType(it.type != null ? it.type : 1);
                item.setProductId(it.id);
                item.setItemName(it.name);
                item.setPrice(BigDecimal.valueOf(it.price != null ? it.price : 0));
                item.setQuantity(it.quantity != null ? it.quantity : 1);
                item.setTotalAmount(BigDecimal.valueOf((it.price != null ? it.price : 0) * (it.quantity != null ? it.quantity : 1)));
                itemMapper.insert(item);
            }
        }
        return R.ok(order.getId());
    }

    @Operation(summary = "删除挂单")
    @SaCheckPermission("biz:cashier:remove")
    @DeleteMapping("/hang/{id}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> deleteHang(@PathVariable Long id) {
        CashierOrder exists = orderMapper.selectById(id);
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该挂单");
        orderMapper.deleteById(id);
        itemMapper.delete(new LambdaQueryWrapper<CashierOrderItem>().eq(CashierOrderItem::getCashierId, id));
        return R.ok();
    }

    @Operation(summary = "解挂详情")
    @SaCheckPermission("biz:cashier:query")
    @GetMapping("/hang/{id}")
    public R<Map<String, Object>> getHang(@PathVariable Long id) {
        CashierOrder o = orderMapper.selectById(id);
        if (o == null) return R.ok(null);
        deptStoreScope.requireCovered(o.getStoreId(), "该挂单");
        List<CashierOrderItem> items = itemMapper.selectList(new LambdaQueryWrapper<CashierOrderItem>()
                .eq(CashierOrderItem::getCashierId, id));
        Map<String, Object> m = new HashMap<>();
        m.put("order", o);
        m.put("items", items);
        Member hangMember = o.getMemberId() != null ? memberService.getById(o.getMemberId()) : null;
        desensitize(hangMember);
        if (hangMember != null) m.put("member", hangMember);
        return R.ok(m);
    }

    @Operation(summary = "收银下单(支付成功)")
    @SaCheckPermission("biz:cashier:checkout")
    @PostMapping("/checkout")
    @Transactional(rollbackFor = Exception.class)
    public R<String> checkout(@RequestBody CheckoutRequest req) {
        CashierOrder order;
        List<HangItem> items = req.items;
        boolean fromHang = req.hangId != null;

        if (fromHang) {
            order = orderMapper.selectById(req.hangId);
            if (order == null) throw new org.dromara.biz.common.exception.BusinessException("挂单不存在");
            deptStoreScope.requireOwned(order.getStoreId(), "该挂单");
            if (order.getStatus() == null || order.getStatus() != -1) {
                throw new org.dromara.biz.common.exception.BusinessException("该挂单已结算或已删除,不能重复结算");
            }
            order.setStatus(1);
            order.setPayType(req.payType);
            String payMchId = resolvePayMchId(req.payType, order.getStoreId());
            order.setPayMchId(payMchId);
            order.setPayAmount(req.payAmount != null ? req.payAmount : order.getTotalAmount());
            order.setChangeAmount(req.changeAmount != null ? req.changeAmount : BigDecimal.ZERO);
            if (req.memberId != null) {
                order.setMemberId(req.memberId);
            }

            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<CashierOrder> uw =
                    new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
            uw.eq(CashierOrder::getId, req.hangId)
              .eq(CashierOrder::getStatus, -1)
              .set(CashierOrder::getStatus, 1)
              .set(CashierOrder::getPayType, req.payType)
              .set(CashierOrder::getPayMchId, payMchId)
              .set(CashierOrder::getPayAmount, order.getPayAmount())
              .set(CashierOrder::getChangeAmount, order.getChangeAmount());
            if (req.memberId != null) {
                uw.set(CashierOrder::getMemberId, req.memberId);
            }
            int affected = orderMapper.update(null, uw);
            if (affected == 0) {
                throw new org.dromara.biz.common.exception.BusinessException("挂单已被其他操作处理,请刷新后重试");
            }

            List<CashierOrderItem> hangItems = itemMapper.selectList(new LambdaQueryWrapper<CashierOrderItem>()
                    .eq(CashierOrderItem::getCashierId, req.hangId));
            items = hangItems.stream().map(h -> {
                HangItem hi = new HangItem();
                hi.id = h.getProductId();
                hi.name = h.getItemName();
                hi.price = h.getPrice() != null ? h.getPrice().doubleValue() : 0;
                hi.quantity = h.getQuantity();
                hi.type = h.getItemType();
                return hi;
            }).collect(Collectors.toList());
        } else {
            order = new CashierOrder();
            order.setOrderNo("SK" + System.currentTimeMillis());
            order.setMemberId(req.memberId);
            order.setStoreId(deptStoreScope.resolveStoreId(null));
            order.setOrderType(req.orderType != null ? req.orderType : 1);
            order.setTotalAmount(req.totalAmount);
            order.setPayAmount(req.payAmount != null ? req.payAmount : req.totalAmount);
            order.setChangeAmount(req.changeAmount != null ? req.changeAmount : BigDecimal.ZERO);
            order.setPayType(req.payType);
            order.setPayMchId(resolvePayMchId(req.payType, order.getStoreId()));
            order.setStatus(1);
            order.setRemark(req.remark);
            orderMapper.insert(order);
            if (req.items != null && !req.items.isEmpty()) {
                for (HangItem it : req.items) {
                    CashierOrderItem item = new CashierOrderItem();
                    item.setCashierId(order.getId());
                    item.setItemType(it.type != null ? it.type : 1);
                    item.setProductId(it.id);
                    item.setItemName(it.name);
                    item.setPrice(BigDecimal.valueOf(it.price != null ? it.price : 0));
                    item.setQuantity(it.quantity != null ? it.quantity : 1);
                    item.setTotalAmount(BigDecimal.valueOf((it.price != null ? it.price : 0) * (it.quantity != null ? it.quantity : 1)));
                    itemMapper.insert(item);
                }
            }
        }

        if (req.payType != null && req.payType == PAY_TYPE_MEMBER_CARD) {
            Long payMemberId = req.memberId != null ? req.memberId : order.getMemberId();
            if (payMemberId == null) {
                throw new org.dromara.biz.common.exception.BusinessException("会员卡支付必须选择会员");
            }
            BigDecimal needPay = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
            if (needPay == null || needPay.compareTo(BigDecimal.ZERO) <= 0) {
                throw new org.dromara.biz.common.exception.BusinessException("支付金额必须大于0");
            }
            memberService.deductBalance(payMemberId, needPay, order.getOrderNo(),
                    9, order.getStoreId(), null, null, "收银台会员卡消费");
        }

        settleLiveSales(order, items);

        syncToOrder(order, items);

        deductInventory(order, items);

        return R.ok(order.getOrderNo());
    }

    private String resolvePayMchId(Integer payType, Long storeId) {
        if (payType == null) return null;
        PayType type = PayType.getByCode(payType);
        if (type == null) return null;
        if (type == PayType.CASH || type == PayType.MEMBER_CARD || type == PayType.OTHER || type == PayType.QR_CODE) {
            return null;
        }
        if (storeId == null) {
            throw new org.dromara.biz.common.exception.BusinessException("无法解析当前店铺,不能结算");
        }
        LambdaQueryWrapper<StorePaymentConfig> w = new LambdaQueryWrapper<StorePaymentConfig>()
                .eq(StorePaymentConfig::getStoreId, storeId)
                .eq(StorePaymentConfig::getChannel, payType)
                .eq(StorePaymentConfig::getStatus, 1)
                .last("LIMIT 1");
        StorePaymentConfig config = storePaymentConfigService.getOne(w);
        if (config == null) {
            throw new org.dromara.biz.common.exception.BusinessException(
                    "当前店铺未配置" + type.getDesc() + "收款账户,请先在店铺收款配置中添加");
        }
        return config.getMchId();
    }

    @Operation(summary = "获取当前店铺收款码列表")
    @SaCheckPermission("biz:cashier:query")
    @GetMapping("/qr-code")
    public R<Map<String, Object>> getQrCode(@RequestParam(required = false) Integer channel) {
        Long storeId = deptStoreScope.resolveStoreId(null);
        if (storeId == null) {
            throw new org.dromara.biz.common.exception.BusinessException("无法解析当前店铺");
        }
        LambdaQueryWrapper<StorePaymentConfig> configWrapper = new LambdaQueryWrapper<StorePaymentConfig>()
                .eq(StorePaymentConfig::getStoreId, storeId)
                .eq(StorePaymentConfig::getStatus, 1);
        if (channel != null) {
            configWrapper.eq(StorePaymentConfig::getChannel, channel);
        }
        List<StorePaymentConfig> configs = storePaymentConfigService.list(configWrapper);
        List<Long> configIds = configs.stream().map(StorePaymentConfig::getId).collect(Collectors.toList());
        Map<String, Object> result = new HashMap<>();
        if (configIds.isEmpty()) {
            result.put("list", List.of());
            result.put("qrCodeUrl", null);
            return R.ok(result);
        }
        List<StorePaymentQrCode> qrCodes = storePaymentQrCodeService.list(
                new LambdaQueryWrapper<StorePaymentQrCode>()
                        .in(StorePaymentQrCode::getConfigId, configIds)
                        .eq(StorePaymentQrCode::getStatus, 1)
                        .orderByAsc(StorePaymentQrCode::getSortOrder)
                        .orderByAsc(StorePaymentQrCode::getId));
        List<Map<String, Object>> qrList = qrCodes.stream().map(qr -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", qr.getId());
            m.put("qrName", qr.getQrName());
            m.put("qrCodeUrl", qr.getQrCodeUrl());
            StorePaymentConfig cfg = configs.stream()
                    .filter(c -> c.getId().equals(qr.getConfigId())).findFirst().orElse(null);
            if (cfg != null) {
                m.put("channel", cfg.getChannel());
                m.put("mchName", cfg.getMchName());
            }
            return m;
        }).collect(Collectors.toList());
        result.put("list", qrList);
        result.put("qrCodeUrl", qrList.isEmpty() ? null : qrList.get(0).get("qrCodeUrl"));
        return R.ok(result);
    }

    private void settleLiveSales(CashierOrder cashierOrder, List<HangItem> items) {
        if (items == null || items.isEmpty()) return;
        List<HangItem> liveItems = items.stream()
                .filter(it -> it.type != null && it.type == ITEM_TYPE_LIVE && it.id != null)
                .collect(Collectors.toList());
        if (liveItems.isEmpty()) return;

        Long operatorId = SecurityUtils.getUserId();
        String operatorName = "系统";
        if (operatorId != null) {
            SysUser user = userMapper.selectById(operatorId);
            if (user != null) {
                operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();
            }
        }
        Long storeId = SecurityUtils.getStoreId();

        for (HangItem it : liveItems) {
            LivePet pet = livePetMapper.selectById(it.id);
            if (pet == null) {
                throw new org.dromara.biz.common.exception.BusinessException("活体不存在或已被删除");
            }
            if (pet.getStockStatus() != null && pet.getStockStatus() != 1) {
                throw new org.dromara.biz.common.exception.BusinessException(
                        "活体[" + (pet.getPetNo() != null ? pet.getPetNo() : pet.getPetName()) + "]当前不可售，请刷新后重试");
            }

            BigDecimal salePrice = BigDecimal.valueOf(it.price != null ? it.price : 0);

            LiveSaleOrder sale = new LiveSaleOrder();
            sale.setOrderNo(cashierOrder.getOrderNo());
            sale.setStoreId(storeId);
            sale.setMemberId(cashierOrder.getMemberId());
            sale.setLivePetId(pet.getId());
            sale.setPetNo(pet.getPetNo());
            sale.setPetName(pet.getPetName());
            sale.setCostPrice(pet.getCostPrice());
            sale.setSalePrice(salePrice);
            if (pet.getCostPrice() != null) {
                sale.setProfit(salePrice.subtract(pet.getCostPrice()));
            }
            sale.setPayType(cashierOrder.getPayType());
            sale.setPayStatus(1);
            sale.setSaleDate(LocalDate.now());
            sale.setRemark(cashierOrder.getRemark());
            sale.setOperatorId(operatorId);
            sale.setOperatorName(operatorName);
            liveSaleOrderMapper.insert(sale);

            pet.setStockStatus(2);
            livePetMapper.updateById(pet);
        }
    }

    private Integer resolveOrderType(Integer cashierOrderType, List<HangItem> items) {
        boolean hasService = items != null && items.stream()
                .anyMatch(it -> it.type != null && it.type == 2);
        boolean hasGoods = items != null && items.stream()
                .anyMatch(it -> it.type == null || it.type == 1 || it.type == ITEM_TYPE_LIVE);
        if (cashierOrderType != null) {
            if (cashierOrderType == 2) return 4;
            if (cashierOrderType == 3) return 5;
        }
        if (hasService && hasGoods) return 3;
        if (hasService) return 1;
        return 2;
    }

    private void syncToOrder(CashierOrder cashierOrder, List<HangItem> items) {
        Order o = new Order();
        o.setOrderNo("PO" + cashierOrder.getId());
        o.setMemberId(cashierOrder.getMemberId() != null ? cashierOrder.getMemberId() : 0L);
        o.setStoreId(cashierOrder.getStoreId() != null ? cashierOrder.getStoreId() : deptStoreScope.resolveStoreId(null));
        o.setOrderType(resolveOrderType(cashierOrder.getOrderType(), items));
        o.setTotalAmount(cashierOrder.getTotalAmount());
        o.setPayAmount(cashierOrder.getTotalAmount());
        o.setReceivedAmount(cashierOrder.getPayAmount() != null ? cashierOrder.getPayAmount() : BigDecimal.ZERO);
        o.setChangeAmount(cashierOrder.getChangeAmount() != null ? cashierOrder.getChangeAmount() : BigDecimal.ZERO);
        o.setFreightAmount(BigDecimal.ZERO);
        o.setDiscountAmount(cashierOrder.getDiscountAmount() != null ? cashierOrder.getDiscountAmount() : BigDecimal.ZERO);
        o.setBalanceAmount(cashierOrder.getPayType() != null && cashierOrder.getPayType() == PAY_TYPE_MEMBER_CARD ? cashierOrder.getTotalAmount() : BigDecimal.ZERO);
        o.setOrderStatus(2);
        o.setPayStatus(1);
        o.setPayType(cashierOrder.getPayType());
        o.setPayTime(LocalDateTime.now());
        o.setSource("cashier");
        o.setAdminRemark(cashierOrder.getRemark());
        orderService.save(o);

        if (items != null && !items.isEmpty()) {
            List<Long> productIds = items.stream()
                    .filter(it -> it.type == null || it.type != ITEM_TYPE_LIVE)
                    .map(HangItem::getId).filter(Objects::nonNull).collect(Collectors.toList());
            Map<Long, Product> productMap = productIds.isEmpty() ? new HashMap<>() : productService.listByIds(productIds).stream()
                    .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
            List<Long> liveIds = items.stream()
                    .filter(it -> it.type != null && it.type == ITEM_TYPE_LIVE)
                    .map(HangItem::getId).filter(Objects::nonNull).collect(Collectors.toList());
            Map<Long, LivePet> petMap = liveIds.isEmpty() ? new HashMap<>() : livePetMapper.selectBatchIds(liveIds).stream()
                    .collect(Collectors.toMap(LivePet::getId, p -> p, (a, b) -> a));
            for (HangItem it : items) {
                boolean isLive = it.type != null && it.type == ITEM_TYPE_LIVE;
                OrderItem oi = new OrderItem();
                oi.setTenantId(cashierOrder.getTenantId() != null ? cashierOrder.getTenantId() : 1L);
                oi.setOrderId(o.getId());
                oi.setProductId(isLive ? 0L : (it.id != null ? it.id : 0L));
                oi.setProductName(it.name);
                oi.setPrice(BigDecimal.valueOf(it.price != null ? it.price : 0));
                oi.setQuantity(it.quantity != null ? it.quantity : 1);
                oi.setTotalAmount(BigDecimal.valueOf((it.price != null ? it.price : 0) * (it.quantity != null ? it.quantity : 1)));
                oi.setIsService(it.type != null && it.type == 2 ? 1 : 0);
                if (isLive) {
                    oi.setPetId(it.id);
                    LivePet pet = petMap.get(it.id);
                    if (pet != null) {
                        oi.setCostPrice(pet.getCostPrice());
                        oi.setProductImage(pet.getMainImage());
                    }
                } else {
                    Product p = productMap.get(it.id);
                    if (p != null) {
                        oi.setProductImage(p.getMainImage());
                        oi.setCostPrice(p.getCostPrice());
                    }
                }
                orderItemMapper.insert(oi);
            }
        }
    }

    private void deductInventory(CashierOrder cashierOrder, List<HangItem> items) {
        if (items == null || items.isEmpty()) return;

        List<HangItem> goodsItems = items.stream()
                .filter(it -> it.id != null && it.quantity != null && it.quantity > 0
                        && (it.type == null || it.type == 1))
                .collect(Collectors.toList());
        if (goodsItems.isEmpty()) return;

        Long storeId = cashierOrder.getStoreId() != null ? cashierOrder.getStoreId() : deptStoreScope.resolveStoreId(null);
        if (storeId == null) return;

        Warehouse warehouse = warehouseMapper.selectOne(new LambdaQueryWrapper<Warehouse>()
                .eq(Warehouse::getStoreId, storeId)
                .eq(Warehouse::getStatus, 1)
                .orderByDesc(Warehouse::getIsDefault)
                .last("LIMIT 1"));
        if (warehouse == null) return;

        Long warehouseId = warehouse.getId();

        for (HangItem it : goodsItems) {
            Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getProductId, it.id)
                    .eq(Inventory::getWarehouseId, warehouseId)
                    .last("LIMIT 1"));
            if (inv == null) continue;

            int rows = inventoryMapper.update(null,
                    new LambdaUpdateWrapper<Inventory>()
                            .eq(Inventory::getId, inv.getId())
                            .ge(Inventory::getQuantity, it.quantity)
                            .setSql("quantity = quantity - " + it.quantity));
            if (rows == 0) {
                Inventory latest = inventoryMapper.selectById(inv.getId());
                int remain = latest != null && latest.getQuantity() != null ? latest.getQuantity() : 0;
                throw new org.dromara.biz.common.exception.BusinessException(
                        "商品[" + it.name + "]库存不足，剩余 " + remain + " 件，无法销售 " + it.quantity + " 件");
            }

            StockRecord record = new StockRecord();
            record.setInventoryId(inv.getId());
            record.setType(2);
            record.setQuantity(it.quantity);
            record.setPrice(BigDecimal.valueOf(it.price != null ? it.price : 0));
            record.setRemark("收银台销售出库 " + cashierOrder.getOrderNo());
            stockRecordMapper.insert(record);
        }
    }

    @Data
    public static class HangItem {
        private Long id;
        private String name;
        private Double price;
        private Integer quantity;
        private Integer type;
    }

    @Data
    public static class HangRequest {
        private Long memberId;
        private Integer orderType;
        private BigDecimal totalAmount;
        private String remark;
        private List<HangItem> items;
    }

    @Data
    public static class CheckoutRequest {
        private Long hangId;
        private Long memberId;
        private Integer orderType;
        private BigDecimal totalAmount;
        private BigDecimal payAmount;
        private BigDecimal changeAmount;
        private Integer payType;
        private String remark;
        private List<HangItem> items;
    }

    private void desensitize(Member m) {
        if (m == null) return;
        if (m.getPhone() != null && m.getPhone().length() >= 7) {
            m.setPhone(m.getPhone().substring(0, 3) + "****" + m.getPhone().substring(m.getPhone().length() - 4));
        }
        if (m.getRealName() != null && !m.getRealName().isEmpty()) {
            m.setRealName(m.getRealName().substring(0, 1) + "*".repeat(Math.max(0, m.getRealName().length() - 1)));
        }
    }

    private void fillProductDisplayNames(List<Product> products) {
        if (products == null || products.isEmpty()) return;
        Set<Long> storeIds = products.stream()
                .map(Product::getStoreId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> categoryIds = products.stream()
                .map(Product::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> storeNames = new HashMap<>();
        if (!storeIds.isEmpty()) {
            List<SysStore> stores = storeMapper.selectList(new LambdaQueryWrapper<SysStore>().in(SysStore::getId, storeIds));
            for (SysStore store : stores) {
                storeNames.put(store.getId(), store.getStoreName());
            }
        }
        Map<Long, String> categoryNames = new HashMap<>();
        if (!categoryIds.isEmpty()) {
            List<ProductCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<ProductCategory>().in(ProductCategory::getId, categoryIds));
            for (ProductCategory category : categories) {
                categoryNames.put(category.getId(), category.getCategoryName());
            }
        }
        for (Product product : products) {
            product.setStoreName(storeNames.get(product.getStoreId()));
            product.setCategoryName(categoryNames.get(product.getCategoryId()));
            product.setProductTypeName(product.getProductType() != null ? PRODUCT_TYPE_NAMES.get(product.getProductType()) : null);
        }
    }
}
