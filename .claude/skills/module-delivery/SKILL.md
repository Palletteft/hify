---
name: module-delivery
description: >
  Hify 项目模块交付标准流程。从需求分析到前后端完整交付，每一步有明确产出物和验证方式。
  当用户说 "开发XX模块"、"实现XX功能"、"交付XX"、"开始做XX" 时使用此技能。
  覆盖：数据建模 → 后端 MVC → 前端对接 → 验收全流程。
  triggers: 开发模块, 实现功能, 交付, 新建模块, 开始做, 数据模型设计, CRUD, 对接前后端
---

# Hify 模块交付流程

## 核心原则

1. **每步验证，不跳步** — 编译通过 / curl 返回预期才算完成
2. **关键决策等待用户确认** — 数据模型、供应商选型、架构取舍
3. **按 CLAUDE.md 规范严格执行** — 包结构、命名、分层边界
4. **踩过的坑写进本文** — 避免团队其他人再踩

---

## Phase 1: 咨询梳理（Consulting）

### 产出物
- 领域分析文档（供应商选型、通用性 vs 差异化）
- 数据模型设计草图
- 边界问题决策记录

### 步骤
1. **领域分析**：列出主流方案，分析共性和差异
   - 例：LLM 供应商 → OpenAI/Claude/Gemini/Ollama → 按 API 兼容性分类
2. **设计决策**：哪些是一期必须支持的？哪些延后？
   - **等待用户确认**
3. **数据模型推演**：鉴权方式怎么统一？一对多关系怎么存？
   - 例：`auth_config` JSON 列统一存储不同鉴权方式
   - **等待用户确认**

### 验证方式
- 用户在对话中确认同意设计方案

> **注意事项**：
> - 不要把用户当技术小白，直接陈述技术判断和取舍理由
> - "OpenAI 兼容"是一个巨大的阵营——DeepSeek、Moonshot、硅基流动都兼容，不需要每接入一个就写一套适配代码
> - 鉴权差异（Bearer Token vs x-api-key vs 无认证）用 JSON 列存储，不要拆成多个字段

---

## Phase 2: 数据模型落地

### 产出物
- 更新 `schema.sql`（CREATE TABLE 语句）
- 执行 DDL，`DESCRIBE` 验证

### 步骤
1. 在 `hify-web/src/main/resources/db/schema.sql` 中编写建表语句
   - 遵循 CLAUDE.md 数据库规范：`t_` 前缀、`id BIGINT AUTO_INCREMENT`、`DATETIME(3)`、`deleted TINYINT(1)`、`utf8mb4`
   - 注释要详细：字段含义、JSON 结构示例、关联关系
2. 验证 DDL：
   ```sql
   SOURCE schema.sql;
   SHOW CREATE TABLE t_xxx;
   DESCRIBE t_xxx;
   ```
3. 插入示例数据验证约束和关系

### 验证方式
- `mysql -e "DESCRIBE t_xxx; SELECT COUNT(*) FROM t_xxx;"` 返回预期结果

> **注意事项**：
> - MySQL 9.x JDBC URL 用 `characterEncoding=UTF-8`，不是 `utf8mb4`，后者会报 `Unsupported character encoding 'utf8mb4'`
> - JSON 列存鉴权配置时，注释里写清楚每种 type 对应的 JSON 结构示例，方便后续维护
> - 唯一索引带上 `deleted` 字段：`UNIQUE INDEX uk_xxx (field, deleted)`

---

## Phase 3: 后端 MVC 分层实现

### 执行顺序（严格遵循）

```
Entity + Mapper
    │  编译验证
    ▼
DTO（CreateReq / UpdateReq / Resp）
    │  编译验证
    ▼
Service 接口 + Impl（CRUD + 业务逻辑）
    │  编译验证
    ▼
Controller（RESTful API）
    │  编译验证
    ▼
curl 测试每个端点
```

### 3.1 Entity + Mapper

**产出物**：
- `entity/XxxPo.java` — 继承 `BaseEntity`，`@TableName` 映射，`@TableField` 显式指定列名
- `mapper/XxxMapper.java` — `extends BaseMapper<XxxPo>`，不需要 `@Mapper` 注解
- 删除旧的占位文件

**验证**：`./mvnw compile -q`

