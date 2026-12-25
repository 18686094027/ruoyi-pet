package org.dromara.biz.common.scope;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import lombok.RequiredArgsConstructor;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.api.domain.RoleDTO;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.domain.SysDept;
import org.dromara.system.mapper.SysDeptMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DeptStoreScope {

    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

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

    public List<Long> visibleStoreIds() {
        if (hqLevel()) {
            return null;
        }
        Long deptId = currentDeptId();
        if (deptId == null) {
            return Collections.emptyList();
        }
        List<Long> deptIds = new ArrayList<>();
        deptIds.add(deptId);
        deptMapper.selectList(new LambdaQueryWrapper<SysDept>()
                .select(SysDept::getDeptId)
                .apply("CONCAT(',', ancestors, ',') LIKE CONCAT('%,', {0}, ',%')", deptId))
            .forEach(child -> deptIds.add(child.getDeptId()));
        return deptIds;
    }

    public boolean covers(Long storeId) {
        if (storeId == null) {
            return true;
        }
        List<Long> storeIds = visibleStoreIds();
        return storeIds == null || storeIds.contains(storeId);
    }

    public boolean owns(Long storeId) {
        if (storeId == null) {
            return hqLevel();
        }
        List<Long> storeIds = visibleStoreIds();
        return storeIds == null || storeIds.contains(storeId);
    }

    public <T> void applyScope(LambdaQueryWrapper<T> wrapper, SFunction<T, ?> storeIdColumn) {
        List<Long> storeIds = visibleStoreIds();
        if (storeIds == null) {
            return;
        }
        if (storeIds.isEmpty()) {
            wrapper.apply("1 = 0");
            return;
        }
        wrapper.in(storeIdColumn, storeIds);
    }

    public <T> void applyScopeViaParent(LambdaQueryWrapper<T> wrapper, String parentTable, String parentColumn) {
        List<Long> storeIds = visibleStoreIds();
        if (storeIds == null) {
            return;
        }
        if (storeIds.isEmpty()) {
            wrapper.apply("1 = 0");
            return;
        }
        String ids = storeIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
        wrapper.apply("EXISTS (SELECT 1 FROM " + parentTable + " p WHERE p.id = " + parentColumn
            + " AND p.store_id IN (" + ids + "))");
    }

    public Long resolveStoreId(Long requested) {
        Long current = currentDeptId();
        if (hqLevel()) {
            return requested != null ? requested : current;
        }
        if (requested != null && !owns(requested)) {
            throw new BusinessException("无权在其他店铺下维护该数据");
        }
        return requested != null ? requested : current;
    }

    public void requireCovered(Long storeId, String label) {
        if (!covers(storeId)) {
            throw new BusinessException(label + "不属于当前店铺管辖范围，无权操作");
        }
    }

    public void requireOwned(Long storeId, String label) {
        if (!owns(storeId)) {
            throw new BusinessException(label + "不属于当前店铺管辖范围，无权操作");
        }
    }
}
