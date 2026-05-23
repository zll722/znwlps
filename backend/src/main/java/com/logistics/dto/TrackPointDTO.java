package com.logistics.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;

@Data
public class TrackPointDTO {

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90", message = "纬度范围为-90到90")
    @DecimalMax(value = "90", message = "纬度范围为-90到90")
    private BigDecimal lat;

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180", message = "经度范围为-180到180")
    @DecimalMax(value = "180", message = "经度范围为-180到180")
    private BigDecimal lng;

    @Length(max = 200, message = "备注不超过200字符")
    private String remark;
}
