package com.farmhouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.entity.Dish;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 菜品数据访问层
 * 提供菜品分页查询及动态条件筛选能力
 */
@Mapper
public interface DishMapper extends BaseMapper<Dish> {

    /**
     * 动态条件分页查询菜品列表（LEFT JOIN 菜品分类表获取分类名称）
     *
     * @param page       MyBatis-Plus分页对象
     * @param categoryId 菜品分类ID，为null则不过滤
     * @param name       菜品名称模糊搜索关键字，为null或空则不过滤
     * @param status     菜品状态（0=下架 1=上架），为null则不过滤
     * @param isSeasonal 是否时令菜品（0=否 1=是），为null则不过滤
     * @param sortBy     排序方式（price_asc=价格升序 price_desc=价格降序 sales_desc=销量降序）
     * @return 包含分类名称的菜品分页结果，每行数据结构为Map
     */
    @Select("<script>" +
            "SELECT d.id, d.name, " +
            "d.category_id AS categoryId, " +
            "d.price, d.image, d.description, " +
            "d.spicy_level AS spicyLevel, " +
            "d.serving_size AS servingSize, " +
            "d.is_seasonal AS isSeasonal, " +
            "d.seasonal_note AS seasonalNote, " +
            "d.sales_count AS salesCount, " +
            "d.status, " +
            "d.create_time AS createTime, " +
            "d.update_time AS updateTime, " +
            "dc.name AS categoryName " +
            "FROM dish d " +
            "LEFT JOIN dish_category dc ON d.category_id = dc.id " +
            "<where>" +
            "  <if test='categoryId != null'>AND d.category_id = #{categoryId}</if>" +
            "  <if test='name != null and name != \"\"'>AND d.name LIKE CONCAT('%', #{name}, '%')</if>" +
            "  <if test='status != null'>AND d.status = #{status}</if>" +
            "  <if test='isSeasonal != null'>AND d.is_seasonal = #{isSeasonal}</if>" +
            "  AND d.is_deleted = 0" +
            "</where>" +
            "<choose>" +
            "  <when test='sortBy == \"price_asc\"'>ORDER BY d.price ASC</when>" +
            "  <when test='sortBy == \"price_desc\"'>ORDER BY d.price DESC</when>" +
            "  <when test='sortBy == \"sales_desc\"'>ORDER BY d.sales_count DESC</when>" +
            "  <otherwise>ORDER BY d.create_time DESC</otherwise>" +
            "</choose>" +
            "</script>")
    Page<Map<String, Object>> selectPageWithCategory(@Param("page") Page<Dish> page,
                                                      @Param("categoryId") Long categoryId,
                                                      @Param("name") String name,
                                                      @Param("status") Integer status,
                                                      @Param("isSeasonal") Integer isSeasonal,
                                                      @Param("sortBy") String sortBy);
}
