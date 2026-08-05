package com.farmhouse.service;

import java.util.List;
import java.util.Map;

/**
 * 数据统计服务接口
 * 提供运营仪表盘、营收趋势、菜品销量排行等统计分析能力
 */
public interface StatisticsService {

    /**
     * 查询运营仪表盘数据
     * 包含今日营收、订单数、接待人次、待处理/烹饪中订单数，以及环比昨日增长率
     *
     * @return 仪表盘核心指标Map
     */
    Map<String, Object> dashboard();

    /**
     * 查询营收趋势数据
     * 按指定时间粒度统计已完成订单的营收总和
     *
     * @param type      统计粒度：DAY=按天 WEEK=按周 MONTH=按月
     * @param startDate 统计开始日期（yyyy-MM-dd）
     * @param endDate   统计结束日期（yyyy-MM-dd）
     * @return 各时间段的营收数据列表，每项包含date（日期/周/月）和amount（营收金额）
     */
    List<Map<String, Object>> revenue(String type, String startDate, String endDate);

    /**
     * 查询菜品销量排行榜
     * 统计指定时间范围内已完成订单中各菜品的销售总量，降序排列
     *
     * @param startDate 统计开始日期（yyyy-MM-dd）
     * @param endDate   统计结束日期（yyyy-MM-dd）
     * @param limit     返回的排名数量上限
     * @return 菜品销量排行列表，每项包含dishId、dishName、totalQuantity（总销量）
     */
    List<Map<String, Object>> dishRanking(String startDate, String endDate, Integer limit);
}
