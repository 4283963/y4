# 自行车车桩管理系统

路边公共自行车车桩的管理工具，由三个模块构成：

```
bike-hardware/   Python 模拟端  —— 模拟车桩硬件，定时上报电量和锁状态
bike-manager/    Spring Boot 后端  —— 接收状态，存入 MySQL，提供 REST API
bike-app/        React 前端  —— 维修工监控页面，异常高亮显示
```

---

## 架构

```
┌─────────────┐   HTTP POST    ┌──────────────────┐   JDBC    ┌──────────┐
│ bike-hardware│ ─────────────▶ │  bike-manager    │ ────────▶ │  MySQL   │
│  (Python)    │   /report      │  (Spring Boot)   │           │          │
└─────────────┘                 └────────┬─────────┘           └──────────┘
                                         │
                                    REST API
                                         │
                                         ▼
                                 ┌──────────────┐
                                 │  bike-app    │
                                 │  (React)     │
                                 └──────────────┘
```

---

## 快速启动

### 前置条件

- **Java 17+**
- **Maven 3.8+**
- **Python 3.8+**
- **Node.js 18+**
- **MySQL 8.0+**

---

### 1. 初始化 MySQL 数据库

```bash
mysql -u root -p < bike-manager/schema.sql
```

> 默认连接配置在 `bike-manager/src/main/resources/application.properties`，如密码不是 `root` 请修改。

---

### 2. 启动 Spring Boot 后端

```bash
cd bike-manager
mvn spring-boot:run
```

后端运行在 `http://localhost:8080`。

API 接口：

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/docks` | 获取所有车桩状态 |
| GET | `/api/docks/{dockId}` | 获取单个车桩 |
| POST | `/api/docks/report` | 硬件上报状态（内部用） |
| GET | `/api/docks/abnormal` | 获取异常车桩列表 |

---

### 3. 启动 Python 硬件模拟端

```bash
cd bike-hardware
pip install -r requirements.txt
python main.py
```

模拟端会每 10 秒向 `http://localhost:8080/api/docks/report` 上报所有车桩状态。
可在 `main.py` 顶部修改配置：
- `BACKEND_URL` — 后端地址
- `REPORT_INTERVAL` — 上报间隔秒数
- `DOCK_COUNT` — 模拟车桩数量
- `LOW_BATTERY_THRESHOLD` — 低电量阈值
- `STUCK_LOCK_PROBABILITY` — 每次更新时车锁卡住概率

---

### 4. 启动 React 前端

```bash
cd bike-app
npm install
npm run dev
```

打开 `http://localhost:3000` 即可看到维修工监控页面。

页面特点：
- 每 5 秒自动刷新车桩状态
- 顶部统计卡片显示车桩总数、异常数量、低电量、车锁卡住数
- 每个车桩卡片显示电量进度条和车锁状态
- **电量 < 20% 或车锁卡住时，卡片变红并脉冲闪烁**
- 低电量时电量显示红色，中等电量显示橙色，正常显示绿色

---

## 异常规则

- **低电量**：`battery < 20%` → 卡片标记"电量不足"
- **车锁卡住**：`stuck == true` → 卡片标记"车锁故障"
- 任一条件满足时，整个卡片高亮为红色并闪烁

---

## 项目结构

```
y4/
├── bike-hardware/
│   ├── main.py              # 模拟端主程序
│   └── requirements.txt
├── bike-manager/
│   ├── pom.xml
│   ├── schema.sql           # MySQL 初始化脚本
│   └── src/main/
│       ├── java/com/example/bikemanager/
│       │   ├── BikeManagerApplication.java
│       │   ├── config/CorsConfig.java
│       │   ├── controller/DockController.java
│       │   ├── dto/ReportRequest.java
│       │   ├── entity/Dock.java
│       │   ├── repository/DockRepository.java
│       │   └── service/DockService.java
│       └── resources/application.properties
└── bike-app/
    ├── index.html
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── App.jsx
        ├── DockCard.jsx
        ├── main.jsx
        └── styles.css
```
