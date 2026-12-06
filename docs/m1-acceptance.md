# M1 验收清单执行说明

本文件对应 `spec.md` 的 Acceptance Criteria 1–13，给出可复现的验证命令。

## 0. 前置条件

```bash
# 1) 建库与导入（口令 123456）
mysql -u root -p123456 < sql/00_create_db.sql
mysql -u root -p123456 senzhi_db < sql/01_schema.sql
mysql -u root -p123456 senzhi_db < sql/data/01_auth_seed.sql

# 2) 编译与测试
./mvnw -q test-compile && ./mvnw test

# 3) 部署（Tomcat 9.x）
./mvnw -q package
# 将 target/backend-1.0-SNAPSHOT.war 复制到 $CATALINA_HOME/webapps/ROOT.war
```

下文以 `BASE=http://localhost:8080`、Cookie 文件 `cookies.txt` 为例。

## 1. 演示账号可登录（AC 1、AC 2）

```bash
curl -s -X POST $BASE/api/auth/login \
  -H 'Content-Type: application/json' \
  -c cookies.txt \
  -d '{"username":"user_demo","password":"Senzhi@123"}'
# 期望：{"code":200,...,"data":{"roles":["USER"],"superAdmin":false}}

curl -s $BASE/api/auth/me -b cookies.txt
# 期望：同上的用户资料，且不含 passwordHash / securityAnswerHash
```

明文口令检查：

```sql
SELECT username, LEFT(password_hash, 22) AS prefix FROM sys_user LIMIT 3;
-- 期望：全部以 pbkdf2_sha256$65536$ 开头
SELECT COUNT(*) FROM sys_user WHERE password_hash NOT LIKE 'pbkdf2_sha256$%';
-- 期望：0
```

## 2. 注册约束（AC 3）

```bash
# 重复用户名 -> 409
curl -s -o /dev/null -w '%{http_code}\n' -X POST $BASE/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"user_demo","password":"Senzhi123","realName":"重复"}'
# 期望：409

# 试图通过参数提权 -> 角色仍只有 USER
curl -s -X POST $BASE/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"try_admin","password":"Senzhi123","realName":"提权测试","roleCode":"SUPER_ADMIN","superAdmin":true}'
curl -s -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"try_admin","password":"Senzhi123"}'
# 期望：roles 仅 ["USER"]
```

## 3. 会话固定防护（AC 4）

```bash
rm -f c1.txt c2.txt
curl -s -c c1.txt -o /dev/null $BASE/api/auth/security-question?username=user_demo
BEFORE=$(grep JSESSIONID c1.txt | awk '{print $7}')
curl -s -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -b c1.txt -c c2.txt -d '{"username":"user_demo","password":"Senzhi@123"}' -o /dev/null
AFTER=$(grep JSESSIONID c2.txt | awk '{print $7}')
echo "before=$BEFORE after=$AFTER"
# 期望：before != after
```

## 4. 无权限返回 403（AC 5）

```bash
# 以普通用户访问后台管理接口
curl -s -o /dev/null -w '%{http_code}\n' -b c2.txt $BASE/api/admin/users
# 期望：403（不是 401）
```

## 5. 禁用账号后旧会话立即失效（AC 6）

```bash
# 超级管理员登录
curl -s -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -c admin.txt -d '{"username":"superadmin","password":"Senzhi@123"}' -o /dev/null

# 禁用 user_demo
curl -s -X PUT $BASE/api/admin/users/9/status \
  -b admin.txt -H 'Content-Type: application/json' -d '{"status":0}'

# 旧会话再次请求
curl -s -o /dev/null -w '%{http_code}\n' -b c2.txt $BASE/api/auth/me
# 期望：401

# 恢复
curl -s -X PUT $BASE/api/admin/users/9/status \
  -b admin.txt -H 'Content-Type: application/json' -d '{"status":1}' -o /dev/null
```

## 6. 最后超管保护（AC 7）

```bash
curl -s -X PUT $BASE/api/admin/users/1/status \
  -b admin.txt -H 'Content-Type: application/json' -d '{"status":0}'
# 期望：409，message 含「至少需要保留一名有效超级管理员」

curl -s -X PUT $BASE/api/admin/users/1/roles \
  -b admin.txt -H 'Content-Type: application/json' -d '{"roleIds":[6]}'
# 期望：409
```

