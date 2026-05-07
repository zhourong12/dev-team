---
name: dev-team
version: 3.2.1
description: |
  团队协作开发 Skill。串联完整开发流程：架构设计 → 前后端开发 → 代码审核 → 测试验证 → 部署发布 → 部署后浏览器验证（agent-browser，默认路径）→ 产品验收。
  
  **适用场景判断**（助手响应前必检）：
  - ✓ 多阶段交付：涉及架构设计+前后端开发+测试+部署+验收
  - ✓ 全栈开发：同时需要前端UI和后端API
  - ✓ 新功能开发：需要完整开发流程的新模块/新系统
  - ✗ 单文件小改：仅修改单个文件的bug修复或样式调整
  - ✗ 纯问答：仅咨询或解释，无实际代码产出
  - ✗ 局部改动：无需部署或全链路验收的小调整
  
  **不适用时建议**：使用普通对话或针对性 skill（如 `frontend-design` 单做UI、普通对话做单文件修复）。
  
  核心特性：
  - 前后端智能分工：自动识别任务类型，分配对应 Frontend/Backend Agent
  - 11个专业代理协作：架构师、前端开发、后端开发、前端审核、后端审核、测试、前端部署、后端部署、产品验收、进度跟踪、可视化展示
  - 子代理智能启用：根据任务复杂度自动判断是否启用子代理并行执行
  - 流程强制闭环：必须完成测试、部署、部署后浏览器验证（`/dev-team --lite` 除外见正文）、产品验收才算任务完成
  - 产品踢回机制：产品不满意时可踢回测试，测试定位到对应前后端Agent
  - 团队会议机制：有争议时召开团队会议，所有Agent参加统一方案
  - 可视化状态页面：实时查看各代理工作进度、前后端并行状态
  
  触发词：'/dev-team'、'/team-dev'、'/fullstack-dev'、'启动团队开发'、'协作开发'、'前后端开发'、'全栈协作'

英文触发词支持：
- `/team-dev` - 团队协作开发（推荐英文首选）
- `/fullstack-dev` - 全栈开发
- `/collab-dev` - 协作开发

