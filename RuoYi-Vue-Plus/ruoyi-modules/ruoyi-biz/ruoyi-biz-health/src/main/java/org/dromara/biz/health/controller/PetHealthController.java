package org.dromara.biz.health.controller;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.health.entity.PetDewormRecord;
import org.dromara.biz.health.entity.PetHealthRecord;
import org.dromara.biz.health.entity.PetVaccineRecord;
import org.dromara.biz.health.entity.PetWeightRecord;
import org.dromara.biz.health.mapper.PetDewormRecordMapper;
import org.dromara.biz.health.mapper.PetHealthRecordMapper;
import org.dromara.biz.health.mapper.PetVaccineRecordMapper;
import org.dromara.biz.health.mapper.PetWeightRecordMapper;
import org.dromara.biz.pet.entity.Pet;
import org.dromara.biz.pet.mapper.PetMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "宠物健康档案")
@RestController
@RequestMapping("/health")
@RequiredArgsConstructor
public class PetHealthController {

    private final PetVaccineRecordMapper vaccineMapper;
    private final PetDewormRecordMapper dewormMapper;
    private final PetWeightRecordMapper weightMapper;
    private final PetHealthRecordMapper healthMapper;
    private final PetMapper petMapper;
    private final DeptStoreScope deptStoreScope;

    private Map<Long, Pet> buildPetMap(Collection<Long> petIds) {
        if (CollUtil.isEmpty(petIds)) return Collections.emptyMap();
        return petMapper.selectBatchIds(petIds).stream().collect(Collectors.toMap(Pet::getId, p -> p));
    }

