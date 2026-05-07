# dev-team — 屏幕时间契约（全栈）

仓库包含 **Spring Boot API**（[`screen-contract-api`](screen-contract-api)）、**微信小程序**（[`screen-contract-miniprogram`](screen-contract-miniprogram)），以及 **浏览器 Web 体验版**（[`screen-contract-web`](screen-contract-web)，不依赖微信开发者工具，用于联调与 dev-team 式走查）。

**dev-team 验证清单**（可打印/复制到对话黑板）：[`docs/dev-team-validation-checklist.md`](docs/dev-team-validation-checklist.md)

## 新手必看：微信开发者工具

**保姆级图文步骤**（从安装、导入、关域名校验到真机预览）：  
[docs/微信开发者工具保姆教程.md](docs/微信开发者工具保姆教程.md)

## 本地开发

### API

```bash
cd screen-contract-api
mvn spring-boot:run
```

- 服务：`http://127.0.0.1:8080`（与小程序 `app.js` 里 `baseUrl` 一致即可）

**微信登录（真实 openid）**：启动前设置环境变量（与小程序 AppID 一致）：

```powershell
$env:WECHAT_APPID="你的小程序AppId"
$env:WECHAT_SECRET="你的小程序AppSecret"
```

未设置时后端使用 **MOCK openid**（仅本地开发，每次 `wx.login` 的 `code` 不同则身份不同）。

### Web 体验版（推荐先用来验证码）

**必须在仓库根目录执行**（该目录下同时有 `screen-contract-web` 与 `screen-contract-api`），否则 `serve` 找不到静态文件目录，端口也不会正常提供页面：

```bash
cd <你的仓库根路径>
npx --yes serve ./screen-contract-web -l 5173
```

浏览器打开 `http://127.0.0.1:5173` 或 `http://localhost:5173` ，在页面顶部填 API 地址（默认与后端 `8080` 一致）。**勿用 `file://` 直接打开 `index.html`**，否则部分浏览器对 `fetch` 有限制。

**若出现 `ERR_CONNECTION_REFUSED`（错误 -102）**：表示本机 5173 没有服务在监听。依次快速检查：① 终端里 `serve` 是否仍在运行（关掉终端即会停）；② 是否在**根目录**执行的上述命令；③ 改试 `http://localhost:5173`；④ `netstat -an | findstr 5173`（Windows）看是否 `LISTENING`。

### 小程序

1. 用微信开发者工具打开 `screen-contract-miniprogram`。
2. 将 [`app.js`](screen-contract-miniprogram/app.js) 中 `baseUrl` 改为你的机器地址（**真机预览必须用电脑局域网 IP**，勿用 `127.0.0.1`）。
3. **详情 → 本地设置**：勾选「不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书」。

### 主要接口（节选）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/auth/wechat-login | body `{ "code" }`，已绑定返回 `bound:true` + JWT |
| POST | /api/families | body 含 `parentNickname`、`jsCode` |
| POST | /api/families/join | body 含 `joinCode`、`childNickname`、`jsCode` |
| GET | /api/families/{id}/history/daily?days=30 | 按日汇总用量（东八区） |
| GET | /api/families/{id}/history/contract?limit=50 | 契约变更记录 |

完整流程见上文保姆教程与 `screen-contract-api` 源码。

## 文档与契约

- 需求摘要：[REQUIREMENTS.md](REQUIREMENTS.md)
- 架构说明：[docs/architecture.md](docs/architecture.md)
- OpenAPI：[api-spec.yaml](api-spec.yaml)

## 容器部署与回滚

```bash
docker compose up --build -d
```

- **访问地址**：`http://localhost:8080`。
- **回滚**：保留上一版镜像 tag 或 `docker compose down` 后切回旧镜像重新 `up`；数据为内存 H2，重启即清空（生产请换持久化库）。

## 测试（Maven 与 IDEA 对齐）

IDEA 中请保持：**Maven home path = Bundled (Maven 3)**、**User settings file** / **Local repository** 使用默认 `~/.m2`（与截图一致），并勾选 **Use settings from .mvn/maven.config**。

命令行在本机验证（脚本会依次查找：**PATH** → **`%USERPROFILE%\.m2\wrapper\dists`**（Maven Wrapper 缓存的 `apache-maven-*\bin\mvn.cmd`）→ **JetBrains 安装目录**；也可设置 **`MVN_CMD`** 指向任意 `mvn.cmd`，例如 Wrapper 解压目录下的  
`C:\Users\<你>\.m2\wrapper\dists\apache-maven-3.9.5-bin\<随机串>\apache-maven-3.9.5\bin\mvn.cmd`）：

```powershell
cd D:\zr-learn\dev-team
powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1
```

或手动：

```bash
cd screen-contract-api
mvn test
```

模块 [`screen-contract-api/.mvn/maven.config`](screen-contract-api/.mvn/maven.config) 已加入 `--batch-mode`，与「使用项目内 Maven 配置」一致。

## 产品验收清单

见 [docs/PRODUCT_CHECKLIST.md](docs/PRODUCT_CHECKLIST.md)。
