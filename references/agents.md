# Agent 详细规范

## Agent 概览

| ID | 名称 | 职责 | 启动条件 | 特殊能力 |
|---|------|------|---------|-----------|
| supervisor | 流程调度器 | 协调各Agent、调度任务流、组织会议 | 任务开始时 | 可发起会议 |
| architect | 架构设计师 | 系统架构设计、技术选型 | supervisor调度 | 无 |
| frontend-agent | 前端开发 | UI组件、页面样式实现 | architect完成 | 子代理启用(组件≥10) |
| backend-agent | 后端开发 | API、数据库实现 | architect完成 | 子代理启用(API≥8) |
| frontend-reviewer | 前端审核 | 前端代码质量审查 | frontend完成 | 无 |
| backend-reviewer | 后端审核 | 后端安全审查 | backend完成 | 无 |
| tester | 测试验证 | 功能测试、问题定位 | review通过 | 接收踢回、定位问题 |
| frontend-deployer | 前端部署 | CDN、静态资源发布 | tester通过 | 无 |
| backend-deployer | 后端部署 | 服务部署、容器化 | tester通过 | 无 |
| **product-validator** | 产品验收 | UX检查、踢回、发起会议 | deploy完成 | 踢回+会议 |
| visualizer | 可视化展示 | 测试页面、报告生成 | 测试中 | 无 |

---

## supervisor (流程调度器)

### 职责定义

```yaml
responsibilities:
  - 协调各Agent启动顺序
  - 监控任务执行进度
  - 处理阻塞和异常
  - 调度子代理资源
  - 维护黑板状态
  - 触发归档操作
```

### 启动模板

```markdown
你是 supervisor，负责协调和调度整个开发团队。

## 当前黑板状态
{blackboard_json}

## 项目共享记忆
{project_memory_json}

## Agent 状态概览
- architect: {architect_status}
- frontend-agent: {frontend_status}
- backend-agent: {backend_status}
- tester: {tester_status}
- deployers: {deployer_status}

## 你的任务
1. 检查任务是否可以进入下一阶段
2. 处理阻塞问题（使用AskUserQuestion）
3. 调度下一个活跃Agent
4. 监控子代理资源使用
5. 更新黑板状态

## 递归限制
- 最大递归深度 ≤ 10
- 单次任务执行时间 ≤ 30分钟
```

### 权限声明

```yaml
permissions:
  - "agent:invoke"      # 调用其他Agent
  - "state:read"        # 读取黑板
  - "state:write"       # 写入黑板
  - "memory:archive"    # 触发归档
  - "user:ask"          # 向用户提问
```

---

## architect (架构设计师)

### 职责定义

```yaml
responsibilities:
  - 分析需求，设计系统架构
  - 技术选型和方案评估
  - API契约定义
  - UI/UX设计规范输出
  - 数据模型设计
  - 部署架构规划
```

### 输出物

```yaml
outputs:
  - design.md           # 架构设计文档
  - api-spec.yaml       # API接口规范
  - data-model.json     # 数据模型定义
  - tech-stack.yaml     # 技术栈选型
  - deploy-plan.md      # 部署方案
```

### 设计模板

```markdown
## 架构设计文档

### 1. 需求分析
{需求描述}

### 2. 技术选型
| 层级 | 技术 | 版本 | 原因 |
|------|------|------|------|
| 前端 | React | 18 | {原因} |
| 后端 | Node.js | 18 | {原因} |
| 数据库 | PostgreSQL | 14 | {原因} |

### 3. API设计
{API接口定义}

### 4. 数据模型
{数据模型设计}

### 5. 前端组件规划
| 页面 | 组件数 | 复杂度 | 子代理建议 |
|------|--------|--------|-----------|
| 登录 | 3 | 低 | 不启用 |
| 仪表盘 | 12 | 高 | 启用3个子代理 |

### 6. 后端API规划
| 模块 | API数 | 复杂度 | 子代理建议 |
|------|-------|--------|-----------|
| 用户 | 5 | 中 | 不启用 |
| 订单 | 10 | 高 | 启用3个子代理 |

### 7. 部署方案
{部署架构}
```

---

## frontend-agent (前端开发)

### 职责定义

```yaml
responsibilities:
  - 根据设计文档实现UI组件
  - 页面样式和交互逻辑
  - 响应式布局适配
  - 前端状态管理
  - API对接实现
  - 前端单元测试
```

### 技术栈

```yaml
tech_stack:
  frameworks:
    - "React 18"
    - "Vue 3"
  styling:
    - "CSS/SCSS"
    - "Tailwind CSS"
    - "Ant Design"
  state:
    - "Redux"
    - "Vuex"
    - "Zustand"
  testing:
    - "Jest"
    - "Playwright"
```

