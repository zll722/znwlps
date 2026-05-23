package com.logistics.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.common.PageResult;
import com.logistics.common.Result;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.User;
import com.logistics.entity.Vehicle;
import com.logistics.entity.VehicleDriver;
import com.logistics.exception.BusinessException;
import com.logistics.mapper.UserMapper;
import com.logistics.mapper.VehicleDriverMapper;
import com.logistics.mapper.VehicleMapper;
import com.logistics.security.LoginUser;
import com.logistics.vo.VehicleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "车辆管理")
@RestController
@RequestMapping("/api/admin/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleMapper vehicleMapper;
    private final VehicleDriverMapper vehicleDriverMapper;
    private final UserMapper userMapper;

    @Operation(summary = "车辆列表（含当前绑定配送员姓名）")
    @GetMapping
    public Result<PageResult<VehicleVO>> listVehicles(PageQueryDTO query) {
        Page<Vehicle> page = vehicleMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()),
                new LambdaQueryWrapper<Vehicle>()
                        .eq(query.getStatus() != null, Vehicle::getStatus, query.getStatus())
                        .orderByDesc(Vehicle::getCreateTime));

        List<Long> vehicleIds = page.getRecords().stream()
                .map(Vehicle::getId).collect(Collectors.toList());

        // 查询当前有效绑定关系
        Map<Long, Long> vehicleDriverMap = java.util.Collections.emptyMap();
        if (!vehicleIds.isEmpty()) {
            vehicleDriverMap = vehicleDriverMapper.selectList(
                    new LambdaQueryWrapper<VehicleDriver>()
                            .in(VehicleDriver::getVehicleId, vehicleIds)
                            .eq(VehicleDriver::getStatus, 1))
                    .stream().collect(Collectors.toMap(
                            VehicleDriver::getVehicleId, VehicleDriver::getDriverId, (a, b) -> a));
        }

        // 批量查配送员姓名
        Map<Long, String> driverNameMap = java.util.Collections.emptyMap();
        if (!vehicleDriverMap.isEmpty()) {
            List<Long> driverIds = new java.util.ArrayList<>(vehicleDriverMap.values());
            driverNameMap = userMapper.selectBatchIds(driverIds).stream()
                    .collect(Collectors.toMap(User::getId,
                            u -> u.getRealName() != null ? u.getRealName() : u.getUsername()));
        }

        final Map<Long, Long> finalVehicleDriverMap = vehicleDriverMap;
        final Map<Long, String> finalDriverNameMap = driverNameMap;
        List<VehicleVO> voList = page.getRecords().stream().map(v -> {
            VehicleVO vo = new VehicleVO();
            vo.setId(v.getId());
            vo.setPlateNo(v.getPlateNo());
            vo.setType(v.getType());
            vo.setMaxLoad(v.getMaxLoad());
            vo.setStatus(v.getStatus());
            vo.setRemark(v.getRemark());
            vo.setCreateTime(v.getCreateTime());
            Long driverId = finalVehicleDriverMap.get(v.getId());
            vo.setDriverId(driverId);
            vo.setDriverName(driverId != null ? finalDriverNameMap.get(driverId) : null);
            return vo;
        }).collect(Collectors.toList());

        return Result.ok(PageResult.of(page.getTotal(), voList,
                page.getCurrent(), page.getSize()));
    }


    @Operation(summary = "新增车辆")
    @PostMapping
    public Result<Void> addVehicle(@RequestBody Vehicle vehicle) {
        vehicleMapper.insert(vehicle);
        return Result.ok();
    }

    @Operation(summary = "编辑车辆")
    @PutMapping("/{id}")
    public Result<Void> updateVehicle(@PathVariable Long id, @RequestBody Vehicle vehicle) {
        vehicle.setId(id);
        vehicleMapper.updateById(vehicle);
        return Result.ok();
    }

    @Operation(summary = "删除车辆")
    @DeleteMapping("/{id}")
    public Result<Void> deleteVehicle(@PathVariable Long id) {
        vehicleMapper.deleteById(id);
        return Result.ok();
    }

    @Operation(summary = "绑定配送员")
    @PostMapping("/{id}/bind")
    public Result<Void> bindDriver(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        Long driverId = body.get("driverId");
        vehicleDriverMapper.update(null, new LambdaUpdateWrapper<VehicleDriver>()
                .eq(VehicleDriver::getVehicleId, id)
                .set(VehicleDriver::getStatus, 0)
                .set(VehicleDriver::getUnbindTime, LocalDateTime.now()));

        VehicleDriver vd = new VehicleDriver();
        vd.setVehicleId(id);
        vd.setDriverId(driverId);
        vd.setBindTime(LocalDateTime.now());
        vd.setStatus(1);
        vehicleDriverMapper.insert(vd);
        return Result.ok();
    }

    @Operation(summary = "解绑配送员")
    @DeleteMapping("/{id}/bind")
    public Result<Void> unbindDriver(@PathVariable Long id) {
        vehicleDriverMapper.update(null, new LambdaUpdateWrapper<VehicleDriver>()
                .eq(VehicleDriver::getVehicleId, id)
                .eq(VehicleDriver::getStatus, 1)
                .set(VehicleDriver::getStatus, 0)
                .set(VehicleDriver::getUnbindTime, LocalDateTime.now()));
        return Result.ok();
    }
}
