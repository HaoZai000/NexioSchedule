# 校园功能包适配约定（v2 声明式适配器）

适配一所新学校或接入一个新的校园系统能力，只需要在校园功能包仓库新增/修改 JSON 功能包，**无需改动应用代码**。应用侧只认以下通用接口。

## 1. 包形态

- `category: "school"`：学校专属适配；可声明 `library`（引用脚本库里的课表导入脚本）和/或声明式能力。
- `category: "tool"`：通用工具型适配；只声明式能力，不依赖脚本库。
- 只引用 `library`、不声明能力的学校包同样可以出现在目录中；课表由「课表更新」页通过 WebView 执行脚本导入。
- 所有表单字段由包的 `fields` 完全驱动，应用不会隐藏任何字段。

## 2. 能力（capabilities）

每个能力有唯一 `id`、`kind`（`timetable` 或 `records`）、`title`/`action`（可用字符串或多语言对象 `{zh_CN, zh_TW, en, ja}`）。

### 2.1 timetable

应用会：
- 在「课表更新」页把已配置的 timetable 包作为更新来源（没有脚本来源时自动使用）；打开页面、「立即更新」和后台自动更新都会调用运行时同步课表，不需要 WebView。
- 在包详情页列出该能力，点击 `action` 直接同步到当前课表（合并规则：只整份替换该包此前同步的课程，手工课和其他包课程保留）。

语义键与表达式环境：
- `request`、`once`/`probe`/`days`/`rows`、`row`、`totalWeeks`、`term`、`maxSections` 与协议一致。
- `maxSections` 是节次上限（1–30），运行时用它过滤超出节次的课程，同时以 `maxSections` 变量暴露给后续表达式（`row`、`row.weeks` 等可以直接引用）。

### 2.2 records

应用会：
- 在包详情页列出所有 records 能力（无论 `id` 是什么，例如 `grades`、`exams`、`credits`、`classrooms` 或学校自定义 id），点击 `action` 进入通用记录页，按 `rowTitle` 和 `columns` 渲染结果，支持刷新与错误提示。
- 对已知 `id` 还有专属入口：`grades` → 成绩页，`exams` → 考试页/考试日程同步，`credits` + `grades` → 学分要求进度。这些是可选增强，不写也不会影响通用记录页使用。
- 多个已安装且已配置的包提供同一个能力时，优先使用最近打开的包，不会把两所学校的记录混在一起。

语义键（`columns[].key`，写进 `record.fields` 后应用用于计算/同步）：

| 能力 | 键 | 说明 |
| --- | --- | --- |
| 通用 | 任意 | 所有列都会显示在详情行里；带 `key` 的列同时可用于计算 |
| grades | `score` | 成绩（数字，或 优/良/中/及格/不及格/优秀/良好/中等/及格/不及格 等文本） |
| grades | `credits` | 学分 |
| grades | `term` | 学期（可选；省略时从详情行「学期/学年学期/Term」解析） |
| grades | `type` / `category` | 课程性质 / 课程归属（用于学分要求匹配） |
| exams | `time`（或 `examTime`） | 考试时间，如 `2026-01-10 09:00` |
| exams | `location`（或 `place`） | 考试地点 |
| exams | `seat` | 座位号 |
| exams | `examName`（兼容 `examType`、`examSubject`） | 考试名称/类型，会写进日程备注 |
| exams | `note`（或 `remark`） | 备注 |
| credits | `required` | 要求学分 |
| credits | `group` | 要求分组（可省略，默认「毕业学分要求」；总览优先展示「毕业学分要求」，其次「公选课学分要求」，其他分组展示第一组） |
| credits | `match` | 与成绩哪一列匹配：`type` / `category` / `title`；省略时分组含「公选」按 `category`，否则按 `type` |

## 2.3 验证码模型（captcha_models）

应用不再内置任何学校/厂商的验证码识别模型。需要在 `login` 中识别验证码的功能包，自己在包内声明模型，并在表达式里用通用函数 `captcha(图片字节, 模型名)` 调用：

```json
"captcha_models": {
  "zf": {
    "type": "linear_char",
    "alphabet": "0123456789abcdefghijklmnpqrstuvwxy",
    "char_count": 4,
    "margin_x": 22,
    "pad": 2,
    "top": 1,
    "bottom": 5,
    "weights_base64": "<float32 小端、按类优先排列的权重 Base64>"
  }
}
```

- `type: "linear_char"`：应用提供通用推理原语（GIF 解码 + 按字符窗口灰度特征做线性分类取最大值）；`alphabet` 为类别表，`char_count` 为字符数，`margin_x` / `pad` / `top` / `bottom` 为切字几何参数（`piece = (width - margin_x) / (2 * char_count)`，窗口宽 `2*piece + 2*pad`，采样行 `top .. height-bottom-1`，特征为 `[1, 灰度像素...]`），权重数量必须为 `alphabet.length × feature_count`（`feature_count = 1 + (2*piece + 2*pad) * (height - top - bottom)`，各字符位共用同一组类别权重）。
- 图片解码失败或尺寸与权重不匹配时 `captcha()` 返回空串，由登录 `check` 触发换一张验证码重试；未声明对应模型则表达式求值报错。
- 模型必须随包下发并通过 `CampusPackParser.parsePack` 校验，应用侧不包含任何具体模型的代码或权重。

## 3. 配置与测试

- `fields` 支持 `text` / `password`（`kind: "secret"` 只保存在本机）、`select` 等；`required` 字段必须填完才算「已配置」，配置前包不会参与成绩/考试/学分查询或课表更新。
- 包详情页「测试登录」会执行 `login`、`prepare` 检查；没有校验声明时探测第一个能力（records 会校验 `check`，timetable 会校验 `totalWeeks`）；引用脚本库的包还会确认脚本可以下载。