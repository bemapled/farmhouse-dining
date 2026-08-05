package com.farmhouse.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单实体类
 * <p>
 * 对应数据库中的 orders 表（使用 @TableName("orders") 避免与SQL关键字 ORDER 冲突）。
 * 存储顾客的用餐预订订单，包含就餐信息、金额、订单状态等核心业务数据。
 * 订单状态流转：PENDING_CONFIRM -> CONFIRMED -> COOKING -> COMPLETED
 *               任意非终态 -> CANCELLED
 */
@Data
@TableName("orders")
public class Orders {

    /**
     * 订单主键ID
     * 使用雪花算法（ASSIGN_ID）自动生成全局唯一ID。
     * 序列化为 JSON 时转成字符串返回，避免前端 JS Number 精度丢失
     * （雪花ID超过 2^53，前端解析后末位失真会导致按ID操作订单时查无此单）。
     */
    @TableId(type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 订单编号
     * 业务层面唯一标识，格式如：FD202408040001（FD + 日期 + 序号）
     * 用于顾客查询订单和员工核验订单
     */
    private String orderNo;

    /**
     * 下单用户ID
     * 关联 user 表的主键，记录哪个用户创建的订单
     */
    private Long userId;

    /**
     * 用餐日期
     * 顾客预订的就餐日期，格式：yyyy-MM-dd
     */
    private LocalDate dineDate;

    /**
     * 用餐时段
     * LUNCH：午餐时段（通常11:00-14:00）
     * DINNER：晚餐时段（通常17:00-21:00）
     */
    private String dineTime;

    /**
     * 用餐人数
     * 预订的顾客数量，用于安排桌位和备餐量
     */
    private Integer guestCount;

    /**
     * 桌位类型/用餐区域
     * PRIVATE_ROOM：包间（私密性好，适合家庭聚会、商务宴请）
     * HALL：大厅（热闹，适合普通聚餐）
     * OUTDOOR：户外（环境好，适合天气好的时候）
     */
    private String tableType;

    /**
     * 联系人姓名
     * 预订人的真实姓名，用于到店核验身份
     */
    private String contactName;

    /**
     * 联系人电话
     * 预订人的联系电话，用于农家院与顾客确认订单信息
     */
    private String contactPhone;

    /**
     * 订单总金额（原价合计）
     * 所有菜品单价乘以数量的总和，不含优惠折扣
     */
    private BigDecimal totalAmount;

    /**
     * 实际支付金额
     * 扣除优惠折扣后顾客实际需要支付的金额
     */
    private BigDecimal payAmount;

    /**
     * 订单状态
     * PENDING_CONFIRM：待确认（顾客已提交，等待农家院确认）
     * CONFIRMED：已确认（农家院已确认预订，进入备餐阶段）
     * COOKING：烹饪中（后厨正在烹饪菜品）
     * COMPLETED：已完成（顾客用餐完毕，订单结束）
     * CANCELLED：已取消（订单被取消，需记录取消原因）
     */
    private String status;

    /**
     * 订单备注
     * 顾客填写的特殊需求，例如：不要香菜、少盐、需要儿童座椅等
     */
    private String remark;

    /**
     * 取消原因
     * 当订单状态为 CANCELLED 时，记录取消的具体原因
     * 可用于统计分析，改进服务质量
     */
    private String cancelReason;

    /**
     * 订单创建时间
     * 由 MyBatis-Plus 在插入数据时自动填充当前时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 订单确认时间
     * 农家院确认预订的时间点，用于统计响应速度
     */
    private LocalDateTime confirmTime;

    /**
     * 订单完成时间
     * 顾客用餐完毕的时间点，用于统计翻台率和用餐时长
     */
    private LocalDateTime completeTime;

    /**
     * 订单取消时间
     * 订单被取消的时间点，用于分析取消高峰期
     */
    private LocalDateTime cancelTime;

    /**
     * 更新时间
     * 记录最后一次修改的时间，由应用层手动设置
     */
    private LocalDateTime updateTime;

    /**
     * 订单明细列表（非数据库字段，仅用于数据传输）
     * 查询订单详情时动态组装，不映射到数据库表
     */
    @TableField(exist = false)
    private List<OrderItem> orderItems;
}
