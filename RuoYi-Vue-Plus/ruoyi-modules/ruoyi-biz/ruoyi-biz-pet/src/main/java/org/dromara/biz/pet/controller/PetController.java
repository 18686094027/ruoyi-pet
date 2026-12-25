package org.dromara.biz.pet.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.member.entity.MemberStoreAccount;
import org.dromara.biz.member.service.MemberService;
import org.dromara.biz.pet.entity.Pet;
import org.dromara.biz.pet.service.PetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "宠物档案")
@RestController
@RequestMapping("/pet")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;
    private final DeptStoreScope deptStoreScope;
    private final MemberService memberService;

    @Operation(summary = "分页查询宠物")
    @SaCheckPermission("biz:pet:query")
    @GetMapping("/page")
    public R<PageResult<Pet>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer petType,
            @RequestParam(required = false) Long memberId) {

        Page<Pet> page = pageQuery.build();
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Pet::getName, keyword)
                    .or().like(Pet::getBreed, keyword));
        }
        if (petType != null) wrapper.eq(Pet::getPetType, petType);
        if (memberId != null) {
            wrapper.eq(Pet::getMemberId, memberId);
            List<Long> storeIds = deptStoreScope.visibleStoreIds();
            if (storeIds == null) {
            } else if (storeIds.isEmpty()) {
                wrapper.apply("1 = 0");
            } else {
                String ids = storeIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                wrapper.apply(
                    "EXISTS (SELECT 1 FROM member_store_account a WHERE a.member_id = {0} AND a.store_id IN (" + ids + "))",
                    memberId);
            }
        } else {
            deptStoreScope.applyScope(wrapper, Pet::getStoreId);
        }
        wrapper.orderByDesc(Pet::getCreatedAt);

        Page<Pet> result = petService.page(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "宠物详情")
    @SaCheckPermission("biz:pet:query")
    @GetMapping("/{id}")
    public R<Pet> getById(@PathVariable Long id) {
        Pet pet = petService.getById(id);
        if (pet == null) return R.ok(null);
        if (deptStoreScope.covers(pet.getStoreId())) {
            return R.ok(pet);
        }
        if (pet.getMemberId() != null) {
            List<Long> storeIds = deptStoreScope.visibleStoreIds();
            if (storeIds != null && !storeIds.isEmpty()) {
                List<MemberStoreAccount> accounts = memberService.listStoreAccountsByMemberIds(
                        Collections.singletonList(pet.getMemberId()), null);
                if (accounts.stream().anyMatch(a -> storeIds.contains(a.getStoreId()))) {
                    return R.ok(pet);
                }
            }
        }
        deptStoreScope.requireCovered(pet.getStoreId(), "该宠物档案");
        return R.ok(pet);
    }

    @Operation(summary = "列表（下拉选择）")
    @SaCheckPermission("biz:pet:query")
    @GetMapping("/list")
    public R<List<Map<String, Object>>> list(
            @RequestParam(required = false) Long memberId) {
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<>();
        if (memberId != null) {
            wrapper.eq(Pet::getMemberId, memberId);
            List<Long> storeIds = deptStoreScope.visibleStoreIds();
            if (storeIds == null) {
            } else if (storeIds.isEmpty()) {
                wrapper.apply("1 = 0");
            } else {
                String ids = storeIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                wrapper.apply(
                    "EXISTS (SELECT 1 FROM member_store_account a WHERE a.member_id = {0} AND a.store_id IN (" + ids + "))",
                    memberId);
            }
        } else {
            deptStoreScope.applyScope(wrapper, Pet::getStoreId);
        }
        wrapper.orderByDesc(Pet::getCreatedAt).last("limit 500");
        List<Pet> pets = petService.list(wrapper);
        List<Map<String, Object>> options = pets.stream().map(p -> {
            Map<String, Object> opt = new LinkedHashMap<>();
            opt.put("value", p.getId());
            String label = StringUtils.hasText(p.getName()) ? p.getName() : "";
            if (StringUtils.hasText(p.getBreed())) label += (label.isEmpty() ? "" : " ") + p.getBreed();
            opt.put("label", label.isEmpty() ? p.getId().toString() : label);
            opt.put("id", p.getId());
            opt.put("name", p.getName());
            opt.put("breed", p.getBreed());
            opt.put("memberId", p.getMemberId());
            opt.put("petType", p.getPetType());
            return opt;
        }).collect(Collectors.toList());
        return R.ok(options);
    }

    @Operation(summary = "新增宠物")
    @SaCheckPermission("biz:pet:add")
    @PostMapping
    public R<Void> save(@RequestBody Pet pet) {
        pet.setStoreId(deptStoreScope.resolveStoreId(pet.getStoreId()));
        petService.save(pet);
        return R.ok();
    }

    @Operation(summary = "更新宠物")
    @SaCheckPermission("biz:pet:edit")
    @PutMapping
    public R<Void> update(@RequestBody Pet pet) {
        Pet exists = petService.getById(pet.getId());
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该宠物档案");
        if (pet.getStoreId() != null) deptStoreScope.requireOwned(pet.getStoreId(), "目标店铺");
        petService.updateById(pet);

        if (exists != null && exists.getMemberId() != null && StringUtils.hasText(exists.getPetNo())) {
            LambdaQueryWrapper<Pet> syncWrapper = new LambdaQueryWrapper<>();
            syncWrapper.eq(Pet::getMemberId, exists.getMemberId());
            syncWrapper.eq(Pet::getPetNo, exists.getPetNo());
            syncWrapper.ne(Pet::getId, pet.getId());
            List<Pet> copies = petService.list(syncWrapper);
            for (Pet copy : copies) {
                Pet update = new Pet();
                update.setId(copy.getId());
                update.setName(pet.getName());
                update.setPetType(pet.getPetType());
                update.setBreed(pet.getBreed());
                update.setGender(pet.getGender());
                update.setBirthday(pet.getBirthday());
                update.setAge(pet.getAge());
                update.setColor(pet.getColor());
                update.setWeight(pet.getWeight());
                update.setIsSterilized(pet.getIsSterilized());
                update.setSterilizedTime(pet.getSterilizedTime());
                update.setChipNo(pet.getChipNo());
                update.setAvatar(pet.getAvatar());
                update.setDescription(pet.getDescription());
                update.setStatus(pet.getStatus());
                petService.updateById(update);
            }
        }
        return R.ok();
    }

    @Operation(summary = "删除宠物")
    @SaCheckPermission("biz:pet:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        Pet exists = petService.getById(id);
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该宠物档案");
        petService.removeById(id);
        return R.ok();
    }
    @Operation(summary = "同步共享会员的宠物到当前店铺")
    @SaCheckPermission("biz:pet:add")
    @PostMapping("/sync-shared")
    public R<Map<String, Object>> syncSharedPets() {
        Long currentStoreId = deptStoreScope.currentDeptId();
        if (currentStoreId == null) {
            return R.fail("无法确定当前店铺");
        }
        List<MemberStoreAccount> accounts = memberService.listStoreAccountsByMemberIds(null, currentStoreId);
        if (accounts == null || accounts.isEmpty()) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("synced", 0);
            empty.put("total", 0);
            empty.put("message", "当前店铺没有共享会员");
            return R.ok(empty);
        }
        List<Long> memberIds = accounts.stream().map(MemberStoreAccount::getMemberId).distinct().collect(Collectors.toList());
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Pet::getMemberId, memberIds);
        wrapper.ne(Pet::getStoreId, currentStoreId);
        List<Pet> sharedPets = petService.list(wrapper);
        if (sharedPets.isEmpty()) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("synced", 0);
            empty.put("total", 0);
            empty.put("message", "没有需要同步的宠物");
            return R.ok(empty);
        }
        LambdaQueryWrapper<Pet> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.in(Pet::getMemberId, memberIds);
        existWrapper.eq(Pet::getStoreId, currentStoreId);
        List<Pet> existingPets = petService.list(existWrapper);
        Map<String, Pet> existingMap = existingPets.stream()
            .collect(Collectors.toMap(
                p -> p.getMemberId() + "_" + (p.getPetNo() == null ? "" : p.getPetNo()),
                p -> p, (a, b) -> a));
        int synced = 0;
        int updated = 0;
        for (Pet src : sharedPets) {
            String key = src.getMemberId() + "_" + (src.getPetNo() == null ? "" : src.getPetNo());
            Pet existing = existingMap.get(key);
            if (existing != null) {
                Pet update = new Pet();
                update.setId(existing.getId());
                update.setName(src.getName());
                update.setPetType(src.getPetType());
                update.setBreed(src.getBreed());
                update.setGender(src.getGender());
                update.setBirthday(src.getBirthday());
                update.setAge(src.getAge());
                update.setColor(src.getColor());
                update.setWeight(src.getWeight());
                update.setIsSterilized(src.getIsSterilized());
                update.setSterilizedTime(src.getSterilizedTime());
                update.setChipNo(src.getChipNo());
                update.setAvatar(src.getAvatar());
                update.setDescription(src.getDescription());
                update.setStatus(src.getStatus());
                petService.updateById(update);
                updated++;
                continue;
            }
            Pet copy = new Pet();
            copy.setMemberId(src.getMemberId());
            copy.setStoreId(currentStoreId);
            copy.setPetNo(src.getPetNo());
            copy.setName(src.getName());
            copy.setPetType(src.getPetType());
            copy.setBreed(src.getBreed());
            copy.setGender(src.getGender());
            copy.setBirthday(src.getBirthday());
            copy.setAge(src.getAge());
            copy.setColor(src.getColor());
            copy.setWeight(src.getWeight());
            copy.setIsSterilized(src.getIsSterilized());
            copy.setSterilizedTime(src.getSterilizedTime());
            copy.setChipNo(src.getChipNo());
            copy.setAvatar(src.getAvatar());
            copy.setDescription(src.getDescription());
            copy.setStatus(src.getStatus());
            petService.save(copy);
            synced++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("synced", synced);
        result.put("updated", updated);
        result.put("total", sharedPets.size());
        result.put("message", "新增 " + synced + " 条，更新 " + updated + " 条宠物档案");
        return R.ok(result);
    }
}
