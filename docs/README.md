# MTR-Russian-Metro-Addon

莫斯科新旧闸机、售票机、求助立柱和圣彼得堡水平电梯门。

## 1.21.1 维护版

闸机复位按每次通行的截止时间计算。回调只处理原乘客、原维度、仍在等待的同一次通行。

入口在 neoforge/src/main/java/ru/weryskok/mtrrumetro。旧闸机分开维护验票结果和指示灯。门有单列和双列两种结构。

## 构建

JDK 21，NeoForge 1.21.1，编译基线为官方 MTR 4.1.0-beta.2。buildSrc 还需要 JDK 8 工具链。后续 Beta 可加载，升级时需复核接口。

```sh
bash gradlew -Pminecraft_version=1.21.1 :neoforge:assemble
```

## 4.0.0-2.0.0 Compat 1（2027-01-01）

- 修复旧闸机连续验票和延迟回调覆盖下一名乘客状态的问题。
- 单列和双列门放置前检查全部占地，避免跨界或超高放置。
- 拆除残缺求助立柱时核对下段和方向，保留无关方块。

[上游 master](https://github.com/WerySkok/MTR-Russian-Metro-Addon/tree/54846654) 对应 upstream。本次已编译打包，游戏内回归待做。
