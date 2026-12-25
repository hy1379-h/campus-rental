# 校园易租（campus-rental）

校园闲置物品按天租借与资产账本平台：**先算清楚，再决定租还是买**。

- 课程：《软件开发实践》课程期末项目
- 小组：韩烨（2024122064174）、郭晶（2024112101614）、李新（2024112101624）
- 代码仓库：<https://github.com/hy1379-h/campus-rental>
- 技术栈：Java 8 源码级别 / Servlet 4.0 / JSP 2.3 / JSTL 1.2 / 原生 JDBC / 内嵌 Tomcat 9.0.83 / Maven / SQLite（默认）或 MySQL 8 / 原生 CSS + JS / Three.js（3D 预览，可选）

> 本 README 对应公开源码版。项目说明文档与 AI 使用记录由小组另附提交：`校园易租项目说明文档.docx`、`校园易租_AI使用记录.docx`。

---

## 1. 快速开始

环境：JDK 8 及以上（本机实测 JDK 17 运行、Maven 3.10 使用 JDK 8 构建）、Maven 3.x。
默认数据库为 SQLite，**不需要安装数据库**；首次登录时自动建表并写入种子数据。

```bat
:: 在解压后的 campus-rental 目录下执行（cmd）
mvn clean package war:exploded
mvn exec:java -Dexec.args=8080
```

PowerShell 下请给参数加引号：

```powershell
mvn clean package war:exploded
mvn exec:java "-Dexec.args=8080"
```

看到 `BUILD SUCCESS` 与 `Starting ProtocolHandler ["http-nio-8080"]`、`校园易租 已启动` 后，打开：

**<http://127.0.0.1:8080/>**

也可以双击 `run.bat`：它会检查 8080 是否被占用，并询问 `[Y] 结束占用继续 8080 / [N] 改用 8081`，然后自动构建、启动。

### 演示账号

登录页**不展示**演示账号；学生账号也可在 `/register` 自行注册（初始信用 80）。以下为种子账号，口令均为 `123456`：

| 角色 | 账号 | 姓名 | 说明 |
|---|---|---|---|
| 管理员 | `admin` | 林舟（管理员） | 运营看板、理赔/申诉仲裁、操作日志 |
| 学生 | `zhangsan` | 张三 | 主演示账号，学号 2023110100001 |
| 学生 | `lisi` | 李四 | 另一主账号，学号 2023110200002 |
| 学生 | `wanghao` | 王浩 | 发布物品较多的主人 |
| 学生 | `chenjing` | 陈静 | 有超期、理赔历史数据 |
| 学生 | `zhaomin`、`sunyue`、`zhoutao`、`wudi`、`fenglei`、`hejing` | — | 其他种子学生，可用于演示不同信用状态 |

> 答辩演示请使用带 `data/` 的**答辩版备份**（其中包含鼠标 item id=14 的预生成 3D 模型）；干净源码包首次生成的库只有 11 件种子物品，不包含该鼠标 3D。

### 第一次启动看不到数据库？

数据库是**懒初始化**的：只打开登录页时 `data/campus-rental.db` 可能还不存在；**用 `zhangsan / 123456` 登录一次**后才会生成（约 200KB）并写入种子数据（11 个用户、11 件物品、51 条订单、19 张物品照片等）。终端会打印：

```text
数据库就绪: sqlite jdbc:sqlite:data/campus-rental.db
```

---

## 2. 目录与文档

```
campus-rental/
├─ src/main/java/com/campusrent/
│  ├─ App.java            启动入口（端口检查、内嵌 Tomcat）
│  ├─ db/                 Db（连接/事务/映射）、Seeder（种子数据）
│  ├─ model/              领域对象（User、Item、Order 等）
│  ├─ repo/               手写 SQL 的数据访问
│  ├─ service/            BookingService、CreditPolicy、PhotoService、Model3dService、ReturnService、RecommendService、StatsService
│  ├─ util/               Passwords、Audit、Web、Dates、Dicts、Csv、ImageUtil、Pinyin
│  └─ web/                Servlet 控制器与 AuthFilter、CsrfFilter
├─ src/main/webapp/
│  ├─ WEB-INF/views/      JSP 视图（登录、注册、广场、详情、发布、订单、后台、日志等）
│  ├─ WEB-INF/web.xml     显式路由与过滤器映射
│  └─ assets/             app.css、item3d.js、three.min.js、GLTFLoader.js
├─ src/main/resources/
│  ├─ db.properties       数据库与种子开关
│  └─ db/                 两套建表脚本（与项目根 db/ 同步）
├─ db/                    schema-sqlite.sql、schema-mysql.sql
├─ tools3d/               可选 3D 生成脚本与说明（运行时/权重不随包提交）
├─ pom.xml                 Maven 配置（war / exec）
├─ run.bat / run.sh        一键构建启动脚本
└─ README.md
```

