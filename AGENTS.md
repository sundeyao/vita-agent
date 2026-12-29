# vita-agent 开发约定（V0–V5）

## 业务边界

- 仅提供非诊断类个人日常健康管理与体检指标解读。严禁临床诊断、处方药推荐或开药。高危请求必须在模型调用前拦截并提示线下就医。
- 禁止开发注册、登录、JWT 或后台管理 CRUD。通过请求头 `X-User-Id` 和 `X-User-Role` 模拟身份。角色不授予跨用户读取权限。

## 开闭扩展

- 核心能力通过 `backend/src/main/java/com/vita/agent/agent/spi` 接口解耦。遵守只增不改原则，新增能力通过新增实现与配置接入。
- 以 `AgentOrchestrator` 和 `vita.agent.mode` 选择编排器。V0 实现 `simple`，V2 增加 `graph` 时保留 V0 实现。
- 自动装配有序的 `List<InputGuardrail>`，按序执行并在命中时短路。
- 所有节点经 `TracePublisher` 向 `List<TraceSink>` 广播。V0 只有 SSE，V4 增加数据库实现时不改节点代码。保持单行 JSON 事件协议向后兼容。
- 前端对话卡片通过 `CardRegistry` 注册，新增卡片不改变对话主流程。

## 安全与交付

- 任何 `@Tool` 方法都严禁向模型暴露 `userId` 参数。只能从 ThreadLocal `UserContext` 强制读取当前身份。禁止从提示词、会话 ID 或模型输出推断查询身份。每次异步切换显式传递上下文，所有绑定均在 `finally` 清理。
- 真实 API Key 只能写入已被 Git 忽略的 `backend/src/main/resources/application-local.yml`，严禁写入可提交文件、日志、轨迹或测试。示例仅使用占位符。
- 全仓库使用 UTF-8，文档命令兼容 Windows PowerShell。使用 JDK 21、Maven 3.8.8、Node 20 与 npm。
- 本次仅交付 V0。禁止提前实现 RAG、Multi-Agent Graph、Human-in-the-Loop 审批或自动化评测集。保留事件类型与空审批列表即可。
