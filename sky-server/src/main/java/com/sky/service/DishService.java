package com.sky.service;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.result.PageResult;
import com.sky.vo.DishVO;

import java.util.List;

public interface DishService {

    /**
     * 新增菜品及其口味
     *
     * @param dishDTO 菜品信息及口味列表
     */
    void saveWithFlavor(DishDTO dishDTO);

    /**
     * 菜品分页查询
     *
     * @param dishPageQueryDTO 分页查询参数
     * @return 分页查询结果
     */
    PageResult pageQuery(DishPageQueryDTO dishPageQueryDTO);

    /**
     * 根据id查询菜品及口味
     *
     * @param id 菜品id
     * @return 菜品详情
     */
    DishVO getByIdWithFlavor(Long id);

    /**
     * 修改菜品及其口味
     *
     * @param dishDTO 菜品信息及口味列表
     */
    void updateWithFlavor(DishDTO dishDTO);

    /**
     * 批量删除菜品
     *
     * @param ids 菜品id列表
     */
    void deleteBatch(List<Long> ids);

    /**
     * 条件查询菜品和口味
     *
     * @param dish 查询条件
     * @return 菜品及口味列表
     */
    List<DishVO> listWithFlavor(Dish dish);

    /**
     * 根据分类id查询起售中的菜品
     *
     * @param categoryId 分类id
     * @return 菜品列表
     */
    List<Dish> list(Long categoryId);

    /**
     * 根据分类id查询菜品菜单，优先从 Redis 缓存获取
     *
     * @param categoryId 分类id
     * @return 菜品及口味列表
     */
    List<DishVO> listDishByCategory(Long categoryId);
}
