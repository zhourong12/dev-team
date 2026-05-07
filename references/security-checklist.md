# 安全检查清单

## ⚠️ 平台路径映射

本文档部分路径为 Linux 路径，在不同平台需转换为对应路径：

| Linux 路径 | Windows 路径 | macOS 路径 |
|-----------|-------------|-----------|
| `/opt/dev-team/secrets/` | `C:\dev-team\secrets\` 或 `%USERPROFILE%\.dev-team\secrets\` | `~/dev-team/secrets/` |
| `/var/log/dev-team/` | `C:\dev-team\logs\` 或 `%USERPROFILE%\.dev-team\logs\` | `~/dev-team/logs/` |
| `/backup/dev-team/snapshots/` | `C:\dev-team\backup\snapshots\` | `~/dev-team/backup/snapshots/` |
| `/etc/dev-team/config.env` | `C:\dev-team\config\config.env` 或 `%USERPROFILE%\.dev-team\config.env` | `~/dev-team/config/config.env` |

**Windows 特殊说明**：
- 权限设置：Linux `chmod 600` 对应 Windows 文件属性 → 安全 → 仅当前用户有权限
- 目录权限：Linux `chmod 700` 对应 Windows 目录属性 → 仅当前用户可访问
- 路径分隔符：Windows 使用 `\` 或 `/`（现代工具均支持）
- 环境变量：使用 `%VAR%` 或 `$env:VAR`（PowerShell）

---

## Agent 安全

### Agent 调用链完整性

```yaml
检查项:
  - 必须按依赖顺序调用，不可跳过前置 agent
  - 严重级别: HIGH
  
验证方法:
  - 启动前检查 requires 字段
  - 确保所有前置 agent 状态为 completed
  
代码示例:
  def validate_agent_chain(agent_id):
      required = metadata.agents[agent_id].requires
      for req in required:
          if blackboard.agent_contexts[req].status != "completed":
              raise SecurityError(f"Agent {req} not completed")
```

### 循环依赖检测

```yaml
检查项:
  - 严禁 agent A 依赖 B，B 又依赖 A
  - 严重级别: HIGH
  
检测算法:
  def detect_cycle():
      visited = set()
      for agent in metadata.agents:
          if has_cycle(agent, visited):
              raise SecurityError("Circular dependency detected")
```

### 权限继承验证

```yaml
检查项:
  - 子 agent 权限不可超过父 agent
  - 严重级别: HIGH
  
验证规则:
  parent_permissions = get_agent_permissions(parent_id)
  child_permissions = get_agent_permissions(child_id)
  
  for perm in child_permissions:
      if perm not in parent_permissions:
          raise SecurityError(f"Child agent exceeds parent permission: {perm}")
```

---

## 部署安全

### 部署前置验证

```yaml
pre_deploy:
  required_checks:
    - "tester.passed == true"
    - "code-reviewer.approved == true"
    - "user.confirmation == true"
  
  禁止操作:
    - "跳过测试直接部署"
    - "绕过审核直接部署"
    - "无用户确认的生产部署"
```

### 部署操作安全

```yaml
during_deploy:
  
  敏感操作二次确认:
    operations:
      - rollback
      - cert-update
      - db-migration
      - production-release
    confirmation_method: "AskUserQuestion"
  
  操作日志记录:
    required_fields:
      - operator
      - timestamp
      - operation_type
      - target_environment
      - result
    storage: "/var/log/dev-team/deployment.log"
  
  禁止操作:
    - "在生产环境执行 destructive 操作"
    - "无备份的数据库迁移"
    - "无回滚方案的版本更新"
```

### 回滚机制

```yaml
rollback:
  
  快照要求:
    - 每次部署前必须创建快照
    - 快照命名: snapshot-{project}-{timestamp}
    - 保留策略: 最少保留最近 3 个快照
    - 存储位置: /backup/dev-team/snapshots/
  
  回滚验证:
    - 回滚命令必须需要二次确认
    - 回滚后执行健康检查
    - 回滚结果通知所有 stakeholders