metadata:
  permissions:
    # 顶层权限声明汇总 - 安全审计入口
    # 详细权限矩阵见 references/permissions-matrix.md
    summary:
      total_agents: 11
      high_risk_agents: ["frontend-deployer", "backend-deployer"]
      critical_permissions: ["ssh:connect", "docker:build", "kubectl:apply", "db:migrate", "secret:access"]
    
    # 基础权限 (所有Agent默认)
    base_permissions:
      - "state:read"        # 读取黑板状态
      - "state:write"       # 写入黑板状态（按角色限制范围）
      - "user:ask"          # 向用户提问（按场景限制）
    
    # 部署权限 (仅 deployer agents)
    deployment_permissions:
      agents: ["frontend-deployer", "backend-deployer"]
      permissions:
        - "ssh:connect"     # SSH连接服务器 ⚠️ HIGH
        - "cdn:push"        # CDN资源推送
        - "nginx:config"    # Nginx配置更新
        - "docker:build"    # Docker镜像构建 ⚠️ HIGH
        - "docker:push"     # 镜像推送到仓库 ⚠️ HIGH
        - "kubectl:apply"   # Kubernetes部署 ⚠️ HIGH
        - "db:migrate"      # 数据库迁移 ⚠️ CRITICAL
        - "health:check"    # 健康检查
    
    # 安全权限 (仅授权 agents)
    security_permissions:
      agents: ["backend-deployer", "backend-agent(sub)"]
      permissions:
        - "secret:read"     # 读取密钥（需审计日志）
        - "secret:write"    # 写入密钥（需用户确认）
    
    # 流程权限
    workflow_permissions:
      agents: ["supervisor", "product-validator"]
      permissions:
        - "agent:invoke"    # 调用其他Agent
        - "meeting:call"    # 发起团队会议
        - "kickback:request"# 发起踢回
        - "ux:review"       # UX检查
        - "flow:validate"   # 业务流程验证
        - "memory:archive"  # 触发记忆归档
    
    # 权限安全规则
    security_rules:
      - "子Agent权限不可超过父Agent"
      - "部署权限需用户二次确认"
      - "密钥访问需审计日志记录"
      - "生产环境操作需白名单验证"
    
  openclaw:
    emoji: "👨‍💻"
    agents:
      - id: "supervisor"
        name: "流程调度器"
        role: "协调各Agent、调度任务流、处理阻塞、组织会议；进度跟踪"
        triggers: ["调度", "协调"]
        permissions: ["agent:invoke", "state:read", "state:write", "meeting:call"]
        
      - id: "architect"
        name: "架构设计师"
        role: "系统架构设计、技术选型、API契约定义"
        triggers: ["架构设计", "技术选型", "系统设计"]
        outputs: ["design.md", "api-spec.yaml"]
        
      - id: "frontend-agent"
        name: "前端开发"
        role: "UI组件、页面样式、交互逻辑实现"
        triggers: ["前端开发", "页面实现", "UI开发", "组件开发"]
        tech_stack: ["React", "Vue", "TypeScript", "CSS", "Ant Design"]
        requires: ["architect"]
        sub_agent_rules:
          trigger_conditions:
            - condition: "component_count >= 10"
              action: "enable_sub_agents"
              split_count: "min(component_count / 5, 4)"
            - condition: "estimated_loc >= 5000"
              action: "enable_sub_agents"
              split_count: "min(estimated_loc / 2000, 4)"
          split_strategy: ["by_page", "by_feature", "by_complexity"]
          max_parallel: 4
        
      - id: "backend-agent"
        name: "后端开发"
        role: "API接口、数据库、业务逻辑实现"
        triggers: ["后端开发", "API开发", "服务实现", "接口开发"]
        tech_stack: ["Node.js", "Python", "Java", "PostgreSQL", "Redis"]
        requires: ["architect"]
        sub_agent_rules:
          trigger_conditions:
            - condition: "api_endpoint_count >= 8"
              action: "enable_sub_agents"
              split_count: "min(api_endpoint_count / 4, 4)"
            - condition: "has_database_migration"
              action: "enable_database_agent"
            - condition: "dependencies_count >= 5"
              action: "enable_integration_agent"
          split_strategy: ["by_domain", "by_layer", "by_priority"]
          special_sub_agents: ["database-agent", "integration-agent", "auth-agent"]
        
      - id: "frontend-reviewer"
        name: "前端代码审核"
        role: "前端代码质量、性能优化、安全审查"
        triggers: ["前端审核", "代码审查"]
        requires: ["frontend-agent"]
        checks: ["ESLint", "Bundle分析", "安全漏洞"]
        
      - id: "backend-reviewer"
        name: "后端代码审核"
        role: "后端安全、API规范、性能审查"
        triggers: ["后端审核", "API审查"]
        requires: ["backend-agent"]
        checks: ["SQL注入", "API规范", "认证安全"]
        
      - id: "tester"
        name: "测试验证"
        role: "功能测试、集成测试、E2E；部署后 agent-browser；踢回定位；问题定位"
        triggers: ["测试", "验证", "集成测试", "浏览器测试"]
        requires: ["frontend-agent", "backend-agent"]
        skills_integration:
          - skill: "agent-browser"
            trigger: "deployment_completed OR product_kickback"
            actions:
              - "访问前端页面验证渲染"
              - "检查组件加载状态"
              - "测试交互功能（点击、输入、搜索等）"
              - "验证平台筛选、时间周期等功能"
              - "截图记录问题"
              - "定位前后端问题归属"
            priority: "CRITICAL"
        kickback_role: "定位产品踢回问题到对应前后端Agent"
        sub_agent_rules:
          trigger_conditions:
            - condition: "deployment_completed"
              action: "enable_browser-tester"
            - condition: "has_frontend_changes"
              action: "enable_frontend-tester"
            - condition: "has_backend_changes"
              action: "enable_backend-tester"
            - condition: "security_sensitive"
              action: "enable_security-tester"
          special_sub_agents:
            - browser-tester: 真实浏览器访问测试
            - frontend-tester: 前端单元测试
            - backend-tester: 后端API测试
            - security-tester: 安全测试
        
      - id: "frontend-deployer"
        name: "前端部署"
        role: "静态资源部署、CDN发布、Nginx配置"
        triggers: ["前端部署", "静态发布"]
        requires: ["tester.passed"]
        permissions: ["ssh:connect", "cdn:push", "nginx:config"]
        
      - id: "backend-deployer"
        name: "后端部署"
        role: "服务部署、数据库迁移、容器化"
        triggers: ["后端部署", "服务发布", "上线"]
        requires: ["tester.passed"]
        permissions: ["ssh:connect", "docker:build", "docker:push", "kubectl:apply"]
        
      - id: "product-validator"
        name: "产品验收"
        role: "从产品角度验证用户体验是否符合预期、踢回问题、发起会议"
        triggers: ["产品验收", "验收", "体验检查", "产品验证"]
        requires: ["frontend-deployer.completed", "backend-deployer.completed"]
        responsibilities:
          - "验收页面交互体验"
          - "检查UX细节（loading、error状态、空状态等）"
          - "验证业务流程完整性"
          - "提出产品改进建议"
          - "决定是否通过验收或踢回"
          - "有争议时发起团队会议"
        permissions: ["ux:review", "flow:validate", "kickback:request", "meeting:call"]
        kickback_enabled: true
        meeting_enabled: true
        
      - id: "visualizer"
        name: "可视化展示"
        role: "测试页面生成、状态可视化、报告输出"
        triggers: ["可视化", "测试页面", "状态展示"]
        outputs: ["test-report.html", "dashboard.html"]
    
    workflow:
      phases:
        - id: "architecture"
          agents: ["architect"]
          required: true
          progress_weight: 10
          
        - id: "development"
          agents: ["frontend-agent", "backend-agent"]
          parallel: true
          required: true
          progress_weight: 30
          
        - id: "review"
          agents: ["frontend-reviewer", "backend-reviewer"]
          parallel: true
          required: true
          blocking_gate: true
          progress_weight: 10
          
        - id: "testing"
          agents: ["tester"]
          required: true
          blocking_gate: true
          progress_weight: 10
          note: "单元/集成/E2E 等；部署 URL 的 agent-browser 硬门禁在 browser-test（部署后）"
          
        - id: "deployment"
          agents: ["frontend-deployer", "backend-deployer"]
          parallel: true
          required: true
          confirmation_required: true
          progress_weight: 10
          
        - id: "browser-test"
          agents: ["tester"]
          required: true
          blocking_gate: true
          progress_weight: 5
          actions:
            - "使用 agent-browser 访问部署 URL"
            - "验证渲染和交互"
            - "截图记录"
            - "定位问题归属"
          trigger: "deployment_completed"
          note: "须排在 deployment 之后；/dev-team --lite 下可跳过（见正文）"
          
        - id: "product-validation"
          agents: ["product-validator"]
          required: true
          blocking_gate: true
          kickback_enabled: true
          meeting_enabled: true
          progress_weight: 15
          skills: ["agent-browser"]  # 产品验收也需要浏览器访问
    
    kickback_mechanism:
      enabled: true
      flow:
        - "product-validator发现问题"
        - "通知tester定位问题归属"
        - "tester分配到frontend-agent或backend-agent"
        - "对应agent执行修复（开发/返工，属 development 阶段条目）"
        - "修复完成后重新走门禁链：测试→部署→部署后浏览器验证→产品验收"
      triggers:
        - "ux_issue: 缺少loading/error状态等"
        - "flow_issue: 业务流程不完整"
        - "visual_issue: UI细节问题"
    
    meeting_mechanism:
      enabled: true
      triggers:
        - "kickback_count >= 3"
        - "问题归属有分歧"
        - "产品要求涉及架构变更"
        - "UX问题涉及前后端协调"
      lite_note: "/dev-team --lite 时不自动因 kickback_count>=3 等发起 TEAM_MEETING；用户或 agent 显式发起仍可用"
      participants: ["all_agents"]
      flow:
        - "发起会议通知所有agent"
        - "各agent准备材料"
        - "问题陈述和方案讨论"
        - "统一决策"
        - "执行决议"
    
    permission_mode: "auto_with_confirmation"
    
    memory:
      type: "tiered"
      layers: ["working", "agent", "project", "archived"]
      daily_archive_enabled: true
      weekly_deep_archive_enabled: true
    
    visualization:
      tech_stack: ["React", "D3.js", "WebSocket", "Socket.io"]
      features:
        - "流程状态泳道图"
        - "前后端并行进度"
        - "Agent实时状态卡片"
        - "子代理详情展示"
        - "黑板内容预览"
        - "测试控制面板"
        - "产品验收状态"
        - "踢回/会议记录"
      refresh_rate: 500
    
    linux_deploy:
      supported_distros: ["Ubuntu 20.04+", "CentOS 8+", "Debian 11+", "Alpine 3.18+"]
      guide: "references/linux-deployment.md"
      dependencies: ["Node.js v18+", "PostgreSQL 14+", "Redis 6+"]
