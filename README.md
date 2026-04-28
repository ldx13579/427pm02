# 空气质量分析系统 (Air Quality Analysis System)

一个基于 Spring Boot + Vue 3 + ECharts 的空气质量分析系统，提供 AQI 计算、动态可视化驾驶舱、数据查询与分析功能。

## 功能特性

### 1. 空气质量指数计算
- 参照国家/国际标准，支持 6 项主要污染物（PM2.5、PM10、SO2、NO2、CO、O3）的分指数（IAQI）计算
- 依据"最大分指数决定总指数"原则计算最终空气质量指数（AQI）
- 自动判定空气质量等级（优、良、轻度污染、中度污染、重度污染、严重污染）
- 提供对应的健康建议和等级颜色标识

### 2. 动态可视化驾驶舱
- **AQI 仪表盘**：直观展示当前空气质量指数和等级
- **污染物浓度趋势图**：支持 6 种污染物和 AQI 的历史趋势展示
- **地理位置分布热力图**：基于经纬度显示各监测点的空气质量分布
- **统计卡片**：展示监测站点数、平均 AQI、空气质量、首要污染物等关键指标

### 3. 数据查询与下钻功能
- 按城市、监测点、时间范围进行数据筛选查询
- 支持点击监测点查看详细数据（数据下钻）
- 热力图支持全国/城市范围切换
- 趋势图支持折线/柱状图两种展示方式

### 4. 完整的管理功能
- **历史数据查询**：支持多维度查询和数据导出
- **监测点管理**：支持监测点的增删改查
- **AQI 计算器**：提供独立的 AQI 计算工具，支持快速示例填充

## 技术栈

### 后端
- **框架**：Spring Boot 3.2.x
- **数据持久化**：Spring Data JPA
- **数据库**：MySQL 8.x
- **其他**：Lombok、Validation、Jackson

### 前端
- **框架**：Vue 3 + Composition API
- **构建工具**：Vite 5.x
- **UI 组件库**：Element Plus
- **图表库**：ECharts 5.x
- **HTTP 客户端**：Axios
- **工具库**：Day.js

## 项目结构

```
air-quality-analysis/
├── pom.xml                                # Maven 配置
├── src/
│   ├── main/
│   │   ├── java/com/aqi/
│   │   │   ├── AirQualityAnalysisApplication.java  # 主应用类
│   │   │   ├── config/                              # 配置类
│   │   │   │   ├── DataInitializer.java           # 数据初始化器
│   │   │   │   ├── GlobalExceptionHandler.java    # 全局异常处理
│   │   │   │   ├── PollutantLimits.java           # 污染物限值配置
│   │   │   │   └── WebConfig.java                 # Web 配置
│   │   │   ├── controller/                          # 控制器层
│   │   │   │   ├── AqiCalculationController.java  # AQI 计算 API
│   │   │   │   ├── MonitoringStationController.java # 监测点管理 API
│   │   │   │   └── RegionController.java          # 区域管理 API
│   │   │   ├── dto/                                 # 数据传输对象
│   │   │   ├── model/                               # 数据模型
│   │   │   ├── repository/                          # 数据访问层
│   │   │   └── service/                             # 业务逻辑层
│   │   ├── resources/
│   │   │   └── application.properties              # 应用配置
│   │   └── frontend/                                # 前端项目
│   │       ├── package.json
│   │       ├── vite.config.js
│   │       ├── index.html
│   │       └── src/
│   │           ├── main.js                         # 入口文件
│   │           ├── App.vue                         # 根组件
│   │           ├── api/                             # API 封装
│   │           ├── components/                      # 公共组件
│   │           │   ├── AqiGauge.vue               # AQI 仪表盘
│   │           │   ├── AqiHeatmap.vue             # 热力图
│   │           │   └── PollutantTrend.vue         # 趋势图
│   │           ├── router/                          # 路由配置
│   │           ├── utils/                           # 工具函数
│   │           └── views/                           # 页面视图
│   │               ├── Dashboard.vue               # 驾驶舱
│   │               ├── HistoryData.vue             # 历史数据
│   │               ├── Stations.vue                # 监测点管理
│   │               └── AqiCalculator.vue           # AQI 计算器
```

## 快速开始

### 环境要求
- JDK 17+
- Node.js 18+
- MySQL 8.x
- Maven 3.8+

### 后端配置

1. **创建数据库**
```sql
CREATE DATABASE air_quality DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. **修改数据库配置**

编辑 `src/main/resources/application.properties`：
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/air_quality?useSSL=false&serverTimezone=Asia/Shanghai
spring.datasource.username=root
spring.datasource.password=your_password
```

3. **启动后端服务**
```bash
mvn spring-boot:run
```

