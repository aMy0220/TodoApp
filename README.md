# TodoApp — 安卓待办事项 App

一款原生 Android Todo App，支持任务增删改查、完成状态切换、内容、优先级、截止日期，以及按状态和关键词筛选。**任务按周任务 / 月任务 / 年任务三类管理，分类互斥切换、互不混淆**，每类都可设置标题、内容、周期时间和完成状态。数据使用 Room（SQLite）持久化，应用重启后不会丢失。

## 一、功能清单

| 功能 | 说明 |
| --- | --- |
| 分类管理 | 顶部 Tab 切换周任务 / 月任务 / 年任务，互斥展示；新增任务默认归入当前分类，三类互不混淆 |
| 新增任务 | 右下角 `+` 进入编辑页，设置标题（必填）、内容、分类、周期时间、优先级、截止日期、完成状态 |
| 编辑任务 | 点击任务卡片进入编辑页，修改后保存；改分类后列表自动切到新分类，避免「保存后找不到」 |
| 删除任务 | 卡片右侧垃圾桶图标，或编辑页底部「删除任务」 |
| 完成状态 | 点卡片复选框，或在编辑页勾选「标记为已完成」；已完成任务标题加删除线并置灰 |
| 内容 | 编辑页支持多行文本，列表卡片显示最多 2 行摘要 |
| 周期时间 | 按分类格式化展示：周任务显示「YYYY年第N周」、月任务显示「YYYY年M月」、年任务显示「YYYY年」 |
| 分组展示 | 列表按周期分组，组头显示范围与数量：周任务按自然周（周一至周日）、月任务按 1-12 月（同年同月合并）、年任务按年份升序；未设置周期的任务单列一组排最后 |
| 状态筛选 | 分类内 Chips：全部 / 未完成 / 已完成；切换分类时自动清空状态与关键词筛选 |
| 关键词筛选 | 顶栏搜索图标展开输入框，仅在当前分类内匹配标题和内容，忽略大小写 |
| 截止日期 | 编辑页调用系统 Material DatePicker 选择；逾期且未完成显示红色 |
| 优先级 | 高 / 中 / 低，列表用红 / 橙 / 绿标签区分，排序时高优先级靠前 |
| 数据持久化 | Room 数据库落盘，重启 App 数据保留；v1→v2 迁移保留旧数据并归入周任务 |

## 二、技术栈与版本

- Kotlin 2.0.20
- Android Gradle Plugin 8.5.2 / Gradle 8.7
- Jetpack Compose + Material 3（Compose BOM 2024.10.01）
- Room 2.6.1（KAPT 生成代码）
- Navigation Compose 2.8.3、Lifecycle 2.8.6
- minSdk 26（Android 8.0）/ targetSdk 34 / compileSdk 34

> Java 17 为构建要求。未使用 `java.time` 解糖库，因为 minSdk 26 已原生支持。

## 三、项目结构

```
TodoApp/
├── settings.gradle.kts                 # 仓库与插件仓库配置
├── build.gradle.kts                    # 顶层插件版本声明
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
├── .github/workflows/build-apk.yml     # 云编译 APK 并上传产物
├── app/
│   ├── build.gradle.kts                # 模块依赖、Compose、Room schema 配置
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/todoapp/
│       │   │   ├── MainActivity.kt                 # 唯一 Activity，承载 Compose
│       │   │   ├── TodoApplication.kt              # 全局 Repository 容器
│       │   │   ├── data/
│       │   │   │   ├── Priority.kt                 # 优先级枚举
│       │   │   │   ├── TaskCategory.kt             # 周/月/年分类枚举
│       │   │   │   ├── Todo.kt                     # Room 实体（含分类、周期时间）
│       │   │   │   ├── Converters.kt               # 枚举 ↔ 整数
│       │   │   │   ├── TodoDao.kt                  # SQL 查询与 Flow
│       │   │   │   ├── TodoDatabase.kt             # 数据库单例与 v1→v2 迁移
│       │   │   │   └── TodoRepository.kt           # 数据访问仓库
│       │   │   ├── ui/
│       │   │   │   ├── TodoViewModel.kt            # 业务状态与筛选逻辑
│       │   │   │   ├── TodoGroup.kt                # 周期分组（自然周/月/年）
│       │   │   │   ├── TodoNavHost.kt              # 页面导航
│       │   │   │   ├── list/TodoListScreen.kt      # 列表页
│       │   │   │   ├── list/TodoItem.kt            # 任务卡片
│       │   │   │   ├── edit/TodoEditScreen.kt      # 新增/编辑页
│       │   │   │   └── theme/                      # 颜色、字体、主题
│       │   │   └── util/DateUtils.kt               # 日期格式化与逾期判断
│       │   └── res/                                # 主题、字符串、自适应图标
│       ├── test/java/com/example/todoapp/
│       │   ├── TodoViewModelTest.kt                # 11 个本地单元测试
│       │   └── TodoGroupingTest.kt                 # 5 个分组单元测试
│       └── androidTest/java/com/example/todoapp/
│           └── TodoDatabaseTest.kt                 # 4 个 Room 仪器测试
└── schemas/                                        # Room 导出的数据库结构
```

