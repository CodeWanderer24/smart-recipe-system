# Smart Recipe AI Service

智能食谱推荐算法服务 - 基于 FastAPI 的轻量级微服务

## 技术栈

- **FastAPI** - 高性能异步 API 框架
- **Pandas** - 数据处理与内存缓存
- **Scikit-learn** - 推荐算法
- **OpenAI SDK** - 支持 DeepSeek/ChatGLM 等国产大模型

## 目录结构

```
recipe-python-ai/
├── main.py              # FastAPI 入口
├── config.py            # 配置文件
├── schemas.py           # Pydantic 数据模型
├── data_loader.py       # 数据库连接与数据预热
├── algorithm/           # 推荐算法模块
│   ├── __init__.py
│   ├── hard_filter.py   # 硬过滤引擎
│   ├── soft_scorer.py   # 软评分引擎
│   └── substitute.py   # 智能替换算法
├── rag/                 # RAG 问答模块
│   ├── __init__.py
│   └── rag_service.py   # 知识库问答服务
├── requirements.txt     # 依赖包
└── .env.example         # 环境变量示例
```

## 快速开始

### 1. 安装依赖

```bash
cd recipe-python-ai
pip install -r requirements.txt
```

### 2. 配置环境变量

```bash
cp .env .env
# 编辑 .env 文件，填入数据库和大模型配置
```

### 3. 启动服务

```bash
python main.py
```

服务启动后访问: http://localhost:8000/docs

## API 列表

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/` | 首页 |
| GET | `/health` | 健康检查 |
| GET | `/api/health` | API 健康检查 |
| POST | `/api/recommend` | 智能食谱推荐 |
| POST | `/api/recommend/substitute` | 食谱替换 |
| POST | `/api/chat/ask` | RAG 智能问答 |
| GET | `/api/recipe/search` | 食谱搜索 |
| GET | `/api/recipe/{id}` | 食谱详情 |
| POST | `/api/data/reload` | 重新加载数据 |

## 核心算法

### 硬过滤 (Hard Filter)

基于 Pandas 的高性能过滤，排除以下不安全因素:

- 过敏原匹配
- 慢性病禁区 (高血压高钠/糖尿病高GI/痛风高嘌呤)
- 宗教饮食禁忌
- 厨房设备限制

### 软评分 (Soft Scorer)

多维度加权评分:

- 口味偏好匹配度 (辣/甜/咸)
- 菜系偏好
- 烹饪时间
- 热量合理性

### 智能替换 (Substitute)

同品类、热量相近 (±150kcal)、满足饮食红线

### RAG 问答

基于家庭档案的上下文感知营养问答

## 数据预热

服务启动时自动将 `recipe` 和 `ingredient_base` 全量加载到内存:

- 食谱数据 ~3000 条
- 食材数据 ~500 条
- 总内存占用 < 50MB
- 查询延迟 < 1ms