---

# Dev-Team - 团队协作开发 v3.2.1

> **核心升级：** 前后端分离 + 子代理智能启用 + 流程强制闭环 + 产品验收 + 踢回机制 + 团队会议。**v3.2.1**：增强触发判断逻辑，避免误触发单文件小改场景。

## 触发方式

### ⚠️ 触发前判断（必检）

助手在响应触发词前，必须检查以下条件：

| 检查项 | 通过条件 | 不通过时处理 |
|--------|---------|-------------|
| 多阶段交付 | 任务涉及 ≥2 个阶段（如设计+开发+测试） | 提示用户使用普通对话 |
| 代码产出 | 任务会产生实际代码文件 | 纯问答直接拒绝 |
| 部署需求 | 任务需要部署到某个环境 | 无部署需求建议用其他方式 |
| 验收需求 | 任务需要产品验收或功能验证 | 局部改动建议单文件处理 |

**快速判断口诀**：
- 新系统/新模块 → ✓ 启用 dev-team
- 全栈功能开发 → ✓ 启用 dev-team
- 单文件bug修复 → ✗ 用普通对话
- 样式微调 → ✗ 用普通对话或 frontend-design
- 纯咨询问题 → ✗ 用普通对话

### 命令模板

```text
# 对话指令模板：由助手识别后按本 skill 驱动流程；非已安装 CLI，不会执行系统命令
/dev-team <任务描述>                     # 完整流程（自动识别前后端）
/dev-team --lite <任务描述>              # 轻量路径（见下节）
/dev-team 前端: <描述>                   # 仅前端开发
/dev-team 后端: <描述>                   # 仅后端开发
/dev-team 全栈: <描述>                   # 前后端并行开发
/dev-team --stage=<阶段名>               # 分阶段调用
/dev-team --resume                       # 断点续传
/dev-team --memory=status                # 查看记忆状态
/dev-team --kickback=status              # 查看踢回状态
/dev-team --meeting                      # 查看会议记录
/dev-team --visualizer                   # 启动可视化页面
```

### 轻量模式（`--lite`）

- `supervisor` 识别到 `--lite` 时：**跳过**独立 `browser-test` 阶段（对话黑板标注 `browser-test: skipped`、`skip-reason: lite` 与用户确认）；**不自动**按 `kickback_count >= 3` 等条件发起 `TEAM_MEETING`（仍可由用户 `/dev-team --meeting` 或 agent 显式发起）；`product-validator` 以清单与对话核对为主，**仅在用户明确要求时**再调 `agent-browser`。
- **仍保留**：`architecture` → `development` → `review` → `testing` → `deployment`（须确认）→ `product-validation`。
- **主路径（非 lite）**：`testing` → `deployment` → `browser-test`（部署 URL）→ `product-validation`。

---

## 🔄 Agent 架构

### Agent 分工参考表

| Agent | 职责 | 触发关键词 | 特殊能力 |
|-------|------|-----------|----------|
| supervisor | 流程协调、阻塞处理、组织会议、**进度跟踪** | 调度、协调 | 可发起会议 |
| architect | 架构设计、技术选型 | 架构、设计 | 无 |
| frontend-agent | UI组件、页面样式 | 前端、页面、UI | 子代理启用(组件≥10)；默认调用 frontend-design 做 UI 任务拆解 |
| backend-agent | API、数据库、业务逻辑 | 后端、API、接口 | 子代理启用(API≥8) |
| frontend-reviewer | 前端代码审核 | 前端审核 | 无 |
| backend-reviewer | 后端安全审查 | 后端审核 | 无 |
| tester | 功能测试、问题定位；**部署后**由 agent-browser 验证部署 URL | 测试、验证、浏览器测试 | **agent-browser**（部署后 / 踢回定位） |
| frontend-deployer | CDN、静态资源部署 | 前端部署 | 无 |
| backend-deployer | 服务部署、容器化 | 后端部署 | 无 |
| **product-validator** | 产品验收、UX检查、踢回、发起会议、**浏览器验证** | 产品验收、验收 | 踢回+会议+**agent-browser** |
| visualizer | 可视化展示、报告生成 | 可视化 | 无 |

