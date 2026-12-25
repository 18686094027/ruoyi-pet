package org.dromara.biz.common.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.dromara.biz.common.entity.StorePaymentConfig;
import org.dromara.biz.common.entity.StorePaymentQrCode;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.service.StorePaymentConfigService;
import org.dromara.biz.common.service.StorePaymentQrCodeService;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "店铺收款配置")
@RestController
@RequestMapping("/system/store-payment")
@RequiredArgsConstructor
public class StorePaymentConfigController {

    private final StorePaymentConfigService configService;
    private final StorePaymentQrCodeService qrCodeService;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "收款配置分页查询")
    @SaCheckPermission("system:store:query")
    @GetMapping("/page")
    public R<PageResult<StorePaymentConfig>> page(PageQuery pageQuery,
                                                  @RequestParam(required = false) Long storeId,
                                                  @RequestParam(required = false) Integer channel,
                                                  @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<StorePaymentConfig> wrapper = new LambdaQueryWrapper<>();
        if (storeId != null) wrapper.eq(StorePaymentConfig::getStoreId, storeId);
        if (channel != null) wrapper.eq(StorePaymentConfig::getChannel, channel);
        if (status != null) wrapper.eq(StorePaymentConfig::getStatus, status);
        deptStoreScope.applyScope(wrapper, StorePaymentConfig::getStoreId);
        wrapper.orderByAsc(StorePaymentConfig::getStoreId).orderByAsc(StorePaymentConfig::getChannel);
        Page<StorePaymentConfig> result = configService.page(pageQuery.build(), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "按店铺查收款配置列表")
    @SaCheckPermission("system:store:query")
    @GetMapping("/list")
    public R<List<StorePaymentConfig>> list(@RequestParam Long storeId,
                                            @RequestParam(required = false) Integer status) {
        deptStoreScope.requireOwned(storeId, "该店铺");
        LambdaQueryWrapper<StorePaymentConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StorePaymentConfig::getStoreId, storeId);
        if (status != null) wrapper.eq(StorePaymentConfig::getStatus, status);
        wrapper.orderByAsc(StorePaymentConfig::getChannel);
        return R.ok(configService.list(wrapper));
    }

    @Operation(summary = "新增收款配置")
    @SaCheckPermission("system:store:edit")
    @PostMapping
    public R<Void> add(@RequestBody StorePaymentConfig config) {
        if (config.getStoreId() == null) throw new BusinessException("店铺不能为空");
        if (config.getChannel() == null) throw new BusinessException("收款渠道不能为空");
        deptStoreScope.requireOwned(config.getStoreId(), "该店铺");
        if (config.getId() != null) config.setId(null);
        if (config.getStatus() == null) config.setStatus(1);
        if (config.getIsDefault() == null) config.setIsDefault(0);
        configService.save(config);
        return R.ok();
    }

    @Operation(summary = "修改收款配置")
    @SaCheckPermission("system:store:edit")
    @PutMapping
    public R<Void> update(@RequestBody StorePaymentConfig config) {
        if (config.getId() == null) throw new BusinessException("ID不能为空");
        StorePaymentConfig exists = configService.getById(config.getId());
        if (exists == null) throw new BusinessException("收款配置不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该店铺");
        if (config.getStoreId() != null) deptStoreScope.requireOwned(config.getStoreId(), "目标店铺");
        configService.updateById(config);
        return R.ok();
    }

    @Operation(summary = "删除收款配置")
    @SaCheckPermission("system:store:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        StorePaymentConfig exists = configService.getById(id);
        if (exists == null) throw new BusinessException("收款配置不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该店铺");
        configService.removeById(id);
        qrCodeService.remove(new LambdaQueryWrapper<StorePaymentQrCode>()
                .eq(StorePaymentQrCode::getConfigId, id));
        return R.ok();
    }

    @Operation(summary = "查询某配置下的收款码列表")
    @SaCheckPermission("system:store:query")
    @GetMapping("/qr-code/list")
    public R<List<StorePaymentQrCode>> qrCodeList(@RequestParam Long configId) {
        StorePaymentConfig config = configService.getById(configId);
        if (config == null) throw new BusinessException("收款配置不存在");
        deptStoreScope.requireOwned(config.getStoreId(), "该店铺");
        List<StorePaymentQrCode> list = qrCodeService.list(new LambdaQueryWrapper<StorePaymentQrCode>()
                .eq(StorePaymentQrCode::getConfigId, configId)
                .orderByAsc(StorePaymentQrCode::getSortOrder)
                .orderByAsc(StorePaymentQrCode::getId));
        return R.ok(list);
    }

    @Operation(summary = "新增收款码")
    @SaCheckPermission("system:store:edit")
    @PostMapping("/qr-code")
    public R<Void> addQrCode(@RequestBody StorePaymentQrCode qrCode) {
        if (qrCode.getConfigId() == null) throw new BusinessException("收款配置ID不能为空");
        if (qrCode.getQrCodeUrl() == null || qrCode.getQrCodeUrl().isBlank()) throw new BusinessException("收款码图片不能为空");
        StorePaymentConfig config = configService.getById(qrCode.getConfigId());
        if (config == null) throw new BusinessException("收款配置不存在");
        deptStoreScope.requireOwned(config.getStoreId(), "该店铺");
        qrCode.setStoreId(config.getStoreId());
        if (qrCode.getStatus() == null) qrCode.setStatus(1);
        if (qrCode.getSortOrder() == null) qrCode.setSortOrder(0);
        if (qrCode.getId() != null) qrCode.setId(null);
        qrCodeService.save(qrCode);
        return R.ok();
    }

    @Operation(summary = "修改收款码")
    @SaCheckPermission("system:store:edit")
    @PutMapping("/qr-code")
    public R<Void> updateQrCode(@RequestBody StorePaymentQrCode qrCode) {
        if (qrCode.getId() == null) throw new BusinessException("收款码ID不能为空");
        StorePaymentQrCode exists = qrCodeService.getById(qrCode.getId());
        if (exists == null) throw new BusinessException("收款码不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该店铺");
        qrCode.setConfigId(exists.getConfigId());
        qrCode.setStoreId(exists.getStoreId());
        qrCodeService.updateById(qrCode);
        return R.ok();
    }

    @Operation(summary = "删除收款码")
    @SaCheckPermission("system:store:remove")
    @DeleteMapping("/qr-code/{id}")
    public R<Void> deleteQrCode(@PathVariable Long id) {
        StorePaymentQrCode exists = qrCodeService.getById(id);
        if (exists == null) throw new BusinessException("收款码不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该店铺");
        qrCodeService.removeById(id);
        return R.ok();
    }
}
