package com.sky.controller.user;

import com.sky.result.Result;
import com.sky.service.ShopService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端店铺相关接口
 */
@Slf4j
@RestController
@RequestMapping("/user/shop")
@Api(tags = "用户端店铺相关接口")
public class UserShopController {

    @Autowired
    private ShopService shopService;

    /**
     * 获取店铺营业状态
     *
     * @return 店铺营业状态
     */
    @GetMapping("/status")
    @ApiOperation("获取店铺营业状态")
    public Result<Integer> getShop() {
        log.info("获取店铺营业状态");
        return Result.success(shopService.getShopStatus());
    }
}