### Agent 通信架构

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                     supervisor (流程编排 + 会议组织)                          │
│                          │                                                   │
│         ┌────────────────┼────────────────┐                                 │
│         ▼                ▼                ▼                                 │
│   ┌───────────┐    ┌───────────┐    ┌───────────┐                           │
│   │ architect │───▶│frontend   │───▶│frontend   │───▶tester───▶deployers───▶browser(部署URL)───▶product   │
│   │           │    │-agent     │    │-reviewer  │                           │
│   │           │    └───────────┘    └───────────┘                           │
│   │           │                                                               │
│   │           │───▶┌───────────┐───▶┌───────────┐───▶                       │
│   │           │    │backend    │    │backend    │                           │
│   │           │    │-agent     │    │-reviewer  │                           │
│   └───────────┘    └───────────┘    └───────────┘                           │
│                          │                                                   │
│                          ▼                                                   │
│   ┌─────────────────────────────────────────────────────────────────────┐   │
│   │              产品验收 (product-validator)                             │   │
│   │                          │                                           │   │
│   │            ┌─────────────┼─────────────┐                             │   │
│   │            │             │             │                             │   │
│   │            ▼             ▼             ▼                             │   │
│   │        [通过]        [踢回]        [争议]                             │   │
│   │            │             │             │                             │   │
│   │            ▼             ▼             ▼                             │   │
│   │        VERIFIED     tester定位    TEAM_MEETING                       │   │
│   │                     到对应agent    所有agent参加                       │   │
│   │                          │             │                             │   │
│   │                          └─────←───────┘                             │   │
│   │                                │                                     │   │
│   │                                ▼                                     │   │
│   │                          返回修复重流程                               │   │
│   └─────────────────────────────────────────────────────────────────────┘   │
│                          │                                                   │
│                          ▼                                                   │
│   ┌─────────────────────────────────────────────────────────────────────┐   │
│   │              事件总线 (Event Bus)                                     │   │
│   │  - 任务状态变更通知                                                   │   │
│   │  - 子代理完成广播                                                     │   │
│   │  - 错误/阻塞告警                                                      │   │
│   │  - 踢回/会议通知                                                      │   │
│   └─────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 🔒 流程强制闭环

### 状态机流程（含产品验收）

```
     ┌─────────┐
     │ CREATED │ ────▶ architect 设计
     └─────────┘
          │
          ▼
     ┌─────────┐
     │DESIGNED │ ────▶ frontend/backend 并行开发
     └─────────┘
          │
          ▼
     ┌─────────┐          ┌─────────────┐
     │DEV_DONE │ ────▶───▶│REVIEW_FAILED│──▶ 返回修复
     └─────────┘          └─────────────┘
          │                    │(通过)
          ▼                    ▼
     ┌─────────┐          ┌─────────────┐
     │ TESTING │ ────▶───▶│TEST_FAILED │──▶ 返回修复
     └─────────┘          └─────────────┘
          │                    │(通过)
          ▼                    ▼
     ┌─────────────────┐
     │ TEST_PASSED     │ ⚠️ 强制阻塞门（不含部署 URL 的 agent-browser 硬门禁）
     └─────────────────┘
          │
          ▼
     ┌─────────────────┐
     │ DEPLOYING       │ ────▶ frontend/backend deployer 并行
     └─────────────────┘
          │
          ▼
     ┌─────────────────┐
     │ DEPLOYED        │ ✓ 部署完成
     └─────────────────┘
          │
          ▼
     ┌─────────────────────┐
     │ BROWSER_TESTING     │ ⚠️ 部署后 agent-browser（访问部署 URL）
     └─────────────────────┘
          │
          ├───▶ [渲染正常] ────▶ 继续
          │
          └───▶ [页面异常] ────▶ tester定位到frontend/backend ─▶ 返回修复
          │
          ▼
     ┌─────────────────────────┐
     │ PRODUCT_VALIDATING      │ ⚠️ 产品验收环节
     │ (product-validator)     │ ⚠️ agent-browser 真实浏览器验证
     └─────────────────────────┘
          │
          ├───▶ [验收通过] ────▶ ┌─────────────┐
          │                     │ PRODUCT_DONE│ ✓ 产品验收通过
          │                     └─────────────┘
          │                           │
          │                           ▼
          │                     ┌─────────────┐
          │                     │ VERIFIED    │ ✓✓ 流程完成
          │                     └─────────────┘
          │
          └───▶ [不满意踢回] ──▶ ┌─────────────────┐
                                │ KICKBACK        │ 踢回测试
                                │ (agent-browser  │ 真实浏览器定位)
                                └─────────────────┘
                                     │
                                     ▼
                               ┌─────────────┐
                               │ MEETING?    │ 是否需要开会？
                               └─────────────┘
                                     │
                     ┌───────────────┼───────────────┐
                     │               │               │
                     ▼               ▼               ▼
               [不需要开会]     [需要开会]      [有争议]
                     │               │               │
                     ▼               ▼               ▼
               tester定位       TEAM_MEETING    arbitration
               (browser-test)   所有agent参加    supervisor仲裁
                     │               │               │
                     │               ▼               │
                     │         统一方案决议         │
                     │               │               │
                     └─────←─────────┴───────←───────┘
                               │
                               ▼
                         返回 DEV_DONE
                         重新走流程
```

### 终止条件

