package com.farmhouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.farmhouse.entity.Orders;
import com.farmhouse.mapper.OrderMapper;
import com.farmhouse.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 数据统计服务实现类
 * 提供仪表盘概览、营收趋势分析和菜品销量排名等运营统计功能
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    /** 订单数据访问层 */
    private final OrderMapper orderMapper;

    /** JDBC模板（用于执行复杂的聚合统计SQL） */
    private final JdbcTemplate jdbcTemplate;

    /** 日期格式化器：yyyy-MM-dd */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 查询运营仪表盘核心指标
     * 统计今日已完成订单的营收、订单数、接待人次
     * 统计当前待确认和烹饪中的订单数
     * 计算与昨日数据的环比增长率
     *
     * @return 仪表盘Map，包含以下字段：
     *         - todayRevenue: 今日营业额
     *         - todayOrderCount: 今日已完成订单数
     *         - todayGuestCount: 今日接待人次
     *         - pendingOrders: 待确认订单数
     *         - cookingOrders: 烹饪中订单数
     *         - revenueGrowth: 营收环比增长率（百分比字符串，如"+15.2%"）
     *         - orderGrowth: 订单数环比增长率
     *         - guestGrowth: 接待人次环比增长率
     */
    @Override
    public Map<String, Object> dashboard() {
        // 获取今日日期字符串
        String today = LocalDate.now().format(DATE_FORMATTER);
        // 获取昨日日期字符串（用于计算环比增长率）
        String yesterday = LocalDate.now().minusDays(1).format(DATE_FORMATTER);

        // 调用Mapper查询仪表盘核心指标
        Map<String, Object> dashboard = orderMapper.selectDashboard();

        // 查询昨日数据用于计算环比增长率
        Map<String, Object> yesterdayStats = queryYesterdayStats(yesterday);

        // 计算营收环比增长率
        BigDecimal todayRevenue = (BigDecimal) dashboard.getOrDefault("todayRevenue", BigDecimal.ZERO);
        BigDecimal yesterdayRevenue = (BigDecimal) yesterdayStats.getOrDefault("yesterdayRevenue", BigDecimal.ZERO);
        String revenueGrowth = calcGrowthRate(todayRevenue, yesterdayRevenue);

        // 计算订单数环比增长率
        long todayOrderCount = ((Number) dashboard.getOrDefault("todayOrderCount", 0L)).longValue();
        long yesterdayOrderCount = ((Number) yesterdayStats.getOrDefault("yesterdayOrderCount", 0L)).longValue();
        String orderGrowth = calcGrowthRate(todayOrderCount, yesterdayOrderCount);

        // 计算接待人次环比增长率
        long todayGuestCount = ((Number) dashboard.getOrDefault("todayGuestCount", 0L)).longValue();
        long yesterdayGuestCount = ((Number) yesterdayStats.getOrDefault("yesterdayGuestCount", 0L)).longValue();
        String guestGrowth = calcGrowthRate(todayGuestCount, yesterdayGuestCount);

        // 将增长率添加到仪表盘数据中
        dashboard.put("revenueGrowth", revenueGrowth);
        dashboard.put("orderGrowth", orderGrowth);
        dashboard.put("guestGrowth", guestGrowth);

        return dashboard;
    }

    /**
     * 查询指定日期已完成的订单统计数据（用于环比计算）
     *
     * @param date 目标日期（yyyy-MM-dd格式）
     * @return 包含yesterdayRevenue、yesterdayOrderCount、yesterdayGuestCount的Map
     */
    private Map<String, Object> queryYesterdayStats(String date) {
        // 查询指定日期已完成的订单：总金额、订单数、接待人次
        String sql = "SELECT " +
                "COALESCE(SUM(total_amount), 0) AS yesterdayRevenue, " +
                "COALESCE(COUNT(*), 0) AS yesterdayOrderCount, " +
                "COALESCE(SUM(guest_count), 0) AS yesterdayGuestCount " +
                "FROM orders WHERE status = 'COMPLETED' AND DATE(create_time) = ?";
        return jdbcTemplate.queryForMap(sql, date);
    }

    /**
     * 计算环比增长率（百分比）
     *
     * @param todayVal    今日数值
     * @param yesterdayVal 昨日数值
     * @return 增长率字符串，如 "+15.2%" 或 "-5.0%"；昨日为0时返回 "--"
     */
    private String calcGrowthRate(Number todayVal, Number yesterdayVal) {
        double today = todayVal.doubleValue();
        double yesterday = yesterdayVal.doubleValue();
        if (yesterday == 0) {
            // 昨日为0时，增长率无意义，返回占位符
            return today > 0 ? "+100.0%" : "0.0%";
        }
        // 计算增长率 = (今日 - 昨日) / 昨日 * 100
        double rate = ((today - yesterday) / yesterday) * 100;
        return (rate >= 0 ? "+" : "") + String.format("%.1f%%", rate);
    }

    /**
     * 查询营收趋势数据
     * 按指定时间粒度（DAY/WEEK/MONTH）分组统计已完成订单的营收总和
     *
     * @param type      统计粒度：DAY（按天）、WEEK（按周）、MONTH（按月）
     * @param startDate 统计开始日期（yyyy-MM-dd）
     * @param endDate   统计结束日期（yyyy-MM-dd）
     * @return 营收趋势数据列表，每项包含date（时间段标识）和amount（营收金额）
     */
    @Override
    public List<Map<String, Object>> revenue(String type, String startDate, String endDate) {
        String dateFormat;
        // 根据统计粒度选择日期格式化函数
        switch (type.toUpperCase()) {
            case "WEEK":
                // 按周统计：使用YEARWEEK函数，格式化如"2024年第3周"
                dateFormat = "CONCAT(YEAR(create_time), '年第', WEEK(create_time), '周')";
                break;
            case "MONTH":
                // 按月统计：使用DATE_FORMAT，格式化如"2024-01"
                dateFormat = "DATE_FORMAT(create_time, '%Y-%m')";
                break;
            case "DAY":
            default:
                // 按天统计：格式化如"2024-01-15"
                dateFormat = "DATE(create_time)";
                break;
        }

        // 构建动态SQL：按时间粒度分组统计已完成订单的营收
        String sql = "SELECT " + dateFormat + " AS date, " +
                "COALESCE(SUM(total_amount), 0) AS amount " +
                "FROM orders " +
                "WHERE status = 'COMPLETED' " +
                "AND create_time >= ? AND create_time <= ? " +
                "GROUP BY date " +
                "ORDER BY date ASC";

        return jdbcTemplate.queryForList(sql, startDate + " 00:00:00", endDate + " 23:59:59");
    }

    /**
     * 查询菜品销量排行榜
     * 统计指定时间范围内已完成订单中各菜品的销售总量
     * 按销售总量降序排列，返回前limit条
     *
     * @param startDate 统计开始日期（yyyy-MM-dd）
     * @param endDate   统计结束日期（yyyy-MM-dd）
     * @param limit     返回数量上限
     * @return 菜品销量排行列表，每项包含：
     *         - dishId: 菜品ID
     *         - dishName: 菜品名称
     *         - totalQuantity: 总销售数量
     */
    @Override
    public List<Map<String, Object>> dishRanking(String startDate, String endDate, Integer limit) {
        // JOIN order_item和orders表，筛选已完成订单，按菜品分组统计销量和营收
        // 注意：order_item 表的菜品名称列是 name（下单时快照），不是 dish_name
        String sql = "SELECT " +
                "oi.dish_id AS dishId, " +
                "oi.name AS name, " +
                "SUM(oi.quantity) AS salesCount, " +
                "SUM(oi.subtotal) AS revenue " +
                "FROM order_item oi " +
                "INNER JOIN orders o ON oi.order_id = o.id " +
                "WHERE o.status = 'COMPLETED' " +
                "AND o.create_time >= ? AND o.create_time <= ? " +
                "GROUP BY oi.dish_id, oi.name " +
                "ORDER BY salesCount DESC " +
                "LIMIT ?";

        return jdbcTemplate.queryForList(sql, startDate + " 00:00:00", endDate + " 23:59:59", limit);
    }
}
