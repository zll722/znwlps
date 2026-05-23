package com.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DriverAuthDTO {

    @NotBlank(message = "真实姓名不能为空")
    private String realName;

    @NotBlank(message = "身份证号不能为空")
    private String idCard;

    @NotBlank(message = "身份证正面图片不能为空")
    private String idCardFront;

    @NotBlank(message = "身份证背面图片不能为空")
    private String idCardBack;

    private String workArea;
}
