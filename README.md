# 黄历万年历 · HuangLiWanNianLi

<p align="center">
  <img src="docs/logo.svg" width="150" height="150" alt="黄历万年历 LOGO">
</p>

> 一款用 Kotlin + Jetpack Compose 编写的**完全离线**开源 Android 万年历：公历/农历/干支/节气/法定节假日、每日黄历、十二时辰吉凶、择吉、日程提醒、农历生日与桌面小组件。
>
> **无广告 · 无内购 · 无账号 · 不申请网络权限 · 不收集任何数据**

[![Android CI](https://github.com/looomix/HuangLiWanNianLi/actions/workflows/android.yml/badge.svg)](https://github.com/looomix/HuangLiWanNianLi/actions/workflows/android.yml)
![License](https://img.shields.io/badge/License-Apache--2.0-cinnabar)
![MinSdk](https://img.shields.io/badge/minSdk-26%20(Android%208.0%2B)-5b4636)
![Platform](https://img.shields.io/badge/Android-Jetpack%20Compose-2e7d57)

---

## 🆕 v1.1.0 更新亮点

> 完整更新日志见 [CHANGELOG.md](CHANGELOG.md) 或应用内「更多 → 关于 → 更新日志」。

- **品牌焕新**：中文名「黄历万年历」，英文名 `HuangLiWanNianLi`，全新纯矢量国风 LOGO（朱砂日历页 + 金字「黄历」+ 朱砂「历」+ 金印「吉」+ 金色字标）
- **个人生肖冲煞提醒**：设置「我的生肖 / 家人生肖」，黄历详情自动提示「今日冲你 / 冲家人」
- **每日黄历分享卡片**：离线生成国风海报，经系统分享发送
- **择吉热力图 + 吉时推荐**：30/90 天色块直观显示匹配度，结果卡片带吉时并可一键设为提醒
- **年视图**：一屏查看全年 12 个月，月历支持双指捏合切换；首页显示节气/节日倒计时
- **节气/节日/法定假日提前一天提醒**：每天 9:00 本地检查，第二天有节气节日则通知
- **四柱五行简盘**：输入生日与时辰展示四柱干支、五行个数、纳音、属相（仅历法展示，不做吉凶判断）
- **七十二候物候卡片**：每日展示当候物候与通俗释义
- **黄历词典独立页**：全部词条可搜索、可收藏
- **全局搜索**：日期、日程、节日节气、词典词条一网打尽
- **快捷方式**：长按桌面图标直达「今日黄历 / 择吉 / 添加日程」
- **4x2 大号小组件**：宜忌、吉神方位、吉时；小组件适配深浅色并在零点自动刷新
- **本地备份与恢复**：JSON 文件导出/导入（系统文件选择器，不联网）
- **日程能力增强**：每年/每月/每周重复、多个提前提醒、完成勾选、置顶、颜色标签、删除可撤销；农历生日可选闰月策略
- **长辈模式**：一键放大字体 + 高对比度
- **四套国风配色**：宣纸朱砂 / 青瓷 / 墨韵 / 宫墙红
- **细节体验**：详情页锚点胶囊导航、首次启动引导、日历格显示密度可选、通知/电池优化/精准闹钟快捷入口、自绘线性底栏图标、空状态插画、衬线标题字体、无障碍描述补全、英文/繁体中文应用名资源

---

## ✨ 功能

### 日历与黄历
- **月历翻页**：1900–2100 年，周起始可切换（周一 / 周日），今日高亮、周末着色
- **农历与节气**：农历日期、干支纪年/月/日、二十四节气、传统节日与公历节日
- **法定节假日**：内置 2025–2027 年中国法定节假日与调休数据，日期右上角显示「休 / 班」角标（数据来源 `holiday-cn`）
- **每日黄历详情**：
  - 宜 / 忌（全部词条可点击查看通俗解释）
  - 值神（十二值神 · 黄道/黑道）、建除十二神、二十八宿、纳音
  - 冲煞（冲生肖、煞方）、胎神占方、彭祖百忌、七十二候、月相
  - 吉神宜趋 / 凶煞宜忌（词条可点击解释）
  - 吉神方位：喜神、福神、财神、阳贵、阴贵
- **十二时辰吉凶**：13 个时辰段（含晚子时 23:00–23:59），标出当前时辰，显示每个时辰的干支、值神、吉凶、宜忌、冲煞
- **本地词典**：内置 200+ 条黄历词条释义（宜忌用词、神煞、黄道黑道等），点击任意词条弹窗查看

### 择吉
- 15 类常见事项（嫁娶、订婚、开业、搬家、出行、安床、动土装修、签约交易、祭祀祈福、入学、栽种、求医、会友宴请、理发沐浴、安葬）可多选
- 扫描范围 7 / 30 / 90 天，可指定起始日期
- 可选「回避生肖」：与所选生肖相冲的日子不推荐
- 评分规则公开、可解释：
  - 黄道日 +3，黑道日 −2
  - 建除十二神：成/开/满/定 +2，除/危/执/平 +1，破/闭 −2
  - 二十八宿吉 +1
  - 每命中一项所选的「宜」+2；命中所选事项的「忌」或冲生肖 → 一票否决
- 结果按匹配分降序展示，点击可查看当日完整黄历

### 日程 · 纪念日 · 倒数日 · 生日
- 四类条目：日程、纪念日、倒数日、生日（支持**农历生日**，自动换算到每年对应的公历日期）
- 支持设置提醒时间与提前量（准时 / 10 分钟 / 30 分钟 / 1 小时 / 1 天），到点通过本地通知提醒（AlarmManager，无网络推送）
- 开机、日期/时区变化后自动重排提醒与刷新小组件
- 所有数据仅保存在应用私有目录（`events.json`），不联网、不上传

### 实用工具
- 两个日期相差多少天（含周数换算）
- N 天后是几号（同时显示星期与农历）
- 农历 → 公历换算

### 桌面小组件
- 「今日黄历」小组件：显示今日公历、星期、农历、干支年、宜忌摘要、节气/节日，点击直达 App；每日自动随日期刷新

### 设置
- 每周起始日（周一 / 周日）
- 干支年切点（正月初一 / 立春）
- 主题（跟随系统 / 浅色 / 深色）—— 宣纸米白 + 朱砂 + 墨色配色
- 显示休/班角标开关、日程提醒总开关

---

## 📱 界面预览

应用采用**宣纸米白 + 朱砂 + 墨色**的国风配色，四个底部 Tab：

| 日历 | 择吉 | 日程 | 更多 |
| --- | --- | --- | --- |
| 月历 + 农历/节气/休班角标 | 事项多选 + 范围 + 匹配分列表 | 四类条目 + 添加对话框 | 日期计算 + 设置 + 关于 |

> 截图可自行安装后补充到 `docs/` 目录。

---

## 📦 下载与安装

- **Actions 构建产物**：在 [Actions](https://github.com/looomix/HuangLiWanNianLi/actions) 中选择最新一次 `Android CI` 运行，下载 `huangliwannianli-debug-apk` 构件即可安装（debug 签名）。
- 也可以克隆仓库后用 Android Studio 打开直接运行，或执行：

```bash
# 需要 JDK 17+、Android SDK（compileSdk 35）
gradle :app:assembleDebug        # 生成 app/build/outputs/apk/debug/app-debug.apk
gradle :app:testDebugUnitTest    # 运行单元测试
```

> 说明：仓库未提交 `gradle-wrapper.jar` 二进制文件，因此 `./gradlew` 需先执行一次 `gradle wrapper` 生成 jar（或直接使用系统 `gradle` / Android Studio）。GitHub Actions 中使用 runner 自带的 `gradle`。

---

## 🧱 技术栈与架构

| 层 | 选型 |
| --- | --- |
| 语言 / UI | Kotlin 2.0.21 + Jetpack Compose（Material 3），单 Activity 多 Tab |
| 构建 | AGP 8.7.3，Gradle 8.9，minSdk 26 / targetSdk 35 |
| 历法引擎 | [lunar-java](https://github.com/6tail/lunar-java) 1.7.4（MIT），封装在 `core/AlmanacEngine` 之后，可整体替换为 tyme4j |
| 节假日数据 | [holiday-cn](https://github.com/NateScarlet/holiday-cn)（MIT），`assets/holiday-2025~2027.json` |
| 存储 | SharedPreferences（设置）+ 应用私有目录 JSON（日程），零数据库依赖 |
| 提醒 | AlarmManager 精准闹钟 + NotificationChannel，无 FCM/推送 SDK |
| 小组件 | 原生 `AppWidgetProvider` + `RemoteViews` |

> 包名 `com.loomix.suixu` 为项目早期版本（岁序 SuiXu）沿用，为兼容老版本覆盖升级而保留，不影响使用。

```
app/src/main/java/com/loomix/suixu/
├── MainActivity.kt / SuiXuApp.kt      # 入口与 Application（初始化、重排提醒、刷新小组件）
├── core/                              # 纯 Kotlin 核心（可单元测试）
│   ├── AlmanacModels.kt               # DayAlmanac / HourFortune / DayLite / HolidayMark
│   ├── AlmanacEngine.kt               # lunar-java 封装（唯一的历法依赖点）
│   ├── ZhiJi.kt                       # 择吉评分与搜索
│   ├── Recurrence.kt                  # 重复规则（每年/每月/每周，纯函数）
│   ├── HolidayRepo.kt                    # 节假日 JSON 读取
│   ├── Festivals.kt                   # 节气/节日/法定假日倒计时
│   ├── BaZi.kt                        # 四柱五行简盘（仅历法换算）
│   ├── WuHou.kt                       # 七十二候释义
│   └── Glossary.kt                    # 本地黄历词典（支持搜索/收藏）
├── data/                              # Prefs / EventStore / ReminderScheduler / Receiver
├── ui/                                # Compose 页面：日历、黄历详情、择吉、日程、更多、词典、搜索、引导
│   ├── PosterShare.kt                 # 离线绘制每日黄历分享海报（Canvas + FileProvider）
│   └── AppInfo.kt                     # 应用信息与内置更新日志
└── widget/                            # 今日黄历小组件（2x2 / 4x1 与 4x2 大号）
```

### 权限说明

| 权限 | 用途 |
| --- | --- |
| `POST_NOTIFICATIONS` | 日程到点本地通知（Android 13+） |
| `RECEIVE_BOOT_COMPLETED` | 开机后重建提醒与小组件 |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | 准时提醒 |

**没有 `INTERNET` 权限**：应用在系统层面无法联网。

---

## 🧪 单元测试

`app/src/test/java/com/loomix/suixu/AlmanacTest.kt` 覆盖：
- 2026-12-28 农历冬月二十、丙午年庚子月丙子日、金匮黄道、建日、毕宿、涧下水、13 个时辰
- 2026-02-17 正月初一 · 春节
- 2026-12-07 大雪
- 农历/公历互换
- 择吉评分排序、冲生肖过滤
- 词典核心词条

---

## 📜 开源许可与致谢

本项目以 **Apache License 2.0** 开源，详见 [LICENSE](LICENSE) 与 [NOTICE](NOTICE)。

- [lunar-java](https://github.com/6tail/lunar-java)（Copyright © 6tail，MIT）— 农历、黄历、干支、节气、时辰吉凶、八字
- [holiday-cn](https://github.com/NateScarlet/holiday-cn)（Copyright © NateScarlet，MIT）— 中国法定节假日与调休数据
- AndroidX / Jetpack Compose / Material Components（Apache-2.0）

本应用为**干净室（clean-room）独立实现**：未使用、未反编译、未复制任何第三方闭源应用的代码、资源、字体、文案或界面素材。

---

## 📮 联系方式

- 邮箱：[wu011111@gmail.com](mailto:wu011111@gmail.com)
- 问题反馈：[GitHub Issues](https://github.com/looomix/HuangLiWanNianLi/issues)

---

## ⚠️ 免责声明

1. 本应用永久免费、无广告、无内购、无账号，也不提供任何形式的算命、付费祈福、功德、打赏等功能。
2. 黄历、宜忌、冲煞、胎神、时辰吉凶、择吉结果等内容来源于中国传统民俗文化与公开历法算法，**仅供传统文化参考与娱乐**，不构成医疗、法律、投资、婚嫁、出行、动工等任何现实决策依据，请理性看待、切勿迷信。
3. 法定节假日与调休数据来自公开开源项目，最终请以国务院办公厅每年发布的正式通知为准。
4. 本应用不收集、不上传任何个人信息；日程、设置仅保存在本机，卸载即清除。