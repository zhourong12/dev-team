# 踢回机制详解

## 概述

踢回机制是 Dev-Team v3.1 的核心特性，允许 product-validator 在产品验收不满意时，将问题踢回到 tester，tester 定位问题归属后分配给对应的 frontend-agent 或 backend-agent 进行修复。

---

## 踢回流程完整图

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           踢回流程完整路径                                    │
└─────────────────────────────────────────────────────────────────────────────┘

product-validator 验收
        │
        ├───▶ [满意] ────▶ PRODUCT_DONE ────▶ VERIFIED ✓
        │
        └───▶ [不满意] ──▶ 发现问题
                              │
                              ▼
                        记录问题详情
                              │
                              ▼
                        发送 KICKBACK_REQUEST
                        消息给 tester
                              │
                              ▼
                        tester 收到踢回
                              │
                              ▼
                        tester 分析问题归属
                              │
                    ┌─────────┼─────────┐
                    │         │         │
                    ▼         ▼         ▼
              [前端问题]  [后端问题]  [两端协调]
                    │         │         │
                    ▼         ▼         ▼
              frontend   backend    同时通知
              -agent     -agent     + 可能开会
                    │         │         │
                    ▼         ▼         ▼
              执行修复   执行修复   TEAM_MEETING
                    │         │         │
                    └─────────┴─────────┘
                              │
                              ▼
                        修复完成后通知 tester
                              │
                              ▼
                        tester 重新测试
                              │
                    ┌─────────┼─────────┐
                    │         │         │
                    ▼         ▼         ▼
              [测试通过]  [测试失败]  [仍有问题]
                    │         │         │
                    ▼         ▼         ▼
              通知      返回对应   再次踢回
              deployer   agent修复   (计数+1)
                    │                    │
                    ▼                    ▼
              重新部署          超过3次触发会议
                    │
                    ▼
              product-validator
              重新验收
                    │
                    ▼
              验收通过/继续踢回
```

---

## product-validator 问题检查清单

### UX 细节检查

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
    - "权限不足是否有说明"
    
  空状态:
    - "列表为空是否有引导"
    - "搜索无结果是否有提示"
    - "首次使用是否有新手引导"
    
  表单体验:
    - "输入是否有实时验证"
    - "必填字段是否标注清晰"
    - "表单提交是否禁用按钮防止重复"
    - "是否有自动保存功能"
    
  响应式:
    - "移动端是否适配"
    - "平板是否适配"
    - "不同屏幕尺寸是否测试"
```

### 业务流程检查

```yaml
flow_checklist:
  
  流程完整性:
    - "主要业务流程是否能完整走通"
    - "分支流程是否覆盖"
    - "异常流程是否有处理"
    - "边界情况是否有考虑"
    
  数据一致性:
    - "前后端数据是否一致显示"
    - "实时数据是否有刷新机制"
    - "离线数据是否有同步策略"
```

---

## 问题类型分类

### 类型定义

| 类型 | 编码 | 示例 | 负责Agent |
|------|------|------|-----------|
| UX问题 | ux_issue | 缺少loading状态 | frontend-agent |
| 流程问题 | flow_issue | 业务流程不完整 | 需分析归属 |
| 视觉问题 | visual_issue | UI样式偏差 | frontend-agent |
| 性能问题 | perf_issue | 页面加载慢 | backend-agent(API)或frontend-agent(优化) |
| 数据问题 | data_issue | 数据显示错误 | backend-agent(API)或frontend-agent(渲染) |

### tester 定位逻辑

