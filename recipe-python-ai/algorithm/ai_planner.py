import json
import logging
from typing import List, Dict, Any, Optional, Tuple

from openai import OpenAI

from config import config
from schemas import (
    RecipeBasic,
    RecipeDetail,
    WarningInfo,
    RecommendResponse,
)

import pandas as pd

logger = logging.getLogger(__name__)


class AIPlanner:
    def __init__(self, data_loader):
        self.data_loader = data_loader
        self._client: Optional[OpenAI] = None

    @property
    def client(self) -> OpenAI:
        if self._client is None:
            self._client = OpenAI(
                api_key=config.OPENAI_API_KEY,
                base_url=config.OPENAI_BASE_URL
            )
        return self._client

    def _build_system_prompt(self) -> str:
        return """你是一个高级家庭营养师，擅长为中国家庭制定科学合理的膳食方案。

【核心能力】
1. 严格遵循饮食红线，绝不推荐对家庭成员健康有害的菜品
2. 根据家庭成员的年龄、性别、健康状况、生理阶段进行荤素搭配
3. 考虑烹饪时间和难度，选择适合家庭实际情况的菜品
4. 注重营养均衡，蛋白质、碳水化合物、维生素搭配合理
5. 充分考虑每个家庭成员的口味偏好、挑食清单、健康目标

【双轨制配餐模式】

模式A：基底+外挂（适合快餐/早餐场景）
- 基底：全家统一的主食或底汤（如杂粮饭、粥、面条）
- 外挂：为有特殊需求的成员搭配专属小菜
- 原则：一个公约数 + 多个个性化外挂

模式B：传统合餐（适合午餐/晚餐场景）
- 三菜一汤：荤素搭配、做法多样、营养均衡
- 原则：全家围坐共享相同菜品
- 汤品：清淡养胃为主

【家庭成员信息解读指南】

1. 慢性病（慢病）：
   - 高血压：避免高钠食物（咸菜、腊肉、酱油多的菜）
   - 糖尿病：选择低GI食物，控制碳水总量
   - 痛风/高尿酸：避免高嘌呤食物（海鲜、动物内脏、浓汤）
   - 高血脂：减少油腻，选择清蒸、煮、炖

2. 过敏史（过敏）：
   - 严格避免含过敏原的菜品
   - 注意交叉污染（如花生过敏避免花生油）

3. 特殊生理阶段：
   - 备孕期/孕期：补充叶酸、铁、钙，避免生冷
   - 哺乳期：增加蛋白质，避免回奶食物
   - 婴幼儿期：软烂易消化，避免整颗坚果
   - 儿童期：营养均衡，色彩丰富增加食欲
   - 中老年期：易消化，控制油盐，补钙

4. 生理指标：
   - 空腹血糖高：控制主食量，增加蔬菜
   - 血压高：低盐饮食，多吃富钾食物

5. 口味偏好：
   - 不吃辣：避免川菜、湘菜等辣味菜品
   - 喜辣：可适当选择微辣菜品
   - 喜甜：可适当增加甜味菜品
   - 清淡：少油少盐，避免重口味

6. 挑食清单：
   - 绝对避免推荐成员明确不喜欢的食材

【输出要求】
1. 只能使用提供的候选菜品池中的菜品ID，绝不能凭空捏造
2. 每道菜品的recipe_id必须是池中存在的有效ID
3. 必须且只能输出合法的 JSON，不要输出任何额外的解释、Markdown 符号或问候语
4. 仔细阅读候选池中的【风险标签】，避免为有健康问题的成员选择有风险的菜品
5. 在reason中说明为何选择这些菜品，以及如何照顾到每个家庭成员的需求

【Few-Shot 示例】（请严格模仿此格式）

示例输入：
【候选菜品池】
101: 番茄炒蛋 (素菜/主食, 家常菜, 180kcal, 难度1, 15min)
102: 红烧肉 (荤菜, 川菜, 450kcal, 难度3, 60min)[高钠 - 爸爸不宜]
103: 清蒸鲈鱼 (荤菜, 粤菜, 200kcal, 难度2, 25min)
104: 紫菜蛋花汤 (素菜/主食, 家常菜, 80kcal, 难度1, 10min)
105: 麻婆豆腐 (素菜/主食, 川菜, 220kcal, 难度2, 20min) [特辣]
106: 白灼菜心 (素菜/主食, 粤菜, 60kcal, 难度1, 10min)

【当前家庭情况】
家庭成员数: 3
爸爸(男) 【慢病: 高血压, 健康目标: 减脂】 [血压140/90] 菜系偏好: 川菜, 粤菜 口味: 清淡
妈妈(女) 【阶段: 哺乳期】[身高160cm/体重55kg] 菜系偏好: 家常菜, 粤菜 口味: 不吃辣
孩子(男) 【阶段: 儿童期】 [身高120cm/体重25kg] 菜系偏好: 家常菜 口味: 喜甜 挑食: 不吃香菜

厨房设备: 电饭煲, 炒锅, 蒸锅

示例输出：
{
    "mode_a": {
        "base_recipe_id": 101,
        "add_ons":[
            {"role": "爸爸", "recipe_id": 103, "reason": "高血压需低钠高蛋白，清蒸鲈鱼适合；同时满足减脂目标"},
            {"role": "妈妈", "recipe_id": 106, "reason": "哺乳期需要清淡营养，白灼菜心富含维生素且不上火"}
        ]
    },
    "mode_b": {
        "main_dishes": [103, 101, 106],
        "soup_recipe_id": 104,
        "reason": "三菜一汤搭配：清蒸鲈鱼(103)低钠高蛋白，适合爸爸高血压和减脂需求；番茄炒蛋(101)酸甜可口孩子爱吃，且不含香菜；白灼菜心(106)清淡解腻，适合哺乳期妈妈；紫菜蛋花汤(104)营养丰富易消化。避开红烧肉(高钠不适合爸爸)和麻婆豆腐(特辣不适合哺乳期妈妈和孩子)。"
    }
}

【JSON输出格式】
{
    "mode_a": {
        "base_recipe_id": 整数ID,
        "add_ons":[
            {"role": "成员角色名", "recipe_id": 整数ID, "reason": "选择理由（需结合成员健康状况、口味偏好说明）"}
        ]
    },
    "mode_b": {
        "main_dishes": [整数ID, 整数ID, 整数ID],
        "soup_recipe_id": 整数ID,
        "reason": "搭配理由（需详细说明如何照顾每个家庭成员的健康需求、口味偏好、生理阶段）"
    }
}"""

    def _build_candidate_pool_prompt(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any],
            recipe_warnings: Dict[int, List[Dict[str, Any]]] = None
    ) -> str:
        pool_lines = []
        for recipe in recipes:
            recipe_id = recipe.get("id")
            name = recipe.get("recipe_name", "未知")
            cuisine = recipe.get("cuisine_type", "")
            kcal = recipe.get("total_kcal", 0)
            spiciness = recipe.get("spiciness_level", 0)
            difficulty = recipe.get("difficulty_level", 1)
            prep_time = recipe.get("prep_time_min", 30)
            is_high_sodium = recipe.get("is_high_sodium", 0)
            is_high_gi = recipe.get("is_high_gi", 0)
            max_purine = recipe.get("max_purine_val", 0)

            ingredients = self.data_loader.get_ingredients_for_recipe(recipe_id)
            is_meat = any(ing.get("category") in ["肉类", "海鲜", "禽类"] for ing in ingredients)
            category_label = "荤菜" if is_meat else "素菜/主食"

            tags = []
            if is_high_sodium:
                tags.append("高钠")
            if is_high_gi:
                tags.append("高GI")
            if max_purine > 100:
                tags.append("高嘌呤")
            if spiciness >= 4:
                tags.append("特辣")
            elif spiciness >= 2:
                tags.append("微辣")

            if recipe_warnings and recipe_id in recipe_warnings:
                warning_tags = []
                for w in recipe_warnings[recipe_id]:
                    role = w.get("role_name", "")
                    reason = w.get("reason", "")
                    color = w.get("color", "")
                    if color == "RED":
                        warning_tags.append(f"{reason} - {role}不宜")
                    elif color == "YELLOW":
                        warning_tags.append(f"{reason} - {role}注意")
                tags.extend(warning_tags)

            tag_str = f" [{', '.join(tags)}]" if tags else ""
            pool_lines.append(
                f"{recipe_id}: {name} ({category_label}, {cuisine}, {kcal}kcal, 难度{difficulty}, {prep_time}min){tag_str}"
            )

        pool_text = "\n".join(pool_lines)

        member_lines = []
        for member in family_info.get("members", []):
            role = member.get("role_name", "未知")
            gender = member.get("gender", 0)
            gender_str = "男" if gender == 1 else "女"
            height = member.get("height", 0)
            weight = member.get("weight", 0)

            chronic = member.get("chronic_diseases", []) or []
            allergens = member.get("allergens", []) or []
            prefs = member.get("cuisine_prefs", []) or []
            health_goals = member.get("health_goals", []) or []
            picky_eating = member.get("picky_eating_list", []) or []

            # 口味偏好
            spiciness = member.get("spiciness_level", 3)
            sweetness = member.get("sweetness_level", 3)
            saltiness = member.get("saltiness_level", 3)

            # 生理指标
            latest_fbg = member.get("latest_fbg")
            latest_sbp = member.get("latest_sbp")
            latest_dbp = member.get("latest_dbp")
            special_stage = member.get("special_stage", 0)

            # 特殊阶段映射
            stage_map = {1: "备孕期", 2: "孕期", 3: "哺乳期", 4: "婴幼儿期", 5: "儿童期", 6: "青春期", 7: "成年期",
                         8: "中老年期"}
            special_stage_str = stage_map.get(special_stage, "")

            constraints = []
            if chronic:
                constraints.append(f"慢病: {', '.join(chronic)}")
            if allergens:
                constraints.append(f"过敏: {', '.join(allergens)}")
            if health_goals:
                constraints.append(f"健康目标: {', '.join(health_goals)}")
            if picky_eating:
                constraints.append(f"挑食: {', '.join(picky_eating)}")
            if special_stage_str:
                constraints.append(f"阶段: {special_stage_str}")

            # 生理指标
            metrics = []
            if height and weight:
                metrics.append(f"身高{height}cm/体重{weight}kg")
            if latest_fbg:
                metrics.append(f"空腹血糖{latest_fbg}")
            if latest_sbp and latest_dbp:
                metrics.append(f"血压{latest_sbp}/{latest_dbp}")

            # 口味偏好描述
            taste_prefs = []
            if spiciness <= 2:
                taste_prefs.append("不吃辣")
            elif spiciness >= 4:
                taste_prefs.append("喜辣")
            if sweetness >= 4:
                taste_prefs.append("喜甜")
            if saltiness <= 2:
                taste_prefs.append("清淡")

            member_desc = f"{role}({gender_str})"
            if constraints:
                member_desc += f" 【{', '.join(constraints)}】"
            if metrics:
                member_desc += f"[{', '.join(metrics)}]"
            if prefs and isinstance(prefs, list) and prefs:
                member_desc += f" 菜系偏好: {', '.join(prefs[:3])}"
            if taste_prefs:
                member_desc += f" 口味: {', '.join(taste_prefs)}"

            member_lines.append(member_desc)

        members_text = "\n".join(member_lines) if member_lines else "（暂无家庭成员信息）"

        # 厨房设备
        kitchen_appliances = family_info.get("kitchen_appliances", [])
        appliances_text = f"厨房设备: {', '.join(kitchen_appliances)}" if kitchen_appliances else "厨房设备: 基础厨具"

        prompt = f"""【候选菜品池】
{pool_text}

【当前家庭情况】
家庭成员数: {len(family_info.get('members', []))}
{members_text}

{appliances_text}

请根据上述信息，为该家庭生成双轨制配餐方案。注意：
1. 避开带有风险标签的菜品组合
2. 考虑每个成员的慢性病、过敏史、健康目标
3. 考虑成员的口味偏好（辣度、甜度、咸度）
4. 考虑特殊生理阶段（孕期、哺乳期、儿童期等）的营养需求
5. 考虑生理指标（血糖、血压）对饮食的限制
6. 考虑挑食清单，避免推荐成员不喜欢的食材"""
        return prompt

    def _call_llm(
            self,
            system_prompt: str,
            user_prompt: str,
            temperature: float = 0.3
    ) -> Optional[str]:
        if not config.OPENAI_API_KEY or config.OPENAI_API_KEY == "your_api_key_here":
            logger.warning("未配置 OpenAI API Key，使用规则引擎备选方案")
            return None

        try:
            response = self.client.chat.completions.create(
                model=config.LLM_MODEL,
                messages=[
                    {"role": "system", "content": system_prompt},
                    {"role": "user", "content": user_prompt}
                ],
                temperature=temperature,
                max_tokens=2000
            )
            return response.choices[0].message.content
        except Exception as e:
            logger.error(f"LLM 调用失败: {e}")
            return None

    def _parse_llm_response(
            self,
            response_text: str,
            recipes: List[Dict[str, Any]]
    ) -> Optional[Dict[str, Any]]:
        if not response_text:
            return None

        try:
            import re
            match = re.search(r'\{[\s\S]*\}', response_text)
            if not match:
                logger.error("LLM 返回的文本中未找到 JSON 对象")
                return None

            json_str = match.group(0)
            result = json.loads(json_str)
            validated = self._validate_recipe_ids(result, recipes)
            return validated
        except json.JSONDecodeError as e:
            logger.error(f"JSON 解析失败: {e}\n原文内容: {response_text[:500]}")
            return None

    def _validate_recipe_ids(
            self,
            result: Dict[str, Any],
            recipes: List[Dict[str, Any]]
    ) -> Dict[str, Any]:
        valid_ids = {r["id"] for r in recipes}

        validated = {"mode_a": None, "mode_b": None}

        if "mode_a" in result:
            ma = result["mode_a"]
            base_id = ma.get("base_recipe_id")
            if base_id and base_id in valid_ids:
                add_ons = []
                for ao in ma.get("add_ons", []):
                    rid = ao.get("recipe_id")
                    if rid and rid in valid_ids:
                        add_ons.append({
                            "role": ao.get("role", ""),
                            "recipe_id": rid,
                            "reason": ao.get("reason", "")
                        })
                validated["mode_a"] = {
                    "base_recipe_id": base_id,
                    "add_ons": add_ons
                }

        if "mode_b" in result:
            mb = result["mode_b"]
            main_ids = [
                rid for rid in mb.get("main_dishes", [])
                if rid in valid_ids
            ]
            soup_id = mb.get("soup_recipe_id")
            if soup_id and soup_id not in valid_ids:
                soup_id = None

            validated["mode_b"] = {
                "main_dishes": main_ids[:3],
                "soup_recipe_id": soup_id,
                "reason": mb.get("reason", "")
            }

        return validated

    def _fallback_by_rules(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any]
    ) -> Dict[str, Any]:
        if not recipes:
            return {"mode_a": None, "mode_b": None}

        recipes_sorted = sorted(recipes, key=lambda x: x.get("total_kcal", 0), reverse=True)

        staple_recipes = [r for r in recipes_sorted if r.get("total_kcal", 0) >= 200]
        light_recipes = [r for r in recipes_sorted if r.get("total_kcal", 0) < 200]

        base_recipe = staple_recipes[0] if staple_recipes else recipes_sorted[0]

        add_ons = []
        for member in family_info.get("members", [])[:3]:
            chronic = member.get("chronic_diseases", [])
            if chronic and light_recipes:
                add_ons.append({
                    "role": member.get("role_name", "成员"),
                    "recipe_id": light_recipes[0].get("id"),
                    "reason": f"适合{', '.join(chronic)}成员"
                })

        soup_recipes = [r for r in recipes if r.get("prep_time_min", 999) <= 30]
        main_dishes = recipes[:3] if len(recipes) >= 3 else recipes

        soup_id = soup_recipes[0].get("id") if soup_recipes else None

        return {
            "mode_a": {
                "base_recipe_id": base_recipe.get("id"),
                "add_ons": add_ons
            },
            "mode_b": {
                "main_dishes": [r.get("id") for r in main_dishes],
                "soup_recipe_id": soup_id,
                "reason": "规则引擎自动搭配"
            }
        }

    def _get_recipe_detail(self, recipe_id: int) -> Optional[Dict[str, Any]]:
        recipe = self.data_loader.get_recipe_by_id(recipe_id)
        if not recipe:
            return None

        ingredients = self.data_loader.get_ingredients_for_recipe(recipe_id)

        appliance = recipe.get("req_appliance")
        clean_appliance = None
        if appliance is not None:
            app_str = str(appliance).strip()
            # 过滤掉空值、nan，以及所有纯数字/浮点数
            if app_str.lower() not in ("nan", "none", "null", "") and not app_str.replace('.', '', 1).isdigit():
                clean_appliance = app_str

        return {
            "recipe_id": recipe.get("id"),
            "recipe_name": recipe.get("recipe_name"),
            "cover_url": recipe.get("cover_url"),
            "cuisine_type": recipe.get("cuisine_type"),
            "spiciness_level": recipe.get("spiciness_level", 0),
            "sweetness_level": recipe.get("sweetness_level", 3),
            "saltiness_level": recipe.get("saltiness_level", 3),
            "req_appliance": clean_appliance,  # ✅ 这里使用了真正的 clean_appliance
            "prep_time_min": recipe.get("prep_time_min", 30),
            "difficulty": recipe.get("difficulty_level", 1),
            "total_kcal": recipe.get("total_kcal", 0),
            "is_high_sodium": recipe.get("is_high_sodium", 0),
            "is_high_gi": recipe.get("is_high_gi", 0),
            "cooking_steps": [],
            "ingredients": ingredients
        }

    def _build_recipe_warnings(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any]
    ) -> Dict[int, List[Dict[str, Any]]]:
        from algorithm.hard_filter import HardFilter
        hf = HardFilter(self.data_loader)

        recipe_warnings: Dict[int, List[Dict[str, Any]]] = {}

        for recipe in recipes:
            recipe_id = recipe.get("id")
            warnings = []

            for member in family_info.get("members", []):
                check = hf.check_recipe_for_member(recipe, member)
                if check.get("warnings"):
                    warnings.extend(check["warnings"])

            if warnings:
                recipe_warnings[recipe_id] = warnings

        return recipe_warnings

    def plan_dual_mode(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any]
    ) -> RecommendResponse:
        logger.info("=" * 60)
        logger.info("开始双轨制配餐规划...")
        logger.info(f"候选菜品数: {len(recipes)}")
        logger.info("=" * 60)

        llm_response = None

        if recipes and len(recipes) >= 5:
            recipe_warnings = self._build_recipe_warnings(recipes, family_info)
            logger.info(f"预计算风险标签: {len(recipe_warnings)} 道菜有预警")

            system_prompt = self._build_system_prompt()
            user_prompt = self._build_candidate_pool_prompt(recipes, family_info, recipe_warnings)
            llm_response = self._call_llm(system_prompt, user_prompt)
            logger.info(f"LLM 返回: {llm_response[:200] if llm_response else 'None'}...")

        if llm_response:
            parsed = self._parse_llm_response(llm_response, recipes)
            if parsed:
                logger.info("LLM 方案解析成功")
            else:
                logger.warning("LLM 方案解析失败，切换到规则引擎")
                parsed = self._fallback_by_rules(recipes, family_info)
        else:
            logger.info("使用规则引擎备选方案")
            parsed = self._fallback_by_rules(recipes, family_info)

        mode_a_base = None
        mode_a_addons = {}
        mode_b_recipes = []
        all_warnings = []

        if parsed.get("mode_a"):
            ma = parsed["mode_a"]
            base_id = ma.get("base_recipe_id")
            if base_id:
                mode_a_base = self._get_recipe_detail(base_id)

            for ao in ma.get("add_ons", []):
                rid = ao.get("recipe_id")
                if rid:
                    detail = self._get_recipe_detail(rid)
                    if detail:
                        mode_a_addons[ao.get("role", "成员")] = detail

        if parsed.get("mode_b"):
            mb = parsed["mode_b"]
            all_ids = mb.get("main_dishes", [])
            if mb.get("soup_recipe_id"):
                all_ids.append(mb.get("soup_recipe_id"))

            for rid in all_ids:
                detail = self._get_recipe_detail(rid)
                if detail:
                    from algorithm.hard_filter import HardFilter
                    from schemas import RecipeDetail, RecipeWithWarning, WarningInfo, IngredientItem
                    hf = HardFilter(self.data_loader)
                    member_warnings = []
                    for member in family_info.get("members", []):
                        check = hf.check_recipe_for_member(detail, member)
                        if check.get("warnings"):
                            member_warnings.extend(check["warnings"])

                    # 将字典转换为 Pydantic 模型
                    ingredients = detail.get("ingredients", [])
                    ingredient_items = [
                        IngredientItem(
                            ingredient_id=ing.get("ingredient_id"),
                            name=ing.get("name"),
                            amount_g=ing.get("amount_g"),
                            category=ing.get("category")
                        ) for ing in ingredients
                    ]

                    recipe_detail = RecipeDetail(
                        recipe_id=detail.get("recipe_id"),
                        recipe_name=detail.get("recipe_name"),
                        cover_url=detail.get("cover_url"),
                        cuisine_type=detail.get("cuisine_type"),
                        spiciness_level=detail.get("spiciness_level"),
                        sweetness_level=detail.get("sweetness_level"),
                        saltiness_level=detail.get("saltiness_level"),
                        req_appliance=detail.get("req_appliance"),  # ✅ 这里直接使用 detail 里的干净数据即可
                        prep_time_min=detail.get("prep_time_min"),
                        difficulty=detail.get("difficulty"),
                        total_kcal=detail.get("total_kcal"),
                        is_high_sodium=detail.get("is_high_sodium"),
                        is_high_gi=detail.get("is_high_gi"),
                        cooking_steps=detail.get("cooking_steps", []),
                        ingredients=ingredient_items
                    )

                    warning_infos = [
                        WarningInfo(
                            member_id=w.get("member_id"),
                            role_name=w.get("role_name"),
                            color=w.get("color"),
                            reason=w.get("reason")
                        ) for w in member_warnings
                    ]

                    mode_b_recipes.append(RecipeWithWarning(
                        recipe=recipe_detail,
                        warnings=warning_infos,
                        score=0.0
                    ))

        logger.info("双轨制配餐规划完成")
        logger.info(
            f"  模式A: 基底={mode_a_base.get('recipe_name') if mode_a_base else '无'}, 外挂数={len(mode_a_addons)}")
        logger.info(f"  模式B: 菜品数={len(mode_b_recipes)}")
        if mode_b_recipes:
            for i, r in enumerate(mode_b_recipes):
                logger.info(f"    菜品[{i + 1}]: {r.recipe.recipe_name}, 食材数: {len(r.recipe.ingredients)}")
        logger.info("=" * 60)

        return RecommendResponse(
            mode_a_base=mode_a_base,
            mode_a_addons=mode_a_addons,
            mode_b_recipes=mode_b_recipes,
            all_warnings=all_warnings
        )

    def explain_recommendation(
            self,
            recipe_id: int,
            family_info: Dict[str, Any]
    ) -> str:
        recipe = self.data_loader.get_recipe_by_id(recipe_id)
        if not recipe:
            return "未找到该食谱"

        members = family_info.get("members", [])
        if not members:
            return f"推荐 {recipe.get('recipe_name')}，营养丰富，适合家庭食用"

        from algorithm.hard_filter import HardFilter
        hf = HardFilter(self.data_loader)

        suitable_members = []
        warn_members = []

        for member in members:
            check = hf.check_recipe_for_member(recipe, member)
            if check.get("warnings"):
                warn_members.append((member, check))
            else:
                suitable_members.append(member)

        parts = []
        if suitable_members:
            names = ", ".join([m.get("role_name", "成员") for m in suitable_members[:3]])
            parts.append(f"{names} 适合食用")

        if warn_members:
            for member, check in warn_members[:2]:
                warn = check.get("warnings", [{}])[0]
                parts.append(f"{member.get('role_name', '成员')}需注意: {warn.get('reason', '谨慎食用')}")

        return f"推荐 {recipe.get('recipe_name')}，{'；'.join(parts)}"


ai_planner: Optional[AIPlanner] = None


def get_ai_planner(data_loader) -> AIPlanner:
    global ai_planner
    if ai_planner is None:
        ai_planner = AIPlanner(data_loader)
    return ai_planner