    private void fillVaccinePetInfo(List<PetVaccineRecord> records) {
        if (CollUtil.isEmpty(records)) return;
        Map<Long, Pet> petMap = buildPetMap(records.stream().map(PetVaccineRecord::getPetId).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (PetVaccineRecord r : records) {
            Pet p = petMap.get(r.getPetId());
            if (p != null) { r.setPetName(p.getName()); r.setPetBreed(p.getBreed()); }
        }
    }

    private void fillDewormPetInfo(List<PetDewormRecord> records) {
        if (CollUtil.isEmpty(records)) return;
        Map<Long, Pet> petMap = buildPetMap(records.stream().map(PetDewormRecord::getPetId).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (PetDewormRecord r : records) {
            Pet p = petMap.get(r.getPetId());
            if (p != null) { r.setPetName(p.getName()); r.setPetBreed(p.getBreed()); }
        }
    }

    private void fillWeightPetInfo(List<PetWeightRecord> records) {
        if (CollUtil.isEmpty(records)) return;
        Map<Long, Pet> petMap = buildPetMap(records.stream().map(PetWeightRecord::getPetId).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (PetWeightRecord r : records) {
            Pet p = petMap.get(r.getPetId());
            if (p != null) { r.setPetName(p.getName()); r.setPetBreed(p.getBreed()); }
        }
    }

    private void fillHealthPetInfo(List<PetHealthRecord> records) {
        if (CollUtil.isEmpty(records)) return;
        Map<Long, Pet> petMap = buildPetMap(records.stream().map(PetHealthRecord::getPetId).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (PetHealthRecord r : records) {
            Pet p = petMap.get(r.getPetId());
            if (p != null) { r.setPetName(p.getName()); r.setPetBreed(p.getBreed()); }
        }
    }

    private List<Long> searchPetIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) return Collections.emptyList();
        return petMapper.selectList(new LambdaQueryWrapper<Pet>()
            .like(Pet::getName, keyword).select(Pet::getId)).stream().map(Pet::getId).collect(Collectors.toList());
    }

    @Operation(summary = "疫苗记录-分页")
    @SaCheckPermission("biz:health:query")
    @GetMapping("/vaccine/page")
    public R<PageResult<PetVaccineRecord>> vaccinePage(
            PageQuery pageQuery,
            @RequestParam(required = false) Long petId,
            @RequestParam(required = false) String keyword) {
        Page<PetVaccineRecord> page = pageQuery.build();
        LambdaQueryWrapper<PetVaccineRecord> wrapper = new LambdaQueryWrapper<>();
        if (petId != null) wrapper.eq(PetVaccineRecord::getPetId, petId);
        if (StringUtils.hasText(keyword)) {
            List<Long> petIds = searchPetIdsByKeyword(keyword);
            wrapper.and(w -> w.like(PetVaccineRecord::getVaccineName, keyword).or().in(CollUtil.isNotEmpty(petIds), PetVaccineRecord::getPetId, petIds));
        }
        deptStoreScope.applyScope(wrapper, PetVaccineRecord::getStoreId);
        wrapper.orderByDesc(PetVaccineRecord::getVaccineDate);
        Page<PetVaccineRecord> result = vaccineMapper.selectPage(page, wrapper);
        fillVaccinePetInfo(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "疫苗记录-新增")
    @SaCheckPermission("biz:health:add")
    @PostMapping("/vaccine")
    public R<Void> addVaccine(@RequestBody PetVaccineRecord record) {
        Pet pet = record.getPetId() != null ? petMapper.selectById(record.getPetId()) : null;
        if (pet != null) deptStoreScope.requireOwned(pet.getStoreId(), "该宠物");
        record.setStoreId(deptStoreScope.resolveStoreId(pet != null ? pet.getStoreId() : null));
        vaccineMapper.insert(record);
        return R.ok();
    }

    @Operation(summary = "疫苗记录-更新")
    @SaCheckPermission("biz:health:edit")
    @PutMapping("/vaccine")
    public R<Void> updateVaccine(@RequestBody PetVaccineRecord record) {
        PetVaccineRecord exists = vaccineMapper.selectById(record.getId());
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该疫苗记录");
        if (record.getStoreId() != null) deptStoreScope.requireOwned(record.getStoreId(), "目标店铺");
        vaccineMapper.updateById(record);
        return R.ok();
    }

    @Operation(summary = "疫苗记录-删除")
    @SaCheckPermission("biz:health:remove")
    @DeleteMapping("/vaccine/{id}")
    public R<Void> deleteVaccine(@PathVariable Long id) {
        PetVaccineRecord exists = vaccineMapper.selectById(id);
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该疫苗记录");
        vaccineMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "疫苗到期提醒")
    @SaCheckPermission("biz:health:query")
    @GetMapping("/vaccine/expiring")
    public R<List<PetVaccineRecord>> vaccineExpiring(@RequestParam(defaultValue = "30") Integer days) {
        LocalDate today = LocalDate.now();
        LocalDate deadline = today.plusDays(days);
        LambdaQueryWrapper<PetVaccineRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(PetVaccineRecord::getExpireDate, today);
        wrapper.le(PetVaccineRecord::getExpireDate, deadline);
        deptStoreScope.applyScope(wrapper, PetVaccineRecord::getStoreId);
        wrapper.orderByAsc(PetVaccineRecord::getExpireDate);
        List<PetVaccineRecord> list = vaccineMapper.selectList(wrapper);
        fillVaccinePetInfo(list);
        return R.ok(list);
    }

    @Operation(summary = "驱虫记录-分页")
    @SaCheckPermission("biz:health:query")
    @GetMapping("/deworm/page")
    public R<PageResult<PetDewormRecord>> dewormPage(
            PageQuery pageQuery,
            @RequestParam(required = false) Long petId,
            @RequestParam(required = false) Integer dewormType,
            @RequestParam(required = false) String keyword) {
        Page<PetDewormRecord> page = pageQuery.build();
        LambdaQueryWrapper<PetDewormRecord> wrapper = new LambdaQueryWrapper<>();
        if (petId != null) wrapper.eq(PetDewormRecord::getPetId, petId);
        if (dewormType != null) wrapper.eq(PetDewormRecord::getDewormType, dewormType);
        if (StringUtils.hasText(keyword)) {
            List<Long> petIds = searchPetIdsByKeyword(keyword);
            wrapper.and(w -> w.like(PetDewormRecord::getMedicineName, keyword).or().in(CollUtil.isNotEmpty(petIds), PetDewormRecord::getPetId, petIds));
        }
        deptStoreScope.applyScope(wrapper, PetDewormRecord::getStoreId);
        wrapper.orderByDesc(PetDewormRecord::getDewormDate);
        Page<PetDewormRecord> result = dewormMapper.selectPage(page, wrapper);
        fillDewormPetInfo(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "驱虫记录-新增")
    @SaCheckPermission("biz:health:add")
    @PostMapping("/deworm")
    public R<Void> addDeworm(@RequestBody PetDewormRecord record) {
        Pet pet = record.getPetId() != null ? petMapper.selectById(record.getPetId()) : null;
        if (pet != null) deptStoreScope.requireOwned(pet.getStoreId(), "该宠物");
        record.setStoreId(deptStoreScope.resolveStoreId(pet != null ? pet.getStoreId() : null));
        dewormMapper.insert(record);
        return R.ok();
    }

    @Operation(summary = "驱虫记录-更新")
    @SaCheckPermission("biz:health:edit")
    @PutMapping("/deworm")
    public R<Void> updateDeworm(@RequestBody PetDewormRecord record) {
        PetDewormRecord exists = dewormMapper.selectById(record.getId());
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该驱虫记录");
        if (record.getStoreId() != null) deptStoreScope.requireOwned(record.getStoreId(), "目标店铺");
        dewormMapper.updateById(record);
        return R.ok();
    }

    @Operation(summary = "驱虫记录-删除")
    @SaCheckPermission("biz:health:remove")
    @DeleteMapping("/deworm/{id}")
    public R<Void> deleteDeworm(@PathVariable Long id) {
        PetDewormRecord exists = dewormMapper.selectById(id);
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该驱虫记录");
        dewormMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "驱虫到期提醒")
    @SaCheckPermission("biz:health:query")
    @GetMapping("/deworm/expiring")
    public R<List<PetDewormRecord>> dewormExpiring(@RequestParam(defaultValue = "15") Integer days) {
        LocalDate today = LocalDate.now();
        LocalDate deadline = today.plusDays(days);
        LambdaQueryWrapper<PetDewormRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(PetDewormRecord::getNextDewormDate, today);
        wrapper.le(PetDewormRecord::getNextDewormDate, deadline);
        deptStoreScope.applyScope(wrapper, PetDewormRecord::getStoreId);
        wrapper.orderByAsc(PetDewormRecord::getNextDewormDate);
        List<PetDewormRecord> list = dewormMapper.selectList(wrapper);
        fillDewormPetInfo(list);
        return R.ok(list);
    }

    @Operation(summary = "体重记录-分页")
    @SaCheckPermission("biz:health:query")
    @GetMapping("/weight/page")
    public R<PageResult<PetWeightRecord>> weightPage(
            PageQuery pageQuery,
            @RequestParam(required = false) Long petId) {
        Page<PetWeightRecord> page = pageQuery.build();
        LambdaQueryWrapper<PetWeightRecord> wrapper = new LambdaQueryWrapper<>();
        if (petId != null) wrapper.eq(PetWeightRecord::getPetId, petId);
        deptStoreScope.applyScope(wrapper, PetWeightRecord::getStoreId);
        wrapper.orderByAsc(PetWeightRecord::getRecordDate);
        Page<PetWeightRecord> result = weightMapper.selectPage(page, wrapper);
        fillWeightPetInfo(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "体重记录-新增")
    @SaCheckPermission("biz:health:add")
    @PostMapping("/weight")
    public R<Void> addWeight(@RequestBody PetWeightRecord record) {
        Pet pet = record.getPetId() != null ? petMapper.selectById(record.getPetId()) : null;
        if (pet != null) deptStoreScope.requireOwned(pet.getStoreId(), "该宠物");
        record.setStoreId(deptStoreScope.resolveStoreId(pet != null ? pet.getStoreId() : null));
        weightMapper.insert(record);
        return R.ok();
    }

    @Operation(summary = "健康/就诊记录-分页")
    @SaCheckPermission("biz:health:query")
    @GetMapping("/record/page")
    public R<PageResult<PetHealthRecord>> healthPage(
            PageQuery pageQuery,
            @RequestParam(required = false) Long petId,
            @RequestParam(required = false) String keyword) {
        Page<PetHealthRecord> page = pageQuery.build();
        LambdaQueryWrapper<PetHealthRecord> wrapper = new LambdaQueryWrapper<>();
        if (petId != null) wrapper.eq(PetHealthRecord::getPetId, petId);
        if (StringUtils.hasText(keyword)) {
            List<Long> petIds = searchPetIdsByKeyword(keyword);
            wrapper.and(w -> w.like(PetHealthRecord::getDiagnosis, keyword).or().like(PetHealthRecord::getRecordTitle, keyword).or().in(CollUtil.isNotEmpty(petIds), PetHealthRecord::getPetId, petIds));
        }
        deptStoreScope.applyScope(wrapper, PetHealthRecord::getStoreId);
        wrapper.orderByDesc(PetHealthRecord::getVisitDate);
        Page<PetHealthRecord> result = healthMapper.selectPage(page, wrapper);
        fillHealthPetInfo(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "健康记录-新增")
    @SaCheckPermission("biz:health:add")
    @PostMapping("/record")
    public R<Void> addHealth(@RequestBody PetHealthRecord record) {
        Pet pet = record.getPetId() != null ? petMapper.selectById(record.getPetId()) : null;
        if (pet != null) deptStoreScope.requireOwned(pet.getStoreId(), "该宠物");
        record.setStoreId(deptStoreScope.resolveStoreId(pet != null ? pet.getStoreId() : null));
        healthMapper.insert(record);
        return R.ok();
    }

    @Operation(summary = "健康记录-更新")
    @SaCheckPermission("biz:health:edit")
    @PutMapping("/record")
    public R<Void> updateHealth(@RequestBody PetHealthRecord record) {
        PetHealthRecord exists = healthMapper.selectById(record.getId());
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该健康记录");
        if (record.getStoreId() != null) deptStoreScope.requireOwned(record.getStoreId(), "目标店铺");
        healthMapper.updateById(record);
        return R.ok();
    }

    @Operation(summary = "健康记录-删除")
    @SaCheckPermission("biz:health:remove")
    @DeleteMapping("/record/{id}")
    public R<Void> deleteHealth(@PathVariable Long id) {
        PetHealthRecord exists = healthMapper.selectById(id);
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该健康记录");
        healthMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "宠物健康档案汇总")
    @SaCheckPermission("biz:health:query")
    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam Long petId) {
        Pet pet = petMapper.selectById(petId);
        if (pet != null) deptStoreScope.requireCovered(pet.getStoreId(), "该宠物");
        Map<String, Object> map = new HashMap<>();
        LambdaQueryWrapper<PetVaccineRecord> vaccineWrapper = new LambdaQueryWrapper<PetVaccineRecord>()
                .eq(PetVaccineRecord::getPetId, petId).orderByDesc(PetVaccineRecord::getVaccineDate);
        deptStoreScope.applyScope(vaccineWrapper, PetVaccineRecord::getStoreId);
        map.put("vaccines", vaccineMapper.selectList(vaccineWrapper));
        LambdaQueryWrapper<PetDewormRecord> dewormWrapper = new LambdaQueryWrapper<PetDewormRecord>()
                .eq(PetDewormRecord::getPetId, petId).orderByDesc(PetDewormRecord::getDewormDate);
        deptStoreScope.applyScope(dewormWrapper, PetDewormRecord::getStoreId);
        map.put("deworms", dewormMapper.selectList(dewormWrapper));
        LambdaQueryWrapper<PetWeightRecord> weightWrapper = new LambdaQueryWrapper<PetWeightRecord>()
                .eq(PetWeightRecord::getPetId, petId).orderByDesc(PetWeightRecord::getRecordDate);
        deptStoreScope.applyScope(weightWrapper, PetWeightRecord::getStoreId);
        map.put("weights", weightMapper.selectList(weightWrapper));
        LambdaQueryWrapper<PetHealthRecord> healthWrapper = new LambdaQueryWrapper<PetHealthRecord>()
                .eq(PetHealthRecord::getPetId, petId).orderByDesc(PetHealthRecord::getVisitDate);
        deptStoreScope.applyScope(healthWrapper, PetHealthRecord::getStoreId);
        map.put("healths", healthMapper.selectList(healthWrapper));
        return R.ok(map);
    }
}
