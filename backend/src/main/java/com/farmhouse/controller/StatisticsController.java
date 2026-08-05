package com.farmhouse.controller;

import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.Result;
import com.farmhouse.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 数据统计控制器
 * <p>
 * 提供运营仪表盘、营收趋势分析和菜品销量排行等统计查询。
 * 所有接口路径以 /api/statistics 为前缀。
 * 所有接口仅管理员（ADMIN）可访问，属于敏感运营数据。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * 校验当前用户是否为管理员，非管理员直接返回403
     */
    private void checkAdminRole() {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("无操作权限，仅管理员可查看统计数据");
        }
    }

    /**
     * 查询运营仪表盘数据
     * <p>
     * 功能：返回今日核心运营指标，包括今日营收、订单数、接待人次、
     *       待处理订单数和烹饪中订单数，以及环比昨日增长率。
     * 权限：仅管理员（ADMIN）可访问。
     *
     * @return Result — code=200，data=包含今日营收（todayRevenue）、今日订单数（todayOrderCount）、
     *         今日接待人次（todayGuestCount）、待处理订单数（pendingCount）、
     *         烹饪中订单数（cookingCount）、营收环比增长率（revenueGrowthRate）等指标的 Map
     */
    @GetMapping("/dashboard")
    public Result dashboard() {
        checkAdminRole();
        Map<String, Object> dashboardData = statisticsService.dashboard();
        return Result.ok(dashboardData);
    }

    /**
     * 查询营收趋势数据
     * <p>
     * 功能：按指定时间粒度统计已完成订单的营收总和，支持按天、按周、按月聚合。
     * 权限：仅管理员（ADMIN）可访问。
     *
     * @param type      统计粒度：DAY（按天）/ WEEK（按周）/ MONTH（按月）
     * @param startDate 统计开始日期（格式 yyyy-MM-dd）
     * @param endDate   统计结束日期（格式 yyyy-MM-dd）
     * @return Result — code=200，data=各时间段的营收数据列表，每项包含 date（日期/周/月标识）
     *         和 amount（该时段的营收金额）
     */
    @GetMapping("/revenue")
    public Result revenue(@RequestParam String type,
                          @RequestParam String startDate,
                          @RequestParam String endDate) {
        checkAdminRole();
        List<Map<String, Object>> revenueData = statisticsService.revenue(type, startDate, endDate);
        return Result.ok(revenueData);
    }

    /**
     * 查询菜品销量排行榜
     * <p>
     * 功能：统计指定时间范围内已完成订单中各菜品的销售总量，按销量降序排列。
     * 权限：仅管理员（ADMIN）可访问。
     *
     * @param startDate 统计开始日期（格式 yyyy-MM-dd）
     * @param endDate   统计结束日期（格式 yyyy-MM-dd）
     * @param limit     返回的排名数量上限，默认10
     * @return Result — code=200，data=菜品销量排行列表，每项包含 dishId（菜品ID）、
     *         dishName（菜品名称）、totalQuantity（该时段内总销量）
     */
    @GetMapping("/dish/ranking")
    public Result dishRanking(@RequestParam String startDate,
                              @RequestParam String endDate,
                              @RequestParam(defaultValue = "10") Integer limit) {
        checkAdminRole();
        List<Map<String, Object>> rankingData = statisticsService.dishRanking(startDate, endDate, limit);
        return Result.ok(rankingData);
    }
}
