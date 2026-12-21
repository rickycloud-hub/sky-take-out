package com.sky.controller.admin;

import com.sky.result.Result;
import com.sky.service.ShopService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端店铺相关接口
 */
@Slf4j
@RestController
@RequestMapping("/admin/shop")
@Api(tags = "管理端店铺相关接口")
public class AdminShopController {

    @Autowired
    private ShopService shopService;

    /**
     * 设置店铺营业状态
     *
     * @param status 店铺状态：1营业中，0打烊
     * @return 操作结果
     */
    @PutMapping("/{status}")
    @ApiOperation("设置店铺营业状态")
    public Result setShop(@PathVariable Integer status) {
        log.info("设置店铺营业状态：{}", status);
        shopService.setShopStatus(status);
        return Result.success();
    }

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
