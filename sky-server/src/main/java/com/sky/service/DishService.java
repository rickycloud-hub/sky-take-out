package com.sky.service;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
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
}
