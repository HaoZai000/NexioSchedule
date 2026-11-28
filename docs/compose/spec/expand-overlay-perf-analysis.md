---
feature: expand-overlay-perf-analysis
status: analysis-only
updated: 2026-11-28
branch: master
---

# 课程卡展开（ExpandOverlay）动画掉帧分析

> 结论先行：**展开动画本身不慢，慢的是"整个页面在逐帧重绘"。**
> UI 线程每帧只有 1.7ms，100ms 全在 GPU 光栅化；而 GPU 之所以忙，是因为
> 至少两个 `layerBackdrop` 录制点没有 `recordKey`，录制 → `contentVersion++` →
> 采样玻璃失效 → 重绘，形成自持循环，整个页面永不静止。
> 这与此前修过的 E 项（`schedule-page-perf-f.md` 的"无 recordKey，空闲时每帧全树 recordLayer"）是同一类问题。

---

## 1. 实测数据（低端机 1264×2780，release）

命令：`gfxinfo reset` → `input tap <课程卡>` → `sleep` → `gfxinfo framestats`，
取最近 40~100 帧，UI = SyncQueued−DrawStart，GPU = GpuCompleted−IssueDrawCommandsStart。

| 场景 | 帧数 | UI p50 | GPU p50 | 总帧时 p50 | Janky |
|---|---|---|---|---|---|
| 展开动画（现状） | 56 | 1.7ms | 94.2ms | 176.8ms | 95% |
| 展开动画（临时关掉页面模糊） | 107 | 0.7ms | 60.1ms | 114.1ms | 81% |
| 浮层打开后**静置**（不关任何东西） | 71 / 2s | — | 77ms | — | 76% |
| 课表主页**静置**（无浮层） | 81 / 2s | — | 65ms | — | 57% |

读法：

1. **UI 线程不是瓶颈**（1.7ms）。所有"减少重组 / 少读 State / 少建对象"的优化对这个场景几乎无效，
   不要再往组合期找问题。
2. **页面模糊约占 1/3**：关掉后 GPU 94 → 60ms、总帧时 177 → 114ms。
3. **静置也在满速重绘**：浮层静置约 35fps、主页静置约 40fps，每帧 65~77ms。
   这说明"漏帧"的底座成本是全程存在的，不是展开动画独有的。
4. 设备当时已被前面的连续测试加热降频（冷启动 746→1351ms），
   **绝对值会偏高，比例关系可信**。明天复测前请先灭屏静置 3~5 分钟。

---

## 2. 根因一：永不停止的全页重绘（最大问题，且与动画无关）

### 机制

`softglass` 的采样层是这样工作的：

- [`LayerBackdropModifier.kt`](../../../softglass/src/commonMain/kotlin/com/haooz/softglass/backdrop/backdrops/LayerBackdropModifier.kt)
  `draw()`：`recordKey == null` → **每次绘制都重新录制**，录制成功就 `contentVersion++`。
