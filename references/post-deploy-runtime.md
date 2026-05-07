# 部署后运行时检查与浏览器细则

本文件从 `dev-team` 主 `SKILL.md` 迁出，与 **主路径约定** 一致：**先完成 `deployment`，再对部署 URL 执行 `browser-test`（agent-browser）**，最后进入 `product-validation`。

**Windows**：文中出现的 Unix 命令（`lsof`、`ps aux`、`netstat`、`tail` 等）在 Windows 上由助手用等价方式完成（例如 PowerShell `Get-NetTCPConnection`、任务管理器或对应日志查看方式），**不得**假定存在与文面完全一致的 shell 工具。

---

## 验收标准定义（示例）

```yaml
acceptance_criteria:
  
  platform_filter:
    description: "平台筛选功能"
    test_steps:
      - "点击B站按钮"
      - "验证列表只显示B站数据"
      - "点击微博按钮"
      - "验证列表只显示微博数据"
    expected_result: "选中平台数据占比100%"
    
  time_range_filter:
    description: "时间周期筛选"
    test_steps:
      - "点击今日按钮"
      - "验证数据在24小时内"
      - "点击本周按钮"
      - "验证数据在7天内"
    expected_result: "时间范围正确过滤"
    
  refresh_button:
    description: "实时刷新功能"
    test_steps:
      - "点击刷新按钮"
      - "等待loading完成"
      - "验证新数据加载"
    expected_result: "实时获取最新数据"
    
  search_function:
    description: "搜索功能"
    test_steps:
      - "输入关键词"
      - "点击搜索"
      - "验证搜索结果"
    expected_result: "搜索结果匹配关键词"
```

## 端口配置一致性验证

```yaml
port_consistency_check:

  trigger:
    phase: "browser-test"
    timing: "before_page_access"

  validation_steps:
    step_1_read_config:
      - "读取 vite.config.ts / webpack.config.js"
      - "提取 server.port 配置值"
      - "记录 expected_port"

    step_2_detect_running_port:
      - "执行: lsof -i :PORT 或 netstat -an | grep LISTEN"
      - "检测实际运行端口"
      - "记录 actual_port"

    step_3_compare:
      condition: "expected_port == actual_port"
      on_match: "PASS → 继续访问"
      on_mismatch:
        action: "BLOCK"
        error_code: "PORT_CONFIG_MISMATCH"
        message: "配置端口 {expected_port} 与运行端口 {actual_port} 不一致"
        fix_guide:
          - "方案A: 重启前端服务使用配置端口"
          - "方案B: 修改配置文件匹配运行端口"
          - "方案C: 检查是否有代理配置"

  proxy_config_check:
    required_when: "frontend_port != backend_port"
    validation:
      - "检查 vite.config.ts proxy 配置"
      - "验证 '/api' 路径是否正确代理到后端"
      - "测试代理连通性: curl frontend:port/api/health"

  error_handling:
    on_port_mismatch:
      severity: "CRITICAL"
      blocking: true
      assigned_to: "frontend-agent"
      report_format:
        - "端口配置不一致"
        - "配置端口: {expected_port}"
        - "运行端口: {actual_port}"
        - "影响: API代理未生效，数据无法加载"
```

## 服务健康检查流程

```yaml
health_check_protocol:

  preflight_checks:
    timing: "before_browser_test"
    order: "sequential"

    check_1_backend_health:
      method: "HTTP health check"
      endpoint: "{backend_url}/health"
      timeout: 5s
      retries: 3
      expected_status: 200
      on_failure:
        action: "SERVICE_NOT_RUNNING"
        error_code: "BACKEND_UNHEALTHY"
        severity: "CRITICAL"
        assigned_to: "backend-deployer"
        fix_action:
          - "检查后端进程: ps aux | grep backend"
          - "重启后端服务"
          - "检查日志: tail -f backend.log"

    check_2_frontend_health:
      method: "HTTP health check"
      endpoint: "{frontend_url}"
      timeout: 5s
      retries: 3
      expected_status: 200
      on_failure:
        action: "SERVICE_NOT_RUNNING"
        error_code: "FRONTEND_UNHEALTHY"
        severity: "CRITICAL"
        assigned_to: "frontend-deployer"
        fix_action:
          - "检查前端进程: ps aux | grep vite"
          - "重启前端服务: npm run dev"
          - "检查端口占用: lsof -i :{port}"

    check_3_api_connectivity:
      method: "API endpoint test"
      endpoint: "{backend_url}/api/{first_endpoint}"
      timeout: 10s
      expected_response: "JSON with data"
      on_failure:
        action: "API_TIMEOUT"
        error_code: "API_UNREACHABLE"
        severity: "HIGH"
        assigned_to: "backend-agent"

  health_check_report:
    format: |
      ┌─────────────────────────────────────────────────┐
      │ Health Check Report                             │
      ├─────────────────────────────────────────────────┤
      │ Backend Health: {backend_status} {backend_time} │
      │ Frontend Health: {frontend_status} {frontend_time}│
      │ API Connectivity: {api_status} {api_time}       │
      │ Overall Status: {overall_status}                │
      │ Blocking Issues: {issues}                       │
      └─────────────────────────────────────────────────┘
```

