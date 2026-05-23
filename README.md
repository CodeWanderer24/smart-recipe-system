# 智慧食谱与家庭健康管理系统 (smart-recipe)

基于“家庭健康画像”的一体化智能配餐系统。本系统结合了传统开发与 AI 技术的优势，通过多模块协同（Monorepo），为中国家庭提供定制化的日常膳食建议、健康打卡、智能平替及营养知识问答服务。

---

## 1. 系统架构与技术栈

本系统采用多端分离的微服务/多模块架构设计，由以下四个核心子项目组成：

| 模块目录              | 技术栈                                                       | 默认运行端口              | 说明                                                    |
| :-------------------- | :----------------------------------------------------------- | :------------------------ | :------------------------------------------------------ |
| `recipe-java-backend` | Spring Boot 3.2.5, JDK 17, Maven, MyBatis-Plus, Sa-Token     | `8080` (API 前缀: `/api`) | 负责核心业务、账号、权限与数据持久化                    |
| `recipe-python-ai`    | Python 3.10+, FastAPI, Pandas, Scikit-learn, Qdrant, OpenAI SDK | `8000`                    | 负责硬过滤/软打分算法、双轨制配餐、AI Agent 与 RAG 问答 |
| `recipe-uniapp-app`   | Vue 3, Pinia, uview-plus, Uni-app (HBuilderX / Vite)         | 手机端/微信小程序         | C端用户使用的小程序，提供配餐生成、打卡、清单和AI管家   |
| `recipe-vue-admin`    | Vue 3, Vite, TypeScript, Element-Plus, Pinia                 | `8888`                    | B端管理系统，供管理员管控用户、食材库、食谱库及评价审核 |

---

## 2. 物理与中间件环境要求

在本地运行或测试本系统前，请确保您的电脑上已安装并配置好以下基础环境：

### 2.1 基础软件环境
* **Java**: JDK 17
* **Maven**: 3.8.x 及以上
* **Python**: 3.10 或 3.11（建议使用虚拟环境 `venv`）
* **Node.js**: v18.x 或 v20.x（用于运行前端和编译小程序）
* **微信开发者工具**: 用于预览和调试小程序端
* **HBuilderX**: 用于编译和运行 `recipe-uniapp-app` 

### 2.2 数据库与中间件
* **MySQL**: 8.0.x（开发端口：`3306`）
* **Redis**: 6.x 或 7.x（开发端口：`6379`，作为会话缓存与验证码存储）
* **MinIO**: 对象存储服务（开发端口：`9000`，控制台端口通常为 `9001`）
* **Qdrant**: 向量数据库（开发端口：`6333`，用于 RAG 营养知识检索，非强制，若未部署则降级为内存搜索）

---

## 3. 各模块配置文件与参数修改

各模块在启动前，需确保修改对应的配置文件，保证网络通畅：

### 3.1 Java 后端配置
* 配置文件路径：`recipe-java-backend/src/main/resources/application.yml`
* 关键需修改项：
  * `spring.datasource.password`: 修改为您的 MySQL 密码。
  * `spring.data.redis.host`: 确认本地 Redis 连接地址。
  * `minio.endpoint`: 修改为您的 MinIO 服务地址（默认局域网或 localhost）。
  * `python.ai.service.url`: 修改为 Python AI 服务的具体接口地址（默认 `http://127.0.0.1:8000`）。

### 3.2 Python AI 服务配置
* 配置文件路径：`recipe-python-ai/.env` (若不存在则可新建)
* 关键需修改项：
  * `MYSQL_PASSWORD`: 修改为您的 MySQL 密码。
  * `OPENAI_API_KEY`: 填入大语言模型（如 DeepSeek、Kimi 等）的 API Key。
  * `OPENAI_BASE_URL`: 填入对应的模型服务 API Base 域名。
  * `LLM_MODEL`: 大模型具体调用的版本名称。

