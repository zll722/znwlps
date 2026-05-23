package com.logistics.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.common.PageResult;
import com.logistics.common.enums.UserRole;
import com.logistics.dto.AdminUserDTO;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.Address;
import com.logistics.entity.DriverInfo;
import com.logistics.entity.User;
import com.logistics.exception.BusinessException;
import com.logistics.mapper.AddressMapper;
import com.logistics.mapper.DriverInfoMapper;
import com.logistics.mapper.UserMapper;
import com.logistics.service.UserService;
import com.logistics.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final DriverInfoMapper driverInfoMapper;
    private final AddressMapper addressMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<UserVO> pageUsers(PageQueryDTO query, Integer role) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(role != null, User::getRole, role)
                .like(StringUtils.hasText(query.getKeyword()),
                        User::getRealName, query.getKeyword())
                .eq(query.getStatus() != null, User::getStatus, query.getStatus())
                .orderByDesc(User::getCreateTime);

        Page<User> page = userMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);

        List<UserVO> records = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records, page.getCurrent(), page.getSize());
    }

    @Override
    public void updateUserStatus(Long userId, Integer status) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Override
    public void deleteUser(Long userId) {
        userMapper.deleteById(userId);
    }

    @Override
    public UserVO getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        return toVO(user);
    }

    @Override
    public void updateProfile(Long userId, User updateUser) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (StringUtils.hasText(updateUser.getRealName())) user.setRealName(updateUser.getRealName());
        if (StringUtils.hasText(updateUser.getPhone())) user.setPhone(updateUser.getPhone());
        if (StringUtils.hasText(updateUser.getAvatar())) user.setAvatar(updateUser.getAvatar());
        userMapper.updateById(user);
    }

    @Override
    public List<Address> listAddresses(Long userId) {
        return addressMapper.selectList(new LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, userId)
                .orderByDesc(Address::getIsDefault)
                .orderByDesc(Address::getCreateTime));
    }

    @Override
    @Transactional
    public void saveAddress(Long userId, Address address) {
        address.setUserId(userId);
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            addressMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Address>()
                    .eq(Address::getUserId, userId).set(Address::getIsDefault, 0));
        }
        addressMapper.insert(address);
    }

    @Override
    @Transactional
    public void updateAddress(Long userId, Address address) {
        Address existing = addressMapper.selectById(address.getId());
        if (existing == null || !existing.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在或无权限");
        }
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            addressMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Address>()
                    .eq(Address::getUserId, userId).set(Address::getIsDefault, 0));
        }
        address.setUserId(userId);
        addressMapper.updateById(address);
    }

    @Override
    public void deleteAddress(Long userId, Long addressId) {
        Address address = addressMapper.selectById(addressId);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在或无权限");
        }
        addressMapper.deleteById(addressId);
    }

    @Override
    public UserVO auditDriver(Long driverId, Integer authStatus, String remark) {
        DriverInfo driverInfo = driverInfoMapper.selectOne(
                new LambdaQueryWrapper<DriverInfo>().eq(DriverInfo::getUserId, driverId));
        if (driverInfo == null) throw new BusinessException("配送员信息不存在");
        driverInfo.setAuthStatus(authStatus);
        driverInfo.setAuthRemark(remark);
        driverInfoMapper.updateById(driverInfo);
        return getUserInfo(driverId);
    }

    @Override
    @Transactional
    public void createUser(AdminUserDTO dto, Integer role) {
        long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));
        if (count > 0) throw new BusinessException(400, "该手机号已注册");
        if (!StringUtils.hasText(dto.getPassword())) throw new BusinessException(400, "密码不能为空");

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(role);
        user.setRealName(dto.getRealName());
        user.setPhone(StringUtils.hasText(dto.getPhone()) ? dto.getPhone() : dto.getUsername());
        user.setStatus(1);
        userMapper.insert(user);

        if (role == UserRole.DRIVER.getCode()) {
            DriverInfo info = new DriverInfo();
            info.setUserId(user.getId());
            info.setAuthStatus(0);
            info.setOnlineStatus(0);
            driverInfoMapper.insert(info);
        }
    }

    @Override
    public void updateUser(Long userId, AdminUserDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (StringUtils.hasText(dto.getRealName())) user.setRealName(dto.getRealName());
        if (StringUtils.hasText(dto.getPhone())) user.setPhone(dto.getPhone());
        if (StringUtils.hasText(dto.getPassword())) {
            if (dto.getPassword().length() < 6) throw new BusinessException(400, "密码长度不能少于6位");
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        userMapper.updateById(user);
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRole(user.getRole());
        vo.setRoleName(UserRole.fromCode(user.getRole()).getDesc());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());

        if (user.getRole() == UserRole.DRIVER.getCode()) {
            DriverInfo info = driverInfoMapper.selectOne(
                    new LambdaQueryWrapper<DriverInfo>().eq(DriverInfo::getUserId, user.getId()));
            if (info != null) {
                vo.setAuthStatus(info.getAuthStatus());
                vo.setAuthRemark(info.getAuthRemark());
                vo.setIdCard(info.getIdCard());
                vo.setIdCardFront(info.getIdCardFront());
                vo.setIdCardBack(info.getIdCardBack());
                vo.setWorkArea(info.getWorkArea());
                vo.setOnlineStatus(info.getOnlineStatus());
                vo.setRating(info.getRating() != null ? info.getRating().doubleValue() : 5.0);
                vo.setTotalOrders(info.getTotalOrders());
            }
        }
        return vo;
    }
}
