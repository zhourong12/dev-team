# Dev-Team 更新日志

所有重要的功能变更都将记录在此文件中。

格式基于 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

---

## [Unreleased]

### 待计划

- 增加 Agent 状态持久化支持
- 增加跨会话记忆恢复功能
- 增加更多英文触发词

---

## [3.2.1] - 2026-05-04

### 新增

- **触发判断逻辑增强**：在 description 中明确适用/不适用场景判断表，防止误触发单文件小改场景
- **快速判断口诀**：新增「新系统→✓、单文件修复→✗」等快速判断规则
- **顶层权限声明**：在 metadata 中添加 permissions 汇总结构，便于安全审计
- **输入验证规范**：在 security-checklist.md 中新增命令注入防护、路径遍历防护章节
- **快速入门指南**：新增 quick-start.md，提供 5分钟上手指引
- **更新日志**：新增 CHANGELOG.md 记录版本演进

### 变更

- **示例密码安全化**：linux-deployment.md 中所有明文密码示例替换为环境变量引用
- **SKILL.md 精简**：自审章节计划移至独立维护文档

### 修复

- 修复 description 过长导致触发判断不便的问题
- 修复示例配置中明文密码可能被误用的安全风险

---

## [3.2.0] - 2026-04-18

### 新增

- **产品验收环节**：新增 product-validator Agent，从产品角度验证用户体验
- **踢回机制**：产品不满意时可踢回 tester，tester 定位问题归属后分配对应 agent
- **团队会议机制**：踢回 ≥3 次或有争议时自动触发 TEAM_MEETING
- **部署后浏览器验证**：新增 browser-test 阶段，使用 agent-browser 验证部署 URL
- **轻量模式**：`--lite` 参数跳过独立 browser-test 阶段
- **frontend-design 强推荐**：frontend-agent 默认调用 frontend-design 做 UI 任务拆解

### 变更

- **流程强制闭环**：必须完成测试→部署→browser-test→产品验收才算完成
- **Agent 数量扩展**：从 7 个扩展到 11 个专业 Agent
- **任务清单轻量版**：仅在对话中维护 Markdown 表格，不强制落盘

---

## [3.1.0] - 2026-04-10

### 新增

- **子代理智能启用**：根据任务复杂度自动判断是否启用子代理并行执行
- **子代理规则详解**：新增 sub-agent-rules.md 文档
- **Agent 权限矩阵**：新增 permissions-matrix.md，按风险等级分级管理权限
- **Linux 部署指南**：新增 linux-deployment.md，支持多发行版部署

### 变更

- **Agent 依赖关系图**：完善 Agent 调用顺序和依赖关系
- **安全检查清单**：增强 SSH、密钥、审计等安全规范

---

## [3.0.0] - 2026-04-01

### 新增

- **前后端分离架构**：frontend-agent 和 backend-agent 并行开发
- **流程阻塞门禁**：测试、审核、部署等阶段强制阻塞验证
- **可视化页面**：新增 visualizer Agent，实时展示开发进度
- **记忆层级系统**：工作记忆、Agent记忆、项目记忆、归档记忆
- **详细文档分离**：references 目录下 7 个专项文档

### 变更

- **架构重构**：从单 Agent 模式升级为多 Agent 协作模式
- **命令模板扩展**：增加 `--stage`、`--resume` 等参数

---

## [2.0.0] - 2026-03-15

### 新增

- **多阶段流程**：架构→开发→审核→测试→部署
- **Agent 角色分工**：architect、developer、reviewer、tester、deployer
- **黑板机制**：Agent 间通过黑板共享状态

---

## [1.0.0] - 2026-03-01

### 新增

- **初始版本**：基础开发流程 Skill
- **触发词**：`/dev-team`、`启动团队开发`
- **基本流程**：需求→开发→部署

---

## 版本命名规则

- **主版本号 (Major)**：架构重大变更、不兼容更新
- **次版本号 (Minor)**：新功能添加、向后兼容
- **修订号 (Patch)**：Bug 修复、文档优化、小改进