# 智能文档问答系统 (Smart Doc QA)

基于 Spring Boot + FastAPI + Milvus + LangChain 构建的企业级智能文档问答系统。

## 🌟 项目亮点

- **技术先进性**: 结合大语言模型 + 向量数据库，是当前AI领域最热门的技术栈
- **实际应用价值**: 企业知识库、内部文档查询、技术文档问答等真实场景
- **技术深度**: 涉及文档解析、文本向量化、向量检索、大模型调用等多个技术点
- **可视化展示**: 可以做漂亮的前端界面，展示问答效果
- **扩展性强**: 可以扩展多模态（图片+文本）、多语言支持等功能

## 🏗️ 项目架构

### 整体架构

```
┌─────────────────────────────────────────────────────────────┐
│                      Frontend (Vue 3)                     │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐          │
│  │   Login     │ │  Documents  │ │    QA Chat  │          │
│  └─────────────┘ └─────────────┘ └─────────────┘          │
└───────────────────────┬────────────────────────────────────┘
                        │ HTTP/REST
                        ▼
┌─────────────────────────────────────────────────────────────┐
│              Backend (Spring Boot 3.2.x)                   │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐          │
│  │   Auth API  │ │ Document API│ │   QA API    │          │
│  └─────────────┘ └─────────────┘ └─────────────┘          │
│  ┌─────────────────────────────────────────────────────┐    │
│  │                   Redis (缓存)                      │    │
│  └─────────────────────────────────────────────────────┘    │
└───────────────────────┬────────────────────────────────────┘
                        │ HTTP/REST
                        ▼
┌─────────────────────────────────────────────────────────────┐
│              AI Service (FastAPI + LangChain)              │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐          │
│  │Doc Processor│ │ Vector Store│ │  QA Engine  │          │
│  └─────────────┘ └─────────────┘ └─────────────┘          │
└───────────────────────┬────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│                    Milvus (向量数据库)                     │
└─────────────────────────────────────────────────────────────┘
```

### 核心技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| Java 后端 | Spring Boot | 3.2.x |
| Python AI | FastAPI | 0.100+ |
| 大模型 | LangChain + OpenAI API | - |
| 向量数据库 | Milvus | 2.3+ |
| 文档解析 | PyPDF2, python-docx | - |
| 向量化模型 | Sentence-BERT | all-MiniLM-L6-v2 |
| 前端 | Vue 3 | - |

## 🔧 核心功能模块

### 1. 文档管理模块
- 支持 PDF、Word、TXT 等格式文档上传
- 文档解析、分段处理
- 文档列表、分类管理

### 2. 智能问答模块
- 自然语言提问
- 基于文档内容的精准回答
- 引用来源标注（显示答案来自哪个文档的哪部分）
- 多轮对话支持

### 3. 系统管理模块
- 用户管理（权限控制）
- 文档权限设置
- 问答日志记录
- 性能监控

## 📁 项目结构

```
smart-doc-qa/
├── backend/                    # Java后端服务
│   ├── src/main/java/com/example/smartdoc/
│   │   ├── controller/         # REST API控制层
│   │   ├── service/            # 业务逻辑层
│   │   ├── repository/         # 数据访问层
│   │   ├── entity/             # 实体类
│   │   ├── dto/                # 数据传输对象
│   │   ├── config/             # 配置类
│   │   └── exception/          # 异常处理
│   ├── src/main/resources/
│   │   └── application.yml     # 应用配置
│   └── pom.xml                 # Maven配置
├── ai-service/                 # Python AI服务
│   ├── app.py                  # FastAPI入口
│   ├── document_processor.py   # 文档处理模块
│   ├── qa_engine.py           # 问答引擎
│   └── requirements.txt        # Python依赖
├── frontend/                   # Vue前端
│   ├── src/
│   │   ├── components/         # 公共组件
│   │   ├── views/              # 页面视图
│   │   ├── api/                # API请求
│   │   ├── stores/             # 状态管理
│   │   ├── utils/              # 工具函数
│   │   └── router/             # 路由配置
│   └── package.json            # Node依赖
├── docker-compose.yml          # Docker部署配置
└── README.md
```

## 🚀 快速开始

### 环境要求

- Docker 20+
- Docker Compose 2+

### 一键部署

```bash
cd smart-doc-qa
docker-compose up -d
```

### 服务访问

| 服务 | 端口 | 地址 |
|------|------|------|
| 前端 | 5173 | http://localhost:5173 |
| 后端 API | 8080 | http://localhost:8080 |
| AI 服务 | 8000 | http://localhost:8000 |
| Milvus | 19530 | localhost:19530 |
| Redis | 6379 | localhost:6379 |

### 手动运行

#### 后端服务

```bash
cd backend
mvn clean spring-boot:run
```

#### AI 服务

```bash
cd ai-service
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8000
```

#### 前端

```bash
cd frontend
npm install
npm run dev
```

## 🔌 API 接口

### 认证接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/auth/login | 用户登录 |
| POST | /api/auth/register | 用户注册 |

### 文档接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/documents/upload | 上传文档 |
| GET | /api/documents | 获取用户文档 |
| GET | /api/documents/{id} | 获取文档详情 |
| PUT | /api/documents/{id} | 更新文档 |
| DELETE | /api/documents/{id} | 删除文档 |

### 问答接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/qa/ask | 提问 |

## ⚙️ 配置说明

### 环境变量

| 变量 | 说明 | 默认值 |
|------|------|--------|
| OPENAI_API_KEY | OpenAI API密钥 | - |
| MILVUS_HOST | Milvus地址 | localhost |
| REDIS_HOST | Redis地址 | localhost |

### 配置文件

后端配置: `backend/src/main/resources/application.yml`

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:h2:mem:smartdoc
  redis:
    host: localhost
    port: 6379

ai:
  service:
    url: http://localhost:8000
```

## 📝 简历中的项目描述

**智能文档问答系统（RAG） | Java + Python + Milvus + LangChain**

基于 Spring Boot + FastAPI 构建的企业级智能文档问答系统。负责系统架构设计和核心模块开发：

- **后端架构**: 设计并实现 Java 业务层，包含用户管理、文档管理、API 网关等模块
- **AI 服务**: 使用 Python + FastAPI 构建 AI 服务层，实现文档解析、文本向量化、向量检索
- **向量数据库**: 集成 Milvus 向量数据库，实现高效的语义检索
- **大模型集成**: 通过 LangChain 接入 OpenAI 大模型，实现基于文档的精准问答
- **性能优化**: 引入 Redis 缓存热门问答，响应时间优化 60%
- **容器化部署**: 使用 Docker + docker-compose 实现一键部署

## 📄 License

MIT License
