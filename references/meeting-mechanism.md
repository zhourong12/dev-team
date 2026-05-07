# 团队会议机制详解

## 概述

团队会议机制是 Dev-Team v3.1 的重要协作特性，当踢回次数达到阈值、问题归属有分歧、或涉及架构变更时，所有相关 agent 召开团队会议，统一方案后执行。

---

## 会议触发条件

### 自动触发

```yaml
auto_trigger_conditions:
  
  kickback_threshold:
    condition: "踢回次数 >= 3"
    type: "ux_issue_resolution"
    description: "同一问题多次踢回无法解决"
    
  responsibility_conflict:
    condition: "tester无法定位问题归属"
    type: "responsibility_resolution"
    description: "frontend/backend对问题归属有分歧"
    
  architecture_impact:
    condition: "产品要求涉及架构变更"
    type: "architecture_review"
    description: "需要architect重新评估"
    
  cross_agent_coordination:
    condition: "UX问题涉及前后端协调"
    type: "cross_agent_sync"
    description: "需要多agent协作解决"
```

### 手动触发

```yaml
manual_trigger_conditions:
  
  product_validator_request:
    initiator: "product-validator"
    reason: "产品认为需要讨论方案"
    
  any_agent_request:
    initiator: "任意agent"
    reason: "遇到无法独立解决的问题"
    
  user_request:
    initiator: "用户"
    reason: "用户主动要求开会讨论"
```

---

## 会议类型

| 类型 | 编码 | 场景 | 参会agent |
|------|------|------|-----------|
| 问题决议 | ux_issue_resolution | UX问题多次踢回 | product-validator, tester, frontend, backend |
| 责任归属 | responsibility_resolution | 问题归属分歧 | tester, frontend, backend, supervisor |
| 架构评审 | architecture_review | 涉及架构变更 | architect, frontend, backend, product-validator |
| 协作同步 | cross_agent_sync | 前后端协调 | frontend, backend, tester, product-validator |
| 全面会议 | full_team | 重大问题 | 所有agent |

---

## 会议流程

### Step 1: 发起会议

```yaml
meeting_initiation:
  
  initiator: "任意agent (通常product-validator或supervisor)"
  
  process:
    1. 判断触发条件满足
    2. 准备会议议程
    3. 发送 TEAM_MEETING_CALL 消息
    4. 设置会议时间(通常immediate)
  
  message_format:
    type: "TEAM_MEETING_CALL"
    to_agents: ["all"] 或 ["specific_agents"]
    priority: "CRITICAL"
```

### Step 2: 各Agent准备材料

```yaml
material_preparation:
  
  architect:
    - "当前架构设计文档"
    - "是否需要架构调整的评估"
    - "架构层面建议方案"
    
  frontend-agent:
    - "前端实现现状"
    - "问题分析"
    - "前端视角修复方案"
    
  backend-agent:
    - "后端实现现状"
    - "API和数据支持情况"
    - "后端视角修复方案"
    
  tester:
    - "测试结果分析"
    - "问题定位分析"
    - "测试验证建议"
    
  product-validator:
    - "问题详细描述"
    - "用户影响分析"
    - "产品期望方案"
    
  supervisor:
    - "流程状态总结"
    - "时间线分析"
    - "仲裁准备(如需要)"
```

### Step 3: 会议召开

```yaml
meeting_execution:
  
  format: "黑板共享 + 消息讨论"
  
  agenda:
    1. 问题陈述 (product-validator)
       - 描述问题现象
       - 说明用户影响
       - 展示证据(截图/视频)
       
    2. 各agent分析 (轮次发言)
       - architect: 是否需要架构调整
       - frontend-agent: 前端视角方案
       - backend-agent: 后端视角方案
       - tester: 测试视角分析
       
    3. 方案讨论
       - 各方案优劣分析
       - 成本评估
       - 风险评估
       
    4. 统一决策
       - 选择最优方案
       - 分配责任agent
       - 设定deadline
```

### Step 4: 记录决议

```yaml
decision_recording:
  
  output:
    meeting_id: "M-xxx"
    decisions: [...]
    assigned_actions: [...]
    deadline: "xxx"
    
  storage: "meetings/meeting-history.json"
  
  notification: "发送 DECISION_MADE 消息给所有agent"
```

### Step 5: 执行决议

```yaml
decision_execution:
  
  process:
    1. 各agent收到决议
    2. 更新黑板状态
    3. 执行分配任务
    4. 完成后通知
    5. 验证结果
```

