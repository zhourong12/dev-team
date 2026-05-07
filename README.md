# dev-team

这是一个给**家庭**用的「**屏幕时间契约**」小项目：家长定好每天能玩多久，孩子用手机上的计时来记录，家长能看到今天用了多少、有没有超约定。

---

## 白话：仓库里有什么？

| 文件夹 | 一句话说明 |
|--------|------------|
| [`screen-contract-api`](screen-contract-api) | 后端服务（Java + Spring Boot），提供登录、家庭、计时、汇总等接口。 |
| [`screen-contract-miniprogram`](screen-contract-miniprogram) | 微信小程序，给家长和孩子真正在手机上用。 |
| [`screen-contract-web`](screen-contract-web) | 网页版，方便在浏览器里先试一下流程，不强制装微信开发者工具。 |

更细的流程、接口表、验收清单见文末「想深入再看」。

---

## 白话：我最快怎么跑起来？

1. **起后端**  
   进 `screen-contract-api`，执行 `mvn spring-boot:run`，默认地址一般是 `http://127.0.0.1:8080`。

2. **起网页版（可选，好联调）**  
   在**仓库根目录**执行：  
   `npx --yes serve ./screen-contract-web -l 5173`  
   浏览器打开 `http://localhost:5173`，页面上填的 API 地址要和后端一致（例如 `http://127.0.0.1:8080`）。  
   **不要**用双击 `index.html` 用 `file://` 打开，容易请求失败。

3. **小程序（真机或模拟器）**  
   用微信开发者工具打开 `screen-contract-miniprogram`，把 `app.js` 里的 `baseUrl` 改成你电脑的地址（真机要用局域网 IP，不能写 `127.0.0.1`）。开发阶段可在工具里关掉域名校验，详见下面教程链接。

微信登录要配 `AppId` / `AppSecret` 环境变量；不配的话后端会用 MOCK，只适合本地随便试试。

---

## 想深入再看（原文档）

- 微信开发者工具从安装到导入：**[docs/微信开发者工具保姆教程.md](docs/微信开发者工具保姆教程.md)**
- dev-team 式验证清单：**[docs/dev-team-validation-checklist.md](docs/dev-team-validation-checklist.md)**
- 需求摘要：**[REQUIREMENTS.md](REQUIREMENTS.md)**  
- 架构：**[docs/architecture.md](docs/architecture.md)**  
- 接口契约：**[api-spec.yaml](api-spec.yaml)**  
- 用 Docker 起后端：**根目录 `docker-compose.yml`**  
- Maven 测试脚本：**[scripts/verify.ps1](scripts/verify.ps1)**（或进 `screen-contract-api` 执行 `mvn test`）

---

## 克隆后推到自己的 GitHub（示例）

```bash
git init
git add .
git commit -m "first commit"
git branch -M main
git remote add origin git@github.com:你的用户名/仓库名.git
git push -u origin main
```

本仓库已配置远端时，直接 `git push` 即可。
