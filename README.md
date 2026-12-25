# GamePlayOrder · 游戏陪玩订单评价系统

《Java EE及高级开发课程设计》个人项目仓库。

| 项目信息 | 内容 |
| --- | --- |
| 姓名 / 学号 / 班级 | 刘斌毅 / 24110741008 / 24软工一班 |
| 题目类别 | 电子商务与在线交易 |
| 题目名称 | 游戏陪玩订单评价系统（下单—接单—服务—评价—结算闭环） |
| 题目编号 | 以课程平台抽题记录与《选题确认单》为准（答辩时出示） |
| 仓库命名 | 按设计方案要求应为 `javaee-cd-2025-学号-姓名`；本仓库沿用早期创建的名称，学号与姓名在上表登记 |
| 当前版本 | v1.0（答辩版本） |

一句话说明：普通用户按小时下单购买陪玩服务，陪玩师接单并推进服务状态，完成后用户评价、系统按 20% 抽成自动生成结算记录，管理员负责陪玩师入驻审核与结算查看。

## 技术栈

| 层次 | 技术 | 选型理由（详见 ADR） |
| --- | --- | --- |
| 表现层 | JSP + JSTL + 原生 CSS | 课程要求以 Servlet/JSP 为主，不引入前端框架，页面结构与数据流可直接对应 |
| 控制层 | Servlet 4.0（注解注册）+ Filter | 一个 URL 一个控制器，便于答辩时按调用链追溯 |
| 业务层 | Service | 事务边界、状态机、金额规则集中在业务层，控制器不写业务 |
| 持久层 | 原生 JDBC + DAO（PreparedStatement） | 手写 SQL 便于说明索引与注入防护，不依赖 ORM |
| 数据库 | MySQL 8.0（InnoDB、utf8mb4） | 事务与外键可用，课程环境已具备 |
| 构建 / 运行 | Maven（war） + Tomcat 9 | Servlet 4.0 使用 `javax.*`，Tomcat 10+ 改用 `jakarta.*` 不兼容 |
| 口令存储 | PBKDF2-HMAC-SHA256（12 万次迭代、随机盐） | 见 ADR-004，兼容历史 MD5 并自动升级 |

## 运行步骤（他机复现）

1. **装环境**：JDK 8+、Maven 3.6+、MySQL 8.0、Tomcat 9.x（不要用 Tomcat 10+）。
2. **建库与导数据**：
   ```bash
   mysql -uroot -p < db/schema.sql
   mysql -uroot -p gameplayorder < db/seed.sql
   ```
   脚本会创建 `gameplayorder` 库、5 张表、5 个唯一约束与 7 个二级索引，并写入演示数据。
3. **配置连接**（本机 `db.properties` 不入库）：
   ```bash
   cp src/main/resources/db.properties.example src/main/resources/db.properties
   # 编辑 db.password 为你的本机口令，其余三项按需改
   ```
   文件只有三个键，没有别的开关：

   | 键 | 必填 | 示例值 | 说明 |
   | --- | --- | --- | --- |
   | `db.url` | 是 | `jdbc:mysql://localhost:3306/gameplayorder?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8` | 四个参数缺一不可：`useSSL=false` 免证书；`allowPublicKeyRetrieval=true` 是 MySQL 8 用 `caching_sha2_password` 时的公钥检索开关，缺了会报 `Public Key Retrieval is not allowed`；`serverTimezone=Asia/Shanghai` 防时区偏移；`characterEncoding=utf8` 防中文乱码 |
   | `db.username` | 是 | `root` | 数据库账号 |
   | `db.password` | 是 | 你的口令 | 为空时应用启动直接抛"数据库密码未配置"，不会带空口令去连 |

   取值顺序（`DBUtil.resolve`，前者覆盖后者）：`db.properties` → JVM 参数 `-Ddb.url/-Ddb.username/-Ddb.password` → 环境变量 `DB_URL/DB_USERNAME/DB_PASSWORD` → 代码内置默认（`localhost:3306/gameplayorder`、`root`、空口令）。

   **关于连接池参数**：本版本没有连接池，`DBUtil` 每次 `DriverManager.getConnection()` 现开现关，所以 `db.properties` 里不存在 `maxPoolSize`、`connectionTimeout` 之类配置，填了也不生效。这是主动取舍，理由与启用阈值写在 [ADR-008](架构与数据库文档.md)；将来若要引 HikariCP，只需在 `pom.xml` 加依赖、把 `DBUtil` 改成从 `DataSource` 取连接，改动集中在一个类，配置文件再加 4 个键即可。

   **打包注意**：`db.properties` 必须放在 `src/main/resources/`，`mvn package` 才会把它打进 `WEB-INF/classes/`；直接丢进 `webapps/GamePlayOrder/` 根目录不生效。
4. **打包部署**：
   ```bash
   mvn clean package
   cp target/GamePlayOrder.war $CATALINA_HOME/webapps/
   $CATALINA_HOME/bin/startup.sh    # Windows 用 startup.bat
   ```
5. **验证**：
   - 首页 `http://localhost:8080/GamePlayOrder/`
   - 健康检查 `http://localhost:8080/GamePlayOrder/health`，返回 `UP db=up time=...` 说明应用与数据库都通
   - 演示账号：`admin` / `zhangsan` / `lisi` 等，口令统一 `123456`

更细的部署步骤与排错见 [`docs/部署/部署说明.md`](docs/部署/部署说明.md) 与 `DEPLOY.md`。

## 目录说明

