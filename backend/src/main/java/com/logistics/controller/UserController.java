package com.logistics.controller;

import com.logistics.common.PageResult;
import com.logistics.common.Result;
import com.logistics.dto.AdminUserDTO;
import com.logistics.dto.DriverAuditDTO;
import com.logistics.dto.DriverAuthDTO;
import com.logistics.dto.LocationDTO;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.Address;
import com.logistics.entity.DriverInfo;
import com.logistics.entity.User;
import com.logistics.entity.Vehicle;
import com.logistics.entity.VehicleDriver;
import com.logistics.mapper.DriverInfoMapper;
import com.logistics.mapper.VehicleDriverMapper;
import com.logistics.mapper.VehicleMapper;
import com.logistics.security.LoginUser;
import com.logistics.service.UserService;
import com.logistics.util.FileUtil;
import com.logistics.vo.UserVO;
import com.logistics.vo.VehicleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Tag(name = "用户接口")
@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final DriverInfoMapper driverInfoMapper;
    private final VehicleDriverMapper vehicleDriverMapper;
    private final VehicleMapper vehicleMapper;
    private final FileUtil fileUtil;

    // ===== 管理员接口 =====

    @Operation(summary = "管理员-用户列表")
    @GetMapping("/api/admin/users")
    public Result<PageResult<UserVO>> listUsers(PageQueryDTO query) {
        return Result.ok(userService.pageUsers(query, 2));
    }

    @Operation(summary = "管理员-配送员列表")
    @GetMapping("/api/admin/drivers")
    public Result<PageResult<UserVO>> listDrivers(PageQueryDTO query) {
        return Result.ok(userService.pageUsers(query, 1));
    }

    @Operation(summary = "管理员-禁用/启用用户")
    @PutMapping("/api/admin/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        userService.updateUserStatus(id, body.get("status"));
        return Result.ok();
    }

    @Operation(summary = "管理员-审核配送员实名认证")
    @PutMapping("/api/admin/drivers/{id}/auth")
    public Result<Void> auditDriver(@PathVariable Long id, @Valid @RequestBody DriverAuditDTO dto) {
        userService.auditDriver(id, dto.getAuthStatus(), dto.getRemark());
        return Result.ok();
    }

    @Operation(summary = "管理员-删除配送员")
    @DeleteMapping("/api/admin/drivers/{id}")
    public Result<Void> deleteDriver(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.ok();
    }

    @Operation(summary = "管理员-新增普通用户")
    @PostMapping("/api/admin/users")
    public Result<Void> createUser(@RequestBody AdminUserDTO dto) {
        userService.createUser(dto, 2);
        return Result.ok();
    }

    @Operation(summary = "管理员-编辑用户")
    @PutMapping("/api/admin/users/{id}")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody AdminUserDTO dto) {
        userService.updateUser(id, dto);
        return Result.ok();
    }

    @Operation(summary = "管理员-删除普通用户")
    @DeleteMapping("/api/admin/users/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.ok();
    }

    @Operation(summary = "管理员-新增配送员")
    @PostMapping("/api/admin/drivers")
    public Result<Void> createDriver(@RequestBody AdminUserDTO dto) {
        userService.createUser(dto, 1);
        return Result.ok();
    }

    @Operation(summary = "管理员-编辑配送员")
    @PutMapping("/api/admin/drivers/{id}")
    public Result<Void> updateDriver(@PathVariable Long id, @RequestBody AdminUserDTO dto) {
        userService.updateUser(id, dto);
        return Result.ok();
    }

    // ===== 普通用户接口 =====

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/api/user/profile")
    public Result<UserVO> getProfile(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(userService.getUserInfo(loginUser.getUserId()));
    }

    @Operation(summary = "编辑个人资料")
    @PutMapping("/api/user/profile")
    public Result<Void> updateProfile(@AuthenticationPrincipal LoginUser loginUser,
                                       @RequestBody User user) {
        userService.updateProfile(loginUser.getUserId(), user);
        return Result.ok();
    }

    @Operation(summary = "地址列表")
    @GetMapping("/api/user/addresses")
    public Result<List<Address>> listAddresses(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(userService.listAddresses(loginUser.getUserId()));
    }

    @Operation(summary = "新增地址")
    @PostMapping("/api/user/addresses")
    public Result<Void> addAddress(@AuthenticationPrincipal LoginUser loginUser,
                                    @RequestBody Address address) {
        userService.saveAddress(loginUser.getUserId(), address);
        return Result.ok();
    }

    @Operation(summary = "编辑地址")
    @PutMapping("/api/user/addresses/{id}")
    public Result<Void> updateAddress(@AuthenticationPrincipal LoginUser loginUser,
                                       @PathVariable Long id, @RequestBody Address address) {
        address.setId(id);
        userService.updateAddress(loginUser.getUserId(), address);
        return Result.ok();
    }

    @Operation(summary = "删除地址")
    @DeleteMapping("/api/user/addresses/{id}")
    public Result<Void> deleteAddress(@AuthenticationPrincipal LoginUser loginUser,
                                       @PathVariable Long id) {
        userService.deleteAddress(loginUser.getUserId(), id);
        return Result.ok();
    }

    // ===== 配送员接口 =====

    @Operation(summary = "配送员-获取个人信息")
    @GetMapping("/api/driver/profile")
    public Result<UserVO> getDriverProfile(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(userService.getUserInfo(loginUser.getUserId()));
    }

    @Operation(summary = "配送员-编辑个人资料")
    @PutMapping("/api/driver/profile")
    public Result<Void> updateDriverProfile(@AuthenticationPrincipal LoginUser loginUser,
                                             @RequestBody User user) {
        userService.updateProfile(loginUser.getUserId(), user);
        return Result.ok();
    }

    @Operation(summary = "配送员-提交实名认证")
    @PostMapping("/api/driver/auth")
    public Result<Void> submitAuth(@AuthenticationPrincipal LoginUser loginUser,
                                    @RequestBody DriverAuthDTO dto) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DriverInfo> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DriverInfo>()
                        .eq(DriverInfo::getUserId, loginUser.getUserId());
        DriverInfo info = driverInfoMapper.selectOne(wrapper);
        if (info == null) {
            info = new DriverInfo();
            info.setUserId(loginUser.getUserId());
        }
        info.setIdCard(dto.getIdCard());
        info.setIdCardFront(dto.getIdCardFront());
        info.setIdCardBack(dto.getIdCardBack());
        info.setWorkArea(dto.getWorkArea());
        info.setAuthStatus(0);

        User user = new User();
        user.setRealName(dto.getRealName());
        userService.updateProfile(loginUser.getUserId(), user);

        if (info.getId() == null) driverInfoMapper.insert(info);
        else driverInfoMapper.updateById(info);
        return Result.ok();
    }

    @Operation(summary = "配送员-上报位置")
    @PostMapping("/api/driver/location")
    public Result<Void> reportLocation(@AuthenticationPrincipal LoginUser loginUser,
                                        @Valid @RequestBody LocationDTO dto) {
        DriverInfo info = driverInfoMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DriverInfo>()
                        .eq(DriverInfo::getUserId, loginUser.getUserId()));
        if (info != null) {
            info.setCurrentLat(dto.getLat());
            info.setCurrentLng(dto.getLng());
            info.setLocationTime(java.time.LocalDateTime.now());
            driverInfoMapper.updateById(info);
        }
        return Result.ok();
    }

    @Operation(summary = "配送员-切换在线状态")
    @PutMapping("/api/driver/online")
    public Result<Void> toggleOnline(@AuthenticationPrincipal LoginUser loginUser,
                                      @RequestBody Map<String, Integer> body) {
        DriverInfo info = driverInfoMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DriverInfo>()
                        .eq(DriverInfo::getUserId, loginUser.getUserId()));
        if (info != null) {
            info.setOnlineStatus(body.get("onlineStatus"));
            driverInfoMapper.updateById(info);
        }
        return Result.ok();
    }

    @Operation(summary = "配送员-查询自己绑定的车辆")
    @GetMapping("/api/driver/vehicle")
    public Result<VehicleVO> myVehicle(@AuthenticationPrincipal LoginUser loginUser) {
        VehicleDriver vd = vehicleDriverMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<VehicleDriver>()
                        .eq(VehicleDriver::getDriverId, loginUser.getUserId())
                        .eq(VehicleDriver::getStatus, 1));
        if (vd == null) return Result.ok(null);

        Vehicle v = vehicleMapper.selectById(vd.getVehicleId());
        if (v == null) return Result.ok(null);

        VehicleVO vo = new VehicleVO();
        vo.setId(v.getId());
        vo.setPlateNo(v.getPlateNo());
        vo.setType(v.getType());
        vo.setMaxLoad(v.getMaxLoad());
        vo.setStatus(v.getStatus());
        vo.setRemark(v.getRemark());
        return Result.ok(vo);
    }

    // ===== 公共接口 =====

    @Operation(summary = "上传头像")
    @PostMapping("/api/file/avatar")
    public Result<String> uploadAvatar(@AuthenticationPrincipal LoginUser loginUser,
                                        @RequestParam("file") MultipartFile file) {
        String url = fileUtil.upload(file, "avatar");
        User user = new User();
        user.setAvatar(url);
        userService.updateProfile(loginUser.getUserId(), user);
        return Result.ok(url);
    }
}
