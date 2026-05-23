package com.logistics.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserVO {

    private Long id;
    private String username;
    private Integer role;
    private String roleName;
    private String realName;
    private String phone;
    private String avatar;
    private Integer status;
    private LocalDateTime createTime;

    private Integer authStatus;
    private String authRemark;
    private String idCard;
    private String idCardFront;
    private String idCardBack;
    private String workArea;
    private Integer onlineStatus;
    private Double rating;
    private Integer totalOrders;
}
