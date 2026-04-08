# Attendance Helper（考勤助手）

一个基于 **Android + Jetpack Compose** 的本地考勤管理应用，支持多小组、成员管理、状态筛选与本地持久化。

## 功能概览

- **多小组管理**：创建、重命名、删除、切换小组
- **成员管理**：添加、编辑、删除成员
- **签到状态**：未到 / 已到 / 请假
- **快速切换**：点击成员卡片可在未到与已到之间切换（请假保持不变）
- **统计筛选**：顶部提供 `全部 / 未到 / 已到 / 请假` 筛选，并显示人数
- **状态重置**：右上角 `重置状态` 按钮，带确认弹窗，防止误触
- **数据持久化**：使用 DataStore 本地保存，重启应用数据不丢失

## 页面与交互说明

### 1) 小组区域

- **单击当前小组卡片**：打开小组切换菜单
- **长按当前小组卡片**：打开管理菜单（添加成员 / 新建小组 / 重命名小组 / 删除小组）
- 小组切换菜单中会显示每个小组人数，并高亮当前小组

### 2) 成员列表

- 成员卡片按状态有不同背景色
- 成员名右侧显示当前状态
- 点击 `编辑` 可修改成员姓名和状态

### 3) 筛选统计

- 顺序：`全部`、`未到`、`已到`、`请假`
- 点击任意筛选项仅显示对应状态成员

## 技术栈

- Kotlin
- Jetpack Compose (Material3)
- AndroidX ViewModel
- DataStore Preferences（JSON 序列化存储）

## 运行方式

### Android Studio

1. 使用 Android Studio 打开项目根目录
2. 等待 Gradle Sync 完成
3. 选择设备后运行 `app`

### 命令行

```bash
./gradlew :app:assembleDebug
```

## GitHub 自动构建与 Release 发布

项目已内置 GitHub Actions 工作流：`.github/workflows/android-release.yml`

- 触发方式：
  - 推送标签：`v*`（例如 `v1.0.0`）
  - 手动触发：GitHub Actions 页面 `Run workflow`
- 自动产物：
  - 多架构 APK：`armeabi-v7a / arm64-v8a / x86_64`
  - Universal APK（通用包）
  - AAB（`bundleRelease`）
- 发布位置：对应标签的 GitHub Release 附件

### 常用发布命令

```bash
git tag v1.0.0
git push origin main
git push origin v1.0.0
```

推送标签后，GitHub 会自动构建并发布到 Release。

## 项目结构（核心）

- `app/src/main/java/com/hoopec/attendancehelper/MainActivity.kt`
- `app/src/main/java/com/hoopec/attendancehelper/AttendanceScreen.kt`
- `app/src/main/java/com/hoopec/attendancehelper/AttendanceViewModel.kt`
