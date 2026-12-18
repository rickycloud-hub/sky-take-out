package com.sky.service;

import com.sky.dto.DishDTO;

public interface DishService {

    /**
     * 新增菜品及其口味
     *
     * @param dishDTO 菜品信息及口味列表
     */
    void saveWithFlavor(DishDTO dishDTO);
}
