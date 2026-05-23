package com.logistics.vo;

import lombok.Data;

@Data
public class LoginVO {

    private String token;
    private Long userId;
    private String username;
    private String realName;
    private String avatar;
    private Integer role;
    private String roleName;
}
