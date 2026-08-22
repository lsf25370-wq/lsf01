# Smart Doc QA - Backend Service

## 项目介绍

智能文档问答系统后端服务，基于 Spring Boot 3.2.x 构建。

## 技术栈

- Java 17
- Spring Boot 3.2.x
- Spring Security + JWT
- Spring Data JPA
- H2 Database (开发环境)
- Redis (缓存)

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.8+
- Redis (可选，用于缓存)

### 运行项目

```bash
cd backend
mvn clean spring-boot:run
```

### 打包项目

```bash
cd backend
mvn clean package
java -jar target/smart-doc-qa-1.0.0.jar
```

## API 接口

### 认证接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/auth/register | 用户注册 |
| POST | /api/auth/login | 用户登录 |

### 用户接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/users/me | 获取当前用户 |
| GET | /api/users | 获取所有用户 |
| GET | /api/users/{id} | 获取用户详情 |
| PUT | /api/users/{id} | 更新用户信息 |
| DELETE | /api/users/{id} | 删除用户 |

### 文档接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/documents/upload | 上传文档 |
| GET | /api/documents | 获取当前用户文档 |
| GET | /api/documents/all | 获取所有文档 |
| GET | /api/documents/{id} | 获取文档详情 |
| PUT | /api/documents/{id} | 更新文档描述 |
| DELETE | /api/documents/{id} | 删除文档 |

### 问答接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/qa/ask | 提问 |

## 配置说明

配置文件位于 `src/main/resources/application.yml`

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
