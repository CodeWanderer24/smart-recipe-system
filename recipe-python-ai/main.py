"""
FastAPI 应用主入口模块
主要负责：
1. HTTP 路由分发与接口定义
2. 依赖注入与生命周期管理（启动时预热数据）
3. 请求参数校验与统一响应结构封装（PythonAiResult）
4. 串联底层算法模块（硬过滤、软打分、大模型规划、RAG问答）
"""

import json
import logging
from contextlib import asynccontextmanager
from typing import List

import uvicorn
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse

from config import config
from data_loader import data_loader
from schemas import (
    RecommendRequest,
    RecommendResponse,
    SubstituteRequest,
    SubstituteResponse,
    ChatRequest,
    ChatResponse,
    PythonAiResult,
    ErrorCode,
    MemberProfile,
)

# ---------------------------------------------------------
# 1. 基础配置
# ---------------------------------------------------------
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s"
)
logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(app: FastAPI):
    """
    FastAPI 生命周期管理器
    在应用启动前执行预热操作，在应用关闭时执行清理操作。
    """
    logger.info("=" * 60)
    logger.info("🚀 智能食谱推荐 AI 服务启动中...")
    logger.info("=" * 60)

    try:
        # 服务启动时，强制将数据库中的静态数据全量加载到内存中（预热字典和Pandas DataFrame）
        data_loader.load_all_data()
        logger.info("✅ 数据预热完成!")
    except Exception as e:
        logger.error(f"❌ 数据预热失败: {e}")
        logger.warning("⚠️ 服务将继续启动，但推荐功能可能不可用")

    logger.info("=" * 60)
    logger.info("✅ AI 服务启动完成!")
    logger.info(f"📖 API 文档地址: http://{config.APP_HOST}:{config.APP_PORT}/docs")
    logger.info("=" * 60)

    # yield 之前的代码在启动时运行，yield 之后的代码在服务关闭时运行
    yield

    logger.info("🛑 AI 服务正在关闭...")


# ---------------------------------------------------------
# 2. 实例化 FastAPI 应用
# ---------------------------------------------------------
app = FastAPI(
    title="智能食谱推荐 AI 服务",
    description="""
## 🍳 Smart Recipe AI Engine

基于家庭健康档案的智能食谱推荐算法服务。

### 核心功能
- 🛡️ **硬过滤引擎**: 基于 Pandas 的高性能过敏原/疾病过滤（向量化优化）
- 🎯 **智能推荐**: 基于家庭成员画像的个性化推荐
- 🔄 **一键替换**: 智能食材替换算法
- 💬 **Agent问答**: 基于Qdrant向量库的智能问答（Function Calling）

### 通信模式
- **Push模式（推荐）**: Java端直接传递成员画像，Python不查库
- **Pull模式**: Python端从数据库查询家庭数据

### 技术栈
- **FastAPI**: 高性能异步 API 框架
- **Pandas + Scikit-learn**: 数据处理与推荐算法
- **Qdrant**: 向量数据库，支持语义搜索
- **OpenAI兼容接口**: 支持 DeepSeek/ChatGLM 等大模型
    """,
    version="2.0.0",
    lifespan=lifespan,  # 挂载生命周期管理器
)

# 添加 CORS 中间件，允许跨域请求（前端 Web 或小程序调用）
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


# ---------------------------------------------------------
# 3. 系统级 API (心跳探测、服务监控)
# ---------------------------------------------------------

@app.get("/", tags=["首页"])
async def root():
    """默认根路径，返回服务基础信息"""
    return {
        "service": "Smart Recipe AI Engine",
        "version": "2.0.0",
        "status": "running",
        "docs": "/docs",
        "features": ["Push模式", "向量化过滤", "Few-Shot提示", "动态权重", "Agent问答", "SSE流式"]
    }


@app.get("/health", tags=["系统"])
async def health_check():
    """
    轻量级健康检查接口，主要用于 K8s/Docker 探针直连调用。
    返回原生字典，不包通用 Response 结构。
    """
    status = data_loader.health_check()
    return status


@app.get("/api/health", tags=["系统"])
async def api_health():
    """
    业务级健康检查接口，使用标准 PythonAiResult 格式封装。
    供前端或网关监控使用。
    """
    status = data_loader.health_check()
    return PythonAiResult(
        code=200 if status["status"] == "healthy" else 500,
        msg="success",
        data=status,
    )


# ---------------------------------------------------------
# 4. 核心业务 API (食谱推荐、食材替换)
# ---------------------------------------------------------

