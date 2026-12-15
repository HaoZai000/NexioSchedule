# NexioSchedule · HNIU Android 自动刷新 v3

适用基线为 HaoZai000/NexioSchedule 的 b7e109e46935dd0bfc83a9dd707477732ba885b9。完整源码补丁，仅 HNIU / HNIU_01 的 Android 网页导入页提供设置入口。默认关闭。未构建 APK，尚未确认学校实际页面兼容性。

## 应用

请在干净基线仓库里执行以下命令。将 PATCH 改为解压后补丁的实际路径。不要叠加到 v1 或 v2。

```sh
PATCH=/path/to/Nexio-HNIU-auto-refresh-v3.patch
git rev-parse HEAD
git apply --check "$PATCH"
git apply "$PATCH"
```

## 使用与恢复

1. 新建空课表，设置开学日期、周数和节次。旧版自动课表、手动导入的非空课表均不自动接管。先保留旧表，不要为了绑定清空旧表。
2. 在教务导入选择湖南信息职业技术学院强智适配，正常登录，进入教务页。点右上角设置，填写学期和本人学号。启用后请重新打开设置查看结果。启用只表示已安排任务。
3. 同时只有一张表在调度。联网时系统约每六小时调度，点击状态文字可安排立即检查。切换目标、停用后旧表保留归属，恢复需原学号与学期。切换账号或学期请新建空表。停用后可单独解除当前空表归属。首次写入失败且表仍为空时，停用、解除空表归属再绑定。
4. 后台只追加。没有可靠的教务课程标识，旧课程必须逐条完全匹配。调课、取消、周次缩减或本地更改托管课的教学字段会阻止整批写入。需人工核对时可在另一张空表重新导入。请勿对托管表再执行普通导入。不要手动删除单条托管课，教务页面仍有此课时可能再次追加。
5. 每条新增课使用 UUID，数据库事务中复核快照、归属冲突和回读内容，不覆盖既有备注、周备注、颜色或作息。首条记录作为绑定凭据之一。课表改名、首条记录缺失、迁移设备、备份恢复或系统密钥失效后可能需要另建空表。
6. 手环仍走原有通知和当前课表推送。请切到目标表后核对实际同步内容，首次配置作息由用户负责。

## 身份与兼容性限制

本功能用 Android Keystore 的 HMAC-SHA256 将表名、学期和用户输入的学号绑定，写入每表归属标签及课程 ID。保存目标表名、学期、修订号、状态和不含明文学号的标签。请勿用学号作为表名。没有新增密码、学号或 Cookie 明文持久化或日志。WebView 既有登录数据仍由系统管理。Cookie 仅在内存中用于请求及检查请求期间是否变化。停用不注销 WebView，会取消调度并作废配置，发出的网络请求可能在超时前继续，但返回后会复核配置。

**合成页面契约尚未得到学校确认。** 要求 HTTPS 返回完整 HTML，唯一 table#timetable 的直接 caption 为纯文本，例如“学号：00123456 学期：2026-2027-1”，学号为 6–20 位数字，必须与绑定一致。页面 xnxq01id 的隐藏、只读或明确选中值也须一致。课程数据每行七个星期单元格，单个 kbcontent，教师、周次(节次)、教室各一项，节次 1–12。缺标记、多个详情容器或未知结构时可能始终拒绝刷新。该契约只能核对响应声明，无法证明服务端字段确实权威或首次快照没有遗漏整行。

正式合入前须用脱敏样本确认标题确实标识当前学生且不受查询回显控制，核对列序、单双周、完整学期范围和实际登录续期行为。缺少可靠身份时维持拒写，不要改为依赖 Cookie、请求参数或课程相似度。上游适配器许可见补丁内 docs/hniu-auto-refresh.md。

## 上游适配器
HTML 字段、学期参数和节次依据星河欲转维护的 [HNIU_01](https://github.com/XingHeYuZhuan/shiguang_warehouse/blob/master/resources/HNIU/hniu_01.js)；这里移植了其解析思路。原仓库许可如下：

MIT License

Copyright (c) 2025 星河欲转

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