- [`DrawBackdrop.kt`](../../../softglass/src/commonMain/kotlin/com/haooz/softglass/backdrop/DrawBackdrop.kt#L213-L217)
  `draw()` 第一行就读 `backdrop.contentVersion`——这是**在绘制期读快照状态**，
  值一变，该玻璃节点的 draw 立即失效，于是下一帧再来一遍。

两者一凑：录制点每帧录 → 版本号每帧加 → 采样它的玻璃每帧失效 → 整棵树每帧重绘 → 录制点又每帧录。
**自持循环，空闲时也按 GPU 上限跑。**

### 当前代码里仍在循环的录制点（按嫌疑排序）

| # | 位置 | 现状 | 说明 |
|---|---|---|---|
| 1 | [LiquidGlassBottomBar.kt:225](../../ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/components/LiquidGlassBottomBar.kt#L225) | `.layerBackdrop(tabsBackdrop)`，无 key | 底栏"录制副本"每帧重录；`sliderBackdrop`（页面层+本层）被滑块玻璃采样 → 循环 |
| 2 | [ExpandOverlay.kt:452-456](../../ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/screens/ExpandOverlay.kt#L452-L456) | `.layerBackdrop(overlayRecordLayer)`，无 key | 浮层整屏录制层；底部按钮 `actionButtonBackdrop` 采样它 → 循环 |
| 3 | [CourseScheduleApp.kt:851](../../ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/activities/main/CourseScheduleApp.kt#L851) | `managePageBlurRadius.value > 0.01f` 即重录 | 浮层打开期间半径恒为 12dp，于是**整页内容层每帧重录**，即使半径早已不动 |

补充：录制副本即使被 alpha 0 或压暗遮住，只要仍然参与绘制，`recordLayer` 照跑、版本号照加。
所以"看不见"不等于"不耗"。

### 为什么和快捷菜单无关

- `topBarBackdrop` 的录制有 `topBarLayerWanted` 门控（[MainScheduleScreen.kt:572-577](../../ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/activities/classschedule/MainScheduleScreen.kt#L572-L577)），平时不录，排除。
- 页面内容层、底栏采样层本身**已经有** `recordKey/mustRecord`；
  循环来自它们**内部**那个没 key 的录制副本，以及第 3 条的恒真条件。

---

## 3. 根因二：展开动画期间的全屏模糊

链路：

`ExpandOverlay` 每帧 `onProgress(scale)`（[ExpandOverlay.kt:411-414](../../ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/screens/ExpandOverlay.kt#L411-L414)）
→ [CourseScheduleAppOverlayLayers.kt:854-856](../../ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/activities/main/CourseScheduleAppOverlayLayers.kt#L854-L856)
`managePageBlurRadius.snapTo(progress * 12)`
→ [CourseScheduleAppMainContent.kt:352-359](../../ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/activities/main/CourseScheduleAppMainContent.kt#L352-L359)
每帧给主内容层新建一个 `BlurEffect`（0→12dp，约 0→36px sigma）。

结果：**每帧一次全屏 3.5M 像素的 RenderEffect 模糊**，参数每帧都变 → Skia 的
image-filter 缓存必然 miss → 每帧重算。低端 GPU 上这就是 30~40ms。

同时第 2 节第 3 条让整页内容层也每帧重录（8 张网格卡玻璃全部重采样），
两者叠加就是 94ms。

---

## 4. 根因三：ExpandOverlay 自身的每帧成本（相对小）

按绘制顺序（截图确认走的是"直接列表段"，两张卡）：

1. 整屏录制层 `overlayRecordLayer`：3.5M px 离屏录制 + 合成（为底部按钮采样服务）。
2. 压暗矩形：3.5M px 填充。
3. 每张卡：`drawBackdrop` → 卡片大小的离屏层 + `blur(48px, Mirror)` + AGSL 运行时着色器。
4. 每张卡：`ExpandClipShape` 每帧 `createRoundedRectanglePathSegments` 造一次连续圆角路径，
   作为 `graphicsLayer{ shape; clip=true }` 的轮廓（Morph 卡）+ 冲突描边再算一遍几何。
5. 快照位图 Canvas：进度过 0.5 后由 alpha 短路，已经不像素级浪费。
6. 列表段里那些**完全透明**的卡（并排段期间 `page==0`）也在参与绘制。
   实测 alpha 0 的图层会被 hwui 跳过 GPU，但录制侧仍会跑，属于 CPU 小头。

估计合计 10~15ms 量级，**不是主要矛盾**；先修 1、2 才有意义。

---

## 5. 建议方案（按收益/风险排序）

### P0 断掉自持循环（不改变观感，建议先做）

1. **底栏录制副本加 key**：`layerBackdrop(tabsBackdrop, recordKey, mustRecord)`。
   key 取「选中页 + 拖动进度 + 按压进度 + theme/玻璃参数」，拖动中用 `mustRecord` 逐帧放行。
   目标：主页静置帧数 → 0。
2. **浮层录制层加 mustRecord**：只在「入场/退场/切页动画进行中」或「备注正在输入」时录制。
   注意：备注框的光标闪烁是绘制期动画，若仅按动画状态门控，输入中的光标/文字会定格；
   需要把「备注是否有焦点/内容变化」并进谓词（或让按钮采样不再依赖整层录制，见下）。
3. **删掉 `managePageBlurRadius > 0.01f` 这个重录条件**（改为"半径发生变化"或直接去掉）。
   理由：录制层在模糊层**内部**，录的是未模糊像素，模糊半径变化并不改变录制内容；
   这条条件目前只在浮层打开期间白白把整页重录到永不停止。
   **待验证**：关掉后确认网格卡玻璃在模糊渐变期间不出现旧像素闪烁。

风险：key 漏信号会表现为"玻璃里短暂看到旧内容"。建议每个录制点都配一个
`mustRecord` 兜底（滚动/动画中恒真），这样最坏情况只是多录，不会错帧。

### P1 降低展开动画的每帧成本

4. **页面模糊改成"逐级预模糊 + 交叉淡化"**（观感基本不变，工作量中等）：
   打开瞬间抓一张页面快照，离线生成 0/4/8/12dp 四档模糊图，动画期间只做两档 alpha 混合。
   每帧成本从"全屏重算模糊"降到"一到两张全屏贴图混合"（约 2~4ms）。
   这是唯一能在保留"越开越糊"观感的前提下把成本打下来的方案。
5. **替代方案（更省事但观感有变）**：打开瞬间直接给到 12dp 模糊、只动画压暗。
   背景会"啪"一下变糊，不再渐进。需要你拍板。
6. **量化半径**（折中）：0.5~1dp 一档，模糊只在该档变化时重算。
   观感几乎不变，但每档那一帧仍是 30~40ms，会出现规律性顿帧，不推荐单独使用。

### P2 ExpandOverlay 文件内的清理（小收益，顺手做）

7. 并排段（`page==0`）时，把列表段的 `glass` 传 `null`（那些卡 alpha 为 0，纯浪费）。
8. Morph 卡一帧内 `morphGeometry()` 被算两次（graphicsLayer + conflictOutline），合并成一次。
9. 静止后 `clip=false`（`progress==1` 且无动画）——只在有重绘时才有意义，属锦上添花。

---

## 6. 复测方法（明天用，避免再次加热降频）

```bash
PKG=com.haooz.chedule
adb shell am force-stop $PKG
adb shell input keyevent KEYCODE_WAKEUP
adb shell cmd statusbar collapse
adb shell am start -n $PKG/.ui.activities.MainActivity
sleep 7
# 展开动画
adb shell dumpsys gfxinfo $PKG reset
adb shell input tap 174 917
sleep 1.5
adb shell dumpsys gfxinfo $PKG framestats > /tmp/anim.txt
# 静置（关键指标：帧数应接近 0）
sleep 1; adb shell dumpsys gfxinfo $PKG reset; sleep 2
adb shell dumpsys gfxinfo $PKG framestats > /tmp/idle.txt
grep -E "Total frames rendered|50th percentile|90th percentile" /tmp/anim.txt /tmp/idle.txt
```

判据：

- 修完 P0 后，`/tmp/idle.txt` 的 `Total frames rendered` 应 < 5（理想 0）。
- 展开动画的 GPU p50 应从 ~94ms 降到 ~45ms（去掉整页重录），再叠加 P1 后进 20ms 内。

---

## 7. 尚未验证的两点（明天第一件事）

1. 浮层静置的循环到底由「底栏录制副本」还是「浮层录制层」驱动（两者都足以自持）。
   最省事的验证：只改第 1 条，测静置帧数；若归零则底栏是主因。
2. 删掉 `managePageBlurRadius > 0.01f` 后，模糊渐变期间玻璃是否出现旧像素。
   用慢速录屏逐帧看网格卡玻璃即可，不需要仪表。

---

## 9. 常驻重绘根因（已定位并修复）

插桩（softglass 录制侧打 id + size + 创建栈）结果：空闲时每帧重录的是
`backToNowSampleBackdrop` ——「回到今日」悬浮钮那层单独的采样层（339×216px，`key=null`，约 48 次/秒）。

链条：该层无 key 逐帧重录 → `contentVersion++` → 采样 `overlayGlassBackdrop` 的玻璃逐帧失效
→ 整棵树重绘 → 录制点再录，自持循环，与展开动画抢 GPU。

修复：保留这层（弹窗需要采到按钮），但把录制从“每帧”改为 **key 驱动**：

- `CourseScheduleAppMainContent.kt`：`recordKey = listOf(出场进度按 1% 量化, 文案)`，不再用 `mustRecord` 读 `appear`
  （`appear` 是动画值，绘制期读它会每帧返回“变了”，弹簧尾段浮点抖动也一样）
- `CourseScheduleApp.kt` / `CourseScheduleAppState.kt`：该层照旧进 `overlayGlassBackdrop`

实测：**课表页静置 3s 由 133 帧降到 0 帧**；从浮层返回后也是 0 帧；弹窗玻璃仍能采到该按钮。

仍待处理：**浮层打开后静置仍有 ~31fps**（62 帧/2s），是浮层内部的第三个循环，下一步继续用同样方式定位。


## 8. P0 落地结果（2026-11-28 补记）

已实施第 5 节 P0 的 1/2/3 条（底栏录制副本加 key+mustRecord、浮层录制层改为可见量变化才重录、删掉模糊半径恒真重录条件）。

实测（同机、同手势、取最近 1.4s 窗口，GPU = GpuCompleted−IssueDrawCommandsStart）：

| 指标 | P0 前 | P0 后 |
|---|---|---|
| 展开动画 GPU p50 | 101.7ms | 61.2ms |
| 展开动画 GPU p90 | 136.0ms | 64.0ms |

结论：**每帧 GPU 降约 40%，尖峰消失**；截图核对底栏、今日页、展开浮层观感无变化。

### 仍未解决

静置仍在持续重绘：

- 前台静置 3s：133 帧（≈44fps），帧时长 p50 48ms
- 前台静置 8s：366 帧，GPU p50 22ms
- 退到后台 3s：仍有 52 帧

已排除（静态核对，空闲时均为 false 或已加 key）：

- `liquidGlassMustRecord` / `chromeBarMustRecord` 的全部条件
- `PageSwitchState.isAnimating`（dragging / settleJob / position.isRunning 均为空）
- `MainScheduleScreen` 的顶栏采样层（`topBarLayerWanted` 才挂）
- `backToNowSampleBackdrop`（`AnimatedVisibility` 可见才挂）
- 主状态里所有 `withFrameNanos` 循环（都有退出条件，非逐帧常驻）

下一步需要一次**一次性插桩构建**：在 softglass 的 `LayerBackdropNode.draw`（录制成功处）与 `DrawBackdropNode.draw`（读到 contentVersion 变化处）各打一条带 `System.identityHashCode(backdrop)` 的日志，同时在 app 侧给几个命名层打一次 id 映射，跑 3 秒静置即可看出「哪个层每秒录 45 次」，定位后立刻删掉插桩。

