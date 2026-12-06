# M9 经典 Java Web 本地验证（初稿）
基于用户提供的 backend 快照 f20818c。仅新增 classic 与 docs/m9 文件，不改公共配置。原生 Servlet 使用 @WebServlet，依赖 Tomcat 9 注解扫描。借助 M1 UserQueryService 校验现有 LOGIN_USER 会话，登录仍用团队现有 /api/auth/login。独立 JDBC 使用 db.properties 与 DriverManager，不通过 MyBatis。教学表为待组长确认的额外表，不计入平台统计；不修改 M8 表。

## 测试
1. 在 M9 分支检查新增文件不存在后合入，执行 mvn clean package -DskipTests。若失败记录真实错误，不覆盖公共配置。
2. Workbench 检查 senzhi_db 与 sys_user 已创建。若未初始化，按当前仓库 sql/README.md 执行建库、建表、账号种子脚本。不要在已有共享库重跑可能破坏数据的脚本。仅本地执行本目录 classic_demo_local.sql。
3. 将 target 中的 WAR 部署到 Tomcat 9（Java 17 或与编译目标兼容的 JDK），记录实际 context path。用项目登录页或 Apifox 登录，浏览器必须使用同一会话 Cookie（也可通过浏览器同源 fetch 登录）。访问 /实际context/classic/observations。
4. 未登录访问返回 401；直接访问 list.jsp 返回 404。登录后新增、编辑、关键词查询；在 Workbench 查询教学表确认真实持久化。另一个账号不能访问前一个账号的记录。
5. 选择每页 20，刷新确认 Cookie；打开第二浏览器会话确认 application 计数共享，request 记录仅本次请求有效。测试全选、批量归档、分页回退、无数据。
6. 退出登录后再次访问应返回 401；测试账号禁用后失效。记录真实截图。此初稿尚未执行 Maven/Tomcat/MySQL 实测。