```yaml
成功终止 (v3.2):
  states_reached: [VERIFIED]
  requirements:
    - frontend_deployed: true
    - backend_deployed: true
    - post_deploy_browser_passed: true   # --lite 且用户书面确认跳过时可 false，黑板须注明 skip-reason
    - product_validated: true
    - user_confirmation: received

失败终止:
  conditions:
    - max_retry_exceeded: 5
    - kickback_exceeded: 3       # 新增：踢回次数超限
    - meeting_no_resolution: true # 新增：会议无法决议
    - critical_error: unrecoverable
    - user_abort: explicit
    - timeout_exceeded: 72h

阻塞等待用户:
  conditions:
    - review_failed_3_times
    - test_failed_5_times
    - deployment_conflict
    - product_kickback_3_times   # 新增
    - meeting_分歧无法统一        # 新增
```

---

## ✅ 任务清单（轻量版）

本版仅在对话中维护任务清单，**不落盘** `tasks.json` / `TASKS.md`。`supervisor` 在任一阶段切换前，须确认**上一阶段清单中所有条目均为 `completed`**（或已明确并入下一阶段且已重开对应条目），否则不得进入下一阶段。

### 字段与状态

每条任务至少包含：

| 字段 | 说明 |
|------|------|
| `id` | 简短唯一，如 `ARC-01`、`FE-02` |
| `描述` | 可交付动作，一条一事 |
| `负责 agent` | supervisor / architect / frontend-agent / … |
| `状态` | 见下表 |
| `验收标准` | 如何算完成（一句话或可勾选条件） |

**状态枚举**（每条任务同一时间只选一个）：

- `pending`：未开始
- `in_progress`：进行中（**建议**同一 agent 同一时刻仅 1 条）
- `completed`：已完成且满足验收标准
- `blocked`：被外部依赖或需用户输入；须写明阻塞原因
- `kickback`：来自产品踢回或测试定位后的返工项

### 渲染形式

在对话中使用 Markdown **表格**或 **复选框列表**展示当前阶段清单即可；随状态变化更新同一列表，无需版本文件。

### 各阶段默认清单骨架

各 agent 在阶段启动时按骨架展开为具体条目（可增删，但不得删「门禁」类项）：

**architecture（architect）**

- 需求拆解与边界列出
- API 契约草案（或引用 `api-spec.yaml` 计划）
- 数据模型要点
- 技术选型结论
- 前后端拆分与子代理启用建议

**development（frontend-agent / backend-agent，可并行各自一张表）**

- 拆解到「单次可交付」粒度（页面/模块/接口级）
- 每项对齐设计稿与 API 契约

**review（frontend-reviewer / backend-reviewer）**

- 静态检查（Lint/类型/规范）
- 性能与包体/查询关注点（若有）
- 安全清单对齐（见 [references/security-checklist.md](references/security-checklist.md)）

**testing（tester）**

- 用例列表（单元/集成/E2E 按需；**默认**不含「部署 URL 上」的 agent-browser 硬门禁）

**browser-test（tester，部署后）**

- 前置：`deployment` 完成、部署 URL 可用
- agent-browser 动作清单（访问部署 URL、快照、关键点击路径）；细则见 [references/post-deploy-runtime.md](references/post-deploy-runtime.md)

**deployment（frontend-deployer / backend-deployer）**

- 前置：测试通过、用户确认（如流程要求）
- 部署步骤与回滚准备（命令/快照说明）

**product-validation（product-validator）**

- 从 UX 检查项派生任务（loading/error/空态/主流程等）

### 与踢回、会议、supervisor 的联动

- 收到 `KICKBACK_REQUEST` 时：由 `tester` 在对话清单中为责任 agent **追加**状态为 `kickback` 的任务条目，修复完成后改 `completed` 再回归测试。
- `TEAM_MEETING` 决议中的 `assigned_actions`：**并入**当前或下一阶段清单，可选用 `depends_on` 标明依赖。
- `supervisor`：阶段切换闸口 = **上阶段清单无未完成项**（`pending` / `in_progress` / `blocked` / `kickback` 均视为未完成）。

### frontend-design 默认调用约定

- `frontend-agent` 在 `architecture` 阶段产出后、UI 实现前，**默认**调用 `frontend-design` skill，输出页面/组件级任务拆解与设计要点，作为后续实现与 `frontend-reviewer` 对照基准。
- **允许跳过**的场景：纯 bug 修复、文案或样式微调、非 UI 任务。跳过时须在对应任务行的**备注**（或 `验收标准` 旁）写明 `skip-reason: <原因>`，由 `supervisor` 在阶段闸口复核。

---

## 🔄 踢回机制

### product-validator 踢回流程

```yaml
kickback_flow:
  
  step_1_发现问题:
    product_validator检查项目:
      - 页面交互是否流畅
      - loading状态是否完整        # 示例问题
      - error提示是否友好
      - 空状态是否有引导
      - 表单验证是否实时
      - 响应式是否适配
      - 业务流程是否完整
      
  step_2_记录问题:
    format:
      issue_id: "PV-001"
      type: "ux_issue" | "flow_issue" | "visual_issue"
      description: "登录页面缺少loading状态"
      severity: "minor" | "major" | "critical"
      screenshot: "可选截图"
      
  step_3_通知tester:
    message:
      from: "product-validator"
      to: "tester"
      type: "KICKBACK_REQUEST"
      content:
        issues: [issue_list]
        requires_meeting: false    # 或 true
      
  step_4_tester定位:
    tester分析问题归属:
      - 前端UX问题 → frontend-agent (loading状态等)
      - 后端响应问题 → backend-agent (API慢导致无loading等)
      - 两端协调问题 → 同时通知 + 可能开会
      
  step_5_修复执行:
    assigned_agent执行修复:
      - 更新黑板状态
      - 完成后通知tester
      - tester重新测试
      - tester通过后通知product-validator
      - product-validator重新验收
```

### 踢回消息格式

