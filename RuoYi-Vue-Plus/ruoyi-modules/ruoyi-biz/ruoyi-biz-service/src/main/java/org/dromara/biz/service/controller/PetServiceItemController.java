package org.dromara.biz.service.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.entity.SysStore;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.mapper.SysStoreMapper;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.service.entity.PetServiceItem;
import org.dromara.biz.service.mapper.PetServiceItemMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import cn.dev33.satoken.annotation.SaCheckPermission;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Tag(name = "服务项目管理")
@RestController
@RequestMapping("/service/item")
@RequiredArgsConstructor
public class PetServiceItemController {

    private final PetServiceItemMapper mapper;
    private final DeptStoreScope deptStoreScope;
    private final SysStoreMapper storeMapper;

    private static final DateTimeFormatter CODE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private static final Map<Integer, String> SERVICE_TYPE_NAMES = Map.of(1, "美容", 2, "医疗", 3, "训练", 4, "寄养");
    private static final Map<Integer, String> PET_TYPE_NAMES = Map.of(0, "不限", 1, "猫", 2, "狗");
    private static final Map<Integer, String> STATUS_NAMES = Map.of(0, "下架", 1, "上架");

    @Operation(summary = "分页查询")
    @SaCheckPermission("biz:service:item:query")
    @GetMapping("/page")
    public R<PageResult<PetServiceItem>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer serviceType,
            @RequestParam(required = false) Integer petType,
            @RequestParam(required = false) Integer status) {

        Page<PetServiceItem> page = pageQuery.build();
        LambdaQueryWrapper<PetServiceItem> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.and(w -> w.like(PetServiceItem::getServiceName, keyword).or().like(PetServiceItem::getServiceCode, keyword));
        if (serviceType != null) wrapper.eq(PetServiceItem::getServiceType, serviceType);
        if (petType != null) wrapper.eq(PetServiceItem::getPetType, petType);
        if (status != null) wrapper.eq(PetServiceItem::getStatus, status);
        applyItemScope(wrapper);
        wrapper.orderByAsc(PetServiceItem::getSort).orderByDesc(PetServiceItem::getCreatedAt);

        Page<PetServiceItem> result = mapper.selectPage(page, wrapper);
        fillDisplayNames(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "列表(下拉)")
    @SaCheckPermission("biz:service:item:query")
    @GetMapping("/list")
    public R<List<Map<String, Object>>> list(@RequestParam(required = false) Integer petType) {
        LambdaQueryWrapper<PetServiceItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PetServiceItem::getStatus, 1);
        if (petType != null) wrapper.eq(PetServiceItem::getPetType, petType);
        applyItemScope(wrapper);
        wrapper.orderByAsc(PetServiceItem::getSort).last("limit 500");
        List<PetServiceItem> list = mapper.selectList(wrapper);
        fillDisplayNames(list);
        List<Map<String, Object>> options = list.stream().map(item -> {
            Map<String, Object> opt = new LinkedHashMap<>();
            opt.put("value", item.getId());
            String label = StringUtils.hasText(item.getServiceName()) ? item.getServiceName() : "";
            opt.put("label", label.isEmpty() ? item.getId().toString() : label);
            opt.put("id", item.getId());
            opt.put("serviceName", item.getServiceName());
            opt.put("serviceType", item.getServiceType());
            opt.put("serviceTypeName", item.getServiceTypeName());
            opt.put("petType", item.getPetType());
            opt.put("price", item.getPrice());
            opt.put("memberPrice", item.getMemberPrice());
            opt.put("duration", item.getDuration());
            opt.put("unit", item.getUnit());
            return opt;
        }).collect(Collectors.toList());
        return R.ok(options);
    }

    @Operation(summary = "详情")
    @SaCheckPermission("biz:service:item:query")
    @GetMapping("/{id}")
    public R<PetServiceItem> getById(@PathVariable Long id) {
        PetServiceItem item = mapper.selectById(id);
        if (item != null) {
            deptStoreScope.requireCovered(item.getStoreId(), "该服务项目");
            fillDisplayNames(Collections.singletonList(item));
        }
        return R.ok(item);
    }

    @Operation(summary = "新增")
    @SaCheckPermission("biz:service:item:add")
    @PostMapping
    public R<Void> save(@RequestBody PetServiceItem item) {
        doSave(item);
        return R.ok();
    }

    private void doSave(PetServiceItem item) {
        if (!StringUtils.hasText(item.getServiceName())) {
            throw new BusinessException("服务名称不能为空");
        }
        if (!StringUtils.hasText(item.getServiceCode())) {
            item.setServiceCode(generateServiceCode());
        }
        if (item.getStatus() == null) item.setStatus(1);
        if (item.getSort() == null) item.setSort(0);
        item.setStoreId(deptStoreScope.resolveStoreId(item.getStoreId()));
        int affected = mapper.insert(item);
        if (affected == 0) {
            throw new BusinessException("新增服务项目失败，请检查数据库表结构是否已升级 AUTO_INCREMENT");
        }
    }

    private String generateServiceCode() {
        String base = LocalDateTime.now().format(CODE_FORMATTER);
        String code = "S" + base.substring(4);
        int attempt = 0;
        while (mapper.selectCount(
            new LambdaQueryWrapper<PetServiceItem>().eq(PetServiceItem::getServiceCode, code)
        ) > 0) {
            attempt++;
            code = "S" + base.substring(4) + String.format("%02d", attempt);
        }
        return code;
    }

    @Operation(summary = "更新")
    @SaCheckPermission("biz:service:item:edit")
    @PutMapping
    public R<Void> update(@RequestBody PetServiceItem item) {
        if (item.getId() == null) {
            throw new BusinessException("更新时必须传入ID");
        }
        PetServiceItem exists = mapper.selectById(item.getId());
        if (exists == null) {
            throw new BusinessException("服务项目不存在或已被删除");
        }
        deptStoreScope.requireOwned(exists.getStoreId(), "该服务项目");
        if (item.getStoreId() != null) deptStoreScope.requireOwned(item.getStoreId(), "目标店铺");
        int affected = mapper.updateById(item);
        if (affected == 0) {
            throw new BusinessException("服务项目不存在或已被删除");
        }
        return R.ok();
    }

    @Operation(summary = "切换状态")
    @SaCheckPermission("biz:service:item:edit")
    @PutMapping("/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        if (status != 1 && status != 0) {
            throw new BusinessException("状态值只能为 0 或 1");
        }
        PetServiceItem exists = mapper.selectById(id);
        if (exists == null) {
            throw new BusinessException("服务项目不存在或已被删除");
        }
        deptStoreScope.requireOwned(exists.getStoreId(), "该服务项目");
        boolean updated = mapper.update(null,
            new LambdaUpdateWrapper<PetServiceItem>()
                .eq(PetServiceItem::getId, id)
                .set(PetServiceItem::getStatus, status)
        ) > 0;
        if (!updated) {
            throw new BusinessException("服务项目不存在或已被删除");
        }
        return R.ok();
    }

    @Operation(summary = "删除")
    @SaCheckPermission("biz:service:item:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        PetServiceItem exists = mapper.selectById(id);
        if (exists == null) {
            throw new BusinessException("服务项目不存在或已被删除");
        }
        deptStoreScope.requireOwned(exists.getStoreId(), "该服务项目");
        int affected = mapper.deleteById(id);
        if (affected == 0) {
            throw new BusinessException("服务项目不存在或已被删除");
        }
        return R.ok();
    }

    private void applyItemScope(LambdaQueryWrapper<PetServiceItem> wrapper) {
        List<Long> storeIds = deptStoreScope.visibleStoreIds();
        if (storeIds == null) {
            return;
        }
        if (storeIds.isEmpty()) {
            wrapper.apply("1 = 0");
            return;
        }
        wrapper.and(w -> w.in(PetServiceItem::getStoreId, storeIds)
                .or().isNull(PetServiceItem::getStoreId));
    }

    private void fillDisplayNames(List<PetServiceItem> items) {
        if (items == null || items.isEmpty()) return;
        Set<Long> storeIds = items.stream()
                .map(PetServiceItem::getStoreId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> storeNames = new HashMap<>();
        if (!storeIds.isEmpty()) {
            List<SysStore> stores = storeMapper.selectList(new LambdaQueryWrapper<SysStore>().in(SysStore::getId, storeIds));
            for (SysStore store : stores) {
                storeNames.put(store.getId(), store.getStoreName());
            }
        }
        for (PetServiceItem item : items) {
            item.setStoreName(storeNames.get(item.getStoreId()));
            item.setServiceTypeName(dictName(SERVICE_TYPE_NAMES, item.getServiceType()));
            item.setPetTypeName(dictName(PET_TYPE_NAMES, item.getPetType()));
            item.setStatusName(dictName(STATUS_NAMES, item.getStatus()));
            item.setValue(item.getId());
            item.setLabel(StringUtils.hasText(item.getServiceName()) ? item.getServiceName() : (item.getId() != null ? item.getId().toString() : ""));
        }
    }

    private static String dictName(Map<Integer, String> dict, Integer code) {
        return code == null ? null : dict.get(code);
    }
}
