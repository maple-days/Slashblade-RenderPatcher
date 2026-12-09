<p align="center">
  <a href="https://github.com/maple-days"><img src="https://github.com/maple-days.png?size=96" width="56" alt="Maple Days"></a>
</p>

<p align="center">
  <sub><b>Maple Days</b> · 《打脸日常》整合包工具 · Minecraft 1.12.2</sub>
</p>

# Slashblade Patcher

拔刀剑的**客户端渲染修正**。目前只做一件事：修掉第一人称下「同一把刀被画两次」。

## 修的是什么

副手为空、主手拿刀，放**居合 / 突刺**这一类连段（`Force1`、`Force2`、`Force6`、`Stinger`）时，
画面里会出现两把同样的刀，角度略有差异。FOV 越大分得越开，默认 FOV 下几乎重叠成一把。

## 成因

SlashBlade 1.12.2 的 `LayerSlashBlade.render` 里：

```java
int handsLoop = 1;
if (combo.mainHandCombo != null) {
    handsLoop = 2;                       // ← 只看 mainHandCombo
    if (!offhand.isEmpty() && offhand.getItem() instanceof ItemSlashBlade)
        doOffhandRender = true;          // ← 副手条件只决定第 0 轮画谁
}
for (int handsLoopIdx = 0; handsLoopIdx < handsLoop; handsLoopIdx++) {
    if (doOffhandRender && handsLoopIdx == 0) { ...副手... }
    else if (handsLoopIdx == 1) { ...主手 mainHandCombo / progress = 1... }
}
```

副手没有刀时 `doOffhandRender` 是 `false`，但 `handsLoop` 仍然是 2：

- 第 0 轮：两个分支都不进，用**当前姿态**画一次
- 第 1 轮：用 `mainHandCombo` 再画一次

同一把刀在同一帧里被画了两遍。

## 补法

用 Mixin 把「`handsLoop` 判断处」那一次 `combo.mainHandCombo` 的读取重定向：
副手没有刀时返回 `null`，`handsLoop` 就停在 1，循环只跑一轮。

对应 r33 字节码：

```
774: iconst_1 / istore 28      handsLoop = 1
779: getfield mainHandCombo    ← 补丁命中这里
782: ifnull 810
785: iconst_2 / istore 28      handsLoop = 2
```

**不影响双刀**：副手确实拿着刀时读取返回原值，双刀连段表现完全不变。
也不影响第三人称、物品栏图标与掉落物渲染。

## 兼容性

| 项 | 值 |
|---|---|
| Minecraft | 1.12.2 |
| 加载器 | Forge 14.23.5.2847+ / Cleanroom |
| 前置 | SlashBlade（`required-after:flammpfeil.slashblade`） |
| 环境 | 仅客户端（mixin 配置写在 `client` 列表） |
| Mixin | 自带 `TweakClass: MixinTweaker` 自举，**不需要 MixinBooter** |

## 构建

`libs/slashblade.jar` 需自行放入（编译期依赖，不入库）：

```bash
./gradlew build
# 产物：build/libs/slashbladepatcher-<version>.jar
```

## 许可

MIT
