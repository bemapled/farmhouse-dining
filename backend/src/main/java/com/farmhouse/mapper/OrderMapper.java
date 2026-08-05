package com.farmhouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 订单数据访问层
 * 提供订单分页查询、仪表盘统计等能力
 */
@Mapper
public interface OrderMapper extends BaseMapper<Orders> {

    /**
     * 动态条件分页查询订单列表（LEFT JOIN 用户表获取用户信息）
     *
     * @param page      MyBatis-Plus分页对象
     * @param userId    用户ID，为null则不过滤
     * @param status    订单状态，为null或空则不过滤
     * @param orderNo   订单编号模糊搜索，为null或空则不过滤
     * @param startDate 下单开始日期（yyyy-MM-dd），为null则不过滤
     * @param endDate   下单结束日期（yyyy-MM-dd），为null则不过滤
     * @return 包含用户信息的订单分页结果
     */
    @Select("<script>" +
            "SELECT o.id, " +
            "o.order_no AS orderNo, " +
            "o.user_id AS userId, " +
            "o.dine_date AS dineDate, " +
            "o.dine_time AS dineTime, " +
            "o.guest_count AS guestCount, " +
            "o.table_type AS tableType, " +
            "o.contact_name AS contactName, " +
            "o.contact_phone AS contactPhone, " +
            "o.total_amount AS totalAmount, " +
            "o.pay_amount AS payAmount, " +
            "o.status, o.remark, " +
            "o.cancel_reason AS cancelReason, " +
            "o.create_time AS createTime, " +
            "o.confirm_time AS confirmTime, " +
            "o.complete_time AS completeTime, " +
            "o.cancel_time AS cancelTime, " +
            "u.name AS customerName, " +
            "u.phone AS customerPhone " +
            "FROM orders o " +
            "LEFT JOIN user u ON o.user_id = u.id " +
            "<where>" +
            "  <if test='userId != null'>AND o.user_id = #{userId}</if>" +
            "  <if test='status != null and status != \"\"'>AND o.status = #{status}</if>" +
            "  <if test='orderNo != null and orderNo != \"\"'>AND o.order_no LIKE CONCAT('%', #{orderNo}, '%')</if>" +
            "  <if test='startDate != null and startDate != \"\"'>AND DATE(o.create_time) &gt;= #{startDate}</if>" +
            "  <if test='endDate != null and endDate != \"\"'>AND DATE(o.create_time) &lt;= #{endDate}</if>" +
            "</where>" +
            "ORDER BY o.create_time DESC" +
            "</script>")
    Page<Map<String, Object>> selectPageWithUser(@Param("page") Page<Orders> page,
                                                  @Param("userId") Long userId,
                                                  @Param("status") String status,
                                                  @Param("orderNo") String orderNo,
                                                  @Param("startDate") String startDate,
                                                  @Param("endDate") String endDate);

    /**
     * 查询运营仪表盘核心指标
     * 统计今日已完成的订单数、营业额、接待人次，以及当前待处理和烹饪中的订单数
     *
     * @return 包含以下字段的Map：todayRevenue（今日营业额）、todayOrderCount（今日订单数）、
     *         todayGuestCount（今日接待人次）、pendingOrders（待处理订单数）、cookingOrders（烹饪中订单数）
     */
    @Select("SELECT " +
            "  COALESCE(SUM(CASE WHEN o.status = 'COMPLETED' AND DATE(o.create_time) = CURDATE() THEN o.total_amount ELSE 0 END), 0) AS todayRevenue, " +
            "  COALESCE(COUNT(CASE WHEN o.status = 'COMPLETED' AND DATE(o.create_time) = CURDATE() THEN 1 END), 0) AS todayOrderCount, " +
            "  COALESCE(SUM(CASE WHEN o.status = 'COMPLETED' AND DATE(o.create_time) = CURDATE() THEN o.guest_count ELSE 0 END), 0) AS todayGuestCount, " +
            "  COALESCE(COUNT(CASE WHEN o.status = 'PENDING_CONFIRM' THEN 1 END), 0) AS pendingOrders, " +
            "  COALESCE(COUNT(CASE WHEN o.status = 'COOKING' THEN 1 END), 0) AS cookingOrders " +
            "FROM orders o")
    Map<String, Object> selectDashboard();
}
