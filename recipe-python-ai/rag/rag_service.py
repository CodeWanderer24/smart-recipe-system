import logging
from typing import Optional, Dict, Any, List

from openai import OpenAI

from config import config
from schemas import ChatResponse

logger = logging.getLogger(__name__)


class RAGService:
    def __init__(self, data_loader):
        self.data_loader = data_loader
        self.client = OpenAI(
            api_key=config.OPENAI_API_KEY,
            base_url=config.OPENAI_BASE_URL
        )
        self._nutrition_knowledge = self._load_nutrition_knowledge()

    def _load_nutrition_knowledge(self) -> str:
        return """
# 营养知识库

## 食物嘌呤含量分类 (mg/100g)
- **低嘌呤 (< 50mg)**: 牛奶、鸡蛋、大部分蔬菜、水果
- **中嘌呤 (50-150mg)**: 豆类、豆制品、鱼类、鸡肉、猪肉
- **高嘌呤 (> 150mg)**: 动物内脏、海鲜、浓肉汤、啤酒

## 高血压饮食原则
- 每日盐摄入量 < 5g
- 优先选择: 芹菜、菠菜、香蕉等富钾食物
- 避免: 腊肉、咸鱼、酱菜等高钠食品

## 糖尿病饮食原则
- 优选低GI食材 (GI < 55)
- 控制碳水化合物总量
- 优先选择: 燕麦、糙米、全麦面包、绿叶蔬菜

## 低GI食材推荐
- 燕麦、荞麦、糙米
- 豆类及豆制品
- 绿叶蔬菜: 菠菜、油菜、芹菜
- 水果: 苹果、梨、橙子、草莓

## 食材功效
- **苦瓜**: 降血糖、清热解毒
- **洋葱**: 降血脂、扩张血管
- **黑木耳**: 降血压、预防血栓
- **山药**: 健脾养胃、降低血糖
- **薏米**: 利水渗湿、美白肌肤
"""

    def ask(
        self,
        question: str,
        family_id: Optional[int] = None,
        history: List[Dict[str, str]] = None
    ) -> ChatResponse:
        try:
            # 优化：简单意图识别，判断是否需要家庭上下文
            personal_keywords = ["家", "我", "爸", "妈", "宝", "能不能", "适不适合", "推荐"]
            needs_profile = any(keyword in question for keyword in personal_keywords)

            # 只有在需要时，才注入极其消耗 Token 的家庭档案
            actual_family_id = family_id if needs_profile else None
            context = self._build_context(actual_family_id)

            messages = [
                {
                    "role": "system",
                    "content": f"""你是一个专业的营养健康顾问。请根据以下知识库和用户家庭档案信息，用中文回答用户的问题。
回答要专业、温和、有帮助。

{context}

回答格式要求:
1. 先直接回答问题
2. 如有针对用户家庭的具体建议，请特别说明
3. 引用相关营养学依据
4. 保持回答简洁明了，避免过于专业的术语"""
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

            response = self.client.chat.completions.create(
                model=config.LLM_MODEL,
                messages=messages,
                temperature=0.7,
                max_tokens=1000
            )

            answer = response.choices[0].message.content

            sources = self._extract_sources(question)

            return ChatResponse(
                answer=answer,
                sources=sources
            )

        except Exception as e:
            logger.error(f"RAG问答失败: {e}")
            return ChatResponse(
                answer=f"抱歉，处理您的问题时遇到了技术问题。请稍后再试或联系管理员。",
                sources=[]
            )

    def _build_context(self, family_id: Optional[int]) -> str:
        context_parts = [self._nutrition_knowledge]

        if family_id:
            family_info = self.data_loader.get_family_info(family_id)
            if family_info:
                context_parts.append("\n# 用户家庭档案信息")
                context_parts.append(f"家庭名称: {family_info.get('family_name', '未知')}")
                context_parts.append(f"厨房设备: {', '.join(family_info.get('kitchen_appliances', []))}")

                members = family_info.get("members", [])
                if members:
                    context_parts.append("\n## 家庭成员健康档案")
                    for member in members:
                        context_parts.append(f"\n### {member.get('role_name', '未知')}")
                        context_parts.append(f"- 性别: {'男' if member.get('gender') == 1 else '女'}")
                        context_parts.append(f"- 身高: {member.get('height', 0)}cm")
                        context_parts.append(f"- 体重: {member.get('weight', 0)}kg")

                        special_stage = member.get("special_stage", 0)
                        stage_map = {1: "备孕期", 2: "孕期", 3: "哺乳期", 4: "婴幼儿期", 5: "儿童期", 6: "青春期", 7: "成年期", 8: "中老年期"}
                        context_parts.append(f"- 特殊阶段: {stage_map.get(special_stage, '成年期')}")

                        chronic = member.get("chronic_diseases", [])
                        if chronic:
                            context_parts.append(f"- 慢性病: {', '.join(chronic)}")

                        allergens = member.get("allergens", [])
                        if allergens:
                            context_parts.append(f"- 过敏原: {', '.join(allergens)}")

                        prefs = member.get("cuisine_prefs", [])
                        if prefs:
                            context_parts.append(f"- 饮食偏好: {', '.join(prefs)}")

                        latest_fbg = member.get("latest_fbg")
                        if latest_fbg:
                            context_parts.append(f"- 最新空腹血糖: {latest_fbg} mmol/L")

                        latest_sbp = member.get("latest_sbp")
                        latest_dbp = member.get("latest_dbp")
                        if latest_sbp and latest_dbp:
                            context_parts.append(f"- 最新血压: {latest_sbp}/{latest_dbp} mmHg")

        return "\n".join(context_parts)

    def _extract_sources(self, question: str) -> List[str]:
        keywords = []
        if "嘌呤" in question or "痛风" in question:
            keywords.append("嘌呤含量表")
        if "血压" in question or "高血压" in question:
            keywords.append("高血压饮食原则")
        if "血糖" in question or "糖尿病" in question:
            keywords.append("糖尿病饮食原则")
        if "GI" in question or "升糖" in question:
            keywords.append("低GI食材推荐")

        return keywords if keywords else ["营养知识库"]


class VectorStore:
    def __init__(self):
        self.embeddings = []

    def add_texts(self, texts: List[str]):
        pass

    def similarity_search(self, query: str, k: int = 5) -> List[str]:
        return []


rag_service: Optional[RAGService] = None


def get_rag_service(data_loader) -> RAGService:
    global rag_service
    if rag_service is None:
        rag_service = RAGService(data_loader)
    return rag_service
