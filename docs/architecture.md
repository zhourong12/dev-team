# 架构说明（屏幕时间契约）

## 边界

- **范围内**：家庭创建/加入、JWT 无状态鉴权、契约 CRUD、孩子单次屏幕会话起止、按上海时区「今日」汇总。
- **范围外**：微信登录 code2session、消息推送、多端同步冲突的复杂合并、真实「盖印」动效资源生产。

## 技术选型

| 层 | 技术 |
|----|------|
| 后端 API | Java 17、Spring Boot 3.2、Spring Security、JJWT、JPA |
| 数据 | 开发 H2 in-memory；生产建议 PostgreSQL |
| 前端 | 微信小程序（原生 WXML/JS） |
| 可观测 | Spring Boot Actuator（health） |

## 数据模型要点

- `Family`：joinCode（6 位数字唯一）。
- `Member`：归属家庭、角色 PARENT/CHILD、昵称。
- `FamilyContract`：每家庭一条，dailyLimitMinutes、stickerThemeId。
- `ScreenSession`：孩子维度；ACTIVE 至多一条；COMPLETED 带 durationSeconds。

## API 契约

以仓库根目录 [`api-spec.yaml`](../api-spec.yaml)（OpenAPI 3）为准，与 Controller 保持同步。

## 前后端拆分

- **后端**：鉴权过滤器、REST、校验、事务、领域规则（仅孩子可 start/end 会话等）。
- **小程序**：页面路由、请求封装、loading/error 提示、本地 token/familyId 存储。

## 子代理建议（dev-team 阈值）

- 当前页面与接口数量低于技能中的子代理拆分阈值，**单前端 + 单后端**即可；后续若增加报表/多孩勋章等再按功能域拆分。
