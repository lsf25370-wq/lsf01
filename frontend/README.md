# Smart Doc QA - Frontend

## 项目介绍

智能文档问答系统前端，基于 Vue 3 + Element Plus 构建。

## 技术栈

- Vue 3.4+
- Vue Router 4.3+
- Pinia 2.1+
- Element Plus 2.6+
- Vite 5.1+

## 快速开始

### 环境要求

- Node.js 18+
- npm 9+

### 安装依赖

```bash
cd frontend
npm install
```

### 运行项目

```bash
npm run dev
```

### 构建项目

```bash
npm run build
```

## 项目结构

```
src/
├── components/          # 公共组件
│   └── Layout.vue       # 布局组件
├── views/               # 页面视图
│   ├── Login.vue        # 登录页
│   ├── Register.vue     # 注册页
│   ├── Home.vue         # 首页
│   ├── Documents.vue    # 文档管理页
│   ├── QA.vue           # 智能问答页
│   └── Profile.vue      # 个人设置页
├── api/                 # API 请求
│   ├── auth.js          # 认证相关
│   ├── document.js      # 文档相关
│   ├── qa.js            # 问答相关
│   └── index.js         # 导出
├── stores/              # Pinia 状态管理
│   └── auth.js          # 认证状态
├── utils/               # 工具函数
│   └── request.js       # 请求封装
├── router/              # 路由配置
│   └── index.js         # 路由定义
├── App.vue              # 根组件
└── main.js              # 入口文件
```

## 路由配置

| 路径 | 名称 | 组件 | 认证要求 |
|------|------|------|----------|
| /login | Login | Login.vue | 否 |
| /register | Register | Register.vue | 否 |
| / | Home | Home.vue | 是 |
| /documents | Documents | Documents.vue | 是 |
| /qa | QA | QA.vue | 是 |
| /profile | Profile | Profile.vue | 是 |

## API 代理

前端开发环境下，API 请求会通过 Vite 代理到后端服务：

```javascript
proxy: {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true
  }
}
```