## API 超时处理规范

```yaml
timeout_handling:

  timeout_config:
    default_timeout: 30000ms
    health_check_timeout: 5000ms
    data_load_timeout: 60000ms

  timeout_detection:
    signals:
      - "页面显示 'timeout exceeded' 错误"
      - "Network tab 显示 pending 状态超过阈值"
      - "Loading 状态持续超过 30s"

  timeout_response_actions:
    action_1_immediate:
      steps:
        - "截图记录当前状态"
        - "检查 Network 面板请求状态"
        - "记录超时的具体 endpoint"

    action_2_diagnosis:
      checks:
        - "curl {backend_endpoint} → 后端是否响应"
        - "curl {frontend_endpoint}/api → 代理是否工作"
        - "netstat → 端口是否正确"

    action_3_root_cause_analysis:
      scenarios:
        backend_slow:
          diagnosis: "curl 返回数据但响应时间 > 5s"
          assigned_to: "backend-agent"
          fix_guide: "优化查询/增加缓存"

        backend_not_running:
          diagnosis: "curl 无响应或 connection refused"
          assigned_to: "backend-deployer"
          fix_guide: "重启后端服务"

        port_mismatch:
          diagnosis: "前端请求到达错误端口"
          assigned_to: "frontend-agent"
          fix_guide: "检查 vite.config.ts proxy 配置"

  retry_mechanism:
    max_retries: 3
    retry_interval: 5000ms
    on_retry_exhausted:
      action: "BLOCK_TEST"
      severity: "CRITICAL"
      notify_agent: "backend-agent"
```

## 错误定位规则细化

```yaml
error_location_rules:

  # 端口配置问题 → frontend-agent
  port_config_issue:
    detection_signals:
      - "vite.config.ts port != running port"
      - "API 请求未到达后端"
      - "proxy 配置缺失或错误"
    assigned_to: "frontend-agent"
    reason: "前端负责代理和端口配置"

  # 服务健康问题 → deployer
  service_health_issue:
    detection_signals:
      - "health endpoint 返回非200"
      - "connection refused"
      - "服务进程不存在"
    assigned_to:
      frontend: "frontend-deployer"
      backend: "backend-deployer"
    reason: "部署者负责服务启动和维护"

  # API响应问题 → backend-agent
  api_response_issue:
    detection_signals:
      - "API 返回错误状态码 (400/500)"
      - "API 返回数据格式错误"
      - "Network 面板显示请求到达后端但响应异常"
    assigned_to: "backend-agent"
    reason: "后端负责 API 实现"

  # 页面渲染问题 → frontend-agent
  render_issue:
    detection_signals:
      - "页面空白"
      - "组件未显示"
      - "console 显示 React 错误"
    assigned_to: "frontend-agent"
    reason: "前端负责页面渲染"

  # 定位决策树
  location_decision_tree: |
    1. 检查页面是否正常渲染
       - [空白] → 检查 console → frontend-agent
       - [渲染] → 继续

    2. 检查 API 是否正常响应
       - [超时] → 检查端口配置 → frontend-agent (proxy配置)
       - [超时] → 检查后端服务 → backend-deployer
       - [响应] → 继续

    3. 检查数据是否正确
       - [错误] → curl 后端 → backend-agent
       - [正确] → 检查前端处理 → frontend-agent
       - [不确定] → TEAM_MEETING
```

## 多环境切换支持

```yaml
environment_config:

  environments:
    development:
      frontend_url: "http://localhost:3000"
      backend_url: "http://localhost:5000"
      screenshot_dir: ".claude/dev-team/screenshots/dev"
      allow_skip_health_check: true

    staging:
      frontend_url: "http://staging.example.com"
      backend_url: "http://staging-api.example.com"
      screenshot_dir: ".claude/dev-team/screenshots/staging"
      require_health_check: true

    production:
      frontend_url: "https://example.com"
      backend_url: "https://api.example.com"
      screenshot_dir: ".claude/dev-team/screenshots/prod"
      require_health_check: true
      require_user_confirmation: true

  environment_switch:
    # 仅作为对话指令；助手识别后由 supervisor 在对话内切换环境（不调用真实 CLI）
    command: "/dev-team --env={environment_name}"
    actions:
      - "更新对话内黑板（助手回复中维护）的 environment 字段"
      - "切换 URL 配置"
      - "切换截图目录"
      - "通知所有 agent"
```

## 截图保存路径规范

