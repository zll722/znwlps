package com.logistics.dto;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 管理员新增/编辑用户的请求 DTO
 */
@Data
public class AdminUserDTO {

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String username;

    /** 新增时必传，编辑时可选（传则重置密码） */
    private String password;

    private String realName;

    private String phone;
}
