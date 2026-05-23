package com.logistics.common.enums;

public enum UserRole {
    ADMIN(0, "ROLE_ADMIN", "管理员"),
    DRIVER(1, "ROLE_DRIVER", "配送员"),
    USER(2, "ROLE_USER", "普通用户");

    private final int code;
    private final String roleName;
    private final String desc;

    UserRole(int code, String roleName, String desc) {
        this.code = code;
        this.roleName = roleName;
        this.desc = desc;
    }

    public int getCode() { return code; }
    public String getRoleName() { return roleName; }
    public String getDesc() { return desc; }

    public static UserRole fromCode(int code) {
        for (UserRole r : values()) {
            if (r.code == code) return r;
        }
        return USER;
    }
}