```
GamePlayOrder/
├─ README.md                 # 本文件：题目、技术栈、运行步骤、AI 声明
├─ AI_LOG.md                 # AI 协作记录（工具 / 目的 / 提示要点 / 采纳与修改）
├─ 需求文档.md               # 需求规格 v1.0（14 项功能 + 状态机 + 验收追踪）
├─ 架构与数据库文档.md        # 分层、ADR、调用链、5 表结构与索引设计
├─ pom.xml
├─ db/                       # 数据库脚本（一键建库）
│  ├─ schema.sql             # 建库建表、约束、外键、索引
│  ├─ seed.sql               # 演示数据
│  └─ README.md
├─ docs/
│  ├─ 需求/需求规格说明书-v0.1.md / v0.2.md / v0.3.md / 需求评审意见与回应记录.md
│  ├─ 设计/架构设计说明书.md / 数据库设计说明书.md / 接口清单.md / 版本差异对照-架构与数据库.md
│  ├─ 测试/测试用例集.md / 测试报告.md / 缺陷登记与回归记录.md
│  ├─ 部署/部署说明.md
│  ├─ 过程/整改台账.md / 仓库过程记录.md
│  └─ 答辩/答辩陈述稿与演示脚本.md / 工程总结报告.md
├─ src/main/
│  ├─ java/com/game/
│  │  ├─ entity/             # 5 个实体
│  │  ├─ dao/                # 5 个 DAO，全部 PreparedStatement
│  │  ├─ service/            # 业务规则、状态机、事务
│  │  ├─ servlet/            # 14 个控制器（含 HealthServlet）
│  │  ├─ filter/             # 编码、登录、统一异常
│  │  └─ util/               # DBUtil、PasswordUtil（MD5Util 仅保留兼容）
│  ├─ resources/             # db.properties.example
│  └─ webapp/                # JSP、CSS、JS、图片、web.xml
├─ deploy/verify-health.ps1  # 部署后健康检查脚本
├─ legacy/                   # 早期探索版本（com.kmu 包），仅存档不参与构建
└─ 实验报告/                  # 课程八次实验报告（docx）
```

分层与模块的职责边界、接口约定见 [`docs/设计/架构设计说明书.md`](docs/设计/架构设计说明书.md)。

## 分支与提交规范

- 分支模型：`main`（可运行主干）+ `dev`（集成分支）+ `feature/*`（功能分支），功能完成后提 PR 合入 `dev`，节点验收后 `dev` 合入 `main`。
- 提交信息：`类型(范围): 说明`，类型取 `feat` / `fix` / `refactor` / `docs` / `test` / `chore`。
- 里程碑标签：`v0.1` 需求冻结 → `v0.2` 架构评审 → `v0.5` 中期版本 → `v1.0` 答辩版本。

## AI 工具使用声明

本项目为 AI 友好型课程作业，使用 AI 编程助手参与下列工作，**全部实质性协作逐条记录在 [`AI_LOG.md`](AI_LOG.md)**：

| 使用级别 | 场景 | 留痕 |
| --- | --- | --- |
| L1 自由使用 | 代码补全、报错解释、CSS 样式微调、文档措辞润色 | README 声明（本节） |
| L2 须声明 | 需求用例清单补全、架构方案比选、E-R 与建表语句初稿、事务与口令方案的候选对比、测试用例骨架 | `AI_LOG.md` 逐条记录，含"未采纳的建议及原因" |
| L3 禁止 | 整包提交、伪造运行结果与提交时序、照读 AI 问答稿 | 本项目未发生 |

作者可对仓库中任意文件说明其入参、出参、调用链与失败点；答辩时接受随机抽取代码解释。

## 文档索引

| 文档 | 位置 |
| --- | --- |
| 需求规格说明书 v0.1 / v0.2 / v0.3（v0.3 为回应第二轮评语的重写版） | `docs/需求/` |
| 需求评审意见与回应记录（三轮） | `docs/需求/需求评审意见与回应记录.md` |
| 架构设计说明书（分层图、模块图、部署图、ADR） | `docs/设计/架构设计说明书.md` |
| 版本差异对照：架构与数据库 v0.2 → v1.0（逐条列出改了什么、为什么改） | `docs/设计/版本差异对照-架构与数据库.md` |
| 数据库设计说明书（E-R、表结构、索引） | `docs/设计/数据库设计说明书.md` |
| 接口清单（路径、参数、返回、错误码、权限） | `docs/设计/接口清单.md` |
| 测试用例集 / 测试报告 / 缺陷登记与回归 | `docs/测试/` |
| 部署说明 | `docs/部署/部署说明.md` |
| 整改台账（评语—整改—证据） | `docs/过程/整改台账.md` |
| 仓库过程记录（分支、PR、标签、提交规范自查） | `docs/过程/仓库过程记录.md` |
| AI 使用日志（分级留痕与未采纳建议） | `AI_LOG.md` |
| 需求文档（v1.0，功能清单与验收追踪） | `需求文档.md` |
| 架构与数据库文档（分层、ADR、表结构、索引） | `架构与数据库文档.md` |
| 答辩陈述稿与演示脚本、工程总结报告 | `docs/答辩/` |

## 常见问题

**部署到 Tomcat 10/11 后 404 或 `ClassNotFoundException: javax.servlet.*`？**
项目基于 Servlet 4.0，必须使用 Tomcat 9。

**启动报"数据库密码未配置"？**
没有 `db.properties` 且未设置 `DB_PASSWORD`。复制模板填写，或设置环境变量。

**页面中文乱码？**
连接串已带 `characterEncoding=utf8`；导入脚本时加 `--default-character-set=utf8mb4`。

## 说明

课程设计用途，未接入真实支付与实名认证；金额、抽成比例、演示账号均为教学数据。