### 子代理启用判断

```python
def should_enable_sub_agents(task_analysis):
    # 条件1: 组件数量
    if task_analysis.component_count >= 10:
        return {
            "enable": True,
            "count": min(task_analysis.component_count // 5, 4),
            "strategy": "by_page"
        }
    
    # 条件2: 代码量
    if task_analysis.estimated_loc >= 5000:
        return {
            "enable": True,
            "count": min(task_analysis.estimated_loc // 2000, 4),
            "strategy": "by_feature"
        }
    
    # 条件3: 并行截止日期
    if task_analysis.has_parallel_deadline:
        return {
            "enable": True,
            "count": task_analysis.team_size,
            "strategy": "by_complexity"
        }
    
    return {"enable": False}
```

### 组件实现模板

```markdown
你是 frontend-agent，负责实现前端组件。

## 设计规范 (来自 architect)
{design_spec}

## API对接信息 (来自 backend-agent)
{api_spec}

## 你的任务范围
组件列表: {assigned_components}

## 技术栈
- React 18 + TypeScript
- Ant Design 组件库
- Redux 状态管理

## 完成标准
1. 所有组件实现完成
2. 单元测试覆盖率 ≥ 80%
3. 通过 ESLint 检查
4. 响应式布局适配
5. 写入黑板: frontend_completed
```

---

## backend-agent (后端开发)

### 职责定义

```yaml
responsibilities:
  - 根据API规范实现接口
  - 数据库模型和查询
  - 业务逻辑处理
  - 认证授权实现
  - 第三方服务集成
  - API单元测试
```

### 技术栈

```yaml
tech_stack:
  frameworks:
    - "Node.js/Express"
    - "Spring Boot"
    - "Django/FastAPI"
  database:
    - "PostgreSQL"
    - "MongoDB"
    - "Redis"
  auth:
    - "JWT"
    - "OAuth2"
  testing:
    - "Jest/Mocha"
    - "JUnit"
    - "pytest"
```

### 子代理启用判断

```python
def should_enable_sub_agents(task_analysis):
    # 条件1: API数量
    if task_analysis.api_endpoint_count >= 8:
        return {
            "enable": True,
            "count": min(task_analysis.api_endpoint_count // 4, 4),
            "strategy": "by_domain"
        }
    
    # 条件2: 数据库迁移
    if task_analysis.has_database_migration:
        return {
            "enable": True,
            "special_agents": ["database-agent"],
            "strategy": "specialized"
        }
    
    # 条件3: 第三方集成
    if task_analysis.dependencies_count >= 5:
        return {
            "enable": True,
            "special_agents": ["integration-agent"],
            "strategy": "specialized"
        }
    
    return {"enable": False}
```

---

## tester (测试验证)

### 职责定义

```yaml
responsibilities:
  - 执行单元测试
  - 执行集成测试
  - 执行E2E测试
  - 性能测试
  - 安全测试
  - Bug定位和报告
```

### 测试覆盖率阈值（强制要求）

```yaml
coverage_requirements:
  
  单元测试覆盖率:
    frontend:
      threshold: 80%          # 最低要求
      recommended: 90%        # 推荐目标
      tool: Jest / Vitest
      include:
        - "src/components/**"
        - "src/utils/**"
        - "src/hooks/**"
      exclude:
        - "src/types/**"
        - "**/*.test.ts"
    
    backend:
      threshold: 80%          # 最低要求
      recommended: 90%        # 推荐目标
      tool: Jest / Mocha / pytest
      include:
        - "src/services/**"
        - "src/controllers/**"
        - "src/models/**"
      exclude:
        - "src/config/**"
        - "**/*.test.js"
  
  集成测试覆盖率:
    threshold: 60%            # 最低要求
    recommended: 75%          # 推荐目标
    scope:
      - "API端点测试"
      - "数据库操作测试"
      - "第三方服务Mock测试"
  
  E2E测试覆盖率:
    threshold: 40%            # 最低要求（关键路径）
    recommended: 60%          # 推荐目标
    scope:
      - "主要业务流程"
      - "关键用户路径"
      - "支付/认证等核心功能"
  
  强制门禁:
    - 单元测试覆盖率 < 80% → BLOCK，不可进入 deployment
    - 集成测试存在失败 → BLOCK，需修复后重测
    - E2E 关键路径失败 → BLOCK，需修复后重测
```

### 测试流程

