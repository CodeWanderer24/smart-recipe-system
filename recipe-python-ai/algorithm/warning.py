"""
交通灯预警引擎模块 (Traffic Light Warning Engine)
主要职责：
模拟临床营养学中的“交通灯”标识体系，对食谱与家庭成员的健康画像进行精准匹配。
- 🔴 红灯 (RED)：绝对禁忌（如严重过敏、加重慢病的因素），不建议食用。
- 🟡 黄灯 (YELLOW)：相对禁忌或偏好不符（如热量偏高、含不爱吃的挑食食材），可少量食用或建议替换。
- 🟢 绿灯 (GREEN)：完全符合健康与偏好要求，安全推荐。
"""

import logging
from typing import List, Dict, Any, Optional, Tuple
from enum import Enum

logger = logging.getLogger(__name__)


class WarningColor(str, Enum):
    """
    预警级别枚举 (交通灯颜色)
    """
    RED = "RED"  # 绝对禁忌：过敏、慢病高危指标超标、违反宗教禁忌
    YELLOW = "YELLOW"  # 相对提醒：减脂期热量偏高、孕妇偏辣、含挑食忌口食材
    GREEN = "GREEN"  # 适合食用：没有任何冲突


class WarningType:
    """
    预警原因类型常量，用于前端分类展示图标或聚合分析
    """
    ALLERGEN = "过敏原"
    CHRONIC_HIGH_SODIUM = "高钠"
    CHRONIC_HIGH_GI = "高GI"
    CHRONIC_HIGH_PURINE = "高嘌呤"
    PICKY_EATING = "忌口食材"
    RELIGIOUS_DIET = "宗教禁忌"


