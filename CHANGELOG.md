# Changelog

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [SemVer](https://semver.org/lang/zh-CN/)。

## [1.0.0] - 2026-12-09

### Fixed
- 第一人称下同一把刀被画出两把：`LayerSlashBlade.render` 在 `combo.mainHandCombo != null`
  时无条件把 `handsLoop` 设为 2，而只有副手真的拿着刀才会设置 `doOffhandRender`。
  副手为空时第 0 轮循环两个分支都不进，导致同一把刀在当前姿态和 `mainHandCombo` 姿态
  上各画一次。
- 只影响 `Force1` / `Force2` / `Force6` / `Stinger` 四个连段，因此表现为「特定条件才复现」。
