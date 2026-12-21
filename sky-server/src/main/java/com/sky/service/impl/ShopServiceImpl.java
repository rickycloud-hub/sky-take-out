package com.sky.service.impl;

import com.sky.constant.StatusConstant;
import com.sky.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 店铺业务层
 */
@Service
public class ShopServiceImpl implements ShopService {

    /**
     * Redis 中存储店铺营业状态的 key
     */
    private static final String SHOP_STATUS_KEY = "SHOP_STATUS";

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 设置店铺营业状态
     *
     * @param status 店铺状态：1营业中，0打烊
     */
    @Override
    public void setShopStatus(Integer status) {
        stringRedisTemplate.opsForValue().set(SHOP_STATUS_KEY, String.valueOf(status));
    }

    /**
     * 获取店铺营业状态，未设置时默认打烊
     *
     * @return 店铺状态：1营业中，0打烊
     */
    @Override
    public Integer getShopStatus() {
        String status = stringRedisTemplate.opsForValue().get(SHOP_STATUS_KEY);
        return status == null ? StatusConstant.DISABLE : Integer.valueOf(status);
    }
}