> **注意事项**：
> - **不要在空 Mapper 接口上加 `@Mapper` 注解！** 会触发 MyBatis-Plus 的 `factoryBeanObjectType` 类型不匹配 Bug
> - 用 `@MapperScan("com.hify.**.mapper")` 统一扫描，无需每个 Mapper 单独注解
> - `mybatis-spring` 版本必须 `>= 3.0.4`，默认的 `2.1.2` 会把 `factoryBeanObjectType` 存为 String 而非 Class，导致 Spring Boot 3.x 启动失败
> - MyBatis-Plus 版本用 `3.5.6`，不要用 `3.5.10`（后者移除了 `PaginationInnerInterceptor`，分页 count 查询不执行，`total` 永远是 0）
> - IntelliJ 提示 `public @Bean method` 是 Hint 不是 Error，忽略

### 3.2 DTO

**产出物**：
- `XxxCreateReq.java` — `@Data`，关键字段加 `@NotBlank` / `@NotNull` 校验
- `XxxUpdateReq.java` — 字段比 Create 多 `status` 等可修改字段
- `XxxResp.java` — 包含 `id`、`createdAt`、`updatedAt` 等只读字段

**验证**：`./mvnw compile -q`

> **注意事项**：
> - CreateReq 和 UpdateReq 分开，不要复用——更新时可能需要改 status 等额外字段
> - Resp 中时间字段用 `LocalDateTime`，Jackson 全局配置自动序列化为 ISO 8601

### 3.3 Service

**产出物**：
- `XxxService.java` — 接口，定义方法签名
- `impl/XxxServiceImpl.java` — 实现，CRUD + 业务逻辑 + 缓存注解

**验证**：`./mvnw compile -q`

**CRUD 模板**：

```java
@Service
@RequiredArgsConstructor
public class XxxServiceImpl implements XxxService {

    private final XxxMapper mapper;

    @Override
    public IPage<XxxResp> list(int page, int pageSize) {
        return mapper.selectPage(PageHelper.toPage(page, pageSize),
            new LambdaQueryWrapper<XxxPo>().orderByAsc(XxxPo::getDisplayOrder))
            .convert(this::toResp);
    }

    @Override
    @Cacheable(cacheNames = "xxx-cache", key = "#id")
    public XxxResp getById(Long id) { ... }

    @Override
    public XxxResp create(XxxCreateReq req) { ... }

    @Override
    @CacheEvict(cacheNames = "xxx-cache", key = "#id")
    public XxxResp update(Long id, XxxUpdateReq req) { ... }

    @Override
    @CacheEvict(cacheNames = "xxx-cache", key = "#id")
    public void delete(Long id) {
        requireExists(id);
        // 如果有外键约束，检查关联数据
        mapper.deleteById(id);
    }
}
```

> **注意事项**：
> - `BeanUtils.copyProperties(req, po)` 不拷贝 `null` 字段，需手动 set 特殊字段
> - 删除前检查外键依赖（如 Provider 被 Agent 引用时拒绝删除），用 mapper 的自定义 SQL 查询关联表，抛出 `BizException(ErrorCode.CONFLICT, "具体哪些数据在用")`
> - 缓存 key 要具体：`@Cacheable(key = "#id")`、`@CacheEvict(key = "#id")`
> - `PaginationInnerInterceptor(DbType.MYSQL)` 必须注册，否则分页 count 永远为 0

### 3.4 Controller

**产出物**：
- RESTful 风格接口：`GET /api/v1/xxx`、`GET /{id}`、`POST`、`PUT /{id}`、`DELETE /{id}`

**验证**：
```bash
# 每个端点都要 curl 测试
curl http://localhost:8080/api/v1/xxx
curl -X POST http://localhost:8080/api/v1/xxx -H "Content-Type: application/json" -d '{...}'
curl -X PUT http://localhost:8080/api/v1/xxx/1 -H "Content-Type: application/json" -d '{...}'
curl -X DELETE http://localhost:8080/api/v1/xxx/1
```

> **注意事项**：
> - Maven 编译器必须加 `<parameters>true</parameters>`，否则 `@RequestParam` 和 `@PathVariable` 参数名丢失，Spring 报 `Name for argument of type [int] not specified`
> - PowerShell 中 `curl` 是 `Invoke-WebRequest` 的别名，语法不同。用 `curl.exe` 或 `Invoke-RestMethod`
> - Bash（Cygwin）环境中文编码是 GBK，curl JSON 含中文会乱码导致 500。测试用英文数据

