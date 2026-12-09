# Changelog

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [SemVer](https://semver.org/lang/zh-CN/)。

## [1.0.0] - 2026-12-09

### Fixed
- 第一人称下自己手上出现两把刀。触发条件是视野里有**另一个拿着拔刀剑的实体**
  （女仆、别的玩家）：别人的手持物同样会走 `BladeSpecialRender.renderByItem` →
  `render()`，而它的 `THIRD_PERSON_*` 分支也会调用
  `BladeFirstPersonRender.getInstance().render()`。那个方法只判断摄像机模式、
  并且画的是本地玩家，于是在自己的手上多画了一遍。
- 修法：调用前用 `BladeModel.user` 确认当前渲染的确实是本地玩家。
  别人的刀仍由各自的 `LayerSlashBlade` 绘制，不受影响。
