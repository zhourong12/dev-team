# 子代理启用规则详解

## 概述

子代理机制是 Dev-Team v3.0 的核心特性，允许根据任务复杂度自动判断是否启用多个子代理并行执行，提升开发效率。

---

## 规则判断框架

### 判断流程

```
任务输入 → 任务分析器 → 复杂度评估 → 规则匹配 → 决策输出
                │              │
                ▼              ▼
         特征提取         条件判断
         (组件数/API数)   (阈值比对)
                │              │
                └──────────────┤
                               ▼
                        ┌──────────────┐
                        │ 决策输出      │
                        ├──────────────┤
                        │ 不启用       │ (单agent执行)
                        │ 启用N个子代理│ (并行分配)
                        │ 特殊子代理   │ (按需启用)
                        └──────────────┘
```

### 性能开销

| 操作 | 耗时 | 触发频率 |
|-----|------|---------|
| 任务分析 | ~15ms | 每任务开始时 |
| 复杂度评估 | ~10ms | 每任务开始时 |
| 规则匹配 | ~15ms | 状态变更时 |
| 决策输出 | ~10ms | 规则匹配后 |

**总开销**: 每任务约 50ms，可接受范围。

---

## frontend-agent 子代理规则

### 启用条件

```yaml
trigger_conditions:
  # 条件1: 组件数量阈值
  - id: "component_threshold"
    condition: "component_count >= 10"
    action: "enable_sub_agents"
    split_count_formula: "min(component_count / 5, 4)"
    priority: 1
    
  # 条件2: 代码量阈值
  - id: "loc_threshold"
    condition: "estimated_loc >= 5000"
    action: "enable_sub_agents"
    split_count_formula: "min(estimated_loc / 2000, 4)"
    priority: 2
    
  # 条件3: 并行截止日期
  - id: "deadline_pressure"
    condition: "has_parallel_deadline == true"
    action: "enable_sub_agents"
    split_count_formula: "team_size"
    priority: 3
    
  # 条件4: 复杂度+组件组合
  - id: "complexity_combo"
    condition: "complexity == 'high' AND component_count >= 5"
    action: "enable_sub_agents"
    split_count_formula: "3"
    priority: 4
```

### 拆分策略

```yaml
split_strategies:
  
  # 按页面拆分
  by_page:
    description: "将组件按所属页面分组"
    mapping:
      homepage-agent: ["Header", "HeroSection", "Features"]
      dashboard-agent: ["Sidebar", "MainChart", "StatsCards"]
      settings-agent: ["SettingsForm", "ProfileCard", "Notifications"]
    advantage: "页面逻辑内聚"
    use_when: "多页面应用"
    
  # 按功能模块拆分
  by_feature:
    description: "将组件按功能模块分组"
    mapping:
      auth-ui-agent: ["LoginForm", "RegisterForm", "AuthGuard"]
      form-ui-agent: ["DynamicForm", "FieldBuilder", "Validation"]
      chart-ui-agent: ["BarChart", "LineChart", "PieChart"]
    advantage: "功能模块独立"
    use_when: "功能模块清晰的应用"
    
  # 按复杂度拆分
  by_complexity:
    description: "简单组件和复杂组件分离"
    mapping:
      simple-components-agent: ["Button", "Input", "Label", "Spinner"]
      complex-components-agent: ["DataTable", "Modal", "Wizard", "QueryBuilder"]
    advantage: "负载均衡"
    use_when: "复杂度差异大的场景"
```

### 合并阈值

```yaml
merge_threshold:
  max_parallel: 4            # 最大并行子代理数
  min_component_per_agent: 3 # 每个子代理最少处理组件数
  max_agent_lifetime: 2h     # 子代理最长存活时间
  auto_merge_on_idle: true   # 子代理空闲时自动合并
```

### 子代理模板

```markdown
你是 UI-{feature}-agent，负责实现 {feature} 相关的前端组件。

## 你的任务范围
组件列表: {assigned_components}
技术栈: React + TypeScript + Ant Design

## 设计规范 (来自 architect)
{design_spec}

## 与其他子代理的协调
- 共享 API: {shared_api_endpoints}
- 共享状态: {shared_state_keys}
- 通信方式: 通过黑板写入组件完成事件

## 完成标准
- 所有指定组件实现完成
- 单元测试覆盖率 >= 80%
- 通过 ESLint 检查
- 写入黑板: components_completed
```

---

## backend-agent 子代理规则

### 启用条件

