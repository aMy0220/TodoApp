# TodoApp — 安卓待办事项 App

一款原生 Android Todo App，支持任务增删改查、完成状态切换、备注、优先级、截止日期，以及按状态和关键词筛选。数据使用 Room（SQLite）持久化，应用重启后不会丢失。

## 一、功能清单

| 功能 | 说明 |
| --- | --- |
| 新增任务 | 右下角 `+` 进入编辑页，填写标题（必填）、备注、优先级、截止日期 |
| 编辑任务 | 点击任务卡片进入编辑页，修改后保存 |
| 删除任务 | 卡片右侧垃圾桶图标，或编辑页底部「删除任务」 |
| 完成状态 | 点击卡片左侧复选框，未完成 ↔ 已完成；已完成任务标题加删除线并置灰 |
| 备注 | 编辑页支持多行文本，列表卡片显示最多 2 行摘要 |
| 状态筛选 | 顶部 Chips：全部 / 未完成 / 已完成 |
| 关键词筛选 | 顶栏搜索图标展开输入框，同时匹配标题和备注，忽略大小写 |
| 截止日期 | 编辑页调用系统 Material DatePicker 选择；逾期且未完成显示红色 |
| 优先级 | 高 / 中 / 低，列表用红 / 橙 / 绿标签区分，排序时高优先级靠前 |
| 数据持久化 | Room 数据库落盘，重启 App 数据保留 |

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
│       │   │   │   ├── Todo.kt                     # Room 实体
│       │   │   │   ├── Converters.kt               # 枚举 ↔ 整数
│       │   │   │   ├── TodoDao.kt                  # SQL 查询与 Flow
│       │   │   │   ├── TodoDatabase.kt             # 数据库单例
│       │   │   │   └── TodoRepository.kt           # 数据访问仓库
│       │   │   ├── ui/
│       │   │   │   ├── TodoViewModel.kt            # 业务状态与筛选逻辑
│       │   │   │   ├── TodoNavHost.kt              # 页面导航
│       │   │   │   ├── list/TodoListScreen.kt      # 列表页
│       │   │   │   ├── list/TodoItem.kt            # 任务卡片
│       │   │   │   ├── edit/TodoEditScreen.kt      # 新增/编辑页
│       │   │   │   └── theme/                      # 颜色、字体、主题
│       │   │   └── util/DateUtils.kt               # 日期格式化与逾期判断
│       │   └── res/                                # 主题、字符串、自适应图标
│       ├── test/java/com/example/todoapp/
│       │   └── TodoViewModelTest.kt                # 7 个本地单元测试
│       └── androidTest/java/com/example/todoapp/
│           └── TodoDatabaseTest.kt                 # 3 个 Room 仪器测试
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
| 列表页 | 顶栏标题 | 显示当前筛选结果数量 |
| 列表页 | 顶栏搜索图标 | 点击展开/收起搜索框，输入即实时筛选；带清空按钮 |
| 列表页 | 状态 Chips | 全部 / 未完成 / 已完成，单选切换 |
| 列表页 | 任务卡片 | 点击卡片任意空白处进入编辑页 |
| 列表页 | 复选框 | 切换完成状态，已完成卡片背景置灰、标题加删除线 |
| 列表页 | 垃圾桶图标 | 直接删除该任务 |
| 列表页 | 优先级标签 / 截止日期 | 红=高、橙=中、绿=低；逾期且未完成显示红色日期 |
| 列表页 | 右下角 FAB | 进入新增任务页 |
| 编辑页 | 标题输入框 | 必填，为空点保存会提示 Toast |
| 编辑页 | 备注输入框 | 多行文本，最多显示 8 行后内部滚动 |
| 编辑页 | 优先级 Chips | 单选高 / 中 / 低 |
| 编辑页 | 截止日期行 | 「选择」打开 Material 日期选择器，「清除」移除日期 |
| 编辑页 | 保存按钮 | 新增或修改后返回列表页 |
| 编辑页 | 删除任务按钮 | 仅编辑已有任务时显示，删除后返回列表页 |

**屏幕适配**：全部使用 `dp` 与弹性布局（`LazyColumn` + `weight` + `verticalScroll`）；列表和编辑内容通过 `widthIn(max = 600.dp)` 限制最大宽度，在常见手机（约 360–430dp 宽）上铺满，在大屏/横屏上居中显示不会被拉伸。列表底部预留 88dp 内边距避免 FAB 遮挡最后一项。

**排序规则**：未完成在前 → 高优先级在前 → 有截止日期的在前且按日期升序 → 同条件下最新创建的在前。

## 七、数据持久化

- 数据库文件：`/data/data/com.example.todoapp/databases/todo.db`
- 通过 `TodoDatabase.getInstance(context)` 单例 + `TodoApplication.repository` 全局共享。
- 所有写操作在 `viewModelScope` 的协程中执行；`TodoDao.observeAll()` 返回 `Flow`，数据库变化后 UI 自动刷新。
- 枚举 `Priority` 通过 `Converters` 以整数（`ordinal`）存入 SQLite。

## 八、测试与验证

### 自动验证（云编译已包含）

- `./gradlew testDebugUnitTest`：7 个 ViewModel 单元测试，覆盖新增（含空标题校验与去空格）、编辑、删除、完成状态切换、状态筛选、关键词筛选（标题+备注、忽略大小写）。使用内存 `FakeTodoDao`，不需要真机。
- `./gradlew assembleDebug`：验证资源、依赖、KAPT 生成代码与打包全流程。

### 仪器测试（需连接设备或模拟器）

```bash
./gradlew connectedAndroidTest
```

`TodoDatabaseTest` 验证 Room 真实读写、更新/删除以及 `Flow` 观察，共 3 个用例。CI 不运行此项，因为没有模拟器。

### 手动验证清单（装到手机后按顺序走一遍）

1. 首次打开显示空状态提示，无崩溃。
2. 点 `+` 新增任务：填写标题、备注，选高优先级和截止日期，保存后列表出现该任务。
3. 任务卡片显示备注摘要、优先级标签（红）、截止日期。
4. 点复选框，任务变灰且标题加删除线。
5. 切到「未完成」/「已完成」Chips，列表只剩对应状态任务。
6. 点搜索图标，输入标题里的英文（小写）或备注里的关键词，结果正确且实时更新。
7. 点任务卡片进入编辑页，字段正确回填；修改后保存，列表同步更新。
8. 在编辑页点「删除任务」，返回后列表中该任务消失。
9. 也可以在列表卡片直接点垃圾桶删除。
10. **完全退出 App 后重新打开**，此前所有任务、完成状态、备注、优先级、截止日期都保持一致（验证持久化）。

## 九、常见问题

- **CI 失败提示 SDK license**：`android-actions/setup-android@v3` 已自动接受许可；若仍失败，检查 Actions 日志中的具体 SDK 组件缺失信息。
- **CI 失败提示 Gradle wrapper 找不到**：确认 workflow 中「生成 Gradle Wrapper」步骤已执行且未失败；本仓库刻意不提交二进制 `gradle-wrapper.jar`。
- **手机安装被拦截**：在「设置 → 安全/隐私 → 安装未知应用」中允许所用文件管理器或浏览器。
- **修改数据库结构后安装崩溃**：当前版本为 1，如果后续改动 `Todo` 实体字段，需要升级 `@Database(version = 2)` 并提供 Migration。