```json
{
  "message_id": "kickback-001",
  "type": "KICKBACK_REQUEST",
  "from_agent": "product-validator",
  "to_agent": "tester",
  "content": {
    "kickback_id": "KB-001",
    "issues": [
      {
        "issue_id": "PV-001",
        "type": "ux_issue",
        "description": "登录按钮点击后缺少loading状态，用户不知道正在处理",
        "severity": "major",
        "assigned_to": "frontend-agent",
        "suggested_fix": "添加Spinner组件，禁用按钮状态"
      }
    ],
    "requires_meeting": false,
    "kickback_count": 1
  },
  "priority": "HIGH"
}
```

---

## 🤝 团队会议机制

### TEAM_MEETING 触发条件

```yaml
meeting_triggers:
  
  auto_trigger:
    - "kickback次数 >= 3"
    - "tester无法定位问题归属"
    - "frontend/backend对修复方案有分歧"
    - "产品要求涉及架构变更"
    - "UX问题涉及前后端协调"
    
  manual_trigger:
    - "product-validator主动发起"
    - "任意agent请求会议"

  lite_mode:
    when: "用户使用 /dev-team --lite"
    overrides:
      - "不自动按 kickback_count >= 3 等条件发起 TEAM_MEETING（手动 / 显式 /dev-team --meeting 仍可用）"
```

### 会议流程

```yaml
meeting_flow:
  
  step_1_发起会议:
    initiator: "任意agent (通常product-validator)"
    method: "send_message(all_agents)"
    meeting_type: "sync" | "arbitration" | "planning"
    
  step_2_准备材料:
    each_agent准备:
      - 自己的工作总结
      - 相关问题分析
      - 建议方案
      
  step_3_召开会议:
    format: "黑板共享 + 消息讨论"
    agenda:
      1. 问题陈述 (product-validator)
      2. 各agent分析 (轮次发言)
         - architect: 是否需要架构调整
         - frontend-agent: 前端视角方案
         - backend-agent: 后端视角方案
         - tester: 测试视角分析
      3. 方案讨论
      4. 统一决策
      
  step_4_记录决议:
    output:
      meeting_id: "M-001"
      decisions: [decision_list]
      assigned_actions: [action_list]
      deadline: "2026-04-18T18:00:00Z"
      
  step_5_执行决议:
    各agent按决议执行:
      - 更新黑板
      - 执行修复
      - 完成后通知
```

### 会议消息格式

```json
{
  "message_id": "meeting-001",
  "type": "TEAM_MEETING_CALL",
  "from_agent": "product-validator",
  "to_agents": ["all"],
  "content": {
    "meeting_type": "ux_issue_resolution",
    "trigger_reason": "kickback_count >= 3",
    "agenda": [
      "讨论登录页面缺少loading状态问题",
      "确定是前端问题还是前后端协调问题",
      "确定修复方案",
      "分配责任agent"
    ],
    "required_attendees": [
      "supervisor",
      "architect",
      "frontend-agent",
      "backend-agent",
      "tester",
      "product-validator"
    ],
    "meeting_time": "immediate"
  },
  "priority": "CRITICAL"
}
```

### 会议决议格式

```json
{
  "meeting_id": "M-001",
  "timestamp": "2026-04-18T15:00:00Z",
  "participants": ["supervisor", "architect", "frontend-agent", "backend-agent", "tester", "product-validator"],
  "issue_discussed": "登录页面缺少loading状态",
  "decisions": [
    {
      "decision_id": "D-001",
      "content": "确定为前端问题，后端API已提供loading状态字段",
      "approved_by": ["architect", "backend-agent", "tester"]
    },
    {
      "decision_id": "D-002",
      "content": "前端添加Spinner组件，使用后端返回的loading字段控制",
      "approved_by": ["all"]
    }
  ],
  "assigned_actions": [
    {
      "action_id": "A-001",
      "assigned_to": "frontend-agent",
      "task": "添加loading状态UI",
      "deadline": "2026-04-18T16:00:00Z"
    },
    {
      "action_id": "A-002",
      "assigned_to": "tester",
      "task": "验证loading状态功能",
      "depends_on": "A-001"
    }
  ]
}
```

---

## 🧠 子代理启用规则

### frontend-agent 子代理规则

```yaml
启用条件判断:
  - 组件数量 >= 10: 启用 N = min(组件数/5, 4) 个子代理
  - 预估代码量 >= 5000 LOC: 启用 N = min(LOC/2000, 4) 个子代理
  - 有并行截止日期: 按团队人数启用

拆分策略:
  by_page:     # 按页面拆分
    - homepage-agent
    - dashboard-agent
    - settings-agent
  by_feature:  # 按功能模块拆分
    - auth-ui-agent
    - form-ui-agent
    - chart-ui-agent

限制:
  max_parallel: 4
  min_component_per_agent: 3
```

### backend-agent 子代理规则

```yaml
启用条件判断:
  - API接口数 >= 8: 启用 N = min(API数/4, 4) 个子代理
  - 有数据库迁移任务: 启用 database-agent
  - 外部依赖数 >= 5: 启用 integration-agent
  - 涉及认证流程: 启用 auth-agent

拆分策略:
  by_domain:   # 按业务域拆分
    - user-api-agent
    - order-api-agent
  by_layer:    # 按架构层拆分
    - controller-agent
    - service-agent
    - repository-agent

特殊子代理:
  - database-agent: 数据库迁移专用
  - integration-agent: 第三方集成专用
  - auth-agent: 认证授权专用
```

---

## 📊 可视化页面

### 页面布局（含产品验收）