```python
def locate_issue_responsibility(issue):
    """
    tester 分析问题归属
    """
    
    # UX问题 - 前端负责
    if issue.type in ["ux_issue", "visual_issue"]:
        return {
            "primary": "frontend-agent",
            "secondary": None,
            "reason": "前端UI/UX实现"
        }
    
    # 流程问题 - 需分析
    if issue.type == "flow_issue":
        # 检查是否涉及API
        if issue.involves_api:
            return {
                "primary": "backend-agent",
                "secondary": "frontend-agent",
                "reason": "涉及前后端协调，可能需要开会"
            }
        else:
            return {
                "primary": "frontend-agent",
                "secondary": None,
                "reason": "纯前端流程问题"
            }
    
    # 性能问题 - 需定位瓶颈
    if issue.type == "perf_issue":
        if issue.bottleneck == "api_response":
            return {
                "primary": "backend-agent",
                "secondary": None,
                "reason": "API响应慢导致"
            }
        elif issue.bottleneck == "frontend_render":
            return {
                "primary": "frontend-agent",
                "secondary": None,
                "reason": "前端渲染性能问题"
            }
        else:
            return {
                "primary": "backend-agent",
                "secondary": "frontend-agent",
                "reason": "需两端优化，建议开会讨论"
            }
    
    # 数据问题 - 需分析数据流
    if issue.type == "data_issue":
        if issue.source == "api_data":
            return {
                "primary": "backend-agent",
                "secondary": None,
                "reason": "API返回数据错误"
            }
        elif issue.source == "frontend_display":
            return {
                "primary": "frontend-agent",
                "secondary": None,
                "reason": "前端渲染逻辑错误"
            }
        else:
            return {
                "primary": "tester",  # tester继续分析
                "secondary": None,
                "reason": "数据源不明确，需深入分析"
            }
```

---

## 踢回消息格式

### KICKBACK_REQUEST 消息

```json
{
  "message_id": "msg-kickback-001",
  "timestamp": "2026-04-18T15:00:00Z",
  "type": "KICKBACK_REQUEST",
  "from_agent": "product-validator",
  "to_agent": "tester",
  "priority": "HIGH",
  "content": {
    "kickback_id": "KB-20260418-001",
    "kickback_number": 1,          // 当前踢回次数
    "total_kickbacks": 1,          // 累计踢回次数
    
    "issues": [
      {
        "issue_id": "PV-001",
        "type": "ux_issue",
        "category": "loading_state",
        "description": "登录按钮点击后缺少loading状态，用户点击后不知道正在处理",
        "severity": "major",
        "location": {
          "page": "登录页面",
          "component": "LoginForm",
          "element": "登录按钮"
        },
        "user_impact": "用户可能重复点击，导致多次请求",
        "suggested_fix": "添加Spinner组件，点击后禁用按钮并显示loading",
        "screenshot": "/screenshots/kickback-001.png"  // 可选
      }
    ],
    
    "requires_meeting": false,
    "meeting_trigger_threshold": 3,  // 达到3次触发会议
    
    "previous_kickbacks": []        // 之前的踢回记录
  }
}
```

### tester 定位结果消息

```json
{
  "message_id": "msg-locate-001",
  "timestamp": "2026-04-18T15:05:00Z",
  "type": "ISSUE_LOCATED",
  "from_agent": "tester",
  "to_agent": "frontend-agent",    // 定位到的前端agent
  "priority": "HIGH",
  "content": {
    "kickback_id": "KB-20260418-001",
    "issue_id": "PV-001",
    "located_to": "frontend-agent",
    "reason": "loading状态属于前端UI实现范畴",
    "fix_requirements": {
      "what": "添加登录按钮的loading状态",
      "where": "LoginForm.tsx 的 handleSubmit 函数",
      "how": "使用 Spinner 组件，点击时设置 isLoading=true",
      "test_criteria": "点击按钮后显示loading，按钮禁用"
    },
    "estimated_effort": "minor",    // minor/major/critical
    "deadline": "2026-04-18T16:00:00Z"
  }
}
```

### agent 修复完成消息

```json
{
  "message_id": "msg-fix-done-001",
  "timestamp": "2026-04-18T15:30:00Z",
  "type": "FIX_COMPLETED",
  "from_agent": "frontend-agent",
  "to_agent": "tester",
  "priority": "HIGH",
  "content": {
    "kickback_id": "KB-20260418-001",
    "issue_id": "PV-001",
    "fix_summary": {
      "what_changed": "LoginForm.tsx 添加了loading状态",
      "files_modified": ["src/components/LoginForm.tsx"],
      "changes": [
        "添加 isLoading useState",
        "handleSubmit 中设置 isLoading=true",
        "按钮添加 disabled={isLoading} 和 Spinner"
      ]
    },
    "ready_for_test": true
  }
}
```

