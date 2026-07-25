# 茶眼智巡

面向老龙窝村示范茶园的无人机巡查与数字档案 MVP。前端采用 Vue 3 + Vite，后端采用 Spring Boot。

## 本地运行

```bash
cd backend && mvn spring-boot:run
cd frontend && npm install && npm run dev
```

浏览器访问 `http://localhost:5173`。前端无法连接后端时会自动使用内置演示数据。

## 已实现

- 数据工作台与飞行态势
- 茶园地块地图与异常点
- 巡查任务创建、状态和进度
- 影像中心示意与批量上传入口
- 异常筛选、证据查看、人工复核
- 巡查分析报告预览
- Spring Boot 工作台、任务、异常复核 REST API