class TrafficLightWarning:
    """
    交通灯预警核心逻辑类
    基于配置的规则引擎，交叉比对【食谱营养指标/食材属性】与【用户健康画像】。
    """

    # 🔴 红灯规则库：一旦命中，说明该食谱对该病患存在极高风险
    RED_RULES = [
        {
            "disease": "GOUT",  # 痛风
            "trigger": "high_purine",  # 触发条件：高嘌呤
            "threshold": 100,  # 阈值：>100mg/100g
            "unit": "mg/100g",
            "message": "痛风患者禁食高嘌呤食物"
        },
        {
            "disease": "HYPERTENSION",  # 高血压
            "trigger": "is_high_sodium",  # 触发条件：数据库标记为高钠(>800mg/100g)
            "value": 1,
            "message": "高血压患者禁食高钠食品"
        },
        {
            "disease": "DIABETES_2",  # 2型糖尿病
            "trigger": "is_high_gi",  # 触发条件：数据库标记为高升糖指数(>70)
            "value": 1,
            "message": "糖尿病患者禁食高GI食品"
        },
    ]

    # 🟡 黄灯规则库：命中后不强制拦截，但会给用户提供饮食注意提醒
    YELLOW_RULES = [
        {
            "disease": "HYPERTENSION",
            "trigger": "medium_sodium",
            "threshold": 300,
            "unit": "mg/100g",
            "message": "高血压患者宜控制钠摄入"
        },
        {
            "disease": "DIABETES_2",
            "trigger": "medium_gi",
            "threshold": 55,
            "unit": "GI值",
            "message": "糖尿病患者宜选择低GI食材"
        },
        {
            "disease": "OBESITY",  # 肥胖/减脂人群
            "trigger": "high_calorie",
            "threshold": 500,
            "unit": "kcal/人份",
            "message": "减脂期宜控制热量摄入"
        },
        {
            "disease": "PREGNANT",  # 特殊阶段：孕妇
            "trigger": "spicy_high",
            "threshold": 4,  # 辣度(0-5)，大于等于4触发
            "message": "孕妇宜清淡，避免过辣"
        },
    ]

    def __init__(self, data_loader):
        # 依赖注入数据加载器，用于获取缓存中的食材明细、成分标签等
        self.data_loader = data_loader

    def check_recipe_for_member(
            self,
            recipe: Dict[str, Any],
            member: Dict[str, Any]
    ) -> Dict[str, Any]:
        """
        核心方法：针对单个家庭成员，评估单个食谱的交通灯颜色，并收集所有警告信息。

        执行顺序及短路逻辑：
        1. 检查慢病红线 (命中直接返回 RED)
        2. 检查慢病/目标黄线 (记录警告，当前底色标黄)
        3. 检查过敏原 (若命中则底色升级为 RED)
        4. 检查挑食偏好 (记录警告，若无更高风险则底色标黄)
        5. 检查宗教禁忌 (若命中则底色升级为 RED)
        """
        warnings = []
        overall_color = WarningColor.GREEN
        primary_reason = "适合"

        # 提取用户的健康和偏好设定
        allergens = set(member.get("allergens", []))
        chronic_diseases = set(member.get("chronic_diseases", []))
        picky_eating = set(member.get("picky_eating_list", []))
        religious_diet = member.get("religious_diet", "NONE")
        special_stage = member.get("special_stage", 0)

        recipe_id = recipe.get("id")
        if recipe_id:
            recipe_id = int(recipe_id)

        # 1. 检查红灯慢病规则（最高优先级，命中即短路返回）
        red_result = self._check_red_rules(recipe, member, chronic_diseases)
        if red_result:
            return red_result

        # 2. 检查黄灯提醒规则（不阻断，收集所有警告）
        yellow_result = self._check_yellow_rules(
            recipe, member, chronic_diseases, special_stage
        )
        if yellow_result:
            warnings.extend(yellow_result)
            if yellow_result[0]["color"] == WarningColor.YELLOW:
                overall_color = WarningColor.YELLOW
                primary_reason = yellow_result[0]["reason"]

        # 3. 检查过敏原（只要包含过敏原，全局状态强制升级为红灯）
        if allergens and overall_color != WarningColor.RED:
            allergen_warnings = self._check_allergens(recipe, member, allergens)
            if allergen_warnings:
                for aw in allergen_warnings:
                    if aw["color"] == WarningColor.RED:
                        overall_color = WarningColor.RED
                        primary_reason = aw["reason"]
                        warnings.insert(0, aw)  # 红灯警告置顶
                        break
                    elif aw["color"] == WarningColor.YELLOW:
                        # 理论上过敏原都是红灯，这里保留防范性兼容
                        if overall_color == WarningColor.GREEN:
                            overall_color = WarningColor.YELLOW
                            primary_reason = aw["reason"]
                        warnings.append(aw)

        # 4. 检查挑食忌口（黄灯级别警告，不升级为红灯）
        if picky_eating and overall_color != WarningColor.RED:
            picky_warnings = self._check_picky_eating(recipe, picky_eating)
            for pw in picky_warnings:
                warnings.append(pw)

        # 5. 检查宗教饮食禁忌（与过敏原一样，视为绝对红线）
        if religious_diet and religious_diet != "NONE" and overall_color != WarningColor.RED:
            religious_warning = self._check_religious_diet(recipe, religious_diet)
            if religious_warning:
                overall_color = WarningColor.RED
                primary_reason = religious_warning["reason"]
                warnings.insert(0, religious_warning)

        return {
            "member_id": member.get("member_id"),
            "role_name": member.get("role_name"),
            "color": overall_color,
            "reason": primary_reason,
            "warnings": warnings
        }

    def _check_red_rules(
            self,
            recipe: Dict[str, Any],
            member: Dict[str, Any],
            chronic_diseases: set
    ) -> Optional[Dict[str, Any]]:
        """遍历并检查内置的慢病红线规则库"""
        for rule in self.RED_RULES:
            disease = rule["disease"]
            # 如果成员没有该疾病，直接跳过该规则
            if disease not in chronic_diseases:
                continue

            trigger = rule["trigger"]

            # 判定：高钠标志 (高血压)
            if trigger == "is_high_sodium" and recipe.get("is_high_sodium") == 1:
                return {
                    "member_id": member.get("member_id"),
                    "role_name": member.get("role_name"),
                    "color": WarningColor.RED,
                    "reason": rule["message"],
                    "warnings": [{
                        "type": WarningType.CHRONIC_HIGH_SODIUM,
                        "color": WarningColor.RED,
                        "reason": rule["message"],
                        "detail": f"菜品标记为高钠（高血压患者禁食）"
                    }]
                }

            # 判定：高GI标志 (糖尿病)
            if trigger == "is_high_gi" and recipe.get("is_high_gi") == 1:
                return {
                    "member_id": member.get("member_id"),
                    "role_name": member.get("role_name"),
                    "color": WarningColor.RED,
                    "reason": rule["message"],
                    "warnings": [{
                        "type": WarningType.CHRONIC_HIGH_GI,
                        "color": WarningColor.RED,
                        "reason": rule["message"],
                        "detail": f"菜品标记为高GI（糖尿病患者禁食）"
                    }]
                }

            # 判定：高嘌呤数值比较 (痛风)
            if trigger == "high_purine":
                recipe_id = recipe.get("id")
                if recipe_id:
                    max_purine = self._get_recipe_max_purine(int(recipe_id))
                    if max_purine and max_purine > rule["threshold"]:
                        return {
                            "member_id": member.get("member_id"),
                            "role_name": member.get("role_name"),
                            "color": WarningColor.RED,
                            "reason": rule["message"],
                            "warnings": [{
                                "type": WarningType.CHRONIC_HIGH_PURINE,
                                "color": WarningColor.RED,
                                "reason": rule["message"],
                                "detail": f"菜品嘌呤含量 {max_purine}mg/100g（痛风患者禁食）"
                            }]
                        }

        return None

    def _check_yellow_rules(
            self,
            recipe: Dict[str, Any],
            member: Dict[str, Any],
            chronic_diseases: set,
            special_stage: int
    ) -> List[Dict[str, Any]]:
        """检查营养与偏好相关的黄线软提醒"""
        warnings = []

        # 特殊阶段：2代表孕妇。判定标准为食谱辣度超标。
        if special_stage == 2:
            spiciness = recipe.get("spiciness_level", 0)
            if spiciness >= 4:
                warnings.append({
                    "type": "孕期饮食",
                    "color": WarningColor.YELLOW,
                    "reason": "孕妇宜清淡，避免过辣",
                    "detail": f"菜品辣度 {spiciness}/5"
                })

        # 提取健康目标 (如：减脂 FAT_LOSS)
        health_goals = set(member.get("health_goals") or [])

        # 只要患有脂肪肝，或者当前健康目标是减脂，都触发高脂高热量的黄灯警告
        if "FATTY_LIVER" in chronic_diseases or "FAT_LOSS" in health_goals:
            kcal = recipe.get("total_kcal", 0)
            fat = recipe.get("fat_g", 0)
            if kcal > 500 or fat > 15:
                warnings.append({
                    "type": "高脂高热量预警",
                    "color": WarningColor.YELLOW,
                    "reason": "减脂/脂肪肝宜控油控卡",
                    "detail": f"菜品热量 {kcal}kcal，脂肪 {fat}g 偏高"
                })

        return warnings

    def _check_allergens(
            self,
            recipe: Dict[str, Any],
            member: Dict[str, Any],
            allergens: set
    ) -> List[Dict[str, Any]]:
        """
        过敏原深度检查：
        遍历食谱对应的每一个底层食材，检查食材的 allergen_tags 是否与成员过敏原集合有交集。
        """
        warnings = []

        recipe_id = recipe.get("id")
        if not recipe_id:
            return warnings

        # 查出组成这道菜的所有食材清单
        ingredients = self.data_loader.get_ingredients_for_recipe(int(recipe_id))

        for ing in ingredients:
            # 查出每个食材的详尽档案（包含各类标签）
            ingredient_detail = self.data_loader.get_ingredient_by_id(ing["ingredient_id"])
            if not ingredient_detail:
                continue

            # 容错处理：解析可能为字符串格式的 JSON 标签数组
            allergen_tags = ingredient_detail.get("allergen_tags", [])
            if isinstance(allergen_tags, str):
                try:
                    import json
                    allergen_tags = json.loads(allergen_tags)
                except (json.JSONDecodeError, TypeError):
                    allergen_tags = []

            ingredient_allergen_set = set(allergen_tags) if isinstance(allergen_tags, list) else set()

            # 取交集，有重合说明命中过敏原
            intersecting = allergens & ingredient_allergen_set

            if intersecting:
                ing_name = ingredient_detail.get("name", "未知食材")
                warnings.append({
                    "type": WarningType.ALLERGEN,
                    "color": WarningColor.RED,
                    "reason": f"含有过敏原: {', '.join(intersecting)}",
                    "detail": f"食材 '{ing_name}' 含有 {', '.join(intersecting)}"
                })
                break  # 一旦发现过敏原即可停止检查该菜（短路优化）

        return warnings

    def _check_picky_eating(
            self,
            recipe: Dict[str, Any],
            picky_eating: set
    ) -> List[Dict[str, Any]]:
        """
        忌口食材检查 (支持模糊匹配)：
        只要食材名称包含忌口词（如忌口"葱"，食材"洋葱"就会被命中）。
        """
        warnings = []

        recipe_id = recipe.get("id")
        if not recipe_id:
            return warnings

        ingredients = self.data_loader.get_ingredients_for_recipe(int(recipe_id))

        for ing in ingredients:
            ingredient_name = ing.get("name", "")
            for picky_food in picky_eating:
                # 模糊字符串包含判断
                if picky_food in ingredient_name:
                    warnings.append({
                        "type": WarningType.PICKY_EATING,
                        "color": WarningColor.YELLOW,
                        "reason": f"含忌口食材: {picky_food}",
                        "detail": f"食材 '{ingredient_name}' 在忌口列表中"
                    })
                    break

        return warnings

    def _check_religious_diet(
            self,
            recipe: Dict[str, Any],
            religious_diet: str
    ) -> Optional[Dict[str, Any]]:
        """
        宗教饮食禁忌检查（如清真、全素食等）：
        匹配食材标签体系中的 religious_tags。
        """
        recipe_id = recipe.get("id")
        if not recipe_id:
            return None

        ingredients = self.data_loader.get_ingredients_for_recipe(int(recipe_id))

        for ing in ingredients:
            ingredient_detail = self.data_loader.get_ingredient_by_id(ing["ingredient_id"])
            if not ingredient_detail:
                continue

            religious_tags = ingredient_detail.get("religious_tags", [])
            if isinstance(religious_tags, str):
                try:
                    import json
                    religious_tags = json.loads(religious_tags)
                except (json.JSONDecodeError, TypeError):
                    religious_tags = []

            ingredient_religious_set = set(religious_tags) if isinstance(religious_tags, list) else set()

            # 成员的宗教标签存在于食材的宗教标签集合中，表示触犯禁忌
            if religious_diet in ingredient_religious_set:
                ing_name = ingredient_detail.get("name", "未知食材")
                return {
                    "type": WarningType.RELIGIOUS_DIET,
                    "color": WarningColor.RED,
                    "reason": f"违反宗教饮食禁忌: {religious_diet}",
                    "detail": f"食材 '{ing_name}' 包含 {religious_diet} 禁忌成分"
                }

        return None

    def _get_recipe_max_purine(self, recipe_id: int) -> Optional[float]:
        """
        获取一道菜中嘌呤最高成分的含量。
        为避免文件顶部发生循环导入 (Circular Import)，这里使用局部延迟导入 HardFilter。
        """
        from algorithm.hard_filter import HardFilter
        hf = HardFilter(self.data_loader)
        # 调用 HardFilter 的方法计算最高嘌呤
        return hf._build_recipe_purine_max(recipe_id)

    def batch_check_recipes_for_family(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any]
    ) -> List[Dict[str, Any]]:
        """
        批量检查接口：
        评估一个菜品列表对一个家庭全体成员的合规性。返回各成员的判定明细，并推导全局颜色。
        """
        results = []
        members = family_info.get("members", [])

        for recipe in recipes:
            recipe_id = recipe.get("id")
            recipe_name = recipe.get("recipe_name", "未知")

            member_warnings = []
            # 依次检查家庭中的每一位成员
            for member in members:
                check_result = self.check_recipe_for_member(recipe, member)
                member_warnings.append({
                    "member_id": check_result["member_id"],
                    "role_name": check_result["role_name"],
                    "color": check_result["color"],
                    "reason": check_result["reason"]
                })

            # 聚合计算这道菜的整体颜色：只要有一人红灯即红灯，无红灯有一人黄灯即黄灯。
            overall_color = WarningColor.GREEN
            for mw in member_warnings:
                if mw["color"] == WarningColor.RED:
                    overall_color = WarningColor.RED
                    break  # 全局最差情况已达成，跳出
                elif mw["color"] == WarningColor.YELLOW and overall_color == WarningColor.GREEN:
                    overall_color = WarningColor.YELLOW

            results.append({
                "recipe_id": recipe_id,
                "recipe_name": recipe_name,
                "overall_color": overall_color,
                "member_warnings": member_warnings
            })

        return results

    def get_recipe_traffic_light(
            self,
            recipe: Dict[str, Any],
            family_info: Dict[str, Any]
    ) -> Dict[str, Any]:
        """
        对单道菜品生成面向前端展示的【全局交通灯摘要信息】。
        包含各个颜色的人数统计，可用于前端直观渲染："这道菜有 1人红灯, 2人绿灯"。
        """
        members = family_info.get("members", [])
        # 如果家庭没有成员，默认全部通过
        if not members:
            return {
                "recipe_id": recipe.get("id"),
                "color": WarningColor.GREEN,
                "reason": "适合家庭食用",
                "warnings": []
            }

        all_member_results = []
        for member in members:
            result = self.check_recipe_for_member(recipe, member)
            all_member_results.append(result)

        # 统计触发红黄灯的人数
        red_count = sum(1 for r in all_member_results if r["color"] == WarningColor.RED)
        yellow_count = sum(1 for r in all_member_results if r["color"] == WarningColor.YELLOW)

        # 根据短板效应提取主要拦截原因（优先呈现红灯原因）
        if red_count > 0:
            overall_color = WarningColor.RED
            red_member = next(r for r in all_member_results if r["color"] == WarningColor.RED)
            primary_reason = red_member["reason"]
        elif yellow_count > 0:
            overall_color = WarningColor.YELLOW
            yellow_member = next(r for r in all_member_results if r["color"] == WarningColor.YELLOW)
            primary_reason = yellow_member["reason"]
        else:
            overall_color = WarningColor.GREEN
            primary_reason = "适合家庭所有成员"

        return {
            "recipe_id": recipe.get("id"),
            "recipe_name": recipe.get("recipe_name"),
            "color": overall_color,
            "reason": primary_reason,
            "member_count": len(members),
            "red_count": red_count,
            "yellow_count": yellow_count,
            "green_count": len(members) - red_count - yellow_count,
            "member_details": all_member_results  # 附带详情，方便前端点击展开查阅
        }


# =========================================================================
# 单例模式导出模块
# =========================================================================

# 用于存放 TrafficLightWarning 的全局单例
traffic_light_warning: Optional[TrafficLightWarning] = None


def get_traffic_light_warning(data_loader) -> TrafficLightWarning:
    """
    获取交通灯预警引擎的单例对象 (Factory / Singleton Pattern)
    保证全局只维护一套规则解析器实例，降低内存消耗。
    """
    global traffic_light_warning
    if traffic_light_warning is None:
        traffic_light_warning = TrafficLightWarning(data_loader)
    return traffic_light_warning