**提交物中的两份文档**（不在源码 zip 内，另附）：

- `校园易租项目说明文档.docx`：项目概述、需求分析、系统设计（架构图、ER 图、17 张表结构）、功能实现、界面截图、部署、测试、总结与改进。
- `校园易租_AI使用记录.docx`：8 条总览、5 条九字段代表性记录、一次完整对话过程、必须由人决定的事项与反思。

在线仓库：<https://github.com/hy1379-h/campus-rental>（main 分支）。`.gitignore` 已排除 `target/`、`data/`、IDE 配置与虚拟环境。

---

## 3. 功能清单

- **账号**：学生自助注册、登录、退出；用户名/学号唯一；初始信用 80；修改姓名/13 位学号；修改密码需验证当前密码。
- **物品**：发布（标题、品类、日租、押金、估值、租期、买入价、年维护成本、配件、瑕疵）；按 8 个角度槽位上传照片；编辑（保留已有角度照片与 3D，重选角度才替换；可重建 3D）；上下架、软删除、档期锁定、补传照片。
- **检索**：品类、关键词、可租日期筛选；最受欢迎、最新发布、日租（升/降）、押金升序、评分优先 6 种排序；每页 9 条分页并保留查询条件；按规则的个性化推荐。
- **交易**：下单申请 → 主人确认/拒绝 → 取件（主人出手照 + 租客到手照）→ 使用中 → 归还（交还照）→ 验收（收回照）→ 完成；支持取消、超期标记、理赔、申诉仲裁、追偿补缴、双向评价。
- **押金与信用**：保证金账户（可用、冻结、授信占用）、充值/提现（线下登记）、流水导出；L0–L3 授信档位；验收解冻；损坏/丢失理赔；信用分加减明细。
- **回本账本**：回本进度、出租率、月均净收入、预计回本；平台回本榜；首页计算器。
- **后台**：运营看板、理赔/申诉仲裁、后台 CSV 导出；管理员操作日志查询、筛选、分页与 CSV 导出（普通用户访问为 403）。
- **3D 预览（可选）**：按角度照片 → Hunyuan3D-2mv 多视角 / TripoSR 单图 / 轮廓回退 → 网格简化 → 实拍投影着色 → GLB；首屏先实拍，点击 3D 标签后才加载。

### 当前边界（如实说明）

- 超期：进入「我的租借」或订单详情时才标记；只扣一次 5 分，无滞纳金、不按天累计；超期后验收通过仍会 +2 分（实际净 −3）。无后台定时任务。
- 押金：没有真实支付通道，充值/提现/补缴均为线下登记；理赔只从冻结押金扣，不足转欠款。
- 3D：模型细节偏简化、无完整 UV 贴图、依赖本机 GPU/Python（约 10GB 运行时不在包内）；现场演示使用预生成模型，不现场等待 2–3 分钟生成。
- MySQL：已提供 MySQL 8 建表脚本与驱动，但**本机未完成 MySQL 路径实测**；答辩默认用 SQLite。
- 测试：没有自动化测试/CI；未做并发压测、MySQL 实测、多浏览器兼容与专业安全测试。
- 后续展望（未实现）：求租需求撮合、拼租、短信/邮件、真实支付、定时任务等。

---

## 4. 配置说明

### 4.1 数据库

`src/main/resources/db.properties` 默认：

```properties
db.type=sqlite
db.driver=org.sqlite.JDBC
db.url=jdbc:sqlite:data/campus-rental.db
db.username=
db.password=
db.autoInit=true
db.seed=true
```

- `db.autoInit=true`：首次获取连接时执行建表脚本（幂等）。
- `db.seed=true`：仅当 `users` 表为空时写入种子用户、物品、订单等。
- SQLite 数据库文件位于项目根目录 `data/campus-rental.db`（相对启动目录）；上传图片、3D 模型也在 `data/uploads`、`data/models`。**这些运行数据不在公开源码包内。**
- 不要同一时间用多个应用实例写同一个 SQLite 文件，否则可能出现 `database is locked`。

### 4.2 切换到 MySQL（可选，未在本机实测）

