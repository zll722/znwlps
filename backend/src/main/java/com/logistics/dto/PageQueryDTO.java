package com.logistics.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.util.List;

@Data
public class PageQueryDTO {

    @Min(value = 1, message = "页码最小为1")
    private Integer current = 1;

    @Min(value = 1, message = "每页条数最小为1")
    @Max(value = 100, message = "每页条数最多为100")
    private Integer size = 10;

    private String keyword;
    private Integer status;
    private List<Integer> statusList;
    private String startTime;
    private String endTime;
}