## 四、快速开始：云编译 APK（无需 Android Studio）

当前开发环境没有 JDK / Android SDK，项目通过 GitHub Actions 在云端编译。

1. 注册并登录 [GitHub](https://github.com)。
2. 新建一个空仓库（建议命名 `TodoApp`，可见性任意）。
3. 把本 `TodoApp` 文件夹的内容上传到仓库：
   - **方式 A（推荐，需 git）**：在本目录执行
     ```bash
     git init
     git add .
     git commit -m "init todo app"
     git branch -M main
     git remote add origin https://github.com/<你的用户名>/<仓库名>.git
     git push -u origin main
     ```
   - **方式 B（网页）**：仓库页面点 `Add file` → `Upload files`，把 `TodoApp` 内的文件和子目录整体拖入，保留目录结构，然后 `Commit changes`。
   - 注意：需要上传 `.github` 这个隐藏文件夹，它包含云编译配置。
4. 推送后进入仓库的 `Actions` 标签页，等待 `Build Debug APK` 工作流跑完（首次约 3–8 分钟）。
   - 若未自动触发，可在 Actions 页面点 `Run workflow` 手动触发。
5. 点击该次运行记录，在页面底部 `Artifacts` 区下载 `TodoApp-debug-apk`（zip 包）。
6. 解压得到 `app-debug.apk`，传到安卓手机安装。
   - 首次安装需在系统设置中允许「安装未知来源应用」。
   - 要求 Android 8.0 及以上。
   - `app-debug.apk` 使用调试签名，仅用于本地验证，不能上架应用商店。

## 五、本地构建（可选）

若你之后安装了 Android Studio：

1. Android Studio → `Open` → 选择 `TodoApp` 目录。
2. 首次打开会自动下载 Gradle 8.7 和依赖，等待同步完成。
3. 连接手机或启动模拟器，点击运行按钮。
4. 命令行方式（需 JDK 17 + Android SDK）：
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```

## 六、界面与交互设计

| 页面 | 元素 | 交互 |
| --- | --- | --- |
| 列表页 | 顶栏标题 | 显示当前分类名称与筛选结果数量 |
| 列表页 | 分类 Tab | 周任务 / 月任务 / 年任务，单选互斥切换；切换时清空状态与关键词筛选 |
| 列表页 | 顶栏搜索图标 | 点击展开/收起搜索框，仅在当前分类内输入即实时筛选；带清空按钮 |
| 列表页 | 状态 Chips | 全部 / 未完成 / 已完成，单选切换 |
| 列表页 | 任务卡片 | 点击卡片任意空白处进入编辑页；显示分类徽章、优先级、周期时间、截止日期 |
| 列表页 | 复选框 | 切换完成状态，已完成卡片背景置灰、标题加删除线 |
| 列表页 | 垃圾桶图标 | 直接删除该任务 |
| 列表页 | 分类徽章 | 周=蓝、月=紫、年=青，避免三类任务混淆 |
| 列表页 | 优先级标签 / 截止日期 | 红=高、橙=中、绿=低；逾期且未完成显示红色日期 |
| 列表页 | 右下角 FAB | 进入新增任务页，默认归入当前分类 |
| 编辑页 | 标题输入框 | 必填，为空点保存会提示 Toast |
| 编辑页 | 内容输入框 | 多行文本，最多显示 8 行后内部滚动 |
| 编辑页 | 分类 Chips | 单选周任务 / 月任务 / 年任务 |
| 编辑页 | 优先级 Chips | 单选高 / 中 / 低 |
| 编辑页 | 周期时间行 | 「选择」打开 Material 日期选择器，按当前分类格式化为周/月/年；「清除」移除 |
| 编辑页 | 截止日期行 | 「选择」打开 Material 日期选择器，「清除」移除日期 |
| 编辑页 | 完成状态勾选框 | 「标记为已完成」，保存后写入完成状态 |
| 编辑页 | 保存按钮 | 新增或修改后切到任务所属分类并返回列表页 |
| 编辑页 | 删除任务按钮 | 仅编辑已有任务时显示，删除后返回列表页 |

**屏幕适配**：全部使用 `dp` 与弹性布局（`LazyColumn` + `weight` + `verticalScroll`）；列表和编辑内容通过 `widthIn(max = 600.dp)` 限制最大宽度，在常见手机（约 360–430dp 宽）上铺满，在大屏/横屏上居中显示不会被拉伸。列表底部预留 88dp 内边距避免 FAB 遮挡最后一项。

**排序规则**：未完成在前 → 高优先级在前 → 有截止日期的在前且按日期升序 → 同条件下最新创建的在前。

## 七、数据持久化

- 数据库文件：`/data/data/com.example.todoapp/databases/todo.db`
- 通过 `TodoDatabase.getInstance(context)` 单例 + `TodoApplication.repository` 全局共享。
- 所有写操作在 `viewModelScope` 的协程中执行；`TodoDao.observeAll()` 返回 `Flow`，数据库变化后 UI 自动刷新。
- 枚举 `Priority` 与 `TaskCategory` 通过 `Converters` 以整数（`ordinal`）存入 SQLite。
- 当前数据库版本为 2。`MIGRATION_1_2` 为旧表增加 `category`（默认 0 = 周任务）与 `periodDate` 两列，升级安装不会丢失历史任务。

## 八、测试与验证

### 自动验证（云编译已包含）

- `./gradlew testDebugUnitTest`：共 16 个本地单元测试。
  - 11 个 ViewModel 测试：新增（含空标题校验与去空格、显式分类与周期时间）、编辑（保持原分类 / 跨分类迁移）、删除、完成状态切换、状态筛选、关键词筛选（标题+内容、忽略大小写）、分类互斥筛选与切换重置筛选。使用内存 `FakeTodoDao`，不需要真机。
  - 5 个分组测试：自然周边界（周日起止）、月分组跨年、年分组升序、未设置周期排最后、空输入。
- `./gradlew assembleDebug`：验证资源、依赖、KAPT 生成代码与打包全流程。

### 仪器测试（需连接设备或模拟器）

```bash
./gradlew connectedAndroidTest
```

`TodoDatabaseTest` 验证 Room 真实读写、分类与周期时间持久化、更新/删除以及 `Flow` 观察，共 4 个用例。CI 不运行此项，因为没有模拟器。

### 手动验证清单（装到手机后按顺序走一遍）

1. 首次打开默认「周任务」Tab，显示空状态提示，无崩溃。
2. 点 `+` 新增周任务：填标题、内容，选高优先级、周期时间、截止日期，保存后出现在周任务列表。
3. 切到「月任务」Tab 新增一条，再切「年任务」Tab 新增一条；三个 Tab 各自只显示自己那一条，互不混淆。
4. 卡片显示分类徽章（周=蓝/月=紫/年=青）、内容摘要、优先级、按分类格式化的周期时间、截止日期。
5. 点复选框，任务变灰且标题加删除线；也可在编辑页勾选「标记为已完成」。
6. 切到「未完成」/「已完成」Chips，列表只剩对应状态任务；切换分类后筛选自动重置为「全部」。
7. 点搜索图标，输入标题或内容里的英文（小写）关键词，只在当前分类内筛选且实时更新。
8. 点任务卡片进入编辑页，字段（含分类、周期时间、完成状态）正确回填；改成另一分类后保存，列表自动切到新分类并能看到该任务。
9. 在编辑页点「删除任务」，或在列表卡片直接点垃圾桶，任务消失。
10. **完全退出 App 后重新打开**，各类任务、分类归属、周期时间、完成状态、内容、优先级、截止日期都保持一致（验证持久化与 v1→v2 迁移）。

## 九、常见问题

- **CI 失败提示 SDK license**：workflow 直接使用 runner 预装 sdkmanager 接受许可并补装编译组件；若仍失败，检查 Actions 日志中的具体 SDK 组件缺失信息。
- **CI 失败提示 Gradle wrapper 找不到**：确认 workflow 中「生成 Gradle Wrapper」步骤已执行且未失败；本仓库刻意不提交二进制 `gradle-wrapper.jar`。
- **手机安装被拦截**：在「设置 → 安全/隐私 → 安装未知应用」中允许所用文件管理器或浏览器。
- **从旧版升级安装崩溃**：当前数据库版本为 2，已提供 `MIGRATION_1_2`；后续若再改动 `Todo` 实体字段，需继续升级 `@Database(version = ...)` 并补充对应 Migration。
