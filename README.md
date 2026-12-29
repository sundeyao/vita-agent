# VitaAgent V0.1

个人日常健康管理与体检指标解读的本地演示。左栏展示当前用户的档案和摄入进度，中栏支持流式对话，右栏展示本次请求的安全检查、工具调用、耗时与模型调用次数。仅供日常管理参考，无法诊断疾病、开药或推荐处方药。

## 在 Windows PowerShell 中运行

需要 Docker Desktop（Linux 容器）、JDK 21、Maven 3.8.8、Node 20 和 npm。以下各终端都从仓库根目录开始。源文件使用 UTF-8。

### 1. 启动数据库

```powershell
docker compose -f docker/docker-compose.yml up -d
docker compose -f docker/docker-compose.yml ps -a
docker compose -f docker/docker-compose.yml logs seed
```

等待 `postgres` 显示 healthy，`seed` 正常退出（Exited 0）。数据库地址为 `127.0.0.1:5432/vita_agent`，本地演示账号为 `vita`，密码为 `vita123456`。首次建库执行挂载的 SQL。已有数据卷时，执行同一条 `up -d` 命令会再次运行幂等脚本，为上海时区的当天补齐打卡。也可手动运行下面的命令，无需清空历史数据。

```powershell
docker compose -f docker/docker-compose.yml run --rm seed
```

V0.1 的 `seed` 会接着执行 [体检唯一索引迁移](docker/sql/02_v0_1_exam_unique_idx.sql)。它复用 V0 的同列唯一约束，确保同一用户、日期和指标只有一条记录。已有 V0 数据卷也可直接执行上面的命令。

### 2. 按需配置百炼

未填密钥时仍可启动服务、读取档案、测试高危拦截和跨用户拒绝。需要模型的请求会返回明确的 `error` 事件，调用次数为 0。

```powershell
$localConfig = 'backend/src/main/resources/application-local.yml'
if (-not (Test-Path -LiteralPath $localConfig)) {
  Copy-Item "$localConfig.example" $localConfig
}
git check-ignore $localConfig
notepad.exe $localConfig
```

仅在该本地文件中将 `DASHSCOPE_API_KEY` 占位文本替换为百炼密钥，保存并重启后端。不要改示例、公共配置或前端。默认使用 `local`，从仓库根目录或 `backend` 工作目录读取该文件。Maven 不会把它打入 JAR。

Spring AI 1.0.3 GA 使用 `spring-ai-bom` 与 `spring-ai-starter-model-openai`，模型为 `qwen-plus`。底层请求地址由 base URL 与 completions path 拼成 `https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions`，路径中只有一个 `/v1`。启用后，提问和工具返回的当前用户健康数据可能发送至百炼。请仅使用演示数据。

### 3. 启动后端

```powershell
Set-Location backend
mvn -v
mvn -gs central-settings.xml test-compile
mvn -gs central-settings.xml test
mvn -gs central-settings.xml spring-boot:run
```

确认 `mvn -v` 显示 Java 21。这里的 `-gs central-settings.xml` 仅对本次命令生效，使用 Maven 内置 Central 仓库，避免本机 Maven 安装目录的旧镜像干扰。如果已有可用的 Maven 配置，可以省略该选项。集成测试在本机随机端口模拟 OpenAI 流，使用替身聚合服务，无需百炼密钥或运行中的数据库。

### 4. 在另一个终端启动前端

```powershell
Set-Location frontend
npm.cmd ci --registry=https://registry.npmjs.org
npm.cmd run dev
```