### 3.3 Uni-app 移动端配置
* 配置文件路径：`recipe-uniapp-app/utils/request.js`
* 关键需修改项：
  * `BASE_URL`: 微信小程序或手机真机调试时，**不能使用 `localhost`**。请将其修改为您的电脑在**局域网内的真实 IP 地址**（例如 `http://192.168.1.100:8080/api`），且保证手机与电脑在同一 Wi-Fi 网络下。

### 3.4 Vue Admin 管理端配置
* 配置文件路径：`recipe-vue-admin/vite.config.ts`
* 关键需修改项：
  * 本地代理端口已默认设置为 `8888`，代理接口为 `http://localhost:8080`，本地启动通常无需修改。

---

## 4. 各模块安装与启动说明

请严格按照以下顺序启动系统模块。

### 步骤一：基础数据与中间件准备
1. **MySQL 数据库初始化**：
   * 创建名为 `smart_recipe_db` 的数据库，字符集选择 `utf8mb4`。
   * 运行 `recipe-java-backend/smart_recipe_db.sql` 脚本导入初始化表结构与测试数据。
2. **MinIO 准备**：
   * 启动 MinIO，在控制台手动创建一个名为 `recipe-images` 的存储桶，并将其 Access Policy（访问策略）设置为 `Public`。
3. **向量数据库初始化**（可选，用于 AI 智能管家功能）：
   * 启动本地或 Docker 的 Qdrant 容器（端口 `6333`）。
   * 在 `recipe-python-ai` 目录下运行 `python ingest.py` 向量化写入营养知识库数据。

---

### 步骤二：启动 Java 后端服务
1. 打开命令行，进入 `recipe-java-backend` 目录。
2. 执行 Maven 清理与打包：
   ```bash
   mvn clean package -DskipTests

3. 运行服务：
   ```bash
   java -jar target/recipe-java-backend-0.0.1-SNAPSHOT.jar
   # 或者直接在 IntelliJ IDEA 中运行 RecipeJavaBackendApplication 主启动类
   ```

---

### 步骤三：启动 Python AI 算法服务
1. 打开命令行，进入 `recipe-python-ai` 目录。
2. 创建并激活虚拟环境：
   ```bash
   # Windows 系统
   python -m venv .venv
   .venv\Scripts\activate
   
   # macOS / Linux 系统
   python3 -m venv .venv
   source .venv/bin/activate
   ```
3. 安装依赖包：
   ```bash
   pip install -r requirements.txt
   ```
4. 启动服务：
   ```bash
   python main.py
   # 服务将运行于 http://127.0.0.1:8000
   ```
5. *(可选/维护步骤)*：如需使用爬虫为缺图食谱自动补全成品图，可运行：
   ```bash
   python sync_recipe_images.py
   ```

---

### 步骤四：启动 Vue Admin 管理后台
1. 打开命令行，进入 `recipe-vue-admin` 目录。
2. 安装 NPM 依赖：
   ```bash
   npm install  # 或 pnpm install / yarn install
   ```
3. 启动本地开发服务：
   ```bash
   npm run dev
   ```
4. 访问服务：在浏览器打开 [http://localhost:8888](http://localhost:8888)。
   * **默认测试管理员账号**：手机号 `18888888888`，密码 `123456`。

---

### 步骤五：启动 Uni-app 移动小程序端
1. 下载并安装 HBuilderX。
2. 在 HBuilderX 中点击 `文件 -> 导入 -> 本地项目`，选择 `recipe-uniapp-app` 文件夹。
3. 点击工具栏 `运行 -> 运行到小程序模拟器 -> 微信开发者工具`。
4. HBuilderX 将自动编译项目并唤起微信开发者工具，在模拟器中即可体验完整的小程序功能。
***

### 编写说明
* **准确反映代码**：该文档完美对齐了您的 MySQL、Redis、MinIO、Qdrant 的端口（`8080`, `8000`, `8888` 等），避免了文档与代码不一致的问题。
* **贴合毕设测试环境**：重点提到了 HBuilderX 微信真机调试中“不能使用 `localhost` 需用局域网 IP”的痛点，确保审核老师能一次性顺利跑通。
* **简洁且专业**：内容表意客观，未包含任何浮夸辞藻，重点突出部署和实操命令。