```yaml
trigger_conditions:
  # 条件1: API数量阈值
  - id: "api_threshold"
    condition: "api_endpoint_count >= 8"
    action: "enable_sub_agents"
    split_count_formula: "min(api_endpoint_count / 4, 4)"
    priority: 1
    
  # 条件2: 代码量阈值
  - id: "loc_threshold"
    condition: "estimated_loc >= 3000"
    action: "enable_sub_agents"
    split_count_formula: "min(estimated_loc / 1500, 4)"
    priority: 2
    
  # 条件3: 数据库迁移
  - id: "migration_trigger"
    condition: "has_database_migration == true"
    action: "enable_special_agent"
    special_agent: "database-agent"
    priority: 0  # 最高优先级
    
  # 条件4: 第三方集成
  - id: "integration_trigger"
    condition: "dependencies_count >= 5"
    action: "enable_special_agent"
    special_agent: "integration-agent"
    priority: 0
    
  # 条件5: 认证流程
  - id: "auth_trigger"
    condition: "requires_auth_flow == true"
    action: "enable_special_agent"
    special_agent: "auth-agent"
    priority: 0
```

### 拆分策略

```yaml
split_strategies:
  
  # 按业务域拆分
  by_domain:
    description: "将API按业务域分组"
    mapping:
      user-api-agent: ["GET /users", "POST /users", "PUT /users/:id"]
      order-api-agent: ["GET /orders", "POST /orders", "PUT /orders/:id"]
      product-api-agent: ["GET /products", "POST /products"]
    advantage: "业务逻辑内聚"
    use_when: "多业务域系统"
    
  # 按架构层拆分
  by_layer:
    description: "将任务按架构层分配"
    mapping:
      controller-agent: ["路由定义", "参数验证", "响应格式化"]
      service-agent: ["业务逻辑", "数据转换", "缓存策略"]
      repository-agent: ["数据库查询", "ORM映射", "事务管理"]
    advantage: "架构职责清晰"
    use_when: "分层架构项目"
    
  # 按优先级拆分
  by_priority:
    description: "核心功能和辅助功能分离"
    mapping:
      core-api-agent: ["认证", "用户管理", "订单处理"]
      auxiliary-api-agent: ["日志", "通知", "统计"]
    advantage: "核心功能优先保证"
    use_when: "有明确优先级的项目"
```

### 特殊子代理

```yaml
special_sub_agents:
  
  database-agent:
    trigger: "has_database_migration"
    responsibilities:
      - "数据库schema变更"
      - "迁移脚本编写"
      - "回滚脚本准备"
      - "数据完整性验证"
    permissions:
      - "db:migrate"
      - "db:rollback"
      - "db:seed"
    
  integration-agent:
    trigger: "dependencies_count >= 5"
    responsibilities:
      - "第三方API集成"
      - "Webhook处理"
      - "错误重试机制"
      - "集成测试"
    
  auth-agent:
    trigger: "requires_auth_flow"
    responsibilities:
      - "JWT生成/验证"
      - "权限检查"
      - "OAuth集成"
      - "Session管理"
```

---

## tester 子代理规则

### 启用条件

```yaml
trigger_conditions:
  
  # 根据变更类型自动启用
  - id: "frontend_changes"
    condition: "has_frontend_changes == true"
    action: "enable_frontend-tester"
    
  - id: "backend_changes"
    condition: "has_backend_changes == true"
    action: "enable_backend-tester"
    
  - id: "integration_points"
    condition: "integration_points_count >= 3"
    action: "enable_integration-tester"
    
  - id: "security_sensitive"
    condition: "contains_security_operations == true"
    action: "enable_security-tester"
```

### 子代理职责

```yaml
sub_agent_types:
  
  frontend-tester:
    scope:
      - "UI自动化测试 (Playwright/Cypress)"
      - "E2E测试"
      - "视觉回归测试"
      - "组件单元测试"
    outputs:
      - "frontend-test-report.html"
      - "screenshots/"
    
  backend-tester:
    scope:
      - "API测试 (Postman/Newman)"
      - "数据库测试"
      - "性能测试"
      - "负载测试"
    outputs:
      - "backend-test-report.json"
      - "performance-metrics.json"
    
  integration-tester:
    scope:
      - "端到端集成测试"
      - "Mock验证"
      - "契约测试"
      - "跨服务测试"
    outputs:
      - "integration-test-report.md"
    
  security-tester:
    scope:
      - "安全扫描 (OWASP ZAP)"
      - "漏洞检测"
      - "权限测试"
      - "注入测试"
    outputs:
      - "security-scan-report.html"
```

---

## deployer 子代理规则

### frontend-deployer