@app.post("/api/recommend", tags=["推荐"])
async def recommend(request: RecommendRequest):
    """
    生成智能食谱推荐

    支持两种模式:
    - **模式A (基底+外挂)**: 为每位成员生成个性化配餐
    - **模式B (传统合餐)**: 生成适合全家的统一菜单

    支持两种数据传递方式:
    - **Push模式（推荐）**: Java直接传递members数组，Python不查库
    - **Pull模式**: 不传members，Python自动从数据库查询
    """
    try:
        # 记录关键请求参数日志，便于追踪和 Debug
        logger.info("=" * 60)
        logger.info("📥 收到推荐请求")
        logger.info(f"  - familyId: {request.family_id} (type: {type(request.family_id).__name__})")
        logger.info(f"  - mealType: {request.meal_type}")
        logger.info(f"  - targetCount: {request.target_count}")
        logger.info(f"  - mode: {request.mode}")
        logger.info(f"  - members count: {len(request.members) if request.members else 0}")
        logger.info(f"  - kitchenAppliances: {request.kitchen_appliances}")
        logger.info("=" * 60)

        family_info = None

        # 1. 确定工作模式 (Push vs Pull) 并组装家庭数据
        if request.members and len(request.members) > 0:
            # Push 模式：直接使用请求体中携带的最新家庭成员健康画像
            family_info = {
                "family_id": int(request.family_id) if isinstance(request.family_id, str) else request.family_id,
                "members": [m.model_dump(by_alias=False) for m in request.members],
                "kitchen_appliances": request.kitchen_appliances or []
            }
            logger.info(f"🚀 Push模式: 接收Java传递的 {len(request.members)} 个成员画像")
            for i, m in enumerate(request.members):
                logger.info(f"  成员[{i + 1}]: {m.role_name}")
                logger.info(f"    - 过敏原: {m.allergens}")
                logger.info(f"    - 慢性病: {m.chronic_diseases}")
                logger.info(f"    - 挑食: {m.picky_eating_list}")
        else:
            # Pull 模式：请求中没传画像，主动去数据库实时查询
            family_id_int = int(request.family_id) if isinstance(request.family_id, str) else request.family_id
            family_info = data_loader.get_family_info(family_id_int)
            if not family_info:
                return PythonAiResult.error(ErrorCode.FAMILY_NOT_FOUND, "家庭不存在")
            logger.info(f"📥 Pull模式: 从数据库查询家庭成员 {len(family_info.get('members', []))} 个")

        if not family_info.get("members"):
            return PythonAiResult.error(ErrorCode.MEMBER_NOT_FOUND, "请先添加家庭成员")

        # 延迟导入算法模块，避免循环依赖并提升服务启动速度
        from algorithm.hard_filter import HardFilter
        from algorithm.soft_scorer import SoftScorer
        from algorithm.ai_planner import AIPlanner

        # 初始化三大推荐引擎组件
        hard_filter = HardFilter(data_loader)  # 负责绝对不可吃的“红线”过滤
        scorer = SoftScorer(data_loader)  # 负责基于喜好、目标、时令的综合打分
        planner = AIPlanner(data_loader)  # 负责借助大模型组合最终套餐（去重、营养搭配）

        # 2. 阶段一：硬过滤 (剔除所有可能引发过敏或加重病情的菜品)
        if request.members and len(request.members) > 0:
            safe_recipes = hard_filter.filter_by_members(request.members, request.kitchen_appliances)
        else:
            safe_recipes = hard_filter.filter_by_family(family_info)

        # 拦截：如果剩下的安全菜品连生成一顿饭的最低数量都不够，直接返回错误提示
        min_required = max(request.target_count, 4)
        if len(safe_recipes) < min_required:
            return PythonAiResult.candidate_pool_empty(
                f"您家庭的饮食限制较为严格，当前符合全家安全红线的菜品仅剩 {len(safe_recipes)} 道，"
                f"不足以生成完整套餐。请尝试放宽某些成员的忌口限制，或在管理后台补充更多食谱。"
            )

        # 3. 阶段二：软打分 (个性化推荐权重计算)
        weights = None
        if request.weights:
            weights = {
                "cosine_similarity": request.weights.cosine_similarity,
                "cuisine_match": request.weights.cuisine_match,
                "time_score": request.weights.time_score,
                "calorie_score": request.weights.calorie_score,
                "difficulty_score": request.weights.difficulty_score,
            }

        # 计算得分并排序，挑选出分数最高的一批候选菜
        scored_recipes = scorer.score_recipes(safe_recipes, family_info, weights)
        top_recipes = sorted(scored_recipes, key=lambda x: x["score"], reverse=True)[
                      : max(request.target_count, 20)
                      ]

        # 仅保留菜品实体，剔除打分明细
        recipe_dicts = [r["recipe"] for r in top_recipes]

        # 4. 阶段三：AI 大模型套餐规划 (处理荤素搭配、模式A/B差异、生成推荐语)
        response = planner.plan_dual_mode(recipe_dicts, family_info)

        # 5. 组装响应与调试日志
        if response.mode_b_recipes:
            for i, recipe_with_warning in enumerate(response.mode_b_recipes):
                recipe = recipe_with_warning.recipe
                ingredients = recipe.ingredients
                logger.info(f"📦 菜品[{i + 1}] {recipe.recipe_name}: 食材数={len(ingredients)}")
                for j, ing in enumerate(ingredients[:3]):  # 只打印前3个食材
                    logger.info(f"   食材[{j + 1}]: {ing.name} ({ing.amount_g}g)")
                if len(ingredients) > 3:
                    logger.info(f"   ... 还有 {len(ingredients) - 3} 个食材")

        # 序列化响应数据为 JSON 兼容的字典
        response_data = response.model_dump(by_alias=True)

        # 再次验证序列化后的数据（确保大驼峰别名等无误）
        if response_data.get("modeBRecipes"):
            for i, item in enumerate(response_data["modeBRecipes"]):
                recipe = item.get("recipe", {})
                ingredients = recipe.get("ingredients", [])
                logger.info(f"📤 序列化后菜品[{i + 1}] {recipe.get('recipeName')}: 食材数={len(ingredients)}")

        logger.info(f"✅ 推荐生成成功，返回 {len(response.mode_b_recipes)} 道菜")
        return PythonAiResult.success(response_data)

    except Exception as e:
        logger.error(f"推荐生成失败: {e}", exc_info=True)
        return PythonAiResult.error(
            ErrorCode.LLM_SERVICE_TIMEOUT,
            f"推荐生成失败: {str(e)}"
        )


