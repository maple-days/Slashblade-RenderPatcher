<p align="center">
  <a href="https://github.com/maple-days"><img src="https://github.com/maple-days.png?size=96" width="56" alt="Maple Days"></a>
</p>

<p align="center">
  <sub><b>Maple Days</b> · 《打脸日常》整合包工具 · Minecraft 1.12.2</sub>
</p>

# Slashblade Render Patcher

修掉 SlashBlade 在**第一人称下把自己的刀画两遍**的问题。

纯客户端补丁，不注册任何物品、方块或命令，不改任何玩法数值。

<img width="1920" height="991" alt="image" src="https://github.com/user-attachments/assets/58926ba7-5ae5-45fc-97b4-0529bea5e94c" />

---

## 症状

自己拿着拔刀剑、摄像头在第一人称，只要视野里出现**另一个拿着拔刀剑的实体**
（女仆、别的玩家……），自己手上就会多出一把刀。

- 两把握刀角度略有差异，FOV 越大分得越开
- 第三人称不出现
- 视野里没有别的持刀实体时也不出现

这个 bug 不只是某个整合包里的特例 —— 官方原版环境下，多人游戏里和朋友互相看着
就会复现。

## 成因

别人的手持物同样会走 `BladeSpecialRender.renderByItem` → `render()`，
而 `render()` 这一段只按「变换类型」分流，**完全不区分这是谁的刀**：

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

女仆/朋友手里的刀是 `THIRD_PERSON_*`，同样掉进这一支，于是调用
`BladeFirstPersonRender.render()`。而那个方法只判断**摄像机模式**：

```java
if (!(mc.gameSettings.thirdPersonView == 0 && ...)) return;
...
GlStateManager.loadIdentity();      // 直接在当前视口空间里画
...固定位移 / 旋转 / 缩放...
layer.doRenderLayer(mc.player, ...) // 画的是「本地玩家」的刀
```

于是链条变成：

> 你第一人称看着别人 → 他手里的刀触发这次调用 → 函数画的是**你的刀** → 你手上多一把

别人自己那把刀不受影响：它由挂在各自 `RenderLivingBase` 上的 `LayerSlashBlade` 绘制
（`CoreProxyClient` 对 `RenderManager` 里所有 `RenderLivingBase` 都 `addLayer`）。

## 修复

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
渲染别人时是那个实体。该字段是包私有，反射读取一次并缓存；
**读不到就退回原行为**，宁可重复也不丢刀。

别人的刀仍由各自的 `LayerSlashBlade` 绘制，跳过这一路不会让女仆手里的刀消失。

## 安装

1. 装好 **SlashBlade**（`flammpfeil.slashblade`）
2. 把 `Slashblade-RenderPatcher-<version>.jar` 放进 `mods/`
3. 启动即可，无配置项

Mixin 通过 Cleanroom 自带的 **mixinbooter**（`ILateMixinLoader`）注册，
**不需要** MixinBooter、不需要 coremod、不需要在清单里写 `MixinConfigs`。

## 兼容性

| 项 | 值 |
|---|---|
| Minecraft | 1.12.2 |
| 加载器 | Forge 14.23.5.2847+ / Cleanroom |
| 前置 | SlashBlade（`required-after:flammpfeil.slashblade`） |
| 环境 | 仅客户端（mixin 配置列在 `client` 下，服务端不加载） |
| 与 SlashBlade 版本 | 针对 `mc1.12-r33` 验证；换版本后若注入点变化会**在日志里直接报错**，不会静默失效 |

## 构建

编译期依赖 `libs/slashblade.jar`，需自行放入（不入库）：

```bash
./gradlew build
# 产物：build/libs/Slashblade-RenderPatcher-<version>.jar
```

## 已知未处理

`LayerSlashBlade.render` 在 `combo.mainHandCombo != null`（`Force1` / `Force2` /
`Force6` / `Stinger`）时会无条件把 `handsLoop` 设为 2，而只有副手真的拿着刀才设置
`doOffhandRender`。副手为空时第 0 轮循环两个分支都不进，理论上也会重复绘制一次。

这与本补丁修的现象无关，也尚未在实际游戏里复现确认，所以暂不处理，
记录在这里供后续参考。

## 许可

MIT