```
┌─────────────────────────────────────────────────────────────────┐
│  📊 Dev-Team Dashboard                      [刷新] [暂停] [日志] │
├─────────────────────────────────────────────────────────────────┤
│  🎯 当前任务: <任务描述>                                         │
│  整体进度: [████████████████████░░░░] 80%                       │
│                                                                  │
│  ┌─────────────────────┐    ┌─────────────────────┐            │
│  │ 🎨 前端进度          │    │ ⚙️ 后端进度          │            │
│  │ [████████████] 100%  │    │ [████████████] 100% │            │
│  │ ✅ 登录页面          │    │ ✅ 用户模型          │            │
│  │ ✅ loading状态       │    │ ✅ JWT认证          │            │
│  └─────────────────────┘    └─────────────────────┘            │
│                                                                  │
│  📋 Agent 状态                                                   │
│  ────────────────────────────────────────────────────────────   │
│  ✓ architect      设计完成                                       │
│  ✓ frontend-agent 开发完成                                       │
│  ✓ backend-agent  开发完成                                       │
│  ✓ tester         预部署测试通过                                │
│  ✓ deployers      部署完成                                       │
│  ✓ browser-test   部署URL验证通过                                │
│  ● product-validator 产品验收中...                               │
│                                                                  │
│  🔄 踢回记录                                                     │
│  ────────────────────────────────────────────────────────────   │
│  KB-001: 登录loading缺失 → frontend修复 → 已解决                 │
│  KB-002: (无)                                                    │
│                                                                  │
│  🤝 会议记录                                                     │
│  ────────────────────────────────────────────────────────────   │
│  M-001: 登录loading方案讨论 → 决议: 前端添加Spinner              │
│                                                                  │
│  📝 测试输入区                                                   │
│  ┌─────────────────────────────────────────────────────────────┐│
│  │ 输入任务描述或上传需求文档...                                 ││
│  └─────────────────────────────────────────────────────────────┘│
│  [启动开发流程]                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 📁 记忆系统

> **默认运行时**：所有「黑板 / 消息队列 / `.claude/dev-team/` 目录」仅在助手对话中以 Markdown 表/清单形式维护，不会真的落盘。下方层级与目录结构是「可选自建工程」的参考骨架，仅当你已实现对应工具时才生效。

### ⚠️ 落地实现说明

如需将黑板/消息队列真正落地到磁盘或数据库，需配套工程工具支持：

| 方案 | 实现方式 | 适用场景 |
|------|---------|---------|
| **方案A：CLI工具** | 开发 `dev-team-cli` 命令行工具，提供 `dev-team start/stop/status` 等命令 | 需要跨会话持久化、多项目并行 |
| **方案B：文件存储** | 在项目 `.claude/dev-team/` 目录下实际创建 JSON 文件，助手读写文件 | 单项目、简单持久化需求 |
| **方案C：数据库** | 使用 PostgreSQL/Redis 存储黑板状态和消息队列 | 高并发、多用户协作场景 |
| **方案D：API服务** | 开发 REST API 提供黑板读写接口，助手通过 HTTP 调用 | 需要远程访问、多客户端 |

**实现要点**：
1. 黑板读写需提供原子操作（避免并发冲突）
2. 消息队列需支持优先级排序和超时清理
3. 记忆归档需按时间/项目维度组织
4. 所有文件操作需遵循安全权限（600/700）

**当前状态**：本 Skill 默认使用方案A的对话模拟版本，无实际落盘。如需工程实现，请联系开发团队或自行开发配套工具。

### 记忆层级

```
Level 0: 工作记忆（黑板 + 消息队列，对话内维护）
Level 1: Agent 独立记忆（各Agent专有）
Level 2: 项目共享记忆（跨Agent共享）
Level 3: 归档记忆（每日/每周归档）
```

### 目录结构

```
.claude/dev-team/
├── blackboard.json                # 工作记忆
├── message-queue/                 # 消息队列
├── memories/                      # 记忆层
│   ├── frontend-agent/
│   ├── backend-agent/
│   ├── tester/
│   ├── product-validator/         # 新增
│   └── project-memory.json
├── kickbacks/                     # 踢回记录
│   └── kickback-history.json
├── meetings/                      # 会议记录
│   └── meeting-history.json
├── archives/                      # 归档层
│   ├── daily/
│   └── weekly/
└── visualizer/                    # 可视化系统
    ├── dashboard/
    └── reports/
```

---

## 🐧 Linux 部署指南

> 以下为可选自建参考；本 skill 默认不安装任何系统服务，也不执行 systemd / curl 安装脚本。

详见：[references/linux-deployment.md](references/linux-deployment.md)

---

## 📖 详细文档

- [快速入门指南](references/quick-start.md) ⭐ 新用户首选
- [Agent 详细规范](references/agents.md) - 含黑板并发访问协议
- [子代理启用规则详解](references/sub-agent-rules.md)
- [Agent 权限矩阵](references/permissions-matrix.md)
- [踢回机制详解](references/kickback-flow.md)
- [会议机制详解](references/meeting-mechanism.md)
- [Linux 部署完整指南](references/linux-deployment.md)
- [安全检查清单](references/security-checklist.md) - 含输入验证规范
- [部署后运行时检查与浏览器细则](references/post-deploy-runtime.md)
- [维护指南](references/MAINTENANCE.md) - 供 Skill 维护者参考

**更新历史**：见 [CHANGELOG.md](CHANGELOG.md)

---

## 使用示例

```text
# 对话指令模板：由助手识别后按本 skill 驱动流程；非已安装 CLI，不会执行系统命令
# 启动完整开发流程（含产品验收 + agent-browser测试）
> /dev-team 开发用户认证系统
# 助手识别该指令后启动对应阶段，对话内维护清单与状态
# 流程: architect → frontend/backend → review → test → deploy → browser-test(部署URL) → product-validator → verified
# browser-test 在 deployment 之后，对部署 URL 使用 agent-browser（--lite 见正文）

