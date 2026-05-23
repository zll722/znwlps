package com.logistics.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;

@Data
public class OrderCreateDTO {

    @NotBlank(message = "寄件人姓名不能为空")
    @Length(min = 2, max = 50, message = "姓名长度2-50字符")
    private String senderName;

    @NotBlank(message = "寄件人电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "寄件人手机号格式不正确")
    private String senderPhone;

    @NotBlank(message = "寄件地址不能为空")
    @Length(max = 200, message = "地址不超过200字符")
    private String senderAddress;

    @DecimalMin(value = "-90", message = "寄件纬度范围-90到90")
    @DecimalMax(value = "90", message = "寄件纬度范围-90到90")
    private BigDecimal senderLat;

    @DecimalMin(value = "-180", message = "寄件经度范围-180到180")
    @DecimalMax(value = "180", message = "寄件经度范围-180到180")
    private BigDecimal senderLng;

    @NotBlank(message = "收件人姓名不能为空")
    @Length(min = 2, max = 50, message = "姓名长度2-50字符")
    private String receiverName;

    @NotBlank(message = "收件人电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "收件人手机号格式不正确")
    private String receiverPhone;

    @NotBlank(message = "收件地址不能为空")
    @Length(max = 200, message = "地址不超过200字符")
    private String receiverAddress;

    @DecimalMin(value = "-90", message = "收件纬度范围-90到90")
    @DecimalMax(value = "90", message = "收件纬度范围-90到90")
    private BigDecimal receiverLat;

    @DecimalMin(value = "-180", message = "收件经度范围-180到180")
    @DecimalMax(value = "180", message = "收件经度范围-180到180")
    private BigDecimal receiverLng;

    private String itemType;

    @DecimalMin(value = "0.01", message = "重量最小0.01kg")
    @DecimalMax(value = "1000", message = "重量最大1000kg")
    private BigDecimal weight;

    private String volume;

    @Length(max = 200, message = "备注不超过200字符")
    private String remark;
}
