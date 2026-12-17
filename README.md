# sky-take-out · CI/CD 自动化发布流水线

> 在《苍穹外卖》后端工程（Spring Boot 2.7.3 + MyBatis + MySQL，多模块 Maven）之上，补齐了一套完整的 **CI/CD + GitOps** 流程：
> **PR 门禁 → 构建镜像 → 推送 GHCR → 自动更新部署清单 → Argo CD 同步集群 → 一键回滚**。

仓库：https://github.com/rickycloud-hub/sky-take-out

## 技术栈

| 层 | 选型 |
|---|---|
| 应用 | Java 8 · Spring Boot 2.7.3 · MyBatis · Maven（sky-common / sky-pojo / sky-server） |
| 数据库 | MySQL 8.0（宿主机 Docker，`192.168.0.81:3306`，库 `sky_take_out`） |
| CI/CD | GitHub Actions（`.github/workflows/ci.yml`、`release.yml`） |
| 镜像仓库 | GHCR · `ghcr.io/rickycloud-hub/sky-take-out` |
| 集群 | Kubernetes（kind，节点镜像 `v1.37.0`，集群名 `gitops-local`） |
| GitOps | Argo CD `v3.6.7`（运行在集群 `argocd` 命名空间） |
| 清单管理 | Kustomize（`k8s/base` + `k8s/overlays/prod`） |

## 架构图

```mermaid
flowchart LR
    dev["开发者 git push"] --> repo["GitHub 仓库<br/>sky-take-out"]

    repo -- "pull_request" --> ci["CI 工作流<br/>mvn verify + docker build"]
    repo -- "push main" --> rel["Release 工作流"]

    rel --> build["1. build<br/>mvn package → jar"]
    build --> docker["2. docker<br/>buildx 双架构 → 推 GHCR"]
    docker --> ghcr[("GHCR 镜像仓库<br/>sky-take-out:sha-xxxxxxx")]
    docker --> deploy["3. deploy<br/>改 kustomization newTag → commit [skip ci]"]
    deploy --> repo

    repo -- "Argo CD 轮询（≤3 分钟）" --> argo["Argo CD（kind 集群内）<br/>Application: sky-take-out"]
    argo -- "自动 Sync" --> k8s["Kubernetes（kind）<br/>Deployment sky-take-out + Service"]
    k8s -- "拉取镜像" --> ghcr
    k8s -- "JDBC 3306" --> mysql[("MySQL 8<br/>192.168.0.81:3306")]

    browser["浏览器 http://localhost"] --> nginx["本机 nginx-sky :80<br/>静态页 + /api /user /ws"]
    nginx -. "host.docker.internal:9080" .-> pf["kubectl port-forward<br/>svc/sky-take-out 9080:80"]
    pf -. "K8s API 隧道" .-> k8s
```

### 一次发布的完整链路

1. `git push` 到 `main`（或 PR 合并进 main）
2. **Release** 工作流三棒接力：
   - `build`：`mvn package` 打出可执行 jar
   - `docker`：docker buildx 构建 `linux/amd64 + linux/arm64` 双架构镜像，推送 GHCR，tag = `sha-<提交前 7 位>`
   - `deploy`：用 sed 把 `k8s/overlays/prod/kustomization.yaml` 的 `newTag` 改成新 sha，用 `github-actions[bot]` 身份提交（`[skip ci]` 防止再次触发流水线）
3. **Argo CD** 发现清单变了（默认 ≤3 分钟轮询，界面点 Refresh 可立即比对）→ 自动 `Sync` → K8s 滚动更新 Pod
4. **回滚** = 对清单提交做 `git revert`（message 带 `[skip ci]`）→ Argo CD 把 `newTag` 同步回旧镜像（镜像不可变，旧 tag 永远指向旧版本）

## 两个工作流

| 工作流 | 文件 | 触发 | 作用 |
|---|---|---|---|
| **CI** | `.github/workflows/ci.yml` | `pull_request`（目标 main）/ 手动 | 门禁：`mvn verify` + `docker build` 验证（不推送） |
| **Release** | `.github/workflows/release.yml` | `push` main / 手动 | 发布：build → docker（推 GHCR）→ deploy（改清单） |

> 每次 push 到 main 会产生 **两个提交**：你的代码提交 + 机器人 `chore(deploy): bump image to sha-xxx [skip ci]`。

## 目录结构

```
.
├── .github/workflows/
│   ├── ci.yml                  # PR 门禁
│   └── release.yml             # 发布：build → docker → deploy
├── argocd/
│   └── application.yaml        # Argo CD Application（盯 main 的 k8s/overlays/prod）
├── k8s/
│   ├── base/                   # Deployment、Service、kustomization（公共）
│   └── overlays/prod/          # prod overlay：newTag = 当前镜像版本
├── Dockerfile                  # eclipse-temurin:8-jre + jar，非 root 运行
├── sky-common / sky-pojo / sky-server   # 应用多模块
└── pom.xml
```

## 回滚演练（GitOps 方式）

```bash
# 1. 找到要回滚的「改 newTag」提交（chore(deploy): bump image to sha-xxxxxxx）
git log --oneline -10

# 2. 反做它（或在它之后的所有提交），message 带 [skip ci]，不触发重新构建
git revert --no-commit <bump提交sha>
git commit -m "revert(deploy): rollback image [skip ci]"
git push

# 3. 等 Argo CD 同步（≤3 分钟或界面点 Refresh）后确认
kubectl get deployment sky-take-out -o jsonpath='{.spec.template.spec.containers[0].image}'; echo
kubectl get pods
```

> 回滚后想回到新版，只需再 `git revert` 这次回滚提交。

## 本地开发环境

### 首次：创建集群 & 安装 Argo CD（kind）

```bash
kind create cluster --name gitops-local

kubectl create namespace argocd
# 国内直连 raw.githubusercontent 可能超时，可改用镜像下载后 apply：
#   curl -L -o /tmp/argocd-install.yaml https://gh-proxy.com/https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
#   kubectl apply -n argocd -f /tmp/argocd-install.yaml
# 若报 CRD "metadata.annotations: Too long"：
kubectl apply --server-side --force-conflicts -n argocd -f /tmp/argocd-install.yaml

# 取 admin 初始密码
kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath="{.data.password}" | base64 -d; echo

# 生效 Application（之后由 Argo CD 自动同步）
kubectl apply -f argocd/application.yaml
```

### 日常：端口转发（`pf` 函数，定义在 `~/.zshrc`）

```bash
pf    # 同时起 9080（后端）与 8090（Argo CD），断线 1 秒自动重连；Ctrl+C 结束
```

等价的手动命令：

```bash
kubectl port-forward svc/sky-take-out 9080:80            # 后端 API
kubectl port-forward svc/argocd-server -n argocd 8090:443  # Argo CD 界面
```

- 前端页面：`http://localhost`（本机 `nginx-sky` 容器 :80，静态页 + `/api` `/user` `/ws` 转发到 `host.docker.internal:9080`）
- 后端直连：`http://localhost:9080`（接口文档 `/doc.html`）
- Argo CD：`https://localhost:8090`（admin / 初始密码）
- 数据库连接配置在 `sky-server/src/main/resources/application-dev.yml`，`sky.datasource.host: 192.168.0.81`（Pod 里 `localhost` 是 Pod 自己，必须用宿主机可达 IP）

> `kubectl port-forward` 绑的是具体 Pod 的隧道，发版后 Pod 更换会断开；所以用 `pf` 循环自动重连。

## 踩过的坑

| 问题 | 原因 / 解法 |
|---|---|
| Argo CD 安装 `applicationsets` CRD 报 `metadata.annotations: Too long` | 客户端 apply 把配置塞进 annotation 超 256KB → 用 `kubectl apply --server-side --force-conflicts` |
| deploy job 的 kustomize 安装失败 `rate-limiter failed` | 安装脚本匿名调 GitHub API 被限流 → 改用 `sed` 改 `newTag`，再用 runner 自带 `kubectl kustomize` 校验 |
| Pod 内连不上 MySQL（Connection refused） | `application-dev.yml` 写 `localhost` 在 Pod 里指向 Pod 自己 → 改成宿主机 IP |
| kind 节点是 arm64、GitHub runner 是 amd64 | buildx 构建 `linux/amd64,linux/arm64` 双架构镜像 |
| 两次 apply 后出现两套 Argo CD | 有一条命令漏了 `-n argocd` 装进了 default 命名空间 → 按 label 删除 default 里 `app.kubernetes.io/part-of=argocd` 的资源 |

## 常用命令

```bash
kubectl get pods                                      # 应用 Pod
kubectl get pods -n argocd                            # Argo CD 组件
kubectl -n argocd get applications                    # 同步/健康状态
kubectl logs -l app=sky-take-out --tail=50            # 应用日志
kubectl get deployment sky-take-out -o jsonpath='{.spec.template.spec.containers[0].image}'; echo
kubectl describe pod -l app=sky-take-out              # 排错事件
```

## Roadmap（后续）

- [ ] 入口升级：kind 重建带 80 端口映射 + Ingress 控制器（Traefik / Gateway API），`http://localhost` 直连，彻底告别 `port-forward`
- [ ] 前端 nginx 也搬进集群（作为 `sky-web` Deployment + Service），`nginx-sky` 容器退役
- [ ] PR 门禁演练（分支 → PR → CI → Merge → Release）
- [ ] 安全加固：Trivy 镜像扫描、Dependabot、Action SHA 固定版本
- [ ] 上云部署（腾讯云 Lighthouse）