```yaml
screenshot_path_config:

  base_directory: ".claude/dev-team/screenshots"

  directory_structure: |
    .claude/dev-team/screenshots/
    ├── dev/
    │   ├── {timestamp}/
    │   │   ├── initial-state.png
    │   │   ├── platform-filter.png
    │   │   └ error-state.png
    │   └── latest/
    ├── staging/
    │   └── {timestamp}/
    ├── prod/
    │   └── {timestamp}/
    └── kickback/
        ├── KB-{id}/
        │   ├── issue-001.png
        │   └── fix-verification.png

  naming_convention:
    format: "{category}-{timestamp}-{description}.png"
    categories:
      - "initial"     # 初始状态
      - "action"      # 操作后状态
      - "error"       # 错误状态
      - "success"     # 成功状态

  cleanup_policy:
    retention_days:
      dev: 7
      staging: 30
      prod: 90
      kickback: 180
```

## 错误恢复和重试机制

```yaml
error_recovery_protocol:

  recovery_levels:

    level_1_auto_retry:
      trigger: "transient_error"
      conditions:
        - "network_timeout"
        - "temporarily_unavailable"
      actions:
        max_retries: 3
        retry_interval: 5000ms
        on_failure: "升级到 level_2"

    level_2_service_restart:
      trigger: "service_not_running"
      conditions:
        - "connection_refused"
        - "health_check_failed"
      actions:
        notify_deployer: true
        restart_command: "{service_restart_cmd}"
        wait_after_restart: 10000ms
        on_failure: "升级到 level_3"

    level_3_config_fix:
      trigger: "config_error"
      conditions:
        - "port_mismatch"
        - "proxy_not_working"
      actions:
        notify_agent: true
        fix_steps:
          - "读取正确配置"
          - "修改配置文件"
          - "重启服务"
        on_failure: "升级到 level_4"

    level_4_manual_intervention:
      trigger: "critical_unrecoverable"
      actions:
        block_flow: true
        notify_supervisor: true
        request_user_intervention: true
```

## 验收标准自动化测试模板

```yaml
acceptance_test_template:

  template_structure: |
    acceptance_test:
      test_id: "{feature_id}"
      description: "{description}"
      preconditions:
        - "{precondition_list}"
      test_steps:
        - step_id: "{step_id}"
          action: "{action_description}"
          agent_browser_command: "{command}"
          expected_result: "{expected}"
          screenshot_required: true/false

  platform_filter_test_example:
    test_id: "AC-001"
    description: "平台筛选功能验证"
    preconditions:
      - "数据已加载到页面"
    test_steps:
      - step_id: "AC-001-01"
        action: "获取初始页面状态"
        agent_browser_command: "snapshot -i"
        expected_result: "页面显示所有平台数据"
      - step_id: "AC-001-02"
        action: "点击B站筛选按钮"
        agent_browser_command: "click @e14"
        expected_result: "按钮显示选中状态(✓)"
      - step_id: "AC-001-03"
        action: "验证数据筛选效果"
        agent_browser_command: "wait --load networkidle && snapshot -i"
        expected_result: "列表只显示B站数据"

  test_execution_report:
    format: |
      ┌─────────────────────────────────────────────────┐
      │ Acceptance Test Report                          │
      ├─────────────────────────────────────────────────┤
      │ Test ID: {test_id}                              │
      │ Status: {overall_status}                        │
      │ Steps: {step_count} passed, {fail_count} failed │
      │ Screenshots: {screenshot_paths}                 │
      │ Assigned Agent: {assigned_agent}                │
      └─────────────────────────────────────────────────┘
```

## 真实项目部署验证流程

```yaml
deployment_verification_flow:

  phase_1_pre_deploy_check:
    checks:
      - "代码审核已通过"
      - "单元测试已通过"
      - "集成测试已通过"
      - "部署确认已获得"

  phase_2_deploy_execution:
    steps:
      frontend_deployer:
        - "构建前端资源"
        - "部署到目标环境"
        - "执行健康检查"
      backend_deployer:
        - "构建后端服务"
        - "执行数据库迁移"
        - "部署到目标环境"
        - "执行健康检查"

  phase_3_post_deploy_verification:
    checks:
      check_1_service_health:
        backend_endpoint: "{backend_url}/health"
        frontend_endpoint: "{frontend_url}"
        timeout: 10s
        retries: 3

      check_2_port_consistency:
        frontend_config_source: "vite.config.ts"
        on_mismatch: "BLOCK_AND_REPORT"

      check_3_api_connectivity:
        method: "curl {frontend_url}/api/{endpoint}"
        expected: "JSON response"

      check_4_browser_test:
        agent: "tester"
        tool: "agent-browser"
        steps:
          - "访问前端页面"
          - "验证页面渲染"
          - "测试核心功能"

  rollback_trigger_conditions:
    - "health_check_failed_after_3_retries"
    - "browser_test_critical_failure"
    - "product_validator_major_issue"

  rollback_flow:
    steps:
      - "通知 supervisor"
      - "执行快照回滚"
      - "重启服务"
      - "重新健康检查"
```