```yaml
sub_agent_rules:
  
  trigger_conditions:
    - condition: "deployment_target_count >= 2"
      action: "enable_environment-agents"
      agents:
        - staging-deployer
        - production-deployer
        
    - condition: "has_cdn_assets == true"
      action: "enable_cdn-agent"
      
  environment_agents:
    staging-deployer:
      order: 1
      must_pass: true
      target: "staging.yourdomain.com"
      
    production-deployer:
      order: 2
      requires: "staging-deployer.success"
      target: "yourdomain.com"
      confirmation_required: true
```

### backend-deployer

```yaml
sub_agent_rules:
  
  trigger_conditions:
    - condition: "has_database_migration == true"
      action: "enable_db-migration-agent"
      run_before: "service-deployer"
      
    - condition: "deployment_target_count >= 2"
      action: "enable_environment-agents"
      
  special_sub_agents:
    db-migration-agent:
      responsibilities:
        - "执行数据库迁移脚本"
        - "验证迁移成功"
        - "准备回滚方案"
      run_order: 1
      
    service-deployer:
      responsibilities:
        - "Docker镜像构建"
        - "Kubernetes部署"
        - "健康检查"
      run_order: 2
```

---

## 子代理通信机制

### 黑板共享

```json
{
  "sub_agents": {
    "frontend": {
      "active": ["ui-homepage-agent", "ui-dashboard-agent"],
      "completed": [],
      "pending_messages": []
    },
    "backend": {
      "active": ["user-api-agent", "order-api-agent"],
      "completed": ["auth-agent"],
      "pending_messages": []
    }
  },
  "sub_agent_coordination": {
    "shared_components": ["AuthGuard", "ApiClient"],
    "dependencies": {
      "ui-dashboard-agent": ["user-api-agent.completed"]
    }
  }
}
```

### 消息格式

```json
{
  "message_id": "sub-msg-001",
  "timestamp": "2026-04-18T10:30:00Z",
  "from_sub_agent": "ui-homepage-agent",
  "to_parent_agent": "frontend-agent",
  "type": "SUB_AGENT_COMPLETION",
  "content": {
    "completed_components": ["Header", "HeroSection"],
    "files_created": ["src/components/Header.tsx", "src/components/HeroSection.tsx"],
    "test_coverage": 85,
    "issues_found": []
  }
}
```

---

## 死锁检测与解除

### 死锁场景

```yaml
deadlock_scenarios:
  
  scenario_1:
    description: "frontend子代理等待backend子代理的API"
    detection:
      - "sub_agent.waiting_for_dependency > 30s"
    resolution:
      - "通知parent_agent创建mock"
      - "或强制推进backend子代理"
      
  scenario_2:
    description: "多个子代理竞争同一资源"
    detection:
      - "resource.lock_count > 3"
    resolution:
      - "引入资源队列"
      - "按优先级顺序访问"
```

### 解除机制

```yaml
resolution_mechanisms:
  
  timeout_unlock:
    timeout: 30s
    action: "自动解除等待，使用fallback"
    
  supervisor_intervention:
    trigger: "deadlock_detected"
    action: "强制推进阻塞的子代理"
    
  dependency_mocking:
    trigger: "dependency_unavailable"
    action: "创建临时mock替代真实依赖"
```

---

## 子代理生命周期管理

### 状态流转

```
CREATED → INITIALIZING → ACTIVE → IDLE → MERGING → TERMINATED
           │              │        │
           │              │        │ (空闲超过5分钟)
           │              │        └─────> 自动合并回parent
           │              │
           │              └─────> 任务完成 ───> TERMINATED
           │
           └─────> 资源不足 ───> WAITING ───> ACTIVE
```

### 资源限制

```yaml
resource_limits:
  max_total_sub_agents: 12      # 系统最大子代理总数
  max_per_agent_type: 4         # 每种Agent类型的最大子代理数
  memory_per_sub_agent: 256MB   # 每个子代理内存上限
  cpu_per_sub_agent: 0.5        # 每个子代理CPU配额
```

---

## 最佳实践

### 何时启用子代理

| 场景 | 建议 | 原因 |
|-----|------|------|
| 单页面简单修改 | 不启用 | 任务简单，单代理足够 |
| 多页面并行开发 | 启用 2-4 个 | 页面独立，可并行 |
| 大型系统重构 | 启用 4 个 + 特殊代理 | 复杂度高，需分工 |
| 紧急Bug修复 | 不启用 | 快速响应，避免协调开销 |
| 新项目搭建 | 启用全部 | 任务量大，最大化并行 |

### 子代理分配原则

1. **负载均衡**: 每个子代理工作量相近
2. **依赖最小化**: 减少子代理间依赖
3. **内聚性**: 相关任务集中到同一子代理
4. **独立性**: 子代理可独立完成子任务