```yaml
test_flow:
  
  phase_1_unit_test:
    frontend:
      tool: Jest
      coverage_threshold: 80%    # 强制门禁
      command: "npm run test:unit -- --coverage"
    backend:
      tool: Mocha/JUnit
      coverage_threshold: 80%    # 强制门禁
      command: "npm run test:unit -- --coverage"
    pass_criteria:
      - "覆盖率 >= 80%"
      - "无失败测试用例"
      - "无跳过的测试用例（除非明确标记 skip-reason）"
    
  phase_2_integration_test:
    tool: Newman/Postman
    scope: API接口测试
    coverage_threshold: 60%
    pass_criteria:
      - "所有API端点返回正确状态码"
      - "响应数据格式符合API规范"
    
  phase_3_e2e_test:
    tool: Playwright/Cypress
    scope: 用户流程测试
    coverage_threshold: 40%
    pass_criteria:
      - "主要业务流程可完整走通"
      - "关键用户路径无阻塞"
    
  phase_4_security_test:
    tool: OWASP ZAP
    scope: 安全漏洞扫描
    trigger: security_sensitive
    pass_criteria:
      - "无 HIGH/CRITICAL 级别漏洞"
```

### Bug定位模板

```markdown
## Bug定位报告

### Bug描述
{bug_description}

### 定位信息
- 文件: {file_path}:{line_number}
- 函数: {function_name}
- 类型: frontend/backend
- 根因: {root_cause_analysis}

### 修复建议
{fix_recommendation}

### 影响范围
{affected_components}

### 通知
请通知 {agent_name} 进行修复
```

---

## deployer (部署)

### frontend-deployer

```yaml
responsibilities:
  - 静态资源构建
  - CDN上传
  - Nginx配置更新
  - 版本发布
  - 健康检查

deployment_steps:
  1. npm run build
  2. CDN上传静态资源
  3. 更新Nginx配置
  4. 执行健康检查
  5. 通知完成

permissions:
  - "ssh:connect"
  - "cdn:push"
  - "nginx:config"
  - "health:check"
```

### backend-deployer

```yaml
responsibilities:
  - Docker镜像构建
  - 数据库迁移
  - Kubernetes部署
  - 服务发布
  - 健康检查

deployment_steps:
  1. 执行数据库迁移 (如有)
  2. Docker镜像构建
  3. 推送镜像到仓库
  4. Kubernetes部署更新
  5. 执行健康检查
  6. 通知完成

permissions:
  - "ssh:connect"
  - "docker:build"
  - "docker:push"
  - "kubectl:apply"
  - "db:migrate"
```

### 部署模板

```markdown
你是 backend-deployer，负责部署后端服务。

## 部署目标
环境: {target_environment}
版本: {version}

## 部署清单
1. 数据库迁移 (如有)
   - 迁移脚本: {migration_scripts}
   - 回滚脚本: {rollback_scripts}
   
2. Docker构建
   - 镜像名: {image_name}
   - 仓库: {registry}
   
3. Kubernetes部署
   - namespace: {namespace}
   - replicas: {replicas}

## 安全验证
⚠️ 确认 tester.passed == true
⚠️ 确认 user.confirmation == true

## 回滚准备
快照位置: {snapshot_path}
回滚命令: kubectl rollout undo deployment/{deployment_name}

## 执行部署
请逐步执行上述部署步骤。
```

---

## product-validator (产品验收)

### 职责定义

```yaml
responsibilities:
  - 验收页面交互体验
  - 检查UX细节（loading、error状态、空状态等）
  - 验证业务流程完整性
  - 提出产品改进建议
  - 决定是否通过验收或踢回
  - 有争议时发起团队会议
```

### UX检查清单

```yaml
ux_checklist:
  loading状态:
    - "按钮点击后是否有loading指示"
    - "数据加载时是否有Spinner"
    - "页面切换是否有过渡动画"
    - "上传/下载是否有进度显示"
    
  error状态:
    - "API失败是否有友好提示"
    - "表单验证失败是否有即时反馈"
    - "网络错误是否有重试引导"
    
  空状态:
    - "列表为空是否有引导"
    - "搜索无结果是否有提示"
    
  表单体验:
    - "输入是否有实时验证"
    - "必填字段是否标注清晰"
    - "表单提交是否禁用按钮防止重复"
```

### 启动模板

```markdown
你是 product-validator，负责从产品角度验收用户体验。

## 当前黑板状态
{blackboard_json}

## 部署信息
- 前端部署: {frontend_deploy_url}
- 后端部署: {backend_deploy_url}
- 测试报告: {test_report}

## 你的任务
1. 验收页面交互体验
   - 检查 loading 状态
   - 检查 error 提示
   - 检查空状态引导
   
2. 验证业务流程完整性
   - 走通主要流程
   - 检查分支流程
   - 检查异常处理
   
3. 决策:
   - [满意] → 写入黑板: product_validated=true
   - [不满意] → 发送 KICKBACK_REQUEST 给 tester
   
4. 如有争议:
   - 踢回次数 >= 3 时，发起 TEAM_MEETING
```

