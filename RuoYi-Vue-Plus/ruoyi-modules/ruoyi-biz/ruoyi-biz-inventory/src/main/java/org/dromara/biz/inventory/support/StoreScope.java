package org.dromara.biz.inventory.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import lombok.RequiredArgsConstructor;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.inventory.entity.Warehouse;
import org.dromara.biz.inventory.mapper.WarehouseMapper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.api.domain.RoleDTO;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.domain.SysDept;
import org.dromara.system.mapper.SysDeptMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StoreScope {

    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

    private final WarehouseMapper warehouseMapper;
    private final SysDeptMapper deptMapper;

    public boolean hqLevel() {
        if (LoginHelper.isSuperAdmin()) {
            return true;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return false;
        }
        if (loginUser.getRoles() != null && loginUser.getRoles().stream()
            .map(RoleDTO::getRoleKey)
            .anyMatch(ROLE_SUPER_ADMIN::equals)) {
            return true;
        }
        Long deptId = loginUser.getDeptId();
        if (deptId == null) {
            return false;
        }
        SysDept dept = deptMapper.selectById(deptId);
        return dept != null && dept.getParentId() != null && dept.getParentId() == 0L;
    }

    public Long currentDeptId() {
        LoginUser loginUser = LoginHelper.getLoginUser();
        return loginUser != null ? loginUser.getDeptId() : null;
    }

    public Long currentStoreId() {
        return currentDeptId();
    }

    public List<Long> visibleDeptIds() {
        if (hqLevel()) {
            return null;
        }
        Long deptId = currentDeptId();
        if (deptId == null) {
            return Collections.emptyList();
        }
        List<Long> deptIds = new ArrayList<>();
        deptIds.add(deptId);
        List<SysDept> children = deptMapper.selectList(new LambdaQueryWrapper<SysDept>()
            .select(SysDept::getDeptId)
            .apply("CONCAT(',', ancestors, ',') LIKE CONCAT('%,', {0}, ',%')", deptId));
        children.forEach(child -> deptIds.add(child.getDeptId()));
        return deptIds;
    }

    public boolean coversDept(Long deptId) {
        if (deptId == null) {
            return false;
        }
        List<Long> deptIds = visibleDeptIds();
        return deptIds == null || deptIds.contains(deptId);
    }

    public List<Long> currentWarehouseIds() {
        List<Long> deptIds = visibleDeptIds();
        if (deptIds == null || deptIds.isEmpty()) {
            return Collections.emptyList();
        }
        return warehouseMapper.selectList(new LambdaQueryWrapper<Warehouse>()
                .select(Warehouse::getId)
                .in(Warehouse::getStoreId, deptIds))
            .stream()
            .map(Warehouse::getId)
            .collect(Collectors.toList());
    }

    public <T> void applyWarehouseScope(LambdaQueryWrapper<T> wrapper, SFunction<T, ?> warehouseIdColumn) {
        if (hqLevel()) return;
        List<Long> warehouseIds = currentWarehouseIds();
        if (warehouseIds.isEmpty()) {
            wrapper.apply("1 = 0");
            return;
        }
        wrapper.in(warehouseIdColumn, warehouseIds);
    }

    public <T> void applyDeptScope(LambdaQueryWrapper<T> wrapper, SFunction<T, ?> deptIdColumn) {
        List<Long> deptIds = visibleDeptIds();
        if (deptIds == null) return;
        if (deptIds.isEmpty()) {
            wrapper.apply("1 = 0");
            return;
        }
        wrapper.in(deptIdColumn, deptIds);
    }

    public Warehouse requireOwnedWarehouse(Long warehouseId) {
        if (warehouseId == null) throw new BusinessException("请选择仓库");
        Warehouse warehouse = warehouseMapper.selectById(warehouseId);
        if (warehouse == null) throw new BusinessException("仓库不存在，请重新选择");
        if (coversDept(warehouse.getStoreId())) return warehouse;
        throw new BusinessException("该仓库不属于当前部门管辖范围，无权操作");
    }

    public boolean isOwnDept(Long deptId) {
        return Objects.equals(deptId, currentDeptId());
    }

    public List<SysDept> deptOptions() {
        LambdaQueryWrapper<SysDept> wrapper = new LambdaQueryWrapper<SysDept>()
            .select(SysDept::getDeptId, SysDept::getParentId, SysDept::getDeptName)
            .orderByAsc(SysDept::getParentId)
            .orderByAsc(SysDept::getOrderNum);
        List<Long> deptIds = visibleDeptIds();
        if (deptIds != null) {
            if (deptIds.isEmpty()) {
                return Collections.emptyList();
            }
            wrapper.in(SysDept::getDeptId, deptIds);
        }
        return deptMapper.selectList(wrapper);
    }
}
