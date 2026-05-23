package com.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterDTO {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度为6-20位")
    private String password;

    private String realName;

    /** 注册角色：USER（默认）或 DRIVER */
    private String role;

    /** 配送员身份证号（role=DRIVER 时必填） */
    private String idCard;

    /** 配送员工作区域（role=DRIVER 时选填） */
    private String workArea;
}