1. 在 MySQL 8 中创建数据库（建议 `campus_rental`，字符集 `utf8mb4`）。
2. 执行 `db/schema-mysql.sql`（或 `src/main/resources/db/schema-mysql.sql`，两者内容一致）。
3. 修改 `src/main/resources/db.properties`：
   ```properties
   db.type=mysql
   db.driver=com.mysql.cj.jdbc.Driver
   db.url=jdbc:mysql://127.0.0.1:3306/campus_rental?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
   db.username=root
   db.password=你的密码
   ```
   也可以用 `-Dcampus.db.url=...` 等参数覆盖（详见 `db.properties` 注释）。
4. 重新 `mvn clean package war:exploded` 并启动。**本机没有完成该路径的登录与业务验证；现场不熟悉时保持 SQLite。**

### 4.3 端口

- 默认 8080；`mvn exec:java "-Dexec.args=8081"` 可换端口。
- `App` 启动前会用 `ServerSocket` 检查端口；被占用时打印排查命令（netstat / taskkill / 换端口）并退出。
- 8080 与 8081 可同时运行不同实例（不要两个实例共用同一 SQLite 文件）。

### 4.4 3D 重建（可选）

重新生成 3D 需要本机额外安装 Python 3.11 及依赖、模型权重与轮廓重建运行时；这些约 10GB 的运行时不在源码包/答辩版压缩包内。本机开发时位于 `C:\Users\hy060\hy3d_runtime`、`C:\Users\hy060\triposr_runtime`、`_ai3d\venv` 等，可用 `-Dcampus.model3d.python` 或环境变量 `CAMPUS_3D_PYTHON` 覆盖 Python 路径。**缺少这些依赖只影响「重新生成 3D」，不影响启动、发布、编辑、下单、查看实拍和已生成的 GLB。**

---

## 5. 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 端口 8080 被占用 / 启动失败 | 旧 Java、Tomcat 或 IDEA 还在跑 | `netstat -ano \| findstr :8080` 找 PID；`taskkill /PID <PID> /F`；或换 8081；`run.bat` 会给 Y/N |
| `mvn clean` 删不掉 `jstl-1.2.jar` | 旧进程占用 `target` | 先结束旧 `java.exe` 再构建 |
| 打开登录页但没有 `data` 目录 | 数据库懒初始化 | 用 `zhangsan / 123456` 登录一次再看 |
| 页面 500 / 找不到 JSP | 没在项目根目录启动，或 `target` 未重新构建 | 在 `campus-rental` 根目录执行 `mvn clean package war:exploded` 后重启 |
| 普通学生看不到后台/日志入口 | 非管理员 | 用 `admin / 123456` 登录；学生直接访问 `/admin/logs` 返回 403 |
| 3D 标签不可用 | 缺 Python/GPU 运行时，或模型未生成 | 看实拍即可；答辩用带 `data` 的答辩版；不要在主线现场等生成 |
| 终端中文乱码 | Windows 终端编码（GBK） | 不影响功能；可改用支持 UTF-8 的终端 |

更多部署与答辩演练步骤见《校园易租项目说明文档》第 6 章。

---

## 6. 安全与实现说明（简版）

- 口令只存“固定盐 + SHA-256”摘要（课程项目水平，非 bcrypt/Argon2）；会话 4 小时过期，退出 invalidate。
- `AuthFilter` 拦截未登录请求；角色与归属在 Service/Servlet 逐项校验。
- `CsrfFilter` 对 POST 比较 `Origin`/`Referer` 同源（不是 CSRF Token）；用 curl 测试 POST 时请带 `-H "Origin: http://127.0.0.1:8080"`。
- 所有 SQL 使用 `PreparedStatement`；排序字段只从 6 个白名单映射，不拼接用户输入。
- 上传限制：单张 ≤5MB，仅 jpg/png/webp，每环节每人最多 6 张；服务端统一压缩并记录 SHA-256。
- `audit_logs` 记录登录/失败/退出、注册、改密、物品变动、订单/资金/仲裁/导出等动作；管理员可查/导出。

## 7. 已知不足与改进方向

超期规则（无定时任务、无滞纳金、超期后验收仍 +2）、SQLite 单实例限制与并发未压测、MySQL 未实测、无自动化测试/CI、3D 质量与运行时依赖、真实支付/短信邮件/求租撮合与拼租未实现。详细改进方向见项目说明文档第 8 章。

---

*最后更新：2026-12-25*
