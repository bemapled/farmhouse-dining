package com.farmhouse.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 订单提交请求数据传输对象
 * 包含用户提交订单时填写的就餐信息
 */
@Data
public class OrderSubmitDto {

    /** 就餐日期，格式为 yyyy-MM-dd，必填 */
    @NotBlank(message = "就餐日期不能为空")
    private String dineDate;

    /** 就餐时间段，如"午餐(11:00-14:00)"、"晚餐(17:00-21:00)"，必填 */
    @NotBlank(message = "就餐时间不能为空")
    private String dineTime;

    /** 用餐人数，必填，最小值1 */
    @NotNull(message = "用餐人数不能为空")
    private Integer guestCount;

    /** 桌型选择，如"大厅"、"包间"、"露台"，必填 */
    @NotBlank(message = "桌型不能为空")
    private String tableType;

    /** 联系人姓名，必填 */
    @NotBlank(message = "联系人姓名不能为空")
    private String contactName;

    /** 联系人手机号，必填，用于订单通知和联系 */
    @NotBlank(message = "联系电话不能为空")
    private String contactPhone;

    /** 订单备注信息，可选，如特殊饮食要求、忌口等 */
    private String remark;
}
