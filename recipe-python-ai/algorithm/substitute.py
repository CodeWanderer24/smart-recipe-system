"""
智能替换引擎模块 (Substitute Engine)
主要职责：
当用户对推荐出来的某道菜或某个食材不满意时，提供“换一换”功能。
核心逻辑：
1. 食谱替换：寻找同主要食材品类（如猪肉换牛肉）、热量相近、且绝对符合全家过敏原红线的菜品。
2. 食材替换：在同品类库中寻找营养价值、热量相近的安全替代食材。
"""

import logging
import json
import pandas as pd
from typing import Optional, Dict, Any

# 引入响应所需的 Pydantic 严格数据模型
from schemas import SubstituteResponse, RecipeDetail

logger = logging.getLogger(__name__)


class RecipeSubstitute:
    """
    食谱与食材替换服务类
    依赖 DataLoader 从内存中获取全量的食谱和食材数据用于遍历匹配。
    """

    def __init__(self, data_loader):
        self.data_loader = data_loader

    def find_substitute(
            self,
            original_recipe: Dict[str, Any],
            family_info: Dict[str, Any]
    ) -> Optional[SubstituteResponse]:
        """
        寻找整道菜的替代方案。

        业务规则：
        1. 必须包含与原菜品同大类的主食材（如：原来是肉类菜，替换后也必须要有肉类）。
        2. 热量偏差不能超过 150 kcal，避免破坏原先 AI 规划好的大盘营养结构。
        3. 必须通过当前家庭成员的过敏原绝对红线检查。
        4. 综合热量相似度、烹饪难度、健康标志进行加权打分，返回最优解。
        """

        # 1. 查询原食谱的食材组成
        original_ingredients = self.data_loader.get_ingredients_for_recipe(original_recipe["id"])

        if not original_ingredients:
            return None

        # 2. 启发式寻找“主食材” (Main Ingredient)
        # 优先级：优先认为 肉类、海鲜、禽类 为一桌菜的灵魂主食材
        main_ingredient = None
        for ing in original_ingredients:
            category = ing.get("category", "")
            if category in ["肉类", "海鲜", "禽类"]:
                main_ingredient = ing
                break

        # 如果没有肉蛋海鲜（比如纯素菜），则退而求其次，默认第一项食材为主食材
        if not main_ingredient:
            main_ingredient = original_ingredients[0]

        # 提取原食谱的参考基准指标
        original_kcal = original_recipe.get("total_kcal", 500)
        original_category = main_ingredient.get("category", "")

        # 拿到内存中全量启用的候选食谱库
        all_recipes = self.data_loader.recipe_df.to_dict("records")

        candidates = []
        # 3. 开始遍历并过滤候选菜品池
        for recipe in all_recipes:
            # 过滤掉自己
            if recipe["id"] == original_recipe["id"]:
                continue

            # 硬规则 A：热量差异过大则一票否决
            kcal_diff = abs(recipe.get("total_kcal", 500) - original_kcal)
            if kcal_diff > 150:
                continue

            # 硬规则 B：必须包含相同大类的食材（保证菜品结构的一致性）
            recipe_ingredients = self.data_loader.get_ingredients_for_recipe(recipe["id"])
            has_same_category = any(
                ing.get("category") == original_category
                for ing in recipe_ingredients
            )

            if not has_same_category:
                continue

            # 硬规则 C：过敏原安全排查
            # 先提取全家的过敏原并集
            family_allergens = set()
            for member in family_info.get("members", []):
                if member.get("allergens"):
                    family_allergens.update(member.get("allergens"))

            # 遍历候选菜品的每一个食材，看是否触碰过敏原
            is_safe = True
            for ing in recipe_ingredients:
                ing_detail = self.data_loader.get_ingredient_by_id(ing["ingredient_id"])
                if not ing_detail:
                    continue

                # 解析食材的过敏原标签 (容错处理 JSON 字符串格式)
                allergen_tags = ing_detail.get("allergen_tags", [])
                if isinstance(allergen_tags, str):
                    try:
                        allergen_tags = json.loads(allergen_tags)
                    except (json.JSONDecodeError, TypeError):
                        allergen_tags = []

                ingredient_allergen_set = set(allergen_tags) if isinstance(allergen_tags, list) else set()

                # 集合取交集，有交集说明存在过敏风险，直接一票否决这道菜
                if family_allergens & ingredient_allergen_set:
                    is_safe = False
                    break

            if not is_safe:
                continue

            # 4. 对符合硬条件的菜品进行软打分 (Scoring)
            # 维度一：热量越接近，分数越高
            kcal_similarity = 1 - (kcal_diff / original_kcal) if original_kcal > 0 else 0

            # 维度二：难度偏好。如果不比原食谱难，则给予奖励系数 (1.2)
            difficulty_preference = 1.0
            if recipe.get("difficulty_level", 1) <= original_recipe.get("difficulty_level", 1):
                difficulty_preference = 1.2

            # 维度三：健康附加分。低钠、低GI 菜品予以鼓励提权
            health_bonus = 1.0
            if recipe.get("is_high_sodium") == 0:
                health_bonus += 0.1
            if recipe.get("is_high_gi") == 0:
                health_bonus += 0.1

            # 计算总分
            total_score = kcal_similarity * difficulty_preference * health_bonus

            candidates.append({
                "recipe": recipe,
                "score": total_score
            })

        # 5. 结果处理
        if not candidates:
            logger.warning(f"未找到合适的替代食谱: {original_recipe.get('recipe_name')}")
            return None

        # 按总分降序排序，取最高分作为最佳替代品
        candidates.sort(key=lambda x: x["score"], reverse=True)
        best = candidates[0]

        reason = f"热量相近({original_kcal}→{best['recipe'].get('total_kcal')}kcal)"

        # =========================================================================
        # 数据清洗工厂函数 (Data Cleaning Factory)
        # 解决 Pandas DataFrame to Dict 后，数据类型与 Pydantic 强校验不兼容的问题。
        # =========================================================================
        def clean_recipe_dict_for_pydantic(recipe_dict: Dict[str, Any]) -> Dict[str, Any]:
            cleaned = recipe_dict.copy()

            # 1. 字段名映射：数据库的主键是 'id'，但前端/模型别名需要 'recipeId'
            if 'id' in cleaned:
                cleaned['recipeId'] = cleaned.pop('id')

            # 2. 类型清洗：将数据库中存储的 JSON 字符串或 None 还原为 Python 空列表
            # 否则 Pydantic 会报错: "value is not a valid list"
            for key in ['suit_special_stage', 'cooking_steps']:
                value = cleaned.get(key)
                if isinstance(value, str):
                    try:
                        cleaned[key] = json.loads(value)
                    except (json.JSONDecodeError, TypeError):
                        cleaned[key] = []
                elif value is None:
                    cleaned[key] = []

            # 3. 脏数据清洗：处理 req_appliance (要求厨具) 字段。
            # Pandas 经常会把空值变成 float 类型的 NaN，这里需要转换为 None。
            appliance = cleaned.get("req_appliance")
            clean_appliance = None
            if appliance is not None and not pd.isna(appliance):
                app_str = str(appliance).strip()
                # 排除各种无意义的空字符和纯数字误填
                if app_str.lower() not in ("nan", "none", "null", "") and not app_str.replace('.', '', 1).isdigit():
                    clean_appliance = app_str
            cleaned["req_appliance"] = clean_appliance

            return cleaned

        # 6. 使用清洗工厂处理原数据和替补数据
        original_cleaned = clean_recipe_dict_for_pydantic(original_recipe)
        substitute_cleaned = clean_recipe_dict_for_pydantic(best["recipe"])

        # ✅ 将清洗后的字典传入 Pydantic 模型实例进行最后把关和对象构建
        return SubstituteResponse(
            original_recipe=original_cleaned,
            substitute_recipe=substitute_cleaned,
            reason=reason
        )

    def find_ingredient_substitute(
            self,
            ingredient_id: int,
            family_info: Dict[str, Any]
    ) -> Optional[Dict[str, Any]]:
        """
        寻找单一食材的替代品。
        适用场景：菜谱没问题，但恰好有家人对其中某种配菜过敏，或者家里没有某种特定食材。

        业务规则：
        1. 必须是同大类食材 (如 蔬菜换蔬菜)。
        2. 必须避开全家人的过敏原和宗教禁忌。
        3. 按热量差异排序，热量越接近得分越高。
        """
        ingredient = self.data_loader.get_ingredient_by_id(ingredient_id)
        if not ingredient:
            return None

        ingredient_name = ingredient.get("name", "")
        category = ingredient.get("category", "")

        # 预留扩展：如果有专门的替换标签关联，可以优先使用
        substitute_tags = ingredient.get("substitute_tags", [])
        if isinstance(substitute_tags, str):
            import json
            try:
                substitute_tags = json.loads(substitute_tags)
            except json.JSONDecodeError:
                substitute_tags = []

        all_ingredients = self.data_loader.ingredient_df.to_dict("records")

        # 1. 提取家庭红线禁忌
        family_allergens = set()
        family_chronic = set()
        family_religious = set()

        for member in family_info.get("members", []):
            family_allergens.update(member.get("allergens", []))
            family_chronic.update(member.get("chronic_diseases", []))
            religious = member.get("religious_diet", "NONE")
            if religious and religious != "NONE":
                family_religious.add(religious)

        candidates = []
        # 2. 遍历全量食材库
        for ing in all_ingredients:
            # 排除自己
            if ing["id"] == ingredient_id:
                continue

            # 必须同大类
            if category != ing.get("category", ""):
                continue

            # 3. 校验过敏原红线
            allergen_tags = ing.get("allergen_tags", [])
            if isinstance(allergen_tags, str):
                import json
                try:
                    allergen_tags = json.loads(allergen_tags)
                except json.JSONDecodeError:
                    allergen_tags = []

            ingredient_allergen_set = set(allergen_tags) if isinstance(allergen_tags, list) else set()
            if family_allergens & ingredient_allergen_set:
                continue

            # 4. 校验宗教禁忌红线 (如清真不吃猪肉成分)
            religious_tags = ing.get("religious_tags", [])
            if isinstance(religious_tags, str):
                import json
                try:
                    religious_tags = json.loads(religious_tags)
                except json.JSONDecodeError:
                    religious_tags = []

            ingredient_religious_set = set(religious_tags) if isinstance(religious_tags, list) else set()
            if family_religious & ingredient_religious_set:
                continue

            # 5. 计算热量相似度 (差值越小，相似度越接近 1)
            kcal_diff = abs(ing.get("energy_kcal", 0) - ingredient.get("energy_kcal", 0))
            # 设置一个基础容差范围为100kcal
            kcal_similarity = max(0, 1 - kcal_diff / 100)

            candidates.append({
                "ingredient": ing,
                "kcal_similarity": kcal_similarity,
                "name": ing.get("name"),
                "category": ing.get("category"),
                "energy_kcal": ing.get("energy_kcal"),
                "substitute_tags": ing.get("substitute_tags", [])
            })

        if not candidates:
            return None

        # 6. 按照热量相似度从高到低排序，取最接近的食材
        candidates.sort(key=lambda x: x["kcal_similarity"], reverse=True)

        return {
            "original": ingredient,
            "substitute": candidates[0]["ingredient"],
            "reason": "基于热量相似度和饮食限制的推荐"
        }