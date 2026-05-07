# dev-team 验证清单（本仓库：屏幕时间契约）

用于在对话中按 **dev-team** skill 的阶段自检，不要求安装 OpenClaw；勾选即表示「本阶段可验收」。**Web 体验版**可替代小程序完成联调与产品走查（除微信专有能力外）。

---

## 0. 前置

- [ ] JDK 17 + Maven 可用（IDEA **Bundled Maven 3** 与默认 `~/.m2`），`screen-contract-api` 可 `mvn spring-boot:run`
- [ ] 仓库根执行 `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1` 通过（或 `cd screen-contract-api && mvn test`）
- [ ] 浏览器可打开 Web 体验版：在**仓库根目录**执行 `npx --yes serve ./screen-contract-web -l 5173`，勿用 `file://`；若 `ERR_CONNECTION_REFUSED`，先确认终端里 serve 未退出且路径正确

---

## 1. architecture（架构 / 契约对齐）

- [ ] API 与多端一致：小程序、`screen-contract-web`、集成测试共用同一套路径（`/api/auth/wechat-login`、`/api/families`、`/api/sessions/*`、`/api/families/{id}/summary/today`、`/api/families/{id}/history/*`）
- [ ] 未配 `WECHAT_APPID` 时 MOCK `openid` 行为已理解（随机 `jsCode` = 新身份）

---

## 2. development — frontend（前端）

### 微信小程序

- [ ] 首页 → 家长建家 → 设置契约 → 今日汇总 / 历史
- [ ] 孩子加入 → 计时开始/结束 → 汇总与历史
- [ ] `onLaunch` 自动 `wechat-login`（已绑定可直达）

### Web 体验版（`screen-contract-web`）

- [ ] 配置 API 根地址与后端一致
- [ ] 家长建家后可见 6 位码；保存的模拟 `jsCode` 刷新页可自动登录
- [ ] 孩子加入（建议另一浏览器或无痕窗口，避免覆盖同一 `localStorage`）
- [ ] 计时、汇总、历史两 Tab 数据正常

---

## 3. development — backend（后端）

- [ ] 创建/加入携带 `jsCode`，`openid` 唯一约束生效（重复绑定返回冲突说明）
- [ ] 契约修改写入变更日志；多日统计按东八区有数据时可核对

---

## 4. review（轻量代码审阅 — 自选）

- [ ] CORS、`SecurityConfig` 放行路径与新增接口一致
- [ ] 不在日志中打印 `WECHAT_SECRET`

---

## 5. testing（测试）

- [ ] `cd screen-contract-api && mvn test`
- [ ] Web：按「2」中路径手点一遍，**调试日志**无连续红色报错
- [ ] 小程序（若有）：开发者工具 + 关域名校验走通主路径（见 `docs/微信开发者工具保姆教程.md`）

---

## 6. deployment（部署 — 按需）

- [ ] 目标环境配置 `WECHAT_APPID` / `WECHAT_SECRET`、HTTPS 与合法域名（正式小程序）
- [ ] 生产 JWT `secret` 已替换默认值

---

## 7. browser-test / product-validation（联调验收）

- [ ] **Web**：在 Chrome 完成「家长 + 孩子」完整故事线至少一遍（可用两浏览器模拟两角色）
- [ ] **产品**：痛点闭环（约定上限、计时、汇总、盖印条件说明）与历史页提示语可读
- [ ] 若仅 Web 验收：在对话黑板注明 `browser-test: Web-only`、`product-validation: 基于 screen-contract-web`（与纯小程序真机区分）

---

## 说明（与 dev-team 主路径的关系）

- dev-team **主路径**强调部署 URL + 浏览器；本仓库 **HTML 版**即承担「浏览器可验证」职责，**不必**为同一业务再搭一套独立 SPA 部署才算通过。
- 若仍要求 **微信小程序真机**：在清单第 5、7 节增加真机勾选，并记录设备与账号环境。