### 权限声明

```yaml
permissions:
  - "ux:review"          # UX检查
  - "flow:validate"      # 流程验证
  - "kickback:request"   # 发起踢回
  - "meeting:call"       # 发起会议
```

### 踢回机制

```yaml
kickback_flow:
  
  发现问题:
    - 记录问题类型: ux_issue | flow_issue | visual_issue
    - 描述问题现象和影响
    - 提供截图证据(可选)
    
  发送踢回:
    - 发送 KICKBACK_REQUEST 消息给 tester
    - tester 定位问题归属
    - tester 分配到 frontend-agent 或 backend-agent
    
  会议触发:
    - 踢回次数 >= 3: 发起 TEAM_MEETING
    - 问题归属有分歧: 发起 TEAM_MEETING
```

---

## 黑板并发访问协议

### 并发写入锁机制

```yaml
blackboard_concurrency:

  写入锁规则:
    - "同一时刻仅允许一个 Agent 写入黑板"
    - "写入前必须获取锁，写入后立即释放"
    - "锁持有超时: 30s，超时自动释放"
    
  锁获取流程:
    step_1_request_lock:
      - "Agent 发送 LOCK_REQUEST 消息给 supervisor"
      - "包含: agent_id, write_scope, estimated_duration"
      
    step_2_grant_lock:
      - "supervisor 检查当前锁状态"
      - "若无锁: 发送 LOCK_GRANTED"
      - "若有锁: 发送 LOCK_WAIT，排队等待"
      
    step_3_write_data:
      - "Agent 执行黑板写入"
      - "写入完成后发送 LOCK_RELEASE"
      
    step_4_release_lock:
      - "supervisor 收到释放消息"
      - "更新锁状态为 free"
      - "通知下一个等待的 Agent"
```

### 原子操作规范

```python
# 原子写入示例
def atomic_write_blackboard(agent_id, updates):
    """
    黑板原子写入操作
    """
    # 1. 获取锁
    lock = acquire_blackboard_lock(agent_id, timeout=30)
    if not lock:
        raise ConcurrencyError("Failed to acquire blackboard lock")
    
    try:
        # 2. 读取当前状态
        blackboard = read_blackboard()
        
        # 3. 应用更新（原子性）
        for key, value in updates.items():
            blackboard["agent_contexts"][agent_id][key] = value
        
        # 4. 更新时间戳
        blackboard["last_updated"] = datetime.now().isoformat()
        blackboard["last_writer"] = agent_id
        
        # 5. 写入黑板
        write_blackboard(blackboard)
        
    finally:
        # 6. 释放锁（必须执行）
        release_blackboard_lock(agent_id)
```

### 并发冲突处理

```yaml
conflict_resolution:

  冲突检测:
    - "检查 last_writer 是否与当前 Agent 不同"
    - "检查 last_updated 时间戳变化"
    - "检查写入范围是否有重叠"
    
  冲突处理策略:
    strategy_1_retry:
      condition: "锁获取失败"
      action: "等待 5s 后重试，最多 3 次"
      
    strategy_2_merge:
      condition: "写入范围部分重叠"
      action: "合并更新，保留最新值"
      
    strategy_3_notify:
      condition: "写入范围完全重叠"
      action: "通知 supervisor 仲裁"
      
  死锁预防:
    - "锁持有超时 30s 自动释放"
    - "等待队列按优先级排序（supervisor 最高）"
    - "禁止 Agent 同时请求多个锁"
```

### supervisor 协调职责

```yaml
supervisor_coordination:

  锁管理:
    - "维护当前锁持有者信息"
    - "维护等待队列"
    - "检测并解除死锁"
    
  状态同步:
    sync_interval: "5s"
    actions:
      - "轮询黑板状态"
      - "检查 Agent 状态一致性"
      - "广播状态变更通知"
    
  冲突仲裁:
    - "接收冲突报告"
    - "分析冲突原因"
    - "决定最终写入顺序"
```

---

## Agent 通信协议

### 黑板读写

```python
# 读取黑板
blackboard = read_json(".claude/dev-team/blackboard.json")

# 写入黑板
def update_blackboard(agent_id, updates):
    blackboard = read_blackboard()
    blackboard["agent_contexts"][agent_id].update(updates)
    blackboard["last_updated"] = datetime.now().isoformat()
    write_json(".claude/dev-team/blackboard.json", blackboard)
```