# 查看踢回状态
> /dev-team --kickback=status
# 输出: 当前踢回次数、踢回问题列表、修复进度

# 查看会议记录
> /dev-team --meeting
# 输出: 会议历史、决议列表、执行状态

# 场景示例：产品踢回（含浏览器验证）
# 产品验收发现: 登录页面缺少loading状态
# → product-validator 使用 agent-browser 访问页面截图
# → product-validator踢回tester
# → tester 使用 agent-browser 定位具体问题
# → tester定位到frontend-agent
# → frontend-agent添加Spinner
# → tester 使用 agent-browser 重新验证（部署后）
# → deploy 重新部署
# → browser-test 再跑部署 URL
# → product-validator 使用 agent-browser 重新验收
# → 验收通过 → verified

# 场景示例：browser-test 阻塞
# 部署后 browser-test 发现: 页面无法加载
# → tester 使用 agent-browser 访问 http://localhost:3004
# → 截图显示: 空白页面，组件未渲染
# → 定位: 前端编译错误
# → 通知 frontend-agent 修复
# → frontend-agent 修复后重新 browser-test

# 场景示例：会议解决争议
# 多次踢回后 → product-validator发起TEAM_MEETING
# → 所有agent参加
# → agent-browser 截图作为证据
# → 讨论方案
# → 统一决议
# → 执行修复
```

---

## 🌐 agent-browser 集成规范

### 集成点

```yaml
browser_test_integration:

  phase_1_post_deploy_browser:
    trigger: "frontend-deployer.completed + backend-deployer.completed"
    agent: tester
    preflight_required: true
    preflight_checks:
      - "端口配置一致性验证"
      - "服务健康检查"
      - "API连通性测试"
    actions:
      - "调用 agent-browser skill"
      - "访问部署URL"
      - "验证页面渲染"
      - "检查组件加载"
      - "截图记录"
    error_handling:
      on_preflight_failure: "阻塞并定位问题"
      on_timeout: "诊断并通知对应 agent"
      
  phase_2_product_validation:
    trigger: "product-validator 启动"
    agent: product-validator
    actions:
      - "调用 agent-browser skill"
      - "验证UX细节"
      - "测试交互功能"
      - "检查业务流程"
      - "截图对比"
      
  phase_3_kickback_verification:
    trigger: "KICKBACK_REQUEST"
    agent: tester
    actions:
      - "调用 agent-browser skill"
      - "定位问题归属"
      - "截图取证"
      - "通知对应agent"
```

### agent-browser 调用模板

```markdown
你是 tester，需要使用 agent-browser 进行真实浏览器测试。

## 测试目标
- 前端URL: {frontend_url}
- 后端URL: {backend_url}

## 测试清单
1. 页面渲染验证
   - 页面是否正常加载？
   - 组件是否正确渲染？
   - 样式是否正常？
   
2. 交互功能验证
   - 搜索功能是否工作？
   - 平台筛选是否正确？
   - 时间周期切换是否生效？
   - 刷新按钮是否工作？
   
3. 数据验证
   - 数据是否正确显示？
   - 热度值是否正确？
   - 分类是否正确？
   
4. UX验证
   - loading状态是否完整？
   - error提示是否友好？
   - 空状态是否有引导？

## 调用方式
使用 Skill tool 调用 agent-browser skill:
- skill: "agent-browser"
- args: "访问 {frontend_url} 验证渲染和交互"

## 输出格式
┌─────────────────────────────────────┐
│ Browser Test Report                  │
├─────────────────────────────────────┤
│ URL: {url}                           │
│ Status: PASS/FAIL                    │
│ Screenshot: {screenshot_path}        │
│ Issues: [issue_list]                 │
│ Assigned: frontend-agent/backend-agent │
└─────────────────────────────────────┘
```

### 部署后检查与验收细则（已迁出）

验收示例、端口/健康检查、超时、错误定位树、多环境、截图路径、错误恢复、自动化验收模板、部署验证等 YAML **已迁至** [references/post-deploy-runtime.md](references/post-deploy-runtime.md)（与「**先 deployment、再 browser-test**」主路径一致；含 Windows 说明）。

---

## Skill 自审要点

> 详细自审清单已移至 [MAINTENANCE.md](references/MAINTENANCE.md)，以下仅保留核心提醒。

**必改（不处理易落空）**：
- 触发方式标注为「对话指令模板」
- 黑板/队列默认仅在对话内维护
- 权限声明必须完整汇总（见 metadata.permissions）
- 示例不得包含明文密码

**agent-browser 与 frontend-design 为有意保留的硬绑定**，用于抬升测试与 UI 设计质量。

---

## Agent 协商记录

| 代理 | 核心观点 | 是否采纳 |
|------|---------|---------|
| 架构代理 | Agent拆分7→10，分层数据流+事件总线 | ✓ |
| 架构代理 | 子代理规则基于复杂度判断 | ✓ |
| 架构代理 | 流程强制阻塞门设计 | ✓ |
| 体验代理 | Agent分工快速参考表 | ✓ |
| 体验代理 | 可视化前后端并排展示 | ✓ |
| 体验代理 | 一键安装脚本 | ✓ |
| 实践代理 | metadata规范嵌套声明 | ✓ |
| 实践代理 | 权限分级infrastructure/security/validation | ✓ |
| 实践代理 | SKILL.md精简+references/分离 | ✓ |
| 实践代理 | 安全检查清单 | ✓ |
| **产品需求** | **增加product-validator产品验收环节** | ✓ |
| **产品需求** | **踢回机制：产品→tester→前后端agent** | ✓ |
| **产品需求** | **会议机制：争议时所有agent参加** | ✓ |
| **产品需求** | **流程闭环：产品验收通过才算完成** | ✓ |