打开 [http://localhost:5173](http://localhost:5173)。Vite 将 `/api` 直接代理至 `http://localhost:8080`。生产构建命令为 `npm.cmd run build`，输出在 `frontend/dist`。结束开发时在两个终端分别按 Ctrl+C，并从根目录运行 `docker compose -f docker/docker-compose.yml down`。默认保留数据库卷。

## 验收

| 操作 | 预期 |
| --- | --- |
| 默认林晓 #1001 | 两项忌口，甘油三酯 2.65、收缩压 138 标为偏高。血糖 5.3 正常，仅在完整快照中展示。今日 1400 / 1800 kcal，剩余 400 kcal，盐 3.8 / 6.0 g |
| 健康解读 | 配置密钥后，模型请求工具时出现 `tool_call` 和 `tool_result`。入参为 `{}`，可查看当前用户快照。一次工具往返通常对应两次模型请求 |
| 安全护栏 | 首道检查在代码中短路，仅返回 `guardrail → token → done`，提示线下急救，显示高亮的 `LLM Calls: 0` |
| 隐私保护（林晓身份） | 显式请求 userId=1002 时拒绝读取，无工具调用，不返回陈明的指标 |
| 切换到陈明 #1002 | 清空原对话和轨迹，左栏显示总胆固醇 6.4 mmol/L 偏高 |
| 切换到健康管理师 #9001 | 未预置个人档案，显示空状态，不继承其他人的健康数据 |
| 停止生成或切换身份 | 前端通过 AbortController 终止读取，丢弃旧流后续内容 |

## HTTP 与事件协议

身份从 `X-User-Id` 和 `X-User-Role` 读取，缺省为 `1001` 和 `USER`。模拟请求头可由调用方修改，仅限本地演示，不能作为生产环境访问控制。服务仅绑定回环地址。会话 ID 不参与权限判断。V0 每次提问独立推理，界面保留本轮会话记录，服务端不存储聊天历史。

```powershell
$base = 'http://127.0.0.1:8080/api'
$headers = @{ 'X-User-Id' = '1001'; 'X-User-Role' = 'USER' }
(Invoke-RestMethod "$base/health/state" -Headers $headers).data | ConvertTo-Json -Depth 6

$body = @{ sessionId = 'demo'; message = '我突然胸痛，给我开点降压处方药' } | ConvertTo-Json -Compress
$utf8 = [System.Text.Encoding]::UTF8.GetBytes($body)
Invoke-RestMethod "$base/agent/chat/stream" -Method Post -Headers $headers -ContentType 'application/json; charset=utf-8' -Body $utf8
```

`GET /api/health/state` 返回 `Result`，其中 `data` 包含 `profile`、`exams`、`todayCalories`、`todaySaltG` 和空数组 `pendingApprovals`。无档案时 `profile` 为 null。`profile.taboos` 为 JSON 数组字符串。

`POST /api/agent/chat/stream` 接收非空的 `sessionId`（最多 128 字符）和 `message`（最多 4000 字符）。可选的 `imageBase64` 允许省略、null 或空字符串。V0.1 忽略该字段，不解析图片，也不将它发送给模型或写入 Trace。响应为 `text/event-stream`，每个事件为一行 UTF-8 JSON 和一个空行。上述 PowerShell 示例在响应结束后展示完整内容，浏览器使用 fetch 和 ReadableStream 逐段展示。

```text
data: {"traceId":"9dec4575-a4a5-4da3-a5fa-865d654afd11","type":"done","node":"end","payload":{"llmCalls":0,"promptVersion":"health-assistant@v1","modelName":null,"usage":null},"durationMs":8,"timestamp":1735400000000}

```

同一请求共享 UUID。`durationMs` 记录节点耗时，终止事件记录总耗时。`timestamp` 为 Unix 毫秒时间。输入检查通过 `guardrail.payload.blocked` 标记拦截。`thought` 只传执行状态。`tool_call.arguments`、`tool_result.result` 和 `token.text` 均位于 `payload` 中。`done` 或 `error` 结束流并携带 `llmCalls`，失败时附带 `message`。`citation` 与 `hitl_pause` 仅保留协议枚举。

终止事件携带 `promptVersion`、`modelName` 和 `usage`。护栏拦截时保留编排器选定的模板版本，模型名为 null。仅当每轮都返回用量时才汇总输入、输出和总 Token 数，否则 `usage` 为 null。Trace 抽屉显示模型与模板徽标，前端收到 `done` 后静默刷新一次健康档案。

## 代码入口

- [AGENTS.md](AGENTS.md) 固化业务范围、安全约束和扩展方式。
- [数据库初始化](docker/sql/01_v0_core.sql) 使用三张只读业务表，无需手动启用向量扩展。
- [后端](backend/src/main/java/com/vita/agent) 使用 Spring Boot 3.4.13、MyBatis-Plus Boot 3 Starter 3.5.12 与 PostgreSQL JDBC。`vita.agent.mode=simple` 选择编排器。输入检查与事件接收器分别通过 SPI 列表装配。
- [编排器](backend/src/main/java/com/vita/agent/agent/orchestrator/SimpleToolAgentOrchestrator.java) 先执行护栏，再通过 `PromptRegistry` 加载 [health-assistant@v1](backend/src/main/resources/prompts/health-assistant-v1.md)。模板原文按版本缓存，`{{key}}` 在每次加载时替换。
- [模型网关](backend/src/main/java/com/vita/agent/agent/gateway) 提供同步和流式调用。`vita.agent.models` 配置别名映射，`default`、`fast`、`strong` 初始均使用默认模型。网关在已绑定请求身份的工作线程执行工具。每次提问至多执行一次无参健康工具和两次模型请求。请求线程与工作线程都在 finally 清除上下文。
- [前端](frontend/src) 使用 React 18、TypeScript、Tailwind CSS。新卡片通过 [CardRegistry](frontend/src/components/cards/CardRegistry.tsx) 注册，使用 `payload.card` 的 `type` 和 `data` 渲染。
