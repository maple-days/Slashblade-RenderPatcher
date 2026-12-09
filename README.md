<p align="center">
  <a href="https://github.com/maple-days"><img src="https://github.com/maple-days.png?size=96" width="56" alt="Maple Days"></a>
</p>

<p align="center">
  <sub><b>Maple Days</b> · 《打脸日常》整合包工具 · Minecraft 1.12.2</sub>
</p>

# Slashblade Patcher

拔刀剑的**客户端渲染修正**。目前只做一件事：修掉第一人称下「同一把刀被画两次」。

## 症状

自己拿着拔刀剑、摄像头在第一人称，只要视野里出现**另一个拿着拔刀剑的实体**
（女仆、别的玩家……），自己手上就会多出一把刀，角度略不同，FOV 越大分得越开。

第三人称、或者视野里没有别的持刀实体时，不出现。

## 成因

别人的手持物同样会走 `BladeSpecialRender.renderByItem` → `render()`，
而 `render()` 这一段只按「变换类型」分流，完全不区分「这是谁的刀」：

```java
if (type == THIRD_PERSON_LEFT_HAND || THIRD_PERSON_RIGHT_HAND
        || FIRST_PERSON_LEFT_HAND || FIRST_PERSON_RIGHT_HAND || NONE) {
    if (BladeModel.user == null) return false;
    ...
    if (checkRenderNaked()) renderNaked();
    else BladeFirstPersonRender.getInstance().render();   // ← 问题在这
    return false;
}
```

女仆/朋友手里的刀是 `THIRD_PERSON_*`，也会走到这一支，于是调用
`BladeFirstPersonRender.render()`。而它只判断「摄像机是不是第一人称」：

```java
if (!(mc.gameSettings.thirdPersonView == 0 && ...)) return;
...
GlStateManager.loadIdentity();      // 直接在当前视口空间里画
...固定位移 / 旋转 / 缩放...
layer.doRenderLayer(mc.player, ...) // 画的是「本地玩家」的刀
```

于是：你第一人称看着别人 → 他手里的刀触发了这次调用 → 函数画的是**你的刀** →
你的手上出现第二把。

别人自己那把刀不受影响：它由挂在各自 `RenderLivingBase` 上的 `LayerSlashBlade` 绘制
（`CoreProxyClient` 里对 `RenderManager` 中所有 `RenderLivingBase` 都 `addLayer`）。

## 补法

在调用 `BladeFirstPersonRender.render()` 之前，确认当前渲染的确实是本地玩家：

```java
@Redirect(method = "render()Z",
          at = @At(value = "INVOKE",
                   target = "L.../BladeFirstPersonRender;render()V"))
private void onlyForLocalPlayer(BladeFirstPersonRender firstPerson) {
    if (BladeRenderState.isRenderingLocalPlayer()) firstPerson.render();
}
```

判断依据是 `BladeModel.user` —— 渲染自己手上那把刀时它等于 `mc.player`，
渲染别人时是那个实体。该字段是包私有，用反射读一次并缓存；读不到就退回原行为，
宁可重复也不丢刀。

别人的刀照旧由各自的 layer 绘制，所以跳过这一路不会让女仆手里的刀消失。

## 兼容性

| 项 | 值 |
|---|---|
| Minecraft | 1.12.2 |
| 加载器 | Forge 14.23.5.2847+ / Cleanroom |
| 前置 | SlashBlade（`required-after:flammpfeil.slashblade`） |
| 环境 | 仅客户端（mixin 配置写在 `client` 列表） |
| Mixin | Cleanroom 自带的 **mixinbooter**，通过 `ILateMixinLoader` 注册，不需要 coremod |

## 构建

`libs/slashblade.jar` 需自行放入（编译期依赖，不入库）：

```bash
./gradlew build
# 产物：build/libs/slashbladepatcher-<version>.jar
```

## 许可

MIT