## 7. 批量删除回执（AC 8）

```bash
curl -s -X POST $BASE/api/admin/users/batch-delete \
  -b admin.txt -H 'Content-Type: application/json' \
  -d '{"ids":[9,1,999],"reason":"验收演示"}'
# 期望：successCount=1, failCount=2, failures 分别说明「当前登录账号」「至少需要保留一名有效超级管理员」
```

非超管（sysadmin）批量删除超管：

```bash
curl -s -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -c sys.txt -d '{"username":"sysadmin","password":"Senzhi@123"}' -o /dev/null
curl -s -X POST $BASE/api/admin/users/batch-delete \
  -b sys.txt -H 'Content-Type: application/json' -d '{"ids":[1]}'
# 期望：409 或 failCount=1（超管受保护）
```

## 8. 文件上传白名单（AC 9）

```bash
printf 'x' > shell.jsp
curl -s -X POST $BASE/api/files/upload -b c2.txt -F 'file=@shell.jsp;type=text/plain'
# 期望：400「不支持的文件类型: .jsp」

printf '\x89PNG' > tiny.png
curl -s -X POST $BASE/api/files/upload -b c2.txt \
  -F 'file=@tiny.png;type=image/png' -F 'accessScope=PRIVATE'
# 期望：200，storedName 形如 3f2a...c1.png（32 位十六进制）
```

## 9. 文件访问控制（AC 10）

```bash
# 上传 PRIVATE 文件后，用另一账号下载
curl -s -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -c other.txt -d '{"username":"worker_a","password":"Senzhi@123"}' -o /dev/null
curl -s -o /dev/null -w '%{http_code}\n' -b other.txt $BASE/api/files/<FILE_ID>/download
# 期望：403

# PUBLIC 文件匿名下载（种子文件 1 为 PUBLIC，但磁盘无实体时会返回 404，属预期）
curl -s -o /dev/null -w '%{http_code}\n' $BASE/api/files/1/download
```

## 10. 已绑定文件不可删除（AC 11）

```bash
curl -s -X POST $BASE/api/files/<FILE_ID>/relations -b c2.txt \
  -H 'Content-Type: application/json' -d '{"bizType":"SPECIES","bizId":100}'
curl -s -X DELETE $BASE/api/files/<FILE_ID> -b c2.txt
# 期望：409，message 含 SPECIES#100
```

## 11. 编译与测试（AC 12）

```bash
./mvnw -q test-compile && ./mvnw test
# 期望：BUILD SUCCESS
```

## 12. 契约文档（AC 13）

- `docs/m1-auth-file-api.md` 已创建，并已同步至 Apifox 项目 9108143 的「M1 认证与文件」目录。

## 自动化覆盖对照

| AC | 自动化测试 |
| :--- | :--- |
| 1、2 | `AuthServiceTest.login*`、`AuthMapperIntegrationTest.seedUsersAreQueryable` |
| 3 | `AuthServiceTest.register*`（重复用户名/邮箱、默认角色） |
| 4 | `AuthControllerTest.loginRotatesSessionToPreventFixation` |
| 5 | `AuthInterceptorTest.authenticatedUserWithoutRequiredRoleIsForbidden`、`GlobalExceptionHandlerTest.forbiddenBusinessCodeMapsToHttp403` |
| 6 | `AuthInterceptorTest.disabledAccountInvalidatesExistingSession` |
| 7 | `AdminUserServiceTest.disablingLastSuperAdminIsRejected`、`removingLastSuperAdminRoleIsRejected` |
| 8 | `AdminUserServiceTest.batchDelete*` |
| 9 | `FileStorageServiceTest.rejectsExecutableAndPageExtensions`、`storesImageWithUuidNameAndDigest` |
| 10 | `FileServiceTest.privateFileIsNotReadableByAnotherUser`、`publicFileIsReadableAnonymously` |
| 11 | `FileServiceTest.deletingBoundFileIsRejected` |
| 12 | `./mvnw test`（101 个用例） |
| 13 | `docs/m1-auth-file-api.md` |
