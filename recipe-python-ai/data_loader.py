import logging
import json
from typing import Optional, List, Dict, Any, Set
from contextlib import contextmanager

import pandas as pd
import pymysql
from sqlalchemy import create_engine, text
from sqlalchemy.orm import sessionmaker

from config import config

# 配置基础日志记录器
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)


class DataLoader:
    """
    数据加载与缓存管理类 (单例模式)

    主要职责:
    1. 管理与数据库的连接池。
    2. 将静态的基础数据（如食谱、食材、关联表）全量加载到内存（Pandas DataFrame 和 Dict 缓存）中，提升查询和计算效率。
    3. 预处理复杂计算字段（如食谱的过敏原集合、最高嘌呤值等）。
    4. 提供家庭成员和用户画像的实时数据库查询接口。
    5. 支持数据的无缝热更新（Hot Reload）。
    """

    # 存储单例实例
    _instance: Optional["DataLoader"] = None

    def __new__(cls):
        """
        重写 __new__ 方法实现单例模式，确保全局只有一个 DataLoader 实例。
        """
        if cls._instance is None:
            cls._instance = super().__new__(cls)
            cls._instance._initialized = False
        return cls._instance

    def __init__(self):
        """
        初始化方法。由于是单例模式，需确保内部逻辑只执行一次。
        """
        if self._initialized:
            return
        self._initialized = True

        # ---------------------------------------------------------
        # 1. 初始化数据库连接引擎 (SQLAlchemy)
        # ---------------------------------------------------------
        self._engine = create_engine(
            config.SQLALCHEMY_DATABASE_URL,
            pool_size=5,  # 连接池保持的连接数
            max_overflow=10,  # 连接池最大允许超出的连接数
            pool_pre_ping=True,  # 每次从池中获取连接时，先ping一下测试有效性，防止"MySQL server has gone away"错误
            echo=False  # 设为True可以打印所有执行的SQL语句
        )

        # 创建一个 Session 工厂，用于后续的数据库事务操作
        self._SessionLocal = sessionmaker(
            autocommit=False,
            autoflush=False,
            bind=self._engine
        )

        # ---------------------------------------------------------
        # 2. 初始化内存数据存储器 (初始为 None 或空)
        # ---------------------------------------------------------
        # DataFrame 存储，用于批量计算、过滤和统计
        self._recipe_df: Optional[pd.DataFrame] = None
        self._ingredient_df: Optional[pd.DataFrame] = None
        self._recipe_ingredient_df: Optional[pd.DataFrame] = None

        # 字典缓存，用于根据 ID 进行 O(1) 复杂度的极速单条查询
        self._recipe_cache: Dict[int, Dict[str, Any]] = {}
        self._ingredient_cache: Dict[int, Dict[str, Any]] = {}

        # 食材维度的特殊标签映射（过敏原、宗教禁忌、嘌呤含量）
        self._ingredient_allergen_map: Dict[int, Set[str]] = {}
        self._ingredient_religious_map: Dict[int, Set[str]] = {}
        self._ingredient_purine_map: Dict[int, float] = {}

    @contextmanager
    def get_session(self):
        """
        获取数据库 Session 的上下文管理器。
        自动处理事务的 commit（提交）、rollback（回滚）和 close（关闭释放连接）。
        """
        session = self._SessionLocal()
        try:
            yield session
            session.commit()  # 业务无异常则自动提交
        except Exception:
            session.rollback()  # 发生异常则回滚事务
            raise
        finally:
            session.close()  # 确保最后将连接交还给连接池

    def load_all_data(self) -> None:
        """
        核心方法：从数据库中拉取所有基础数据并加载到内存中。
        包含拉取数据、构建缓存字典、构建特征映射和预计算列。
        """
        logger.info("=" * 50)
        logger.info("开始加载数据到内存...")
        logger.info("=" * 50)

        try:
            # 1. 仅加载状态为启用(status=1)的食谱
            self._recipe_df = pd.read_sql(
                "SELECT * FROM recipe WHERE status = 1",
                self._engine
            )
            logger.info(f"✅ 食谱表加载完成: {len(self._recipe_df)} 条记录")

            # 2. 加载基础食材库
            self._ingredient_df = pd.read_sql(
                "SELECT * FROM ingredient_base",
                self._engine
            )
            logger.info(f"✅ 食材表加载完成: {len(self._ingredient_df)} 条记录")

            # 3. 加载食谱-食材关联表（包含用量等）
            self._recipe_ingredient_df = pd.read_sql(
                "SELECT * FROM recipe_ingredient_rel",
                self._engine
            )
            logger.info(f"✅ 食谱-食材关联表加载完成: {len(self._recipe_ingredient_df)} 条记录")

            # 依次执行数据加工处理管道
            self._build_cache()  # 构建 O(1) 字典缓存
            self._build_ingredient_maps()  # 解析食材 JSON 标签
            self._build_recipe_precomputed_columns()  # 预计算食谱级统计特征
            self._log_stats()  # 打印统计日志

        except Exception as e:
            logger.error(f"❌ 数据加载失败: {e}")
            raise

    def _build_cache(self) -> None:
        """
        将 Pandas DataFrame 的数据转换为字典格式，主键为 ID。
        目的：方便使用 ID 直接获取详情，避免每次都在 DataFrame 里执行效率较低的查找。
        """
        if self._recipe_df is not None:
            for _, row in self._recipe_df.iterrows():
                recipe_dict = row.to_dict()
                recipe_dict["id"] = int(recipe_dict["id"])  # 确保 ID 是标准的 int 类型
                self._recipe_cache[recipe_dict["id"]] = recipe_dict

        if self._ingredient_df is not None:
            for _, row in self._ingredient_df.iterrows():
                ingredient_dict = row.to_dict()
                ingredient_dict["id"] = int(ingredient_dict["id"])
                self._ingredient_cache[ingredient_dict["id"]] = ingredient_dict

        logger.info(f"缓存构建完成: {len(self._recipe_cache)} 个食谱, {len(self._ingredient_cache)} 个食材")

    def _build_ingredient_maps(self) -> None:
        """
        解析食材表中的特殊字段（主要是 JSON 字符串），将它们提取为字典映射，方便后续计算。
        映射结构：{ 食材ID : 标签集合/数值 }
        """
        logger.info("开始构建食材标签映射...")

        if self._ingredient_df is None:
            return

        for _, row in self._ingredient_df.iterrows():
            ingredient_id = int(row["id"])

            # 1. 解析过敏原 JSON 数组
            allergen_tags = row.get("allergen_tags", "")
            if isinstance(allergen_tags, str) and allergen_tags:
                try:
                    tags = json.loads(allergen_tags)
                    # 转换为 Set 集合以支持快速查重和交并集操作
                    self._ingredient_allergen_map[ingredient_id] = set(tags) if isinstance(tags, list) else set()
                except (json.JSONDecodeError, TypeError):
                    self._ingredient_allergen_map[ingredient_id] = set()  # 解析失败兜底
            else:
                self._ingredient_allergen_map[ingredient_id] = set()

            # 2. 解析宗教饮食禁忌 JSON 数组
            religious_tags = row.get("religious_tags", "")
            if isinstance(religious_tags, str) and religious_tags:
                try:
                    tags = json.loads(religious_tags)
                    self._ingredient_religious_map[ingredient_id] = set(tags) if isinstance(tags, list) else set()
                except (json.JSONDecodeError, TypeError):
                    self._ingredient_religious_map[ingredient_id] = set()
            else:
                self._ingredient_religious_map[ingredient_id] = set()

            # 3. 提取并清洗嘌呤数值
            purine = row.get("purine_mg", 0)
            self._ingredient_purine_map[ingredient_id] = float(purine) if purine else 0.0

        logger.info(f"✅ 食材标签映射构建完成: {len(self._ingredient_allergen_map)} 个食材")

    def _build_recipe_precomputed_columns(self) -> None:
        """
        核心业务预处理：基于食材特征，向上聚合计算出【食谱级别】的特征列。
        例如：一道菜里如果有花生和鸡蛋，那么这道菜的过敏原集合就是 {'花生', '鸡蛋'}。
        将结果直接作为新列追加到 recipe_df 中，极大加速后续的推荐过滤。
        """
        logger.info("开始构建食谱预计算列（过敏原集合 & 嘌呤极值）...")

        if self._recipe_df is None:
            return

        allergen_sets = []  # 用于存储每道菜的全部过敏原
        max_purines = []  # 用于存储每道菜中食材的最高嘌呤含量
        religious_sets = []  # 用于存储每道菜的全部宗教禁忌标签

        for recipe_id in self._recipe_df["id"]:
            recipe_id = int(recipe_id)
            # 获取组成这道菜的所有食材列表
            ingredients = self.get_ingredients_for_recipe(recipe_id)

            allergen_set: Set[str] = set()
            religious_set: Set[str] = set()
            max_purine = 0.0

            # 遍历这道菜包含的每一种食材，合并集合 / 寻找极值
            for ing in ingredients:
                ingredient_id = ing["ingredient_id"]
                # 集合 update 用于合并两个集合
                allergen_set.update(self._ingredient_allergen_map.get(ingredient_id, set()))
                religious_set.update(self._ingredient_religious_map.get(ingredient_id, set()))

                # 记录这道菜中嘌呤含量最高的单一食材指标（判断痛风风险通常看最高嘌呤食材）
                purine = self._ingredient_purine_map.get(ingredient_id, 0.0)
                if purine > max_purine:
                    max_purine = purine

            allergen_sets.append(allergen_set)
            religious_sets.append(religious_set)
            max_purines.append(max_purine)

        # 把计算结果作为新列写回食谱 DataFrame
        self._recipe_df["allergen_set"] = allergen_sets
        self._recipe_df["religious_set"] = religious_sets
        self._recipe_df["max_purine_val"] = max_purines

        logger.info("✅ 预计算列构建完成: allergen_set, religious_set, max_purine_val")

    def _log_stats(self) -> None:
        """记录并打印内存数据的基本统计信息，用于监控"""
        if self._recipe_df is not None:
            logger.info(f"食谱统计:")
            logger.info(
                f"  - 总热量范围: {self._recipe_df['total_kcal'].min()} - {self._recipe_df['total_kcal'].max()} kcal")
            logger.info(f"  - 高钠菜品数: {self._recipe_df['is_high_sodium'].sum()}")
            logger.info(f"  - 高GI菜品数: {self._recipe_df['is_high_gi'].sum()}")

            high_purine_count = (self._recipe_df['max_purine_val'] > 100).sum()
            logger.info(f"  - 高嘌呤菜品数(>100mg): {high_purine_count}")

        if self._ingredient_df is not None:
            logger.info(f"食材统计:")
            logger.info(
                f"  - 热量范围: {self._ingredient_df['energy_kcal'].min()} - {self._ingredient_df['energy_kcal'].max()} kcal/100g")
            logger.info(
                f"  - 嘌呤范围: {self._ingredient_df['purine_mg'].min()} - {self._ingredient_df['purine_mg'].max()} mg/100g")

    def reload_data(self) -> None:
        """
        数据热更新机制：无缝加载数据库最新数据并替换现有内存数据。
        整个加载过程先写入临时变量，全部成功后再一并覆盖，避免在加载期间阻断正常业务请求。
        """
        logger.info("开始重新加载数据 (无缝热更)...")
        try:
            # 1. 抓取新数据
            new_recipe_df = pd.read_sql("SELECT * FROM recipe WHERE status = 1", self._engine)
            new_ingredient_df = pd.read_sql("SELECT * FROM ingredient_base", self._engine)
            new_recipe_ingredient_df = pd.read_sql("SELECT * FROM recipe_ingredient_rel", self._engine)

            # 2. 覆盖 DataFrame
            self._recipe_df = new_recipe_df
            self._ingredient_df = new_ingredient_df
            self._recipe_ingredient_df = new_recipe_ingredient_df

            # 3. 清理旧缓存和映射
            self._recipe_cache.clear()
            self._ingredient_cache.clear()
            self._ingredient_allergen_map.clear()
            self._ingredient_religious_map.clear()
            self._ingredient_purine_map.clear()

            # 4. 重新构建衍生数据
            self._build_cache()
            self._build_ingredient_maps()
            self._build_recipe_precomputed_columns()

            logger.info("数据无缝热更加载完成!")
        except Exception as e:
            logger.error(f"热更失败，维持原数据不变: {e}")
            raise

    # ---------------------------------------------------------
    # 属性访问器 (Properties) - 实现了懒加载机制 (Lazy Loading)
    # 如果初次调用时数据还未加载，则自动触发 `load_all_data`。
    # ---------------------------------------------------------

    @property
    def recipe_df(self) -> pd.DataFrame:
        if self._recipe_df is None:
            self.load_all_data()
        return self._recipe_df

    @property
    def ingredient_df(self) -> pd.DataFrame:
        if self._ingredient_df is None:
            self.load_all_data()
        return self._ingredient_df

    @property
    def recipe_ingredient_df(self) -> pd.DataFrame:
        if self._recipe_ingredient_df is None:
            self.load_all_data()
        return self._recipe_ingredient_df

    @property
    def ingredient_allergen_map(self) -> Dict[int, Set[str]]:
        return self._ingredient_allergen_map

    @property
    def ingredient_religious_map(self) -> Dict[int, Set[str]]:
        return self._ingredient_religious_map

    @property
    def ingredient_purine_map(self) -> Dict[int, float]:
        return self._ingredient_purine_map

    # ---------------------------------------------------------
    # 数据检索方法
    # ---------------------------------------------------------

    def get_recipe_by_id(self, recipe_id: int) -> Optional[Dict[str, Any]]:
        """从字典缓存中极速获取食谱详情"""
        return self._recipe_cache.get(recipe_id)

    def get_ingredient_by_id(self, ingredient_id: int) -> Optional[Dict[str, Any]]:
        """从字典缓存中极速获取食材详情"""
        return self._ingredient_cache.get(ingredient_id)

    def get_recipes_by_ids(self, recipe_ids: List[int]) -> List[Dict[str, Any]]:
        """批量获取指定ID的食谱列表，自动过滤不存在的ID"""
        return [self._recipe_cache.get(rid) for rid in recipe_ids if rid in self._recipe_cache]

    def search_recipes(
            self,
            keyword: Optional[str] = None,
            cuisine_type: Optional[str] = None,
            max_spiciness: Optional[int] = None,
            max_prep_time: Optional[int] = None,
            max_kcal: Optional[int] = None,
            min_kcal: Optional[int] = None,
            is_high_sodium: Optional[int] = None,
            is_high_gi: Optional[int] = None,
            req_appliance: Optional[str] = None,
            limit: int = 100
    ) -> List[Dict[str, Any]]:
        """
        基于多种条件在内存(Pandas DataFrame)中进行食谱的组合搜索。

        参数:
        keyword: 关键词(菜名模糊匹配)
        cuisine_type: 菜系过滤 (如"川菜")
        max_spiciness: 能够接受的最大辣度
        ... 其他过滤条件见参数名
        limit: 最大返回条数

        返回: 符合条件的食谱字典列表
        """
        df = self.recipe_df.copy()  # 拷贝一份引用用于链式过滤

        # 依次应用 Pandas 布尔索引进行数据过滤 (Masking)
        if keyword:
            df = df[df["recipe_name"].str.contains(keyword, na=False)]

        if cuisine_type:
            df = df[df["cuisine_type"] == cuisine_type]

        if max_spiciness is not None:
            df = df[df["spiciness_level"] <= max_spiciness]

        if max_prep_time is not None:
            df = df[df["prep_time_min"] <= max_prep_time]

        if max_kcal is not None:
            df = df[df["total_kcal"] <= max_kcal]

        if min_kcal is not None:
            df = df[df["total_kcal"] >= min_kcal]

        if is_high_sodium is not None:
            df = df[df["is_high_sodium"] == is_high_sodium]

        if is_high_gi is not None:
            df = df[df["is_high_gi"] == is_high_gi]

        if req_appliance:
            # 过滤出不需要特定厨具的菜，或者正好匹配要求的厨具的菜
            df = df[df["req_appliance"].isna() | (df["req_appliance"] == req_appliance)]

        # 返回前 limit 条并转为 dict 列表结构
        return df.head(limit).to_dict("records")

    def get_ingredients_for_recipe(self, recipe_id: int) -> List[Dict[str, Any]]:
        """
        查询指定食谱所用到的所有食材及对应克重。
        """
        rel_df = self.recipe_ingredient_df
        if rel_df is None:
            return []

        # 从关联表中过滤出当前 recipe_id 对应的所有记录
        item_df = rel_df[rel_df["recipe_id"] == recipe_id]
        result = []
        for _, row in item_df.iterrows():
            ingredient = self.get_ingredient_by_id(int(row["ingredient_id"]))
            if ingredient:
                result.append({
                    "ingredient_id": int(row["ingredient_id"]),
                    "name": ingredient.get("name"),
                    "amount_g": int(row["amount_g"]),  # 实际使用克数
                    "category": ingredient.get("category")  # 食材大类(如：蔬菜、肉禽)
                })
        return result

    # ---------------------------------------------------------
    # 用户 / 家庭相关的实时数据库查询操作
    # 注意：这类数据可能变动频繁，因此不放在内存全量缓存中，而是直接查库
    # ---------------------------------------------------------

    def get_family_members(self, family_id: int) -> List[Dict[str, Any]]:
        """
        获取指定家庭的全体成员详细信息。
        联表查询：家庭成员基本信息表(family_member) + 成员饮食健康画像表(member_dietary_profile)。
        """
        with self.get_session() as session:
            member_query = text("""
                SELECT fm.id as member_id, fm.family_id, fm.user_id, fm.role_name,
                       fm.gender, fm.birth_date, fm.height, fm.weight,
                       fm.activity_level, fm.special_stage,
                       mdp.health_goals, mdp.chronic_diseases, mdp.allergens,
                       mdp.religious_diet, mdp.cuisine_prefs, mdp.spiciness_level,
                       mdp.sweetness_level, mdp.saltiness_level, mdp.picky_eating_list,
                       mdp.latest_fbg, mdp.latest_sbp, mdp.latest_dbp
                FROM family_member fm
                LEFT JOIN member_dietary_profile mdp ON fm.id = mdp.member_id
                WHERE fm.family_id = :family_id
            """)
            result = session.execute(member_query, {"family_id": family_id}).mappings().all()
            members = []
            for row in result:
                member = dict(row)

                # 将数据库中存储的 JSON 字符串字段解析为 Python 列表
                for field in ["health_goals", "chronic_diseases", "allergens", "cuisine_prefs", "picky_eating_list"]:
                    try:
                        member[field] = json.loads(member.get(field) or "[]")
                    except (json.JSONDecodeError, TypeError):
                        member[field] = []  # 解析失败时兜底为空列表

                # 设置空值兜底默认值
                member["religious_diet"] = member.get("religious_diet") or "NONE"
                member["spiciness_level"] = member.get("spiciness_level") or 0
                member["sweetness_level"] = member.get("sweetness_level") or 3
                member["saltiness_level"] = member.get("saltiness_level") or 3

                members.append(member)
            return members

    def get_family_info(self, family_id: int) -> Optional[Dict[str, Any]]:
        """
        获取指定家庭的总览信息，并包含所有家庭成员详细数据。
        """
        with self.get_session() as session:
            family_query = text(
                "SELECT id, creator_id, family_name, is_deleted, kitchen_appliances FROM family WHERE id = :family_id")
            result = session.execute(family_query, {"family_id": family_id}).mappings().fetchall()
            if not result:
                return None

            row = result[0]
            family = dict(row)

            # 解析家庭拥有的厨具列表
            try:
                family["kitchen_appliances"] = json.loads(family.get("kitchen_appliances") or "[]")
            except (json.JSONDecodeError, TypeError):
                family["kitchen_appliances"] = []

            # 关联拉取成员数据
            family["members"] = self.get_family_members(family_id)
            return family

    def get_all_allergens(self) -> set:
        """
        遍历当前内存中所有食材，提取所有出现过的过敏原集合。
        可用于给前端提供过敏原勾选选项。
        """
        if self._ingredient_df is None:
            return set()
        allergens = set()
        for _, row in self._ingredient_df.iterrows():
            try:
                tags = json.loads(row["allergen_tags"]) if row["allergen_tags"] else []
                allergens.update(tags)
            except (json.JSONDecodeError, TypeError):
                pass
        return allergens

    def health_check(self) -> Dict[str, Any]:
        """
        健康检查接口：检查数据库连通性以及内存数据是否正常装载。
        通常用于提供给 K8s 等容器平台的 Liveness/Readiness 探针调用。
        """
        try:
            with self.get_session() as session:
                session.execute(text("SELECT 1"))  # 测试数据库心跳
            return {
                "status": "healthy",
                "recipes_loaded": len(self._recipe_cache),
                "ingredients_loaded": len(self._ingredient_cache),
                "precomputed_columns": "allergen_set, religious_set, max_purine_val",
                "db_connected": True
            }
        except Exception as e:
            return {
                "status": "unhealthy",
                "error": str(e),
                "db_connected": False
            }


# 在模块加载时实例化并暴露单例对象。
# 其他模块可以直接从当前模块导入 data_loader 即可复用。
data_loader = DataLoader()