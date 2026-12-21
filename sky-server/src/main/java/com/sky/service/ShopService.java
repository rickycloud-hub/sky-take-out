package com.sky.service;

public interface ShopService {

    /**
     * 设置店铺营业状态
     *
     * @param status 店铺状态：1营业中，0打烊
     */
    void setShopStatus(Integer status);

    /**
     * 获取店铺营业状态
     *
     * @return 店铺状态：1营业中，0打烊
     */
    Integer getShopStatus();
}