```

---

## 可视化页面安全

### 数据暴露防护

```yaml
data_protection:
  
  脱敏规则:
    sensitive_patterns:
      - "password"
      - "token"
      - "secret"
      - "key"
      - "credential"
    
    replacement:
      pattern: "(password|token|secret|key)\\s*[=:]\\s*['\"]?[^'\"\\s]+"
      replace_with: "{SENSITIVE_DATA_HIDDEN}"
  
  API响应过滤:
    - 生产环境禁用 verbose 模式
    - 错误信息不包含堆栈跟踪
    - 禁止暴露内部 IP 和端口
```

### 访问控制

```yaml
access_control:
  
  认证要求:
    type: "JWT"
    expires_in: "2h"
    refresh_enabled: true
  
  IP白名单:
    allowed_ranges:
      - "10.0.0.0/8"      # 内网
      - "192.168.0.0/16"  # 内网
    blocked_ranges:
      - "0.0.0.0/8"       # 所有
      - "公共IP"          # 需特殊授权
  
  会话管理:
    max_concurrent_sessions: 5
    session_timeout: 30m
    idle_timeout: 5m
```

### 日志安全

```yaml
log_security:
  
  文件权限:
    directory: "/var/log/dev-team"
    permissions: "750"
    owner: "dev-team"
    group: "dev-team"
  
  内容限制:
    - 禁止记录密钥内容
    - 禁止记录完整密码
    - 禁止记录个人敏感信息
  
  清理策略:
    retention_days: 30
    auto_delete: true
    secure_delete: true  # 使用 shred 命令
```

---

## SSH 连接安全

### 认证要求

```yaml
ssh_auth:
  
  禁止方式:
    - "密码登录"
    - "root 用户登录"
  
  必须方式:
    - "SSH 密钥认证"
    - "普通用户登录"
    - "sudo 提权"
  
  密钥管理:
    storage: "/opt/dev-team/secrets/ssh/"
    permissions: "600"
    passphrase_required: true
    key_rotation_days: 90
```

### 连接限制

```yaml
ssh_limits:
  
  超时设置:
    connect_timeout: 30s
    operation_timeout: 60s
  
  白名单:
    production_servers:
      - "prod-server-1.internal"
      - "prod-server-2.internal"
    staging_servers:
      - "staging-server.internal"
  
  操作限制:
    - "禁止交互式会话"
    - "禁止文件传输到非白名单服务器"
    - "禁止执行未授权脚本"
```

---

## 密钥管理

### 存储规范

```yaml
secret_storage:
  
  目录结构:
    /opt/dev-team/secrets/
    ├── ssh/                # SSH 密钥
    ├── db/                 # 数据库密码
    ├── api/                # API密钥
    └── certs/              # SSL证书
  
  权限设置:
    directory: "700"
    files: "600"
    owner: "dev-team"
    group: "dev-team"
```

### 访问控制

```yaml
secret_access:
  
  读取权限:
    allowed_agents:
      - deployer
      - backend-agent
    audit_logging: true
  
  禁止操作:
    - "将密钥写入代码"
    - "将密钥提交到 git"
    - "在日志中记录密钥"
    - "通过消息传递密钥"
```

---

## 环境变量安全

### 分类规范

| 类别 | 前缀 | 安全级别 | 示例 |
|------|------|----------|------|
| 数据库 | DB_ | HIGH | DB_PASSWORD |
| API | API_ | HIGH | API_SECRET |
| 服务 | SERVICE_ | MEDIUM | SERVICE_PORT |
| 日志 | LOG_ | LOW | LOG_LEVEL |
| 部署 | DEPLOY_ | MEDIUM | DEPLOY_ENV |

### 处理规范

```yaml
env_handling:
  
  生产环境:
    storage: ".env.production.encrypted"
    encryption: "AES-256-GCM"
    decryption_agent: "deployer"
  
  开发环境:
    storage: ".env.development"
    encryption: false  # 开发环境可明文
    gitignore: true    # 必须在 .gitignore 中
  
  禁止方式:
    - "直接写入代码"
    - "提交到 git"
    - "在配置文件中明文存储(生产)"
