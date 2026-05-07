# Agent 权限矩阵

本文档汇总 dev-team 所有 Agent 的权限声明，便于快速查阅和安全审计。

---

## 权限分类说明

| 类别 | 前缀 | 说明 | 风险等级 |
|------|------|------|---------|
| 基础权限 | `agent:` | Agent 调用相关 | LOW |
| 状态权限 | `state:` | 黑板读写 | MEDIUM |
| 用户权限 | `user:` | 用户交互 | LOW |
| 部署权限 | `ssh:/docker:/kubectl:/cdn:/nginx:/db:` | 部署操作 | HIGH |
| 安全权限 | `secret:/audit:` | 密钥和审计 | CRITICAL |
| 流程权限 | `kickback:/meeting:/ux:/flow:` | 流程控制 | MEDIUM |

---

## 权限矩阵总览

| Agent | 基础权限 | 状态权限 | 用户权限 | 部署权限 | 安全权限 | 流程权限 |
|-------|---------|---------|---------|---------|---------|---------|
| supervisor | ✓ | ✓ | ✓ | - | - | ✓ |
| architect | - | ✓ | ✓ | - | - | - |
| frontend-agent | - | ✓ | ✓ | - | - | - |
| backend-agent | - | ✓ | ✓ | - | - | - |
| frontend-reviewer | - | ✓ | - | - | - | - |
| backend-reviewer | - | ✓ | - | - | - | - |
| tester | - | ✓ | ✓ | - | - | - |
| frontend-deployer | - | ✓ | - | ✓ | - | - |
| backend-deployer | - | ✓ | - | ✓ | ✓ | - |
| product-validator | - | ✓ | ✓ | - | - | ✓ |
| visualizer | - | ✓ | - | - | - | - |

---

## 详细权限列表

### supervisor

```yaml
permissions:
  - agent:invoke      # 调用其他Agent
  - state:read        # 读取黑板
  - state:write       # 写入黑板
  - memory:archive    # 触发归档
  - user:ask          # 向用户提问
  - meeting:call      # 发起团队会议
  
风险等级: MEDIUM
权限边界: 可调度所有Agent，但不具备部署/安全权限
```

### architect

```yaml
permissions:
  - state:read        # 读取黑板
  - state:write       # 写入设计文档到黑板
  - user:ask          # 向用户确认需求
  
风险等级: LOW
权限边界: 仅设计阶段，不涉及代码执行或部署
```

### frontend-agent

```yaml
permissions:
  - state:read        # 读取设计规范
  - state:write       # 写入开发进度
  - user:ask          # 确认UI细节
  
风险等级: LOW
权限边界: 仅前端开发，不涉及后端或部署
```

### backend-agent

```yaml
permissions:
  - state:read        # 读取API规范
  - state:write       # 写入开发进度
  - user:ask          # 确认业务逻辑
  
风险等级: LOW
权限边界: 仅后端开发，不涉及部署操作
```

### frontend-reviewer

```yaml
permissions:
  - state:read        # 读取前端代码状态
  
风险等级: LOW
权限边界: 仅审核，不具备修改或部署权限
```

### backend-reviewer

```yaml
permissions:
  - state:read        # 读取后端代码状态
  
风险等级: LOW
权限边界: 仅审核，不具备修改或部署权限
```

### tester

```yaml
permissions:
  - state:read        # 读取测试目标
  - state:write       # 写入测试结果
  - user:ask          # 确认测试标准
  
风险等级: LOW
权限边界: 仅测试验证，不具备部署权限
踢回角色: 可接收KICKBACK_REQUEST，定位问题归属
```

### frontend-deployer

```yaml
permissions:
  - state:read        # 读取部署目标
  - state:write       # 写入部署状态
  - ssh:connect       # SSH连接服务器 ⚠️ HIGH
  - cdn:push          # CDN资源推送 ⚠️ HIGH
  - nginx:config      # Nginx配置更新 ⚠️ HIGH
  - health:check      # 健康检查
  
风险等级: HIGH
权限边界: 具备前端部署操作，需用户确认后执行
安全要求: SSH密钥认证，禁止密码登录
```

### backend-deployer

```yaml
permissions:
  - state:read        # 读取部署目标
  - state:write       # 写入部署状态
  - ssh:connect       # SSH连接服务器 ⚠️ HIGH
  - docker:build      # Docker镜像构建 ⚠️ HIGH
  - docker:push       # 镜像推送到仓库 ⚠️ HIGH
  - kubectl:apply     # Kubernetes部署 ⚠️ HIGH
  - db:migrate        # 数据库迁移 ⚠️ CRITICAL
  - health:check      # 假康检查
  
风险等级: HIGH
权限边界: 具备后端部署和数据库操作，需用户确认后执行
安全要求: 
  - SSH密钥认证，禁止密码登录
  - 数据库迁移需有回滚方案
  - 生产部署需二次确认
```

### product-validator

```yaml
permissions:
  - state:read        # 读取验收目标
  - state:write       # 写入验收结果
  - user:ask          # 确认验收标准
  - ux:review         # UX检查
  - flow:validate     # 业务流程验证
  - kickback:request  # 发起踢回
  - meeting:call      # 发起团队会议
  
风险等级: MEDIUM
权限边界: 仅验收和踢回，不具备部署或代码修改权限
```

### visualizer

```yaml
permissions:
  - state:read        # 读取所有Agent状态
  
风险等级: LOW
权限边界: 仅读取和展示，不具备任何写入或执行权限
```

---

## 权限继承规则

### 子代理权限继承

```yaml
继承规则:
  - 子Agent权限不可超过父Agent
  - 继承父Agent的所有基础权限
  - 不继承父Agent的部署/安全权限
  
示例:
  frontend-agent 子代理:
    - 继承: state:read, state:write, user:ask
    - 不继承: ssh:connect, docker:* (父Agent也无此权限)
```

### 特殊子代理权限

```yaml
特殊子代理:
  database-agent:
    parent: backend-agent
    additional_permissions:
      - db:migrate      # 数据库迁移
      - db:rollback     # 数据库回滚
      - db:seed         # 数据填充
    constraint: 需backend-deployer确认
    
  integration-agent:
    parent: backend-agent
    additional_permissions:
      - api:integrate   # 第三方API集成
    constraint: 需architect确认
```

---

## 权限审计清单

### 每日检查

- [ ] 检查 deployer Agent 是否有未授权的部署操作
- [ ] 检查 SSH 连接是否使用密钥认证
- [ ] 检查数据库迁移是否有回滚方案

### 每周检查

- [ ] 验证所有 Agent 权限矩阵完整性
- [ ] 检查子代理是否超出父代理权限
- [ ] 审核 kickback/request 权限使用频率

### 每月检查

- [ ] 全面权限矩阵审查
- [ ] 更新权限声明文档
- [ ] 安全培训覆盖

---

## 权限冲突处理

| 冺突场景 | 处理原则 | 仲裁Agent |
|---------|---------|-----------|
| 多Agent竞争同一资源 | 按优先级排队，先到先得 | supervisor |
| 权限边界模糊 | 最小权限原则，需显式授权 | supervisor |
| 子代理权限超标 | 拒绝执行，通知父Agent修正 | backend-agent/frontend-agent |
| 部署权限争议 | 安全优先，需用户二次确认 | supervisor |

---

## 版本记录

| 版本 | 日期 | 变更内容 |
|------|------|---------|
| v1.0 | 2026-05-04 | 初始版本，汇总所有Agent权限 |