---

## 踢回计数与会议触发

### 计数规则

```yaml
kickback_counting:
  
  计数触发:
    - "每次 KICKBACK_REQUEST 发送时计数+1"
    - "同一问题的多次踢回累计计数"
    - "不同问题分别计数"
    
  计数阈值:
    single_issue_threshold: 3     # 单个问题踢回3次触发会议
    total_threshold: 5            # 总踢回5次触发会议
    
  触发会议:
    conditions:
      - "kickback_number >= single_issue_threshold"
      - "total_kickbacks >= total_threshold"
      - "tester无法定位问题归属"
      - "frontend/backend对修复方案有分歧"
```

### 计数状态存储

```json
// blackboard.json 中的踢回状态
{
  "kickback_state": {
    "total_count": 2,
    "issues": {
      "PV-001": {
        "count": 1,
        "status": "fixing",
        "current_stage": "frontend-agent修复中"
      },
      "PV-002": {
        "count": 1,
        "status": "resolved",
        "resolved_at": "2026-04-18T14:30:00Z"
      }
    },
    "meeting_triggered": false,
    "meeting_trigger_threshold": 3
  }
}
```

---

## 踢回历史记录

### 存储格式

```json
// kickbacks/kickback-history.json
{
  "project_id": "proj-auth-module",
  "kickback_history": [
    {
      "kickback_id": "KB-20260418-001",
      "timestamp": "2026-04-18T15:00:00Z",
      "from_agent": "product-validator",
      "issue": {
        "issue_id": "PV-001",
        "type": "ux_issue",
        "description": "登录按钮缺少loading状态"
      },
      "resolution": {
        "located_to": "frontend-agent",
        "fix_summary": "添加Spinner和disabled状态",
        "resolved_at": "2026-04-18T16:00:00Z",
        "resolved_by": "frontend-agent",
        "verified_by": "product-validator",
        "total_time_minutes": 60
      },
      "kickback_number": 1
    }
  ],
  "statistics": {
    "total_kickbacks": 3,
    "resolved_count": 3,
    "avg_resolution_time_minutes": 45,
    "frontend_issues": 2,
    "backend_issues": 1,
    "meeting_triggered": false
  }
}
```

---

## 最佳实践

### product-validator 踢回建议

```yaml
kickback_best_practices:
  
  描述清晰:
    - "问题描述要具体，包含位置和影响"
    - "提供截图或视频证据"
    - "给出建议修复方向"
    
  优先级判断:
    critical: "阻塞用户操作"
    major: "影响用户体验"
    minor: "细节优化"
    
  避免滥用:
    - "区分是问题还是偏好"
    - "小问题可记录但不强制踢回"
    - "有争议先讨论再踢回"
```

### tester 定位建议

```yaml
location_best_practices:
  
  快速定位:
    - "根据问题类型快速判断归属"
    - "不确定时先问相关agent"
    
  准确分配:
    - "明确告知agent需要修复什么"
    - "提供测试验证标准"
    
  避免推诿:
    - "不要简单踢给前端或后端"
    - "不确定的及时开会讨论"
```

### 执行agent修复建议

```yaml
fix_best_practices:
  
  快速响应:
    - "收到踢回后30分钟内响应"
    - "评估修复难度和时间"
    
  完整修复:
    - "不仅修复表面问题"
    - "考虑类似场景是否需要同样处理"
    
  测试自检:
    - "修复后先自测"
    - "通知tester时说明测试方法"
```

---

## 踢回流程时间标准

| 步骤 | 标准时间 | 超时处理 |
|-----|---------|---------|
| product-validator发现问题 | 5分钟 | - |
| 记录问题发送踢回 | 5分钟 | 超时提醒 |
| tester定位问题 | 10分钟 | 超时开会 |
| agent响应修复 | 30分钟 | 超时escalate |
| tester重新测试 | 15分钟 | - |
| 重新部署 | 10分钟 | - |
| product-validator重新验收 | 10分钟 | - |

**总理想时间**: 约1.5小时完成踢回闭环