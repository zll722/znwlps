package com.logistics.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

@Data
public class DriverAuditDTO {

    @NotNull(message = "认证状态不能为空")
    private Integer authStatus;

    @Length(max = 200, message = "备注不超过200字符")
    private String remark;
}