@app.post("/api/recommend/substitute", tags=["推荐"])
async def substitute_recipe(request: SubstituteRequest):
    """
    智能替换: 寻找原食谱的替代品。
    应用场景：用户不喜欢推荐列表中的某道菜，点击"换一换"。

    替代规则:
    1. 同品类 (如: 猪肉 → 牛肉/鸡肉)
    2. 热量相近 (±50kcal)
    3. 满足家庭饮食红线（最重要）
    """
    try:
        # 校验原食谱和家庭是否存在
        original = data_loader.get_recipe_by_id(request.recipe_id)
        if not original:
            return PythonAiResult.error(ErrorCode.MEMBER_NOT_FOUND, "原食谱不存在")

        family_info = data_loader.get_family_info(request.family_id)
        if not family_info:
            return PythonAiResult.error(ErrorCode.FAMILY_NOT_FOUND, "家庭不存在")

        from algorithm.substitute import RecipeSubstitute

        # 执行替换算法
        substitute = RecipeSubstitute(data_loader)
        result = substitute.find_substitute(original, family_info)

        if not result:
            return PythonAiResult.error(
                ErrorCode.CANDIDATE_POOL_EMPTY,
                "未找到合适的替代食谱"
            )

        return PythonAiResult.success(result.model_dump(by_alias=True))

    except Exception as e:
        logger.error(f"食谱替换失败: {e}")
        return PythonAiResult.error(
            ErrorCode.LLM_SERVICE_TIMEOUT,
            f"食谱替换失败: {str(e)}"
        )


# ---------------------------------------------------------
# 5. AI Agent 与大模型交互 API (RAG/问答)
# ---------------------------------------------------------

@app.post("/api/chat/ask", tags=["问答"])
async def chat_ask(request: ChatRequest):
    """
    Agent 智能问答 (非流式/阻塞调用)

    支持:
    - 营养知识问答（通过Qdrant向量搜索检索医学资料）
    - 食谱详情查询（通过 Function Calling 调用内部函数）
    - 基于该家庭健康档案的专属个性化饮食建议
    """
    try:
        if not request.question:
            return PythonAiResult.error(ErrorCode.INVALID_REQUEST, "问题不能为空")

        from rag.agent_service import get_agent_service

        agent = get_agent_service(data_loader)
        # 阻塞等待 LLM 生成全部回复内容
        result = agent.ask(
            question=request.question,
            family_id=request.family_id,
            history=request.history,
        )

        return PythonAiResult.success(result.model_dump())

    except Exception as e:
        logger.error(f"问答处理失败: {e}")
        return PythonAiResult.error(
            ErrorCode.LLM_SERVICE_TIMEOUT,
            f"问答处理失败: {str(e)}"
        )


