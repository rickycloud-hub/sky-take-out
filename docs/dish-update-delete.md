# 菜品修改与删除功能说明

本文档记录苍穹外卖项目中「菜品修改、菜品删除、根据 id 查询菜品」的实现方式和注意事项。

## 一、已实现的接口

### 1. 根据 id 查询菜品

```http
GET /admin/dish/{id}
Header: token: <jwt>
```

返回 `DishVO`，包含菜品基础信息和关联口味列表 `flavors`。

### 2. 修改菜品

```http
PUT /admin/dish
Header: token: <jwt>
Content-Type: application/json
```

请求体使用 `DishDTO`，其中 `id` 为必填项，`flavors` 为修改后的完整口味列表。

示例：

```json
{
  "id": 71,
  "name": "修改后的菜品名称",
  "categoryId": 16,
  "price": 13.5,
  "image": "test2.jpg",
  "description": "修改后的描述",
  "status": 0,
  "flavors": [
    {
      "name": "甜度",
      "value": "[\"正常糖\"]"
    }
  ]
}
```

### 3. 批量删除菜品

```http
DELETE /admin/dish?ids=1,2,3
Header: token: <jwt>
```

也支持重复参数：

```http
DELETE /admin/dish?ids=1&ids=2&ids=3
```

## 二、涉及的文件

| 文件 | 说明 |
| --- | --- |
| `DishController` | 新增 `getById`、`update`、`delete` 接口 |
| `DishService` | 新增 `getByIdWithFlavor`、`updateWithFlavor`、`deleteBatch` 方法 |
| `DishServiceImpl` | 实现菜品查询、修改、批量删除业务逻辑 |
| `DishMapper` / `DishMapper.xml` | 新增 `getById`、`update`、`deleteByIds` |
| `DishFlavorMapper` / `DishFlavorMapper.xml` | 新增 `getByDishId`、`deleteByDishId`、`deleteByDishIds` |
| `SetmealDishMapper` / `SetmealDishMapper.xml` | 新增根据菜品 id 查询关联套餐 id 的方法 |

## 三、核心实现逻辑

### 1. 根据 id 查询菜品

1. 根据 id 查询 `dish` 表；
2. 根据菜品 id 查询 `dish_flavor` 表中的口味列表；
3. 使用 `BeanUtils.copyProperties` 将 `Dish` 转为 `DishVO`；
4. 将口味列表设置到 `DishVO.flavors` 中返回。

### 2. 修改菜品

整体在 `@Transactional` 事务中完成：

1. 将 `DishDTO` 属性拷贝到 `Dish`；
2. 调用 `DishMapper.update` 动态更新菜品信息；
3. 根据菜品 id 删除原来所有口味；
4. 将新口味列表设置 `dishId` 后批量插入。

采用「先删后插」的方式，前端提交完整口味列表即可，最简单也最不容易出现口味顺序和残留问题。

### 3. 批量删除菜品

整体在 `@Transactional` 事务中完成：

1. 遍历菜品 id，若存在起售中的菜品，抛出 `DeletionNotAllowedException`，提示「起售中的菜品不能删除」；
2. 查询 `setmeal_dish` 表，若菜品被套餐关联，抛出异常，提示「当前菜品关联了套餐,不能删除」；
3. 删除 `dish_flavor` 表中这些菜品对应的口味数据；
4. 删除 `dish` 表中的菜品数据。

## 四、需要注意的地方

### 1. 删除前必须做两层校验

- **起售状态校验**：只有停售（`status = 0`）的菜品才能删除；
- **套餐关联校验**：`setmeal_dish` 表中存在该菜品时不能删除。

批量删除时，只要有一个菜品不满足条件，整个批量删除都会失败并回滚。

### 2. 所属数据库表必须先存在

删除校验依赖 `setmeal_dish` 表，确保该表已存在且字段包含：

- `setmeal_id`
- `dish_id`

如果数据库中还没有套餐相关表，需要先执行项目 SQL 脚本。

### 3. 批量删除的参数格式

前端使用 axios 传数组时要注意序列化方式，后端需要的是：

```text
ids=1,2,3
```

或者：

```text
ids=1&ids=2&ids=3
```

如果前端传成了 `ids[]=1&ids[]=2`，Spring MVC 无法绑定到 `List<Long> ids`，需要前端调整参数序列化。

### 4. 口味表不能加 `@AutoFill`

`dish_flavor` 表没有创建时间、修改时间、修改人字段，而且 `insertBatch` 的参数是 `List<DishFlavor>`，不是单个实体对象。

不要给 `DishFlavorMapper.insertBatch` 加 `@AutoFill`，否则切面会把 `List` 当成实体反射调用 setter，导致运行时报错：

```text
NoSuchMethodException: setCreateTime
```

### 5. 公共字段由切面自动填充

`DishMapper.update` 已经加了：

```java
@AutoFill(OperationType.UPDATE)
```

因此 Service 层不需要手动设置 `updateTime`、`updateUser`，切面会在 Mapper 执行前自动填充。

`DishMapper.insert` 使用 `@AutoFill(OperationType.INSERT)`，自动填充创建时间、创建人、更新时间、修改人。

### 6. 动态更新时 null 字段不会被更新

`DishMapper.xml` 中的 `update` 使用 `<if test="... != null">` 动态 SQL。

因此：

- 前端传入 `null` 的字段不会被更新；
- 如果需要清空 `description`，应传空字符串 `""`，而不是不传或传 `null`；
- `id` 必须传，否则 `where id = #{id}` 无法定位记录。

### 7. 修改菜品采用口味全量替换

修改菜品时会删除原有口味再插入新口味。

如果前端只想修改菜品基础信息而不修改口味，需要在请求体中把原有 `flavors` 完整传回来；如果传空数组或 `null`，原有口味会被删除。

### 8. 查询详情返回的口味字段

`DishFlavor.value` 是字符串类型，通常前端传 JSON 数组字符串，例如：

```json
"value": "[\"不辣\",\"微辣\"]"
```

测试时注意 JSON 转义，否则请求体会解析失败并返回 400。

### 9. 根据 id 查询不会返回分类名称

`getByIdWithFlavor` 只查询了菜品和口味，没有关联查询分类表，因此返回的 `DishVO.categoryName` 为 `null`。

如果编辑页面需要展示分类名称，可扩展 SQL 关联 `category` 表；目前编辑页面通过 `categoryId` 回显分类即可。

### 10. 后续可以继续补充的功能

- 菜品起售/停售接口：`POST /admin/dish/status/{status}`
- 根据分类 id 查询菜品列表接口：`GET /admin/dish/list`
- 菜品分页查询中可按更新时间排序或按分类名称搜索

## 五、本地测试记录

已验证流程：

1. 新增一个起售状态菜品（`status = 1`），带两个口味；
2. 调用 `GET /admin/dish/{id}` 能查询到菜品和口味列表；
3. 删除起售中的菜品返回：
   ```json
   {"code":0,"msg":"起售中的菜品不能删除","data":null}
   ```
4. 调用 `PUT /admin/dish` 修改菜品名、价格、描述、状态并替换口味；
5. 再次查询详情，基础信息和口味列表均已更新；
6. 将菜品改为停售后执行 `DELETE /admin/dish?ids={id}` 删除成功；
7. 再次查询该菜品返回 `data: null`。

测试完成后已删除测试菜品，未遗留测试数据。