---

## 会议消息格式

### TEAM_MEETING_CALL

```json
{
  "message_id": "msg-meeting-call-001",
  "timestamp": "2026-04-18T15:00:00Z",
  "type": "TEAM_MEETING_CALL",
  "from_agent": "product-validator",
  "to_agents": ["all"],
  "priority": "CRITICAL",
  "content": {
    "meeting_id": "M-20260418-001",
    "meeting_type": "ux_issue_resolution",
    "trigger_reason": "kickback_count >= 3",
    "trigger_detail": {
      "issue_id": "PV-001",
      "kickback_count": 3,
      "issue_description": "登录loading状态问题多次踢回未解决"
    },
    
    "agenda": [
      "讨论登录页面loading状态问题的根本原因",
      "确定是前端问题还是前后端协调问题",
      "确定最终修复方案",
      "分配责任agent和deadline"
    ],
    
    "required_attendees": [
      "supervisor",
      "architect",
      "frontend-agent",
      "backend-agent",
      "tester",
      "product-validator"
    ],
    
    "optional_attendees": [
      "visualizer"
    ],
    
    "meeting_time": "immediate",
    "expected_duration_minutes": 30,
    
    "materials_required": {
      "frontend-agent": "当前LoginForm实现代码",
      "backend-agent": "登录API响应数据结构",
      "tester": "之前踢回的测试分析"
    }
  }
}
```

### MEETING_RESPONSE

```json
{
  "message_id": "msg-meeting-response-001",
  "timestamp": "2026-04-18T15:02:00Z",
  "type": "MEETING_RESPONSE",
  "from_agent": "frontend-agent",
  "to_agent": "supervisor",
  "content": {
    "meeting_id": "M-20260418-001",
    "response": "accept",
    "materials_prepared": {
      "current_code": "LoginForm.tsx 添加了基本loading但样式有问题",
      "analysis": "后端API返回的loading字段前端没有正确使用",
      "proposal": "使用后端loading字段，添加样式优化"
    }
  }
}
```

### DECISION_MADE

```json
{
  "message_id": "msg-decision-001",
  "timestamp": "2026-04-18T15:25:00Z",
  "type": "DECISION_MADE",
  "from_agent": "supervisor",
  "to_agents": ["all"],
  "content": {
    "meeting_id": "M-20260418-001",
    
    "summary": "登录loading问题决议",
    
    "decisions": [
      {
        "decision_id": "D-001",
        "content": "确定为前后端协调问题，后端已提供loading字段，前端需正确使用",
        "approved_by": ["architect", "backend-agent", "frontend-agent", "tester"],
        "rationale": "后端API已支持，前端实现不完整"
      },
      {
        "decision_id": "D-002",
        "content": "前端修改LoginForm使用后端loading字段，并优化样式",
        "approved_by": ["all"],
        "rationale": "最小改动方案，风险低"
      },
      {
        "decision_id": "D-003",
        "content": "后端确保loading字段在所有登录相关API都有",
        "approved_by": ["backend-agent", "architect"],
        "rationale": "确保前端可依赖"
      }
    ],
    
    "assigned_actions": [
      {
        "action_id": "A-001",
        "assigned_to": "frontend-agent",
        "task": "修改LoginForm正确使用loading字段并优化样式",
        "deadline": "2026-04-18T16:00:00Z",
        "dependencies": []
      },
      {
        "action_id": "A-002",
        "assigned_to": "backend-agent",
        "task": "确认所有登录API返回loading字段",
        "deadline": "2026-04-18T16:00:00Z",
        "dependencies": []
      },
      {
        "action_id": "A-003",
        "assigned_to": "tester",
        "task": "验证loading功能，确保踢回问题解决",
        "deadline": "2026-04-18T16:30:00Z",
        "dependencies": ["A-001", "A-002"]
      }
    ],
    
    "post_meeting_flow": [
      "frontend/backend执行修复",
      "tester验证",
      "deployer重新部署",
      "product-validator重新验收"
    ],
    
    "meeting_duration_minutes": 25,
    "consensus_level": "full"    // full/partial/disagreement
  }
}
```

---

## 会议决议存储

### meeting-history.json