后端服务将在 `http://localhost:8080` 启动。

> 注意：首次启动时，`DataInitializer` 会自动初始化模拟数据（区域、监测点、7天历史数据）。

### 前端配置

1. **安装依赖**
```bash
cd src/main/frontend
npm install
```

2. **启动开发服务器**
```bash
npm run dev
```

前端开发服务器将在 `http://localhost:3000` 启动。

3. **构建生产版本**
```bash
npm run build
```

构建产物将输出到 `src/main/resources/static` 目录，Spring Boot 会自动提供这些静态资源。

### 访问应用

- 前端开发模式：`http://localhost:3000`
- 后端 API：`http://localhost:8080/api`
- 生产模式（前后端整合）：`http://localhost:8080`

## API 接口

### AQI 计算接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | `/api/aqi/calculate` | 基于污染物浓度计算 AQI |
| GET | `/api/aqi/calculate` | 通过 URL 参数计算 AQI |
| GET | `/api/aqi/station/{stationCode}` | 获取监测点最新空气质量数据 |
| GET | `/api/aqi/history` | 获取监测点历史数据 |
| GET | `/api/aqi/city/{cityCode}/history` | 获取城市历史数据 |
| GET | `/api/aqi/region/{regionCode}/history` | 获取区域历史数据 |

### 监测点管理接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | `/api/stations` | 获取所有监测点 |
| GET | `/api/stations/active` | 获取活跃监测点 |
| GET | `/api/stations/{code}` | 获取指定监测点 |
| GET | `/api/stations/city/{cityCode}` | 获取城市下的监测点 |
| POST | `/api/stations` | 创建监测点 |
| PUT | `/api/stations/{code}` | 更新监测点 |
| DELETE | `/api/stations/{code}` | 删除监测点 |

### 区域管理接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | `/api/regions` | 获取所有区域 |
| GET | `/api/regions/{code}` | 获取指定区域 |
| GET | `/api/regions/province/{province}` | 按省份查询 |
| GET | `/api/regions/city/{city}` | 按城市查询 |
| GET | `/api/regions/parent/{parentCode}` | 按父级查询 |
| POST | `/api/regions` | 创建区域 |
| PUT | `/api/regions/{code}` | 更新区域 |
| DELETE | `/api/regions/{code}` | 删除区域 |

## AQI 计算说明

### 空气质量分指数（IAQI）计算公式

```
IAQI = (IAQI_Hi - IAQI_Lo) / (BP_Hi - BP_Lo) × (C - BP_Lo) + IAQI_Lo
```

其中：
- `C` = 污染物浓度
- `BP_Hi` = 大于 C 的浓度限值
- `BP_Lo` = 小于或等于 C 的浓度限值
- `IAQI_Hi` = 对应于 BP_Hi 的 AQI 限值
- `IAQI_Lo` = 对应于 BP_Lo 的 AQI 限值

### 空气质量指数（AQI）确定原则

```
AQI = max(IAQI_PM2.5, IAQI_PM10, IAQI_SO2, IAQI_NO2, IAQI_CO, IAQI_O3)
```

取各污染物分指数中的最大值作为 AQI。

### 空气质量等级划分

| AQI 范围 | 等级 | 颜色 |
|---------|------|------|
| 0 - 50 | 优 | #00E400 |
| 51 - 100 | 良 | #FFFF00 |
| 101 - 150 | 轻度污染 | #FF7E00 |
| 151 - 200 | 中度污染 | #FF0000 |
| 201 - 300 | 重度污染 | #99004C |
| 301 - 500 | 严重污染 | #7E0023 |

### 首要污染物确定

- 当 AQI > 50 时，IAQI 最大的污染物为首要污染物
- 若 AQI ≤ 50，则无首要污染物

## 数据初始化

系统首次启动时会自动初始化以下模拟数据：

1. **区域数据**：中国及 8 个主要城市（北京、上海、广州、深圳、成都、武汉、南京、杭州）

2. **监测点数据**：25 个监测点分布在各城市

3. **历史数据**：每个监测点生成最近 7 天（168 小时）的空气质量数据，包括：
   - 6 项污染物浓度
   - 自动计算的 AQI
   - 首要污染物
   - 空气质量等级

## 开发说明

### 前后端分离开发

开发时可以分别启动前后端：
- 后端：`mvn spring-boot:run` (端口 8080)
- 前端：`npm run dev` (端口 3000，API 请求会自动代理到 8080)

### 单体部署

1. 构建前端：`npm run build`（输出到 `src/main/resources/static`）
2. 构建后端：`mvn clean package`
3. 运行 JAR：`java -jar target/air-quality-analysis-1.0.0.jar`

此时访问 `http://localhost:8080` 即可使用完整应用。

## 许可证

MIT License
