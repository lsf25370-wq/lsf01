# Smart Doc QA - AI Service

## 项目介绍

智能文档问答系统AI服务，基于 FastAPI + LangChain + Milvus 构建。

## 技术栈

- Python 3.10+
- FastAPI 0.100+
- LangChain 0.1.0
- Sentence-BERT (all-MiniLM-L6-v2)
- Milvus 2.3+
- PyPDF2, python-docx

## 快速开始

### 环境要求

- Python 3.10+
- Milvus 2.3+ (向量数据库)
- Redis (缓存)

### 安装依赖

```bash
cd ai-service
pip install -r requirements.txt
```

### 运行项目

```bash
cd ai-service
python app.py
```

或使用 uvicorn：

```bash
uvicorn app:app --host 0.0.0.0 --port 8000 --reload
```

### 环境变量

```bash
export OPENAI_API_KEY=your-api-key
```

## API 接口

### 文档处理

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/ai/process-document | 处理上传的文档 |
| DELETE | /api/ai/delete-document/{document_id} | 删除文档向量 |

### 问答接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/ai/query | 提问 |

### 健康检查

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/ai/health | 健康检查 |

## 配置说明

Milvus 默认连接地址: `localhost:19530`

Redis 默认连接地址: `localhost:6379`