```

---

## 安全审计

### 审计日志

```yaml
audit_log:
  
  记录事件:
    - "Agent 启动/停止"
    - "部署操作"
    - "密钥访问"
    - "配置变更"
    - "权限变更"
    - "异常操作"
  
  格式:
    timestamp: ISO8601
    event_type: string
    operator: string
    target: string
    result: success/failure
    details: object
  
  存储:
    path: "/var/log/dev-team/audit.log"
    retention: 365 days
    immutable: true
```

### 定期审计

```yaml
periodic_audit:
  
  每日检查:
    - "检查异常登录"
    - "检查未授权操作"
    - "检查密钥使用记录"
  
  每周检查:
    - "权限矩阵验证"
    - "Agent 调用链完整性"
    - "密钥有效期检查"
  
  每月检查:
    - "全面安全扫描"
    - "渗透测试"
    - "密钥轮换"
```

---

## 用户输入验证规范

### 输入验证原则

```yaml
validation_principles:
  
  核心原则:
    - "永不信任用户输入"
    - "白名单验证优于黑名单"
    - "验证在处理之前"
    - "错误信息不暴露系统细节"
  
  验证层级:
    1_syntax_validation: "格式验证（类型、长度、格式）"
    2_semantic_validation: "语义验证（业务规则、逻辑约束）"
    3_security_validation: "安全验证（注入防护、路径检查）"
```

### 命令注入防护

```yaml
command_injection_prevention:
  
  危险字符黑名单:
    characters:
      - "|"        # 管道符
      - ";"        # 命令分隔
      - "&"        # 后台执行
      - "$"        # 变量引用
      - "`"        # 命令替换
      - "'"        # 单引号注入
      - '"'        # 双引号注入
      - "\\"       # 反斜杠
      - ">"        # 重定向输出
      - "<"        # 重定向输入
      - "\n"       # 换行符
      - "\r"       # 回车符
  
  验证函数示例:
    python: |
      import re
      def validate_command_input(input_str):
          # 白名单模式：仅允许字母、数字、下划线、连字符
          if not re.match(r'^[a-zA-Z0-9_\-\.]+$', input_str):
              raise SecurityError("Invalid input: contains forbidden characters")
          return input_str
    
    javascript: |
      function validateCommandInput(input) {
        // 白名单模式：仅允许安全字符
        const safePattern = /^[a-zA-Z0-9_\-\.]+$/;
        if (!safePattern.test(input)) {
          throw new Error("Invalid input: contains forbidden characters");
        }
        return input;
      }
  
  禁止操作:
    - "直接拼接用户输入到shell命令"
    - "使用eval()处理用户输入"
    - "将用户输入传递给exec/system函数"
```

### 路径遍历防护

```yaml
path_traversal_prevention:
  
  危险路径模式:
    patterns:
      - "../"           # 上级目录
      - "..\\"          # Windows上级目录
      - "/etc/"         # 系统配置目录
      - "/var/"         # 系统数据目录
      - "~/"            # 用户目录
      - "%USERPROFILE%" # Windows用户目录
  
  验证函数示例:
    python: |
      import os
      def validate_path(user_path, base_dir):
          # 规范化路径
          full_path = os.path.normpath(os.path.join(base_dir, user_path))
          # 检查是否在允许目录内
          if not full_path.startswith(os.path.normpath(base_dir)):
              raise SecurityError("Path traversal detected")
          return full_path
    
    javascript: |
      const path = require('path');
      function validatePath(userPath, baseDir) {
        const fullPath = path.normalize(path.join(baseDir, userPath));
        if (!fullPath.startsWith(path.normalize(baseDir))) {
          throw new Error("Path traversal detected");
        }
        return fullPath;
      }
  
  允许路径白名单:
    frontend_code:
      - "src/components/"
      - "src/pages/"
      - "src/styles/"
      - "public/"
    
    backend_code:
      - "src/services/"
      - "src/controllers/"
      - "src/models/"
    
    config_files:
      - ".claude/dev-team/"
      - "config/"