@app.post("/api/chat/stream", tags=["问答"])
async def chat_stream(request: ChatRequest):
    """
    SSE 流式问答（实现前端类似 ChatGPT 的打字机效果）

    返回 Server-Sent Events (SSE) 流，前端可通过 EventSource 或 fetch 监听。
    数据格式遵循标准 SSE 协议："data: JSON_STRING\n\n"
    """
    if not request.question:
        return PythonAiResult.error(ErrorCode.INVALID_REQUEST, "问题不能为空")

    from rag.agent_service import get_agent_service

    agent = get_agent_service(data_loader)

    # 定义生成器，每次 yield 一小块文本
    def generate():
        try:
            for chunk in agent.ask_stream(
                    question=request.question,
                    family_id=request.family_id,
                    history=request.history,
            ):
                # 遵循 SSE 格式规范发送数据块
                yield f"data: {json.dumps({'content': chunk}, ensure_ascii=False)}\n\n"
            # 传输结束标志
            yield "data: [DONE]\n\n"
        except Exception as e:
            logger.error(f"流式问答失败: {e}")
            yield f"data: {json.dumps({'error': str(e)}, ensure_ascii=False)}\n\n"

    return StreamingResponse(
        generate(),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "Connection": "keep-alive",
            "X-Accel-Buffering": "no",  # 禁用 Nginx 等代理服务器的缓冲，确保实时输出
        }
    )


# ---------------------------------------------------------
# 6. 数据查询与运维 API
# ---------------------------------------------------------

@app.get("/api/recipe/search", tags=["食谱"])
async def search_recipes(
        keyword: str = None,
        cuisine_type: str = None,
        max_spiciness: int = None,
        max_prep_time: int = None,
        max_kcal: int = None,
        limit: int = 20,
):
    """通用食谱搜索，支持多条件复合查询（基于 Pandas 内存级极速检索）"""
    try:
        recipes = data_loader.search_recipes(
            keyword=keyword,
            cuisine_type=cuisine_type,
            max_spiciness=max_spiciness,
            max_prep_time=max_prep_time,
            max_kcal=max_kcal,
            limit=limit,
        )

        return PythonAiResult.success(recipes)

    except Exception as e:
        logger.error(f"食谱搜索失败: {e}")
        return PythonAiResult.error(ErrorCode.LLM_SERVICE_TIMEOUT, str(e))


@app.get("/api/recipe/{recipe_id}", tags=["食谱"])
async def get_recipe_detail(recipe_id: int):
    """获取单个食谱的详细信息（包含所需食材明细）"""
    try:
        recipe = data_loader.get_recipe_by_id(recipe_id)
        if not recipe:
            return PythonAiResult.error(ErrorCode.MEMBER_NOT_FOUND, "食谱不存在")

        ingredients = data_loader.get_ingredients_for_recipe(recipe_id)

        return PythonAiResult.success({
            "recipe": recipe,
            "ingredients": ingredients,
        })

    except Exception as e:
        logger.error(f"获取食谱详情失败: {e}")
        return PythonAiResult.error(ErrorCode.LLM_SERVICE_TIMEOUT, str(e))


@app.post("/api/data/reload", tags=["系统"])
async def reload_data():
    """
    触发数据热更新。
    当后台管理系统新增/修改了食谱或食材时，可调用此接口无缝刷新本服务的内存数据，无需重启服务。
    """
    try:
        data_loader.reload_data()
        return PythonAiResult.success(None)
    except Exception as e:
        logger.error(f"数据重新加载失败: {e}")
        return PythonAiResult.error(ErrorCode.LLM_SERVICE_TIMEOUT, str(e))


@app.get("/api/family/{family_id}/health-summary", tags=["家庭"])
async def get_family_health_summary(family_id: int):
    """
    获取家庭健康档案脱敏摘要。
    主要供给 Agent 服务在做 RAG 回答时，提供 Prompt 的上下文注入。
    """
    try:
        family_info = data_loader.get_family_info(family_id)
        if not family_info:
            return PythonAiResult.error(ErrorCode.FAMILY_NOT_FOUND, "家庭不存在")

        summary = {
            "family_name": family_info.get("family_name"),
            "kitchen_appliances": family_info.get("kitchen_appliances", []),
            "members": []
        }

        # 抽取每个成员的关键饮食特征
        for member in family_info.get("members", []):
            member_summary = {
                "role_name": member.get("role_name"),
                "gender": "男" if member.get("gender") == 1 else "女",
                "chronic_diseases": member.get("chronic_diseases", []),
                "allergens": member.get("allergens", []),
                "cuisine_prefs": member.get("cuisine_prefs", []),
            }
            summary["members"].append(member_summary)

        return PythonAiResult.success(summary)

    except Exception as e:
        logger.error(f"获取家庭健康摘要失败: {e}")
        return PythonAiResult.error(ErrorCode.LLM_SERVICE_TIMEOUT, str(e))


# ---------------------------------------------------------
# 7. 服务启动入口
# ---------------------------------------------------------
def main():
    """使用 Uvicorn 作为 ASGI 服务器运行应用"""
    uvicorn.run(
        "main:app",
        host=config.APP_HOST,
        port=config.APP_PORT,
        reload=True,  # 开发环境下开启代码修改自动热重启
        log_level="info",
    )


if __name__ == "__main__":
    main()