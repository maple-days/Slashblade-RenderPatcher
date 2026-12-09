# Changelog

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [SemVer](https://semver.org/lang/zh-CN/)。

## [2.0.0] - 2026-12-09

### Changed

**不兼容：项目改名。** 旧的 `slashbladepatcher-1.0.0.jar` 不能与新版本同时安装 ——
`mod_id` 变了，Forge 会把它们当成两个 mod，结果是同一个补丁打两遍。

| 项 | 旧 | 新 |
|---|---|---|
| 项目 / 仓库 | `Slashblade-Patcher` | `Slashblade-RenderPatcher` |
| 产物名 | `slashbladepatcher-<v>.jar` | `Slashblade-RenderPatcher-<v>.jar` |
| `mod_id` | `slashbladepatcher` | `slashbladerenderpatcher` |
| 显示名 | `Slashblade Patcher` | `Slashblade Render Patcher` |
| Java 包 | `com.mfn233.slashbladepatcher` | `com.mfn233.slashbladerenderpatcher` |
| mixin 配置 | `mixins.slashbladepatcher.json` | `mixins.slashbladerenderpatcher.json` |

产物名现在由独立的 `archive_name` 属性控制，与 `mod_id` 解耦。

功能与 1.0.0 完全一致，没有任何行为改动。

## [1.0.0] - 2026-12-09

### Fixed
- 第一人称下自己手上出现两把刀。触发条件是视野里有**另一个拿着拔刀剑的实体**
  （女仆、别的玩家）：别人的手持物同样会走 `BladeSpecialRender.renderByItem` →
  `render()`，而它的 `THIRD_PERSON_*` 分支也会调用
  `BladeFirstPersonRender.getInstance().render()`。那个方法只判断摄像机模式、
  并且画的是本地玩家，于是在自己的手上多画了一遍。
- 修法：调用前用 `BladeModel.user` 确认当前渲染的确实是本地玩家。
  别人的刀仍由各自的 `LayerSlashBlade` 绘制，不受影响。
