import json
import logging
from typing import Optional, Dict, Any, List, Callable, Generator

from openai import OpenAI
from qdrant_client import QdrantClient

from config import config
from schemas import ChatResponse

logger = logging.getLogger(__name__)


class AgentService:
    def __init__(self, data_loader):
        self.data_loader = data_loader
        self.openai_client = OpenAI(
            api_key=config.OPENAI_API_KEY,
            base_url=config.OPENAI_BASE_URL
        )
        
        self.qdrant_client: Optional[QdrantClient] = None
        self._init_qdrant()
        
        self.tools = self._define_tools()
        self.tool_handlers: Dict[str, Callable] = {
            "search_knowledge_base": self._search_knowledge_base,
            "query_recipe_details": self._query_recipe_details,
            "get_family_health_summary": self._get_family_health_summary,
        }

    def _init_qdrant(self):
        try:
            self.qdrant_client = QdrantClient(
                host=config.QDRANT_HOST,
                port=config.QDRANT_PORT
            )
            logger.info(f"✅ Qdrant 连接成功: {config.QDRANT_HOST}:{config.QDRANT_PORT}")
        except Exception as e:
            logger.warning(f"⚠️ Qdrant 连接失败，将使用本地知识库: {e}")
            self.qdrant_client = None

    def _define_tools(self) -> List[Dict[str, Any]]:
        return [
            {
                "type": "function",
                "function": {
                    "name": "search_knowledge_base",
                    "description": "搜索营养健康知识库，获取专业的营养学建议、饮食原则、食材功效等信息。当用户询问关于营养、健康、疾病饮食禁忌等问题时使用此工具。",
                    "parameters": {
                        "type": "object",
                        "properties": {
                            "query": {
                                "type": "string",
                                "description": "搜索查询，如'高血压饮食原则'、'痛风不能吃什么'、'低GI食物推荐'"
                            }
                        },
                        "required": ["query"]
                    }
                }
            },
            {
                "type": "function",
                "function": {
                    "name": "query_recipe_details",
                    "description": "查询菜谱的详细信息，包括营养成分、食材、烹饪方法等。当用户询问具体菜品的营养信息、是否适合特定人群时使用此工具。",
                    "parameters": {
                        "type": "object",
                        "properties": {
                            "recipe_name": {
                                "type": "string",
                                "description": "菜谱名称，如'红烧肉'、'清蒸鲈鱼'"
                            },
                            "recipe_id": {
                                "type": "integer",
                                "description": "菜谱ID（可选）"
                            }
                        },
                        "required": ["recipe_name"]
                    }
                }
            },
            {
                "type": "function",
                "function": {
                    "name": "get_family_health_summary",
                    "description": "获取用户家庭的健康档案摘要，包括家庭成员的慢性病、过敏原、饮食偏好等信息。当需要根据家庭成员健康状况给出个性化建议时使用此工具。",
                    "parameters": {
                        "type": "object",
                        "properties": {},
                        "required": []
                    }
                }
            }
        ]

    def _search_knowledge_base(self, query: str) -> str:
        if self.qdrant_client:
            try:
                from qdrant_client.models import Filter, FieldCondition, MatchText
                from langchain_openai import OpenAIEmbeddings
                from langchain_community.vectorstores import Qdrant as LCQdrant
                
                embeddings = OpenAIEmbeddings(
                    model=config.EMBEDDING_MODEL,
                    api_key=config.EMBEDDING_API_KEY,
                    base_url=config.EMBEDDING_BASE_URL
                )
                
                vectorstore = LCQdrant(
                    client=self.qdrant_client,
                    collection_name=config.QDRANT_COLLECTION,
                    embeddings=embeddings
                )
                
                results = vectorstore.similarity_search(query, k=3)
                
                if results:
                    contents = [doc.page_content for doc in results]
                    logger.info(f"✅ Qdrant搜索成功，返回 {len(results)} 条结果")
                    return "\n\n---\n\n".join(contents)
                    
            except Exception as e:
                logger.error(f"Qdrant搜索失败: {e}")
        
        logger.info("⚠️ Qdrant不可用，使用本地知识库")
        return self._fallback_knowledge_search(query)

    def _fallback_knowledge_search(self, query: str) -> str:
        knowledge = {
            "嘌呤": "低嘌呤食物(<50mg): 牛奶、鸡蛋、蔬菜、水果\n中嘌呤(50-150mg): 豆类、鱼类、肉类\n高嘌呤(>150mg): 动物内脏、海鲜、浓汤",
            "高血压": "高血压饮食原则: 每日盐摄入<5g，多吃富钾食物(芹菜、香蕉)，避免腊肉、咸鱼等高钠食品",
            "糖尿病": "糖尿病饮食原则: 选择低GI食物(GI<55)，如燕麦、糙米、绿叶蔬菜，控制碳水总量",
            "GI": "低GI食物(GI<55): 燕麦、荞麦、豆类、绿叶蔬菜、苹果、梨\n中GI(55-70): 大米、红薯、香蕉\n高GI(>70): 白面包、西瓜、蜂蜜"
        }
        
        for keyword, content in knowledge.items():
            if keyword in query:
                return content
        
        return "暂无相关知识"

    def _query_recipe_details(self, recipe_name: str, recipe_id: int = None) -> str:
        if recipe_id:
            recipe = self.data_loader.get_recipe_by_id(recipe_id)
        else:
            recipes = self.data_loader.search_recipes(keyword=recipe_name, limit=1)
            recipe = recipes[0] if recipes else None
        
        if not recipe:
            return f"未找到菜谱: {recipe_name}"
        
        ingredients = self.data_loader.get_ingredients_for_recipe(recipe.get("id"))
        
        result = f"""
菜谱名称: {recipe.get('recipe_name', '未知')}
菜系: {recipe.get('cuisine_type', '未知')}
总热量: {recipe.get('total_kcal', 0)} kcal
难度: {recipe.get('difficulty', 1)} 级
烹饪时间: {recipe.get('prep_time_min', 0)} 分钟
辣度: {recipe.get('spiciness_level', 0)} 级
高钠: {'是' if recipe.get('is_high_sodium') else '否'}
高GI: {'是' if recipe.get('is_high_gi') else '否'}

主要食材:
"""
        for ing in ingredients[:5]:
            result += f"- {ing.get('name', '未知')} ({ing.get('amount_g', 0)}g)\n"
        
        return result

    def _get_family_health_summary(self) -> str:
        return "请先提供家庭ID以获取家庭成员健康档案"

    def _get_family_health_summary_with_id(self, family_id: int) -> str:
        family_info = self.data_loader.get_family_info(family_id)
        if not family_info:
            return "未找到家庭信息"
        
        result = f"家庭名称: {family_info.get('family_name', '未知')}\n"
        result += f"厨房设备: {', '.join(family_info.get('kitchen_appliances', []))}\n\n"
        
        members = family_info.get("members", [])
        if not members:
            return result + "暂无家庭成员"
        
        result += "家庭成员健康档案:\n"
        for member in members:
            result += f"\n【{member.get('role_name', '未知')}】\n"
            
            chronic = member.get("chronic_diseases", [])
            if chronic:
                result += f"- 慢性病: {', '.join(chronic)}\n"
            
            allergens = member.get("allergens", [])
            if allergens:
                result += f"- 过敏原: {', '.join(allergens)}\n"
            
            prefs = member.get("cuisine_prefs", [])
            if prefs:
                result += f"- 饮食偏好: {', '.join(prefs)}\n"
            
            latest_fbg = member.get("latest_fbg")
            if latest_fbg:
                result += f"- 近期血糖: {latest_fbg} mmol/L\n"
            
            latest_sbp = member.get("latest_sbp")
            latest_dbp = member.get("latest_dbp")
            if latest_sbp and latest_dbp:
                result += f"- 近期血压: {latest_sbp}/{latest_dbp} mmHg\n"
        
        return result

    def _get_embedding(self, text: str) -> List[float]:
        text = text.replace("\n", " ").strip()
        response = self.openai_client.embeddings.create(
            model="text-embedding-ada-002",
            input=text
        )
        return response.data[0].embedding

    def ask(
        self,
        question: str,
        family_id: Optional[int] = None,
        history: List[Dict[str, str]] = None
    ) -> ChatResponse:
        try:
            if family_id:
                self.tool_handlers["get_family_health_summary"] = lambda: self._get_family_health_summary_with_id(family_id)
            
            messages = [
                {
                    "role": "system",
                    "content": """你是一个专业的智能营养健康顾问Agent。你拥有以下能力：
1. 搜索营养健康知识库，提供专业的饮食建议
2. 查询菜谱详细信息，分析营养成分
3. 根据用户家庭成员的健康档案，提供个性化建议

请根据用户的问题，自主决定是否需要调用工具来获取更多信息。
回答要专业、温和、有帮助，并引用相关依据。"""
                }
            ]
            
            if history:
                for h in history[-5:]:
                    messages.append({
                        "role": h.get("role", "user"),
                        "content": h.get("content", "")
                    })
            
            messages.append({
                "role": "user",
                "content": question
            })
            
            response = self.openai_client.chat.completions.create(
                model=config.LLM_MODEL,
                messages=messages,
                tools=self.tools,
                tool_choice="auto",
                temperature=0.7,
                max_tokens=1500
            )
            
            message = response.choices[0].message
            
            if message.tool_calls:
                messages.append(message)
                
                for tool_call in message.tool_calls:
                    function_name = tool_call.function.name
                    function_args = json.loads(tool_call.function.arguments)
                    
                    logger.info(f"🔧 Agent调用工具: {function_name}({function_args})")
                    
                    handler = self.tool_handlers.get(function_name)
                    if handler:
                        if function_args:
                            function_response = handler(**function_args)
                        else:
                            function_response = handler()
                    else:
                        function_response = f"未知工具: {function_name}"
                    
                    messages.append({
                        "tool_call_id": tool_call.id,
                        "role": "tool",
                        "name": function_name,
                        "content": function_response
                    })
                
                final_response = self.openai_client.chat.completions.create(
                    model=config.LLM_MODEL,
                    messages=messages,
                    temperature=0.7,
                    max_tokens=1500
                )
                
                answer = final_response.choices[0].message.content
            else:
                answer = message.content
            
            sources = self._extract_sources(question)
            
            return ChatResponse(
                answer=answer,
                sources=sources
            )
            
        except Exception as e:
            logger.error(f"Agent问答失败: {e}")
            return ChatResponse(
                answer=f"抱歉，处理您的问题时遇到了技术问题。请稍后再试。",
                sources=[]
            )

    def ask_stream(
        self,
        question: str,
        family_id: Optional[int] = None,
        history: List[Dict[str, str]] = None
    ) -> Generator[str, None, None]:
        try:
            if family_id:
                self.tool_handlers["get_family_health_summary"] = lambda: self._get_family_health_summary_with_id(family_id)
            
            messages = [
                {
                    "role": "system",
                    "content": """你是一个专业的智能营养健康顾问Agent。请根据用户的问题，自主决定是否需要调用工具来获取更多信息。
回答要专业、温和、有帮助，并引用相关依据。回答时请使用简洁的中文。"""
                }
            ]
            
            if history:
                for h in history[-5:]:
                    messages.append({
                        "role": h.get("role", "user"),
                        "content": h.get("content", "")
                    })
            
            messages.append({
                "role": "user",
                "content": question
            })
            
            response = self.openai_client.chat.completions.create(
                model=config.LLM_MODEL,
                messages=messages,
                tools=self.tools,
                tool_choice="auto",
                temperature=0.7,
                max_tokens=1500,
                stream=True
            )
            
            tool_calls_buffer = {}
            
            for chunk in response:
                delta = chunk.choices[0].delta
                
                if delta.content:
                    yield delta.content
                
                if delta.tool_calls:
                    for tc in delta.tool_calls:
                        idx = tc.index
                        if idx not in tool_calls_buffer:
                            tool_calls_buffer[idx] = {
                                "id": tc.id,
                                "name": "",
                                "arguments": ""
                            }
                        if tc.function:
                            if tc.function.name:
                                tool_calls_buffer[idx]["name"] = tc.function.name
                            if tc.function.arguments:
                                tool_calls_buffer[idx]["arguments"] += tc.function.arguments
            
            if tool_calls_buffer:
                messages.append({
                    "role": "assistant",
                    "content": None,
                    "tool_calls": [
                        {
                            "id": tc["id"],
                            "type": "function",
                            "function": {
                                "name": tc["name"],
                                "arguments": tc["arguments"]
                            }
                        }
                        for tc in tool_calls_buffer.values()
                    ]
                })
                
                for tc in tool_calls_buffer.values():
                    function_name = tc["name"]
                    function_args = json.loads(tc["arguments"])
                    
                    logger.info(f"🔧 Agent调用工具: {function_name}({function_args})")
                    
                    handler = self.tool_handlers.get(function_name)
                    if handler:
                        if function_args:
                            function_response = handler(**function_args)
                        else:
                            function_response = handler()
                    else:
                        function_response = f"未知工具: {function_name}"
                    
                    messages.append({
                        "tool_call_id": tc["id"],
                        "role": "tool",
                        "name": function_name,
                        "content": function_response
                    })
                
                final_stream = self.openai_client.chat.completions.create(
                    model=config.LLM_MODEL,
                    messages=messages,
                    temperature=0.7,
                    max_tokens=1500,
                    stream=True
                )
                
                for chunk in final_stream:
                    delta = chunk.choices[0].delta
                    if delta.content:
                        yield delta.content
                        
        except Exception as e:
            logger.error(f"Agent流式问答失败: {e}")
            yield f"抱歉，处理您的问题时遇到了技术问题。"

    def _extract_sources(self, question: str) -> List[str]:
        sources = []
        if "嘌呤" in question or "痛风" in question:
            sources.append("嘌呤含量表")
        if "血压" in question or "高血压" in question:
            sources.append("高血压饮食原则")
        if "血糖" in question or "糖尿病" in question:
            sources.append("糖尿病饮食原则")
        if "GI" in question or "升糖" in question:
            sources.append("低GI食材推荐")
        return sources if sources else ["营养知识库"]


agent_service: Optional[AgentService] = None


def get_agent_service(data_loader) -> AgentService:
    global agent_service
    if agent_service is None:
        agent_service = AgentService(data_loader)
    return agent_service
