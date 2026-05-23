package com.logistics.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.logistics.common.enums.UserRole;
import com.logistics.dto.LoginDTO;
import com.logistics.dto.RegisterDTO;
import com.logistics.entity.DriverInfo;
import com.logistics.entity.User;
import com.logistics.exception.BusinessException;
import com.logistics.mapper.DriverInfoMapper;
import com.logistics.mapper.UserMapper;
import com.logistics.service.AuthService;
import com.logistics.util.JwtUtil;
import com.logistics.util.TokenBlacklist;
import com.logistics.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final DriverInfoMapper driverInfoMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenBlacklist tokenBlacklist;

    @Override
    public LoginVO login(LoginDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));

        if (user == null) {
            throw new BusinessException(400, "用户名或密码错误");
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(400, "用户名或密码错误");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }

        // 校验前端选择的角色与账号实际角色是否一致
        UserRole selectedRole = parseRoleFromString(dto.getRole());
        if (selectedRole == null || selectedRole.getCode() != user.getRole()) {
            throw new BusinessException(400, "登录身份与账号角色不匹配");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        UserRole role = UserRole.fromCode(user.getRole());

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setRoleName(role.getRoleName());
        return vo;
    }

    @Override
    @Transactional
    public void register(RegisterDTO dto) {
        long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException(400, "该手机号已注册");
        }

        // 解析注册角色，仅允许 USER 和 DRIVER
        UserRole role = UserRole.USER;
        if ("DRIVER".equalsIgnoreCase(dto.getRole())) {
            role = UserRole.DRIVER;
            if (dto.getIdCard() == null || dto.getIdCard().isBlank()) {
                throw new BusinessException(400, "配送员注册必须填写身份证号");
            }
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(role.getCode());
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getUsername());
        user.setStatus(1);
        userMapper.insert(user);

        // 配送员额外初始化 driver_info，authStatus=0 待审核
        if (role == UserRole.DRIVER) {
            DriverInfo info = new DriverInfo();
            info.setUserId(user.getId());
            info.setIdCard(dto.getIdCard());
            info.setWorkArea(dto.getWorkArea());
            info.setAuthStatus(0);
            info.setOnlineStatus(0);
            driverInfoMapper.insert(info);
        }
    }

    @Override
    public void logout(String token) {
        if (token == null || !jwtUtil.validateToken(token)) return;
        Date expiration = jwtUtil.getExpiration(token);
        tokenBlacklist.add(token, expiration.getTime());
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(400, "原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }

    /**
     * 将前端传入的角色字符串（admin/user/driver）转换为 UserRole 枚举。
     * @param role 前端角色标识
     * @return 对应枚举，无法识别时返回 null
     */
    private UserRole parseRoleFromString(String role) {
        if (role == null) return null;
        return switch (role.toLowerCase()) {
            case "admin"  -> UserRole.ADMIN;
            case "driver" -> UserRole.DRIVER;
            case "user"   -> UserRole.USER;
            default       -> null;
        };
    }
}