```

### 参数验证规范

```yaml
parameter_validation:
  
  类型验证:
    string:
      max_length: 1000
      allowed_chars: "[a-zA-Z0-9_\-\.\\s]"
    
    number:
      min_value: 0
      max_value: 1000000
      precision: 2
    
    boolean:
      allowed_values: ["true", "false", "1", "0"]
    
    file_path:
      must_exist: true
      allowed_extensions: [".ts", ".tsx", ".js", ".jsx", ".json", ".yaml"]
  
  验证时机:
    - "API请求参数：在路由层验证"
    - "配置文件路径：在读取前验证"
    - "用户输入命令：在执行前验证"
    - "文件上传：在保存前验证"
  
  错误处理:
    on_validation_failure:
      action: "reject_input"
      log_level: "WARN"
      user_message: "输入格式不正确，请检查后重试"
      # ⚠️ 禁止暴露：具体验证规则、系统路径、内部变量名
```

### Agent 输入验证清单

```yaml
agent_input_validation:
  
  supervisor:
    inputs: ["任务描述", "环境参数", "Agent调度指令"]
    validation:
      - "任务描述长度 <= 500字"
      - "环境参数在允许列表内"
      - "Agent ID 在已知列表内"
  
  frontend-agent:
    inputs: ["组件名称", "文件路径", "样式参数"]
    validation:
      - "组件名称符合命名规范"
      - "文件路径在 src/ 目录内"
      - "样式参数无注入字符"
  
  backend-agent:
    inputs: ["API路径", "数据模型", "配置参数"]
    validation:
      - "API路径符合REST规范"
      - "数据模型字段名安全"
      - "配置参数无敏感字符"
  
  tester:
    inputs: ["测试命令", "测试URL", "测试数据"]
    validation:
      - "测试命令在允许列表内"
      - "URL格式正确且为允许域名"
      - "测试数据无恶意内容"
  
  deployer:
    inputs: ["部署路径", "服务器地址", "配置值"]
    validation:
      - "部署路径在白名单内"
      - "服务器地址在SSH白名单内"
      - "配置值不包含敏感字符"
```

---

## 安全事件响应

### 事件分级

| 级别 | 定义 | 响应时间 |
|------|------|---------|
| CRITICAL | 数据泄露、系统入侵 | 立即 |
| HIGH | 未授权操作、异常访问 | 1小时内 |
| MEDIUM | 配置错误、权限异常 | 4小时内 |
| LOW | 潜在风险、异常日志 | 24小时内 |

### 响应流程

```yaml
incident_response:
  
  发现:
    - "监控系统告警"
    - "审计日志分析"
    - "用户报告"
  
  确认:
    - "验证事件真实性"
    - "评估影响范围"
    - "确定事件级别"
  
  处置:
    CRITICAL:
      - "立即阻断攻击源"
      - "隔离受影响系统"
      - "启动紧急修复"
    HIGH:
      - "限制相关权限"
      - "分析攻击路径"
      - "制定修复方案"
  
  恢复:
    - "执行修复方案"
    - "验证系统安全"
    - "恢复正常服务"
  
  总结:
    - "编写事件报告"
    - "更新安全策略"
    - "培训相关人员"
```

---

## 安全检查命令速查

```bash
# 检查 Agent 依赖链
dev-team security --check-chain

# 检查权限配置
dev-team security --check-permissions

# 检查密钥有效期
dev-team security --check-secrets

# 检查访问日志
dev-team security --audit-log --last 24h

# 执行安全扫描
dev-team security --scan

# 验证 SSH 配置
dev-team security --check-ssh
```

---

## 安全最佳实践总结

| 类别 | 核心原则 |
|------|---------|
| Agent | 最小权限、依赖验证、权限继承 |
| 部署 | 前置验证、二次确认、回滚准备 |
| 数据 | 脱敏处理、访问控制、日志安全 |
| SSH | 密钥认证、白名单、超时限制 |
| 密钥 | 加密存储、权限隔离、定期轮换 |
| 环境 | 分类管理、禁止明文、gitignore |
| 审计 | 全量记录、定期检查、事件响应 |