# vue-chat

基于 Vue、Spring Boot 和 WebSocket 的多人聊天室，支持群聊、附件和个人资料。

## 本地开发

前端默认访问 `http://127.0.0.1:17431`，后端默认监听 `127.0.0.1:17432`。可用 `CHATROOM_FRONTEND_PORT` 修改前端端口。修改后端端口时，在两个启动环境中都设置相同的 `CHATROOM_BACKEND_PORT`。如果后端不在本机，直接设置前端代理的 `CHATROOM_BACKEND_URL`。

给后端配置聊天室专用的 MySQL 数据库和 MinIO 存储桶。下面的变量只需设置在启动聊天室的进程中。

| 变量 | 默认值 |
| --- | --- |
| `CHATROOM_DB_URL` | `jdbc:mysql://127.0.0.1:3306/chatroom?serverTimezone=UTC` |
| `CHATROOM_DB_USER` | `chatroom` |
| `CHATROOM_DB_PASSWORD` | 按数据库账号设置 |
| `CHATROOM_MINIO_URL` | `http://127.0.0.1:9005` |
| `CHATROOM_MINIO_BUCKET` | `chatfile` |
| `CHATROOM_MINIO_ACCESS_KEY`、`CHATROOM_MINIO_SECRET_KEY` | 按存储账号设置 |

后端使用 JDK 17 或更高版本，在 `chat_spring` 运行 `sh ./mvnw spring-boot:run`（已安装 Maven 时也可用 `mvn spring-boot:run`）。在空的开发库中，可用 `SPRING_JPA_HIBERNATE_DDL_AUTO=update` 初始化表。

已有聊天室数据库如果把 `filedata.file_path` 限制为 255 字符，请在该库执行 `ALTER TABLE filedata MODIFY file_path VARCHAR(4096) NOT NULL;`，让附件的签名链接能完整保存。

已有库还需为 `user` 表增加 `password_hashed` 字段，执行 ``ALTER TABLE `user` ADD COLUMN password_hashed BOOLEAN NOT NULL DEFAULT FALSE;``。旧账号首次成功登录后自动升级密码存储。使用 Hibernate 的 `update` 模式时会自动添加该列。

前端在 `chat_vue` 运行 `npm ci` 和 `npm run serve`。如需调整监听地址，可分别设置 `CHATROOM_FRONTEND_HOST` 和 `CHATROOM_BACKEND_HOST`。

## 部署

当前演示站点的服务器路径、启停和更新步骤见[服务器部署记录](docs/服务器部署记录.md)。

用 `npm run build` 生成前端的 `dist`。静态站点将前端路由回退到 `index.html`，把同源 `/api/` 请求转发给后端并去掉 `/api` 前缀。实时消息使用 `/api/chat/`，代理需支持 WebSocket 升级。MinIO 返回的附件和头像链接需要能从浏览器直接访问。

部署时使用 HTTPS。反向代理保留浏览器请求的 `Host`，并设置 `X-Forwarded-Proto` 为原请求协议。可配置至少 32 字节的 `CHATROOM_JWT_SECRET`，使服务重启后原登录会话继续有效。本地开发留空时每次启动会生成随机密钥。

## 数据库设计

核心关系：**用户**通过 `user_rooms` 加入**聊天室**，在房间内发送**消息**（可选关联**文件**附件），房间内的共享文件通过 `roomfiles` 关联。

```mermaid
erDiagram
    user {
        bigint uid PK
        varchar uname
        varchar password
        boolean password_hashed
        varchar avatar_url
        text signature
        varchar sex
        int age
    }

    user_rooms {
        bigint uid PK,FK
        int room_id PK,FK
        tinyint is_active
    }

    rooms {
        int room_id PK
        varchar room_name
        bigint created_by FK
    }

    message {
        int message_id PK
        int room_id FK
        bigint uid FK
        int file_id FK "可为空"
        varchar message
        varchar message_type
        varchar status
    }

    filedata {
        int file_id PK
        bigint uid FK
        varchar file_name
        varchar file_path
        varchar file_type
        tinyint is_avatar
        varchar status
    }

    roomfiles {
        int room_id PK,FK
        int file_id PK,FK
    }

    user ||--o{ rooms : "创建"
    user ||--o{ user_rooms : "成员"
    rooms ||--o{ user_rooms : "包含"
    user ||--o{ message : "发送"
    rooms ||--o{ message : "消息"
    user ||--o{ filedata : "上传"
    filedata |o--o{ message : "附件"
    rooms ||--o{ roomfiles : "文件"
    filedata ||--o{ roomfiles : "属于"
```