---

## Phase 4: 连通性测试（如有外部依赖）

### 产出物
- `ConnectivityTestResult.java` — DTO
- `ProviderConnectivityService` 或类似 Service
- Controller 端点：`POST /api/v1/xxx/{id}/test`

### 步骤
1. **按类型分发**：switch 供应商 type，调用不同端点
   - openai/openai-compatible → `GET {baseUrl}/models` (Bearer Token)
   - claude → `GET {baseUrl}/models` (x-api-key + anthropic-version)
   - ollama → `GET /api/tags` (无认证)
2. **解析响应**：提取模型列表
3. **去重同步**：写入 `t_model_config`，已存在的跳过
4. **回写健康状态**：`last_health_at`、`last_health_ms`、`last_health_err`、`status`

### 验证方式
```bash
curl -X POST http://localhost:8080/api/v1/providers/1/test
# 返回 { success, latencyMs, modelCount, syncedCount, syncedModelIds, errorMessage }
```

> **注意事项**：
> - 连通性测试用独立的 `OkHttpClient`，超时 10 秒，不要用 LLM 调用的 120 秒超时
> - 测试结果回写 DB 时**只更新健康字段**，不要覆盖 name/type/authConfig
> - 模型同步用 `model_id + provider_id` 联合去重，不要重复 INSERT

---

## Phase 5: 定时健康探测（如需要）

### 产出物
- `XxxHealthScheduler.java` — `@Scheduled(fixedDelay = 300000)`
- 在 `HifyApplication` 或 config 类上加 `@EnableScheduling`

### 步骤
1. 查询所有 `status = 'active' OR status = 'error'` 的记录
2. 逐个调用连通性测试
3. 异常 catch 住，不影响其他记录的探测

### 验证方式
- 查日志：`grep "健康探测" /tmp/hify.log`，`scheduling-1` 线程输出

> **注意事项**：
> - `fixedDelay` 是前一次执行完成后再等 N 毫秒，`fixedRate` 是固定 N 毫秒触发。用前者避免堆积
> - 每个 Provider 的测试异常必须 `try-catch`，一个挂不影响整体

---

## Phase 6: 前端对接

### 产出物
- `src/api/xxx.ts` — API 方法文件
- 更新页面 Vue 文件

### 步骤
1. **创建 API 文件**：
   ```ts
   import { getPage, get, post, put, del, type PageData } from '@/utils/request'
   export function getList(page, size) { return getPage('/v1/xxx', { page, pageSize: size }) }
   export function create(data) { return post('/v1/xxx', data) }
   export function update(id, data) { return put(`/v1/xxx/${id}`, data) }
   export function remove(id) { return del(`/v1/xxx/${id}`) }
   ```

2. **替换 mock 数据源**：
   - `HifyTable` 的 `:api` prop 从 mock 函数改为 API 函数
   - `HifyFormDialog` 的 `@submit` 调真正的 API，成功后 `tableRef.value?.refresh()`
   - 删除用 `ElMessageBox.confirm` + API 调用

3. **关键检查清单**：
   - [ ] `@submit` 事件绑定了吗？
   - [ ] `dialogRef.value?.open(data?)` 编辑回填了吗？
   - [ ] 删除确认 + 成功后 `refresh()` 了吗？
   - [ ] 共享状态（如模型列表）按 id 缓存了吗？不能用全局单一 ref
   - [ ] API 文件中的 `import type { PageData }` 用了 `import type` 吗？否则 Rolldown 打包报错

### 验证方式
```bash
cd hify-frontend && npm run dev  # 启动前端
./node_modules/.bin/vite build   # 打包验证
```
浏览器验证：
- [ ] 列表正常展示
- [ ] 新增弹窗能打开 + 提交后刷新
- [ ] 编辑回填正确 + 更新后刷新
- [ ] 删除确认 → 列表更新
- [ ] 连通性测试按钮（如有）