```json
{
  "project_id": "proj-auth-module",
  "meeting_history": [
    {
      "meeting_id": "M-20260418-001",
      "timestamp": "2026-04-18T15:00:00Z",
      "type": "ux_issue_resolution",
      "trigger": {
        "reason": "kickback_count >= 3",
        "issue_id": "PV-001"
      },
      "participants": [
        "supervisor",
        "architect",
        "frontend-agent",
        "backend-agent",
        "tester",
        "product-validator"
      ],
      
      "agenda": ["登录loading问题讨论"],
      
      "decisions": [
        {
          "decision_id": "D-001",
          "content": "前后端协调问题，前端需正确使用loading字段"
        },
        {
          "decision_id": "D-002",
          "content": "前端修改LoginForm，后端确保API支持"
        }
      ],
      
      "assigned_actions": [
        {
          "action_id": "A-001",
          "assigned_to": "frontend-agent",
          "task": "修改LoginForm",
          "status": "completed",
          "completed_at": "2026-04-18T15:45:00Z"
        },
        {
          "action_id": "A-002",
          "assigned_to": "backend-agent",
          "task": "确认API",
          "status": "completed",
          "completed_at": "2026-04-18T15:40:00Z"
        },
        {
          "action_id": "A-003",
          "assigned_to": "tester",
          "task": "验证",
          "status": "completed",
          "completed_at": "2026-04-18T16:00:00Z"
        }
      ],
      
      "outcome": {
        "status": "resolved",
        "resolved_at": "2026-04-18T16:30:00Z",
        "verified_by": "product-validator"
      },
      
      "duration_minutes": 25,
      "consensus_level": "full"
    }
  ],
  
  "statistics": {
    "total_meetings": 3,
    "resolved_count": 3,
    "avg_duration_minutes": 30,
    "consensus_rate": 0.9
  }
}
```

---

## supervisor 仲裁机制

### 仲裁场景

```yaml
arbitration_scenarios:
  
  disagreement:
    condition: "会议讨论后无法达成一致"
    action: "supervisor做出最终仲裁"
    
  deadlock:
    condition: "frontend/backend各持立场不妥协"
    action: "supervisor基于架构原则仲裁"
    
  time_pressure:
    condition: "会议超时仍无决议"
    action: "supervisor选择最快可行方案"
```

### 仲裁原则

```yaml
arbitration_principles:
  
  优先级:
    1. "用户体验优先"
    2. "架构合理性"
    3. "最小改动原则"
    4. "时间效率"
    
  决策权:
    supervisor: "流程和协调问题"
    architect: "技术架构问题"
    product-validator: "用户体验问题"
    
  记录:
    - "仲裁结果必须记录"
    - "说明仲裁原因"
    - "各方意见保留记录"
```

---

## 会议最佳实践

### 发起会议建议

```yaml
meeting_initiation_best_practices:
  
  明确agenda:
    - "会议议题清晰"
    - "预期产出明确"
    
  准备材料:
    - "发起人准备好问题证据"
    - "通知各agent准备材料"
    
  时间控制:
    - "默认immediate"
    - "复杂问题可预留准备时间"
```

### 会议讨论建议

```yaml
discussion_best_practices:
  
  结构化讨论:
    - "按agenda顺序进行"
    - "每个agent发言时间控制"
    
  避免冗长:
    - "聚焦问题核心"
    - "避免跑题"
    
  记录要点:
    - "关键观点实时记录"
    - "方案优劣对比表"
```

### 决议执行建议

```yaml
execution_best_practices:
  
  明确责任:
    - "每个action有明确owner"
    - "deadline合理"
    
  跟踪进度:
    - "supervisor跟踪执行状态"
    - "超时提醒"
    
  验证闭环:
    - "执行后必须验证"
    - "验证结果通知product-validator"
```

---

## 会议时间标准

| 会议类型 | 预期时长 | 最大时长 |
|---------|---------|---------|
| UX问题决议 | 20分钟 | 30分钟 |
| 责任归属 | 15分钟 | 20分钟 |
| 架构评审 | 30分钟 | 45分钟 |
| 协作同步 | 15分钟 | 20分钟 |
| 全面会议 | 30分钟 | 60分钟 |

---

## 会议统计指标

```yaml
meeting_metrics:
  
  efficiency:
    - "avg_duration": 平均会议时长
    - "consensus_rate": 达成共识比例
    - "resolution_rate": 问题解决比例
    
  quality:
    - "decision_accuracy": 决议准确性(执行成功率)
    - "action_completion_rate": action完成率
    - "re_meeting_rate": 同一问题再次开会比例
    
  team_health:
    - "participation_rate": agent参会率
    - "opinion_diversity": 方案多样性(好的讨论)
```