# 服务器监控面板（前后端分离）

一个用于查看服务器 **文件目录树 / 已启动进程 / 端口监听 / CPU·内存·负载** 的可视化网页。

- 后端：Java 17 + Spring Boot 3 + OSHI（跨平台系统信息库），提供 REST API
- 前端：原生 HTML/CSS/JS + ECharts，静态页面即可运行（任意静态服务器均可托管）

## 目录结构

```
backend/    Spring Boot 后端 (Maven)
frontend/   前端静态页面 (index.html / style.css / app.js)
```

## 后端 API

| 接口 | 说明 |
|---|---|
| `GET /api/system/overview` | CPU/内存/负载/运行时间/进程线程数 |
| `GET /api/processes?limit=100&sortBy=cpu\|memory` | 进程列表 |
| `GET /api/ports?listeningOnly=true` | 端口与网络连接（含占用进程） |
| `GET /api/fs/roots` | 磁盘根目录列表 |
| `GET /api/fs/list?path=/var/log` | 懒加载某目录的子项 |
| `GET /api/fs/tree?path=/etc&depth=2` | 一次获取多层目录树 |
| `GET /api/fs/stat?path=/etc/hosts` | 文件属性 |

安全配置见 `backend/src/main/resources/application.yml`：
- `monitor.allowed-roots`：允许浏览的目录白名单（逗号分隔，留空不限制，生产环境建议设置）
- `monitor.max-tree-nodes`：目录树节点上限

## 启动方式

### 1. 启动后端（默认 8080 端口）
```bash
cd backend
mvn spring-boot:run
# 或打包运行: mvn package && java -jar target/server-monitor-1.0.0.jar
```

### 2. 启动前端（任选其一）
```bash
cd frontend
python3 -m http.server 3000        # 方式A: python
# 方式B: npx serve .
# 方式C: 用 nginx 等托管 frontend 目录
```

浏览器打开 `http://localhost:3000`，页面顶部可修改后端地址并点击「连接」。
已开启 CORS，前后端可部署在不同域名/服务器上。

## 功能说明

- 概览卡片：CPU/内存实时数字 + 迷你趋势图（保留最近60个采样点）
- 📁 文件目录树：点击文件夹懒加载展开，支持直接输入路径跳转
- 🔌 监听端口表：协议/地址/端口/状态/PID/进程名，可搜索、可切换仅 LISTEN
- ⚙️ 进程表：PID/用户/CPU%/内存/状态/命令行，可搜索；TOP10 柱状图可切换按 CPU/内存排序
- 默认每 5 秒自动刷新，可关闭
