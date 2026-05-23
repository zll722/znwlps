package com.logistics.service;

import com.logistics.dto.LoginDTO;
import com.logistics.dto.RegisterDTO;
import com.logistics.vo.LoginVO;

public interface AuthService {

    LoginVO login(LoginDTO dto);

    void register(RegisterDTO dto);

    void logout(String token);

    void changePassword(Long userId, String oldPassword, String newPassword);
}
