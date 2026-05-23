"""
硬过滤引擎模块 (Hard Filter Engine)
主要职责：
在推荐流水线的最前端，执行“一票否决制”的绝对红线过滤。
利用 Pandas 的向量化计算能力，快速从上万道候选菜品中，剔除所有会引发成员过敏、
加重慢性病（如高血压高钠）、违背宗教信仰以及缺乏对应厨具的食谱。
"""

import logging
from typing import List, Dict, Any, Set, Optional

import pandas as pd

from schemas import MemberProfile

logger = logging.getLogger(__name__)


class HardFilter:
    """
    健康红线硬过滤组件
    支持两种输入模式：
    1. 字典格式 (Pull模式调用)
    2. Pydantic 模型格式 (Push模式调用)
    """

    def __init__(self, data_loader):
        # 注入 DataLoader 实例，用于获取内存中的 Pandas DataFrame 和缓存数据
        self.data_loader = data_loader

    def filter_by_family(self, family_info: Dict[str, Any]) -> List[Dict[str, Any]]:
        """
        [Pull模式入口] 基于家庭总览字典执行硬过滤
        常用于合餐场景(Mode B)：如果家中只要有一人对花生过敏，这顿全家合餐就绝对不能出现花生。
        """
        logger.info("=" * 60)
        logger.info("开始执行硬过滤（向量化优化版）...")
        logger.info("=" * 60)

        # 拷贝一份食谱数据副本，避免污染全局缓存
        recipe_df = self.data_loader.recipe_df.copy()
        initial_count = len(recipe_df)
        logger.info(f"原始食谱池: {initial_count} 道")

        # 提取全家所有成员的【禁忌并集】
        family_allergens = self._extract_family_allergens(family_info)
        family_chronic_diseases = self._extract_family_chronic_diseases(family_info)
        family_religious_diets = self._extract_family_religious_diets(family_info)
        family_picky_eating = self._extract_family_picky_eating(family_info)
        family_appliances = set(family_info.get("kitchen_appliances", []))

        logger.info(f"家庭红线禁忌:")
        logger.info(f"  - 过敏原: {family_allergens if family_allergens else '无'}")
        logger.info(f"  - 慢病: {family_chronic_diseases if family_chronic_diseases else '无'}")
        logger.info(f"  - 宗教禁忌: {family_religious_diets if family_religious_diets else '无'}")
        logger.info(f"  - 挑食: {family_picky_eating if family_picky_eating else '无'}")

        safe_df = recipe_df

        # 依次通过各类禁忌过滤器 (管道模式)
        safe_df = self._filter_by_chronic_diseases_vectorized(safe_df, family_chronic_diseases)
        logger.info(f"慢病过滤后: {len(safe_df)} 道 (排除 {initial_count - len(safe_df)})")

        safe_df = self._filter_by_allergens_vectorized(safe_df, family_allergens)
        logger.info(f"过敏原过滤后: {len(safe_df)} 道")

        safe_df = self._filter_by_religious_diets_vectorized(safe_df, family_religious_diets)
        logger.info(f"宗教禁忌过滤后: {len(safe_df)} 道")

        safe_df = self._filter_by_picky_eating(safe_df, family_picky_eating)
        logger.info(f"挑食过滤后: {len(safe_df)} 道")

        safe_df = self._filter_by_appliances(safe_df, family_appliances)
        logger.info(f"厨具过滤后: {len(safe_df)} 道")

        final_count = len(safe_df)
        logger.info("=" * 60)
        logger.info(f"硬过滤完成: {initial_count} -> {final_count} 道 (过滤掉 {initial_count - final_count} 道)")
        logger.info("=" * 60)

        # 返回过滤后绝对安全的食谱字典列表
        return safe_df.to_dict("records")

    def filter_by_members(self, members: List[MemberProfile], kitchen_appliances: List[str] = None) -> List[
        Dict[str, Any]]:
        """
        [Push模式入口] 基于 Pydantic 成员模型数组执行硬过滤
        逻辑与 filter_by_family 基本一致，仅入参解析方式不同。
        """
        logger.info("=" * 60)
        logger.info("开始执行硬过滤（Push模式 - 向量化优化版）...")
        logger.info("=" * 60)

        recipe_df = self.data_loader.recipe_df.copy()
        initial_count = len(recipe_df)
        logger.info(f"原始食谱池: {initial_count} 道")

        family_allergens = self._extract_allergens_from_members(members)
        family_chronic_diseases = self._extract_diseases_from_members(members)
        family_religious_diets = self._extract_religious_from_members(members)
        family_picky_eating = self._extract_picky_from_members(members)
        family_appliances = set(kitchen_appliances) if kitchen_appliances else set()

        logger.info(f"家庭红线禁忌 (Push模式):")
        logger.info(f"  - 过敏原: {family_allergens if family_allergens else '无'}")
        logger.info(f"  - 慢病: {family_chronic_diseases if family_chronic_diseases else '无'}")
        logger.info(f"  - 宗教禁忌: {family_religious_diets if family_religious_diets else '无'}")
        logger.info(f"  - 挑食: {family_picky_eating if family_picky_eating else '无'}")

        safe_df = recipe_df

        safe_df = self._filter_by_chronic_diseases_vectorized(safe_df, family_chronic_diseases)
        logger.info(f"慢病过滤后: {len(safe_df)} 道")

        safe_df = self._filter_by_allergens_vectorized(safe_df, family_allergens)
        logger.info(f"过敏原过滤后: {len(safe_df)} 道")

        safe_df = self._filter_by_religious_diets_vectorized(safe_df, family_religious_diets)
        logger.info(f"宗教禁忌过滤后: {len(safe_df)} 道")

        safe_df = self._filter_by_picky_eating(safe_df, family_picky_eating)
        logger.info(f"挑食过滤后: {len(safe_df)} 道")

        safe_df = self._filter_by_appliances(safe_df, family_appliances)
        logger.info(f"厨具过滤后: {len(safe_df)} 道")

        final_count = len(safe_df)
        logger.info("=" * 60)
        logger.info(f"硬过滤完成: {initial_count} -> {final_count} 道 (过滤掉 {initial_count - final_count} 道)")
        logger.info("=" * 60)

        return safe_df.to_dict("records")

    # ---------------------------------------------------------
    # 提取器模块 (字典格式) - 将家庭中所有成员的禁忌取并集
    # ---------------------------------------------------------

    def _extract_family_allergens(self, family_info: Dict[str, Any]) -> Set[str]:
        allergens = set()
        for member in family_info.get("members", []):
            member_allergens = member.get("allergens", [])
            if isinstance(member_allergens, list):
                allergens.update(member_allergens)
        return allergens

    def _extract_family_chronic_diseases(self, family_info: Dict[str, Any]) -> Set[str]:
        diseases = set()
        for member in family_info.get("members", []):
            member_diseases = member.get("chronic_diseases", [])
            if isinstance(member_diseases, list):
                diseases.update(member_diseases)
        return diseases

    def _extract_family_religious_diets(self, family_info: Dict[str, Any]) -> Set[str]:
        diets = set()
        for member in family_info.get("members", []):
            religious_diet = member.get("religious_diet", "NONE")
            if religious_diet and religious_diet != "NONE":
                diets.add(religious_diet)
        return diets

    def _extract_family_picky_eating(self, family_info: Dict[str, Any]) -> Set[str]:
        picky = set()
        for member in family_info.get("members", []):
            picky_list = member.get("picky_eating_list", [])
            if isinstance(picky_list, list):
                picky.update(picky_list)
        return picky

    # ---------------------------------------------------------
    # 提取器模块 (Pydantic格式) - 作用同上
    # ---------------------------------------------------------

    def _extract_allergens_from_members(self, members: List[MemberProfile]) -> Set[str]:
        allergens = set()
        for member in members:
            if member.allergens:
                allergens.update(member.allergens)
        return allergens

    def _extract_diseases_from_members(self, members: List[MemberProfile]) -> Set[str]:
        diseases = set()
        for member in members:
            if member.chronic_diseases:
                diseases.update(member.chronic_diseases)
        return diseases

    def _extract_religious_from_members(self, members: List[MemberProfile]) -> Set[str]:
        diets = set()
        for member in members:
            if member.religious_diet and member.religious_diet != "NONE":
                diets.add(member.religious_diet)
        return diets

    def _extract_picky_from_members(self, members: List[MemberProfile]) -> Set[str]:
        picky = set()
        for member in members:
            if member.picky_eating_list:
                picky.update(member.picky_eating_list)
        return picky

    # ---------------------------------------------------------
    # 核心向量化过滤逻辑 (基于 Pandas)
    # ---------------------------------------------------------

    def _filter_by_chronic_diseases_vectorized(self, recipe_df: pd.DataFrame, diseases: Set[str]) -> pd.DataFrame:
        """
        根据慢病进行绝对医学红线过滤：
        - 患有高血压(HYPERTENSION) -> 剔除高钠菜品
        - 患有2型糖尿病(DIABETES_2) -> 剔除高GI(升糖指数)菜品
        - 患有痛风(GOUT) -> 剔除极高嘌呤(>100mg)菜品
        """
        if not diseases:
            return recipe_df

        filtered_df = recipe_df.copy()

        # 利用布尔掩码(Boolean Masking)进行毫秒级过滤
        if "HYPERTENSION" in diseases:
            before = len(filtered_df)
            filtered_df = filtered_df[filtered_df["is_high_sodium"] != 1]
            logger.info(f"  [高血压] 向量化过滤高钠菜品: {before} -> {len(filtered_df)}")

        if "DIABETES_2" in diseases:
            before = len(filtered_df)
            filtered_df = filtered_df[filtered_df["is_high_gi"] != 1]
            logger.info(f"  [糖尿病] 向量化过滤高GI菜品: {before} -> {len(filtered_df)}")

        if "GOUT" in diseases:
            before = len(filtered_df)
            filtered_df = filtered_df[filtered_df["max_purine_val"] <= 100]
            logger.info(f"  [痛风] 向量化过滤高嘌呤菜品: {before} -> {len(filtered_df)}")

        return filtered_df

    def _filter_by_allergens_vectorized(self, recipe_df: pd.DataFrame, allergens: Set[str]) -> pd.DataFrame:
        """
        过滤过敏原。
        原理：判断食谱预先算好的 allergen_set 与家庭 allergens 集合是否有交集。
        """
        if not allergens:
            return recipe_df

        before = len(recipe_df)

        # bool(x & allergens) 只要有交集就会返回 True (即包含过敏原)
        # 前面加 not，保留没有交集的安全食谱
        mask = recipe_df["allergen_set"].apply(lambda x: not bool(x & allergens) if isinstance(x, set) else True)

        filtered_df = recipe_df[mask]
        logger.info(f"  [过敏原] 向量化匹配过滤: {before} -> {len(filtered_df)}")

        return filtered_df

    def _filter_by_religious_diets_vectorized(self, recipe_df: pd.DataFrame, religious_diets: Set[str]) -> pd.DataFrame:
        """
        过滤违背宗教信仰的食谱（例如清真禁忌猪肉、素食主义等）。
        原理同过敏原过滤，计算集合的交集。
        """
        if not religious_diets:
            return recipe_df

        before = len(recipe_df)

        mask = recipe_df["religious_set"].apply(lambda x: not bool(x & religious_diets) if isinstance(x, set) else True)

        filtered_df = recipe_df[mask]
        logger.info(f"  [宗教禁忌] 向量化过滤: {before} -> {len(filtered_df)}")

        return filtered_df

    def _filter_by_picky_eating(self, recipe_df: pd.DataFrame, picky_eating: Set[str]) -> pd.DataFrame:
        """
        挑食/忌口食材过滤。
        挑食是一个模糊匹配的过程（例如讨厌"葱"，就要排查食材名是否包含"葱"）。
        因此这里需要遍历查询食谱的食材明细表。
        """
        if not picky_eating:
            return recipe_df

        recipe_ids = recipe_df["id"].tolist()
        safe_ids = []

        # 遍历每一道候选菜
        for rid in recipe_ids:
            ingredients = self.data_loader.get_ingredients_for_recipe(int(rid))
            has_violation = False
            # 遍历这道菜的所有食材
            for ing in ingredients:
                ingredient_name = ing.get("name", "")
                # 遍历所有忌口要求
                for picky_food in picky_eating:
                    if picky_food in ingredient_name:  # 模糊匹配: "洋葱" 包含 "葱"
                        has_violation = True
                        break
                if has_violation:
                    break

            # 如果没有触碰任何忌口，则认为是安全的
            if not has_violation:
                safe_ids.append(rid)

        before = len(recipe_df)
        filtered_df = recipe_df[recipe_df["id"].isin(safe_ids)]
        logger.info(f"  [挑食] 忌口食材过滤: {before} -> {len(filtered_df)}")

        return filtered_df

    def _filter_by_appliances(self, recipe_df: pd.DataFrame, family_appliances: Set[str]) -> pd.DataFrame:
        """
        厨具限制过滤。
        避免推荐出需要烤箱/破壁机，但家里根本没有这件厨具的菜品。
        """
        if not family_appliances:
            return recipe_df

        # 保留不需要特殊厨具的 (isna / NONE) 或者 要求的厨具包含在家庭厨具集合中的
        filtered_df = recipe_df[
            recipe_df["req_appliance"].isna() |
            (recipe_df["req_appliance"] == "NONE") |
            recipe_df["req_appliance"].isin(list(family_appliances))
            ]

        return filtered_df

    # ---------------------------------------------------------
    # 细粒度校验逻辑 (交通灯警告机制 🚦)
    # ---------------------------------------------------------

    def check_recipe_for_member(
            self,
            recipe: Dict[str, Any],
            member: Dict[str, Any]
    ) -> Dict[str, Any]:
        """
        [字典格式] 单成员 vs 单菜品的健康合规性精细校验。
        用于前端展示个性化分餐菜单时的“健康角标”提示。
        返回的色标定义：
        - RED (红灯): 绝对红线（慢病高危/过敏），不建议食用
        - YELLOW (黄灯): 偏好红线（含挑食不爱吃的食材），可谨慎食用或替换
        - GREEN (绿灯): 完全符合健康要求
        """
        warnings = []
        color = "GREEN"
        reason = "适合"

        allergens = set(member.get("allergens", []))
        chronic_diseases = set(member.get("chronic_diseases", []))
        picky_eating_list = set(member.get("picky_eating_list", []))

        recipe_id = recipe.get("id")
        if recipe_id:
            recipe_id = int(recipe_id)

        # 1. 检查慢病 (红灯优先)
        if chronic_diseases:
            if "HYPERTENSION" in chronic_diseases and recipe.get("is_high_sodium") == 1:
                color = "RED"
                reason = "高钠"
                warnings.append({
                    "member_id": member.get("member_id"),
                    "role_name": member.get("role_name"),
                    "color": color,
                    "reason": reason
                })
            elif "DIABETES_2" in chronic_diseases and recipe.get("is_high_gi") == 1:
                color = "RED"
                reason = "高GI"
                warnings.append({
                    "member_id": member.get("member_id"),
                    "role_name": member.get("role_name"),
                    "color": color,
                    "reason": reason
                })
            elif "GOUT" in chronic_diseases:
                max_purine = recipe.get("max_purine_val", 0)
                if max_purine > 100:
                    color = "RED"
                    reason = "高嘌呤"
                    warnings.append({
                        "member_id": member.get("member_id"),
                        "role_name": member.get("role_name"),
                        "color": color,
                        "reason": reason
                    })

        # 2. 检查过敏原 (一旦触发直接红灯)
        if allergens and color == "GREEN":
            recipe_allergens = recipe.get("allergen_set", set())
            if isinstance(recipe_allergens, set):
                intersecting = allergens & recipe_allergens
                if intersecting:
                    color = "RED"
                    reason = f"含有过敏原: {', '.join(intersecting)}"
                    warnings.append({
                        "member_id": member.get("member_id"),
                        "role_name": member.get("role_name"),
                        "color": color,
                        "reason": reason
                    })

        # 3. 检查挑食偏好 (仅当目前还是绿灯时，降级为黄灯)
        if picky_eating_list and color == "GREEN":
            ingredients = self.data_loader.get_ingredients_for_recipe(recipe_id) if recipe_id else []
            for ing in ingredients:
                ingredient_name = ing.get("name", "")
                for picky_food in picky_eating_list:
                    if picky_food in ingredient_name:
                        color = "YELLOW"
                        reason = f"含忌口食材: {picky_food}"
                        warnings.append({
                            "member_id": member.get("member_id"),
                            "role_name": member.get("role_name"),
                            "color": color,
                            "reason": reason
                        })
                        break  # 只记录第一项发现的忌口即可

        return {
            "warnings": warnings,
            "color": color if warnings else "GREEN",
            "reason": reason if warnings else "适合"
        }

    def check_recipe_for_member_profile(
            self,
            recipe: Dict[str, Any],
            member: MemberProfile
    ) -> Dict[str, Any]:
        """
        [Pydantic格式] 单成员 vs 单菜品的健康合规性精细校验。
        逻辑同上，仅取值方式变为属性访问。
        """
        warnings = []
        color = "GREEN"
        reason = "适合"

        allergens = set(member.allergens) if member.allergens else set()
        chronic_diseases = set(member.chronic_diseases) if member.chronic_diseases else set()
        picky_eating_list = set(member.picky_eating_list) if member.picky_eating_list else set()

        recipe_id = recipe.get("id")
        if recipe_id:
            recipe_id = int(recipe_id)

        # 1. 检查慢病
        if chronic_diseases:
            if "HYPERTENSION" in chronic_diseases and recipe.get("is_high_sodium") == 1:
                color = "RED"
                reason = "高钠"
                warnings.append({
                    "member_id": member.member_id,
                    "role_name": member.role_name,
                    "color": color,
                    "reason": reason
                })
            elif "DIABETES_2" in chronic_diseases and recipe.get("is_high_gi") == 1:
                color = "RED"
                reason = "高GI"
                warnings.append({
                    "member_id": member.member_id,
                    "role_name": member.role_name,
                    "color": color,
                    "reason": reason
                })
            elif "GOUT" in chronic_diseases:
                max_purine = recipe.get("max_purine_val", 0)
                if max_purine > 100:
                    color = "RED"
                    reason = "高嘌呤"
                    warnings.append({
                        "member_id": member.member_id,
                        "role_name": member.role_name,
                        "color": color,
                        "reason": reason
                    })

        # 2. 检查过敏原
        if allergens and color == "GREEN":
            recipe_allergens = recipe.get("allergen_set", set())
            if isinstance(recipe_allergens, set):
                intersecting = allergens & recipe_allergens
                if intersecting:
                    color = "RED"
                    reason = f"含有过敏原: {', '.join(intersecting)}"
                    warnings.append({
                        "member_id": member.member_id,
                        "role_name": member.role_name,
                        "color": color,
                        "reason": reason
                    })

        # 3. 检查挑食
        if picky_eating_list and color == "GREEN":
            ingredients = self.data_loader.get_ingredients_for_recipe(recipe_id) if recipe_id else []
            for ing in ingredients:
                ingredient_name = ing.get("name", "")
                for picky_food in picky_eating_list:
                    if picky_food in ingredient_name:
                        color = "YELLOW"
                        reason = f"含忌口食材: {picky_food}"
                        warnings.append({
                            "member_id": member.member_id,
                            "role_name": member.role_name,
                            "color": color,
                            "reason": reason
                        })
                        break

        return {
            "warnings": warnings,
            "color": color if warnings else "GREEN",
            "reason": reason if warnings else "适合"
        }

    # ---------------------------------------------------------
    # 数据统计模块
    # ---------------------------------------------------------

    def get_filter_stats(self, family_info: Dict[str, Any]) -> Dict[str, Any]:
        """
        获取过滤漏斗分析统计信息。
        用于追踪并分析系统到底是因为什么原因过滤掉了大量的菜品。
        可用于后台报表或者 Agent 解释推荐理由的数据支撑。
        """
        recipe_df = self.data_loader.recipe_df
        total = len(recipe_df)

        family_allergens = self._extract_family_allergens(family_info)
        family_chronic_diseases = self._extract_family_chronic_diseases(family_info)
        family_religious_diets = self._extract_family_religious_diets(family_info)
        family_picky_eating = self._extract_family_picky_eating(family_info)

        stats = {
            "total_recipes": total,
            "family_constraints": {
                "allergens": list(family_allergens) if family_allergens else [],
                "chronic_diseases": list(family_chronic_diseases) if family_chronic_diseases else [],
                "religious_diets": list(family_religious_diets) if family_religious_diets else [],
                "picky_eating": list(family_picky_eating) if family_picky_eating else [],
            },
            "filter_stages": {}  # 记录每个维度的淘汰数据
        }

        safe_df = recipe_df

        # 模拟执行每一步过滤，并记录数量变化
        if "HYPERTENSION" in family_chronic_diseases:
            high_sodium_count = len(safe_df[safe_df["is_high_sodium"] == 1])
            stats["filter_stages"]["hypertension_high_sodium"] = {
                "filtered_count": high_sodium_count,
                "remaining": len(safe_df) - high_sodium_count
            }
            safe_df = safe_df[safe_df["is_high_sodium"] != 1]

        if "DIABETES_2" in family_chronic_diseases:
            high_gi_count = len(safe_df[safe_df["is_high_gi"] == 1])
            stats["filter_stages"]["diabetes_high_gi"] = {
                "filtered_count": high_gi_count,
                "remaining": len(safe_df) - high_gi_count
            }
            safe_df = safe_df[safe_df["is_high_gi"] != 1]

        # 汇总最终通过率
        stats["final_safe_count"] = len(safe_df)
        stats["filter_rate"] = f"{(total - len(safe_df)) / total * 100:.1f}%" if total > 0 else "0%"

        return stats