> **注意事项**：
> - **`HifyFormDialog` 的 `@submit` 一定要绑定！** 忘了按钮点了没反应
> - **编辑时用 `dialogRef.value?.open(data)` 预填表单**，只设 `dialogVisible = true` 不会加载已有数据
> - **删除确认参数顺序**：`useConfirm` 的第一个参数是 API 函数不是文案。推荐直接用 `ElMessageBox.confirm` 更快
> - **列表中的共享数据必须按 id 缓存**（`Record<number, Item[]>`），用全局单一 ref 会导致点击一行、所有行显示相同数据
> - **`PageData` 是 interface，import 必须加 type**：`import type { PageData }`，否则 Vite 6 的 Rolldown 打包报 `MISSING_EXPORT`
> - 删除 mock 文件和 import 引用

---

## Phase 7: 完整验收

### 验收清单

**后端（每个端点 curl 验证）**：
- [ ] `GET /api/v1/xxx` — 分页列表，total 正确
- [ ] `GET /api/v1/xxx/{id}` — 单条详情
- [ ] `POST /api/v1/xxx` — 创建成功，返回数据含 id
- [ ] `PUT /api/v1/xxx/{id}` — 更新成功，updatedAt 更新
- [ ] `DELETE /api/v1/xxx/{id}` — 删除成功
- [ ] 参数校验 — 少必填字段返回 400 + 具体提示
- [ ] 404 场景 — 查不存在的 id 返回 404
- [ ] 关联约束 — 有外键依赖时删除返回 409
- [ ] 缓存 — 第二次 GET 走缓存（日志无 SQL）
- [ ] 连通性测试（如有）— 返回 success/modelCount/syncedCount

**前端**：
- [ ] 列表加载、分页切换正常
- [ ] 新增表单打开、提交、列表刷新
- [ ] 编辑回填、更新、列表刷新
- [ ] 删除确认、删除成功、列表刷新
- [ ] 异常情况 toast 提示（参数错误、网络错误）
- [ ] 模型数/健康状态等扩展列显示正确

> **注意事项**：
> - curl 测试用**英文**数据，避免 PowerShell/Bash 中文编码问题
> - 前端启动如果报端口占用，`taskkill /F /IM node.exe`
> - 验证完后清理测试数据，不要留脏数据在库

---

## 速查：常见坑

| 问题 | 原因 | 解决 |
|------|------|------|
| 后端启动 500 | Mapper 加了 `@Mapper` 注解 | 去掉 `@Mapper`，靠 `@MapperScan` 扫描 |
| 后端启动 `factoryBeanObjectType` 错误 | mybatis-spring 2.1.2 | 父 pom 声明 `mybatis-spring:3.0.4` 覆盖 |
| 分页 `total` 总是 0 | MP 3.5.10 移除了 `PaginationInnerInterceptor` | 降级到 MP 3.5.6 |
| `characterEncoding=utf8mb4` 不支持 | MySQL 9.x JDBC 驱动变更 | 改为 `characterEncoding=UTF-8` |
| `@RequestParam` 参数名丢失 | Maven 没传 `-parameters` | pom.xml 加 `<parameters>true</parameters>` |
| curl 返回中文乱码 500 | Bash/PowerShell 编码问题 | 测试用英文数据 |
| PowerShell `curl` 语法报错 | `curl` 是 `Invoke-WebRequest` 别名 | 用 `curl.exe` 或 `Invoke-RestMethod` |
| `./mvnw -Dxxx=yyy` 报错 | PowerShell 解析 `-D` 参数 | 加引号：`"-Dspring-boot.run.profiles=local"` |
| 前端按钮点了没反应 | 忘了 `@submit` 绑定或参数传错 | 检查 `@submit="handleSubmit"`、`dialogRef.open()` |
| 点击一行、其他行数据跟着变 | 全局单一 ref 共享状态 | 改为 `Record<number, Item[]>` 按 id 缓存 |
| Vite 打包 `MISSING_EXPORT` | interface 用 value import | 改为 `import type { PageData }` |
| `PaginationInnerInterceptor` 找不到 | MP 3.5.10 该类不存在 | 降级到 MP 3.5.6 或不要升级 |

---

## 参考

- [CLAUDE.md](..\..\CLAUDE.md) — 项目整体规范
- [schema.sql](hify-web\src\main\resources\db\schema.sql) — 数据库设计
- [request.ts](hify-frontend\src\utils\request.ts) — 前端请求封装
- [HifyTable.vue](hify-frontend\src\components\HifyTable.vue) — 通用表格组件
- [HifyFormDialog.vue](hify-frontend\src\components\HifyFormDialog.vue) — 通用表单弹窗