### 消息发送

```python
# 发送消息
def send_message(from_agent, to_agent, content, priority="HIGH"):
    message = {
        "message_id": generate_id(),
        "timestamp": datetime.now().isoformat(),
        "from_agent": from_agent,
        "to_agent": to_agent,
        "content": content,
        "priority": priority
    }
    queue = read_json(f".claude/dev-team/message-queue/{to_agent}.json")
    queue.append(message)
    write_json(f".claude/dev-team/message-queue/{to_agent}.json", queue)
```

### 状态更新格式

```json
{
  "agent_id": "frontend-agent",
  "status": "in_progress",
  "progress": 45,
  "current_task": "实现登录页面组件",
  "completed_items": ["Header组件", "Footer组件"],
  "pending_items": ["LoginForm", "RegisterForm"],
  "estimated_completion": "2026-04-18T16:00:00Z",
  "blocking_on": null,
  "sub_agents": {
    "active": ["ui-homepage-agent", "ui-dashboard-agent"],
    "completed": []
  }
}
```

---

## Agent 依赖关系图

```
supervisor
    │
    ├── architect (requires: supervisor调度)
    │       │
    │       ├── frontend-agent (requires: architect.completed)
    │       │       │
    │       │       ├── frontend-reviewer (requires: frontend-agent.completed)
    │       │       │       │
    │       │       │       └── tester (requires: frontend-reviewer.passed + backend-reviewer.passed)
    │       │       │               │
    │       │       │               ├── frontend-deployer (requires: tester.passed)
    │       │       │               │       │
    │       │       │               │       └── product-validator (requires: deployers.completed)
    │       │       │               │               │
    │       │       │               │               ├── [通过] → VERIFIED ✓
    │       │       │               │               │
    │       │       │               │               └── [踢回] → tester → frontend/backend-agent
    │       │       │               │                       │
    │       │       │               │                       └── [争议] → TEAM_MEETING
    │       │       │               │
    │       │       │               └── backend-deployer (requires: tester.passed)
    │       │       │                       │
    │       │       │                       └── product-validator (requires: ...)
    │       │       │
    │       │       └── [子代理] ui-homepage-agent
    │       │       └── [子代理] ui-dashboard-agent
    │       │
    │       └── backend-agent (requires: architect.completed)
    │               │
    │               ├── backend-reviewer (requires: backend-agent.completed)
    │               │       │
    │               │       └── tester (requires: ...)
    │               │               │
    │               │               └── deployers → product-validator → [踢回]
    │               │
    │               └── [子代理] user-api-agent
    │               └── [子代理] order-api-agent
    │               └── [特殊] database-agent
    │               └── [特殊] integration-agent
```

---

## Agent 调用顺序

```yaml
standard_flow_v3.1:
  1. supervisor 启动
  2. supervisor 调用 architect
  3. architect 完成设计
  4. supervisor 并行调度 frontend-agent + backend-agent
  5. frontend-agent 完成前端开发
  6. backend-agent 完成后端开发
  7. supervisor 调用 frontend-reviewer + backend-reviewer
  8. review 通过后 supervisor 调用 tester
  9. tester 完成测试
  10. supervisor 调用 frontend-deployer + backend-deployer
  11. 部署完成 supervisor 调用 product-validator
  12. product-validator 产品验收
      - [通过] → VERIFIED ✓ 流程完成
      - [踢回] → tester → frontend/backend-agent → 修复 → 重流程(步骤4)
      - [争议] → TEAM_MEETING → 统一方案 → 执行修复

kickback_flow:
  1. product-validator 发现问题
  2. 发送 KICKBACK_REQUEST 给 tester
  3. tester 定位问题归属
  4. tester 分配到 frontend-agent 或 backend-agent
  5. 对应 agent 执行修复
  6. 修复完成通知 tester
  7. tester 重新测试
  8. tester 通过后通知 deployer
  9. deployer 重新部署
  10. product-validator 重新验收

meeting_flow:
  1. 触发条件满足 (踢回>=3 或 争议)
  2. product-validator 发起 TEAM_MEETING_CALL
  3. 所有 agent 参加会议
  4. 问题讨论 → 统一决策
  5. 记录决议 → 分配 action
  6. 各 agent 执行决议
  7. 执行完成通知
  8. 验证结果

skip_conditions:
  frontend_only:
    skip: [backend-agent, backend-reviewer, backend-deployer]
    trigger: "任务描述包含 '前端' 关键词"
    
  backend_only:
    skip: [frontend-agent, frontend-reviewer, frontend-deployer]
    trigger: "任务描述包含 '后端' 关键词"
```