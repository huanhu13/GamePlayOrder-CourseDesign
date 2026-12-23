# 部署说明（DEPLOY.md）

本项目为 **JavaEE 8（javax.servlet）+ Tomcat 9 + JDK 8 + MySQL 8** 的 WAR 应用，
部署产物只有一个 `GamePlayOrder.war`，不依赖 IDE 的运行配置。

## 1. 环境前提

| 组件 | 版本要求 | 本机实测版本 | 校验命令 |
|---|---|---|---|
| JDK | 8（1.8.0_xxx） | 1.8.0_504（Temurin） | `java -version` |
| Maven | 3.6+ | 3.9.16 | `mvn -v` |
| Tomcat | **9.x（不能用 10/11）** | 9.0.122 | 查看 `lib/servlet-api.jar` 是否为 `javax` 包 |
| MySQL | 8.0 | 8.0.45 | `mysql --version` |

> Tomcat 10 起包名由 `javax.servlet` 改为 `jakarta.servlet`，本项目放进去会 404 /
> `ClassNotFoundException: javax.servlet.http.HttpServlet`，必须用 9.x。

## 2. 初始化数据库

```bash
mysql -uroot -p --default-character-set=utf8mb4 < db/schema.sql
mysql -uroot -p --default-character-set=utf8mb4 < db/seed.sql
```

- `db/schema.sql`：建库、5 张表、5 个唯一约束、7 个二级索引与 `CHECK(score BETWEEN 1 AND 5)`；
  不写数据，可重复执行（`CREATE TABLE IF NOT EXISTS`）。
- `db/seed.sql`：演示数据——8 个账号（口令均 `123456`，PBKDF2 摘要）、7 位陪玩师
  （1 位待审）、4 笔不同状态的订单、1 条评价、1 条结算。**重复执行会重复插入，先清库再跑。**

分开两个脚本的原因是"结构"与"数据"的生命周期不同：上线只跑 schema，演示才跑 seed。

验证：

```sql
USE gameplayorder;
SELECT COUNT(*) FROM user;      -- 8
SELECT COUNT(*) FROM playmate;  -- 7
SELECT COUNT(*) FROM orders;    -- 4
```

更完整的复现步骤见 `docs/部署/部署说明.md`。

## 3. 配置数据库连接

```bash
copy src\main\resources\db.properties.example src\main\resources\db.properties
```

编辑 `db.password`。该文件已在 `.gitignore` 中排除，不会提交。

也可以不建文件，直接用启动参数覆盖（优先级：`-D` 参数 > 环境变量 > 配置文件）：

```bash
set CATALINA_OPTS=-Ddb.url=jdbc:mysql://localhost:3306/gameplayorder?useSSL=false^&serverTimezone=Asia/Shanghai^&characterEncoding=utf8 -Ddb.username=root -Ddb.password=你的密码
```

## 4. 构建

```bash
mvn clean package
```

成功标志：`target/GamePlayOrder.war`（约 7.7 MB），控制台出现 `BUILD SUCCESS`。

## 5. 部署与启动

```bash
copy target\GamePlayOrder.war %CATALINA_HOME%\webapps\
%CATALINA_HOME%\bin\startup.bat
```

WAR 放进 `webapps` 后由 Tomcat 自动解压，上下文路径 = war 文件名（去掉 .war），
即 `/GamePlayOrder`。日志里应出现
`web应用程序存档文件[...GamePlayOrder.war]的部署已在[xxx]ms内完成`。

## 6. 访问与验证

| 验证项 | 地址 / 操作 | 期望结果 |
|---|---|---|
| 健康检查 | `GET http://localhost:8080/GamePlayOrder/health` | 200，`UP db=up time=...` |
| 首页 | `http://localhost:8080/GamePlayOrder/` | 200，电竞风首页（Banner + 分类 + 大神推荐） |
| 未登录拦截 | 直接访问 `/GamePlayOrder/order/list` | 302 跳转 `/login.jsp`，提示"请先登录" |
| 登录 | admin / 123456（管理员）、zhangsan / 123456（普通用户）、lisi / 123456（陪玩师） | 登录后右上角显示昵称 |
| 下单 | 大厅 → 立即下单 → 填预约时间与时长 | 订单列表出现新订单，金额 = 时薪 × 时长 |
| 状态流转 | 陪玩师账号登录 → 接单 → 开始服务 → 完成服务 | 状态 0→1→2→3，按钮随状态变化 |
| 评价与结算 | 下单用户对"待评价"订单打分 | 订单变已完成，管理员结算页新增一条（平台抽 20%） |

一键验证脚本：

```powershell
powershell -ExecutionPolicy Bypass -File deploy\verify-health.ps1 -Base http://localhost:8080/GamePlayOrder
```

## 7. 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 启动即 500，日志 `数据库密码未配置` | `db.properties` 缺失且未提供 `-Ddb.password` / `DB_PASSWORD` | 建配置文件或加启动参数 |
| 访问根路径 404 | war 名与访问路径不一致（上下文 = war 文件名） | 按 `/GamePlayOrder/` 访问，或改 `finalName` |
| 页面中文乱码 | 建库/导库未用 utf8mb4 | 重建库时加 `--default-character-set=utf8mb4`；连接串带 `characterEncoding=utf8` |
| `Access denied for user 'root'@'localhost'` | 口令错或账号无本地权限 | 核对 `db.password`，命令行 `mysql -uroot -p` 先验证 |
| 8080 端口被占用 | 已有 Tomcat 或其他进程监听 | 改 `conf/server.xml` 的 Connector 端口，改后重启 |
| `Table 'gameplayorder.user' doesn't exist` | 未执行初始化脚本 | 执行第 2 步 |
| 静态资源 404、样式全丢 | 部署时改过 war 名，JSP 用了 `${pageContext.request.contextPath}` 相对前缀 | 上下文路径变化后需按新路径访问，不要手改 JSP |
| 部署到 Tomcat 10/11 报 `NoClassDefFoundError: javax/servlet/...` | jakarta 容器不兼容 javax 应用 | 换回 Tomcat 9 |

## 8. 目录约定

```
src/main/java/com/game/{entity,dao,service,servlet,filter,util}
src/main/resources/db.properties(.example)
src/main/webapp/{*.jsp,common/,css/,js/,images/,WEB-INF/web.xml}
sql/gameplayorder.sql
deploy/verify-health.ps1
```
