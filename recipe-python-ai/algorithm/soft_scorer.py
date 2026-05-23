"""
软打分推荐引擎模块 (Soft Scorer Engine)
主要职责：
在“硬过滤”剔除绝对不安全的菜品后，面对剩下的候选菜品池，进行个性化的多维度“软打分”。
综合考量：口味相似度（余弦相似度）、菜系偏好、烹饪时间、热量负荷、制作难度。
最终通过加权求和得出综合推荐得分（Score），用于菜品排序。
"""

import logging
from typing import List, Dict, Any, Tuple, Optional

import numpy as np
import pandas as pd
from sklearn.metrics.pairwise import cosine_similarity
from sklearn.preprocessing import MinMaxScaler

logger = logging.getLogger(__name__)


class WeightsConfig:
    """
    打分权重配置类
    用于动态调整各个维度的打分权重，支持不同场景下的推荐偏好（类似于推荐系统中的动态召回/排序权重）。
    """

    def __init__(
            self,
            cosine_similarity: float = 0.4,  # 基础口味/画像相似度权重 (占比最大)
            cuisine_match: float = 0.25,  # 菜系偏好匹配度权重
            time_score: float = 0.15,  # 烹饪时间得分权重
            calorie_score: float = 0.15,  # 热量达标得分权重
            difficulty_score: float = 0.05  # 烹饪难度得分权重
    ):
        self.cosine_similarity = cosine_similarity
        self.cuisine_match = cuisine_match
        self.time_score = time_score
        self.calorie_score = calorie_score
        self.difficulty_score = difficulty_score

    @classmethod
    def default_weights(cls) -> "WeightsConfig":
        """默认均衡模式"""
        return cls()

    @classmethod
    def busy_mode(cls) -> "WeightsConfig":
        """打工人/忙碌模式：极大提高烹饪时间的权重（倾向于推荐快手菜）"""
        return cls(cosine_similarity=0.25, cuisine_match=0.15, time_score=0.40, calorie_score=0.15,
                   difficulty_score=0.05)

    @classmethod
    def health_mode(cls) -> "WeightsConfig":
        """健康减脂模式：极大提高热量控制得分的权重"""
        return cls(cosine_similarity=0.30, cuisine_match=0.15, time_score=0.10, calorie_score=0.35,
                   difficulty_score=0.10)

    @classmethod
    def taste_mode(cls) -> "WeightsConfig":
        """极致口味模式：只关注好不好吃（口味向量+菜系偏好），不在乎热量和时间"""
        return cls(cosine_similarity=0.50, cuisine_match=0.30, time_score=0.10, calorie_score=0.05,
                   difficulty_score=0.05)

    @classmethod
    def from_dict(cls, d: Optional[Dict[str, float]]) -> "WeightsConfig":
        """从前端传递的 JSON/Dict 动态反序列化构造"""
        if d is None:
            return cls.default_weights()
        return cls(
            cosine_similarity=d.get("cosine_similarity", 0.4),
            cuisine_match=d.get("cuisine_match", 0.25),
            time_score=d.get("time_score", 0.15),
            calorie_score=d.get("calorie_score", 0.15),
            difficulty_score=d.get("difficulty_score", 0.05)
        )


class SoftScorer:
    """
    核心打分引擎
    使用 Pandas 和 NumPy 矩阵运算代替低效的 for 循环。
    """

    # 提取用于构建食谱六维特征向量的列名
    FEATURE_COLUMNS = [
        "spiciness_level",  # 辣度
        "sweetness_level",  # 甜度
        "saltiness_level",  # 咸度
        "prep_time_min",  # 耗时
        "total_kcal",  # 热量
        "difficulty_level",  # 难度
    ]

    # 菜系权重基数：对接受度更高、更普及的菜系赋予基础提权
    CUISINE_WEIGHTS = {
        "川菜": 1.5,
        "湘菜": 1.4,
        "粤菜": 1.3,
        "鲁菜": 1.2,
        "浙菜": 1.2,
        "闽菜": 1.1,
        "苏菜": 1.1,
        "徽菜": 1.0,
        "京菜": 1.0,
        "冀菜": 1.0,
        "东北菜": 1.1,
        "西北菜": 1.0,
        "新疆菜": 1.0,
        "日本料理": 1.2,
        "韩国料理": 1.2,
        "西餐": 1.0,
        "东南亚菜": 1.1,
    }

    def __init__(self, data_loader):
        self.data_loader = data_loader
        # 全局归一化缩放器，缓存复用
        self._scaler: Optional[MinMaxScaler] = None
        self._cuisine_encoder: Optional[Dict[str, float]] = None

    def _build_scaler(self) -> MinMaxScaler:
        """
        构建数据特征缩放器 (单例模式缓存)。
        注意：缩放器必须在【全局全量食谱】上 fit，而不能在当前批次上 fit。
        这样才能保证全局一致的 [0, 1] 相对大小关系。
        """
        if self._scaler is not None:
            return self._scaler

        recipe_df = self.data_loader.recipe_df
        feature_data = recipe_df[self.FEATURE_COLUMNS].fillna(0).values

        self._scaler = MinMaxScaler()
        self._scaler.fit(feature_data)

        logger.info(f"MinMaxScaler 已拟合，特征范围: {self._scaler.data_min_} -> {self._scaler.data_max_}")
        return self._scaler

    def _normalize_recipe_features(
            self,
            recipe_df: pd.DataFrame
    ) -> np.ndarray:
        """
        对当前候选批次的食谱特征矩阵执行 MinMaxScaler 归一化处理。
        将原本标量不同的特征（如热量500，辣度2）全部缩放到 0 ~ 1 之间，消除量纲影响。
        """
        scaler = self._build_scaler()
        feature_data = recipe_df[self.FEATURE_COLUMNS].fillna(0).values
        normalized = scaler.transform(feature_data)
        return normalized

    def _build_family_taste_vector(
            self,
            family_info: Dict[str, Any]
    ) -> np.ndarray:
        """
        构建【家庭综合偏好画像】的六维向量。
        机制：将每一个家庭成员的属性归一化，然后取整个家庭的算术平均值 (Mean Pooling)。
        与食谱特征相对应的一种启发式特征映射：
        [辣度, 甜度, 咸度, 活动量(对应耗时), 体重(对应热量), 身高(对应难度)] 
        """
        members = family_info.get("members", [])
        if not members:
            return np.array([0.5, 0.5, 0.5, 0.5, 0.5, 0.5])  # 默认居中向量

        taste_vectors = []
        for member in members:
            # 基础口味映射 [0, 1]
            spiciness = member.get("spiciness_level", 0) / 5.0
            sweetness = member.get("sweetness_level", 3) / 5.0
            saltiness = member.get("saltiness_level", 3) / 5.0

            # 身体特征映射 [0, 1] (一种启发式的特征工程策略)
            height = member.get("height", 170) / 200.0
            weight = member.get("weight", 65) / 150.0
            activity = member.get("activity_level", 2) / 4.0

            taste_vectors.append([
                spiciness,
                sweetness,
                saltiness,
                activity,
                weight,
                height,
            ])

        # 沿列方向求均值，生成家庭唯一的代表向量
        family_vector = np.mean(taste_vectors, axis=0)
        return family_vector

    def _compute_cosine_similarity_batch(
            self,
            family_vector: np.ndarray,
            recipe_matrix: np.ndarray
    ) -> np.ndarray:
        """
        批量计算余弦相似度 (Cosine Similarity)。
        度量“家庭偏好向量”与“候选食谱特征矩阵”在多维空间中的夹角差异。
        越接近 1 说明越匹配。
        """
        if len(recipe_matrix) == 0:
            return np.array([])

        family_vector = family_vector.reshape(1, -1)
        # cosine_similarity 返回二维矩阵，取 [0] 降维为一维数组
        similarities = cosine_similarity(family_vector, recipe_matrix)[0]
        return similarities

    def _score_by_cuisine(
            self,
            recipe_df: pd.DataFrame,
            family_info: Dict[str, Any]
    ) -> np.ndarray:
        """
        计算菜系偏好得分 (Cuisine Match Score)。
        采用类似“投票制”的逻辑：
        某个菜系在家庭成员画像中出现的频次越高，该菜系得分越高，最后叠加全局菜系权重修正。
        """
        members = family_info.get("members", [])
        if not members:
            return np.full(len(recipe_df), 10.0)  # 无偏好默认及格分

        cuisine_counter: Dict[str, int] = {}
        for member in members:
            prefs = member.get("cuisine_prefs", [])
            if isinstance(prefs, list):
                for cuisine in prefs:
                    cuisine_counter[cuisine] = cuisine_counter.get(cuisine, 0) + 1

        if not cuisine_counter:
            return np.full(len(recipe_df), 10.0)

        total_votes = sum(cuisine_counter.values())
        cuisine_scores = np.zeros(len(recipe_df))

        # 遍历每道菜，如果它属于家人喜欢的菜系，则按投票比例赋分 (满分20 * 权重)
        for idx, row in recipe_df.iterrows():
            cuisine = row.get("cuisine_type", "")
            weight = self.CUISINE_WEIGHTS.get(cuisine, 1.0)
            vote_count = cuisine_counter.get(cuisine, 0)
            if vote_count > 0:
                cuisine_scores[idx] = (vote_count / total_votes) * 20 * weight

        return cuisine_scores

    def _score_by_time_euclidean(
            self,
            recipe_df: pd.DataFrame,
            family_info: Dict[str, Any],
            target_time: int = 30
    ) -> np.ndarray:
        """
        基于一维欧式距离计算时间得分。
        逻辑：菜品耗时越接近 target_time (默认30分钟)，得分越高。
        使用反比例线性映射：Score = 满分 * (1 - 距离 / 最大容忍距离)
        """
        prep_times = recipe_df["prep_time_min"].fillna(60).values.astype(float)

        # 绝对值差距（一维空间的欧氏距离）
        distances = np.sqrt((prep_times - target_time) ** 2)

        max_distance = 60.0  # 最大容忍差距设为 60 分钟
        # np.clip 限制在 0~1 之间，防止负分
        scores = 20.0 * (1.0 - np.clip(distances / max_distance, 0, 1))

        return scores

    def _score_by_calorie_euclidean(
            self,
            recipe_df: pd.DataFrame,
            family_info: Dict[str, Any],
            target_kcal_per_person: int = 450
    ) -> np.ndarray:
        """
        基于一维欧式距离计算热量负荷得分。
        逻辑：将一道菜的总热量平摊到全家每人头上，越接近标准健康单餐饮食热量(450kcal)，得分越高。
        """
        total_kcals = recipe_df["total_kcal"].fillna(300).values.astype(float)
        member_count = len(family_info.get("members", [])) or 1
        kcal_per_person = total_kcals / member_count

        distances = np.sqrt((kcal_per_person - target_kcal_per_person) ** 2)

        max_distance = 300.0  # 最大容忍热量偏差 300kcal
        scores = 20.0 * (1.0 - np.clip(distances / max_distance, 0, 1))

        return scores

    def _score_by_difficulty(
            self,
            recipe_df: pd.DataFrame,
            family_info: Dict[str, Any]
    ) -> np.ndarray:
        """
        计算烹饪难度得分。
        写死的启发式映射规则：难度越低（1星），得分越高（倾向于推荐好做的菜）。
        """
        difficulties = recipe_df["difficulty_level"].fillna(2).values
        scores = np.zeros_like(difficulties, dtype=float)

        scores[difficulties == 1] = 10
        scores[difficulties == 2] = 8
        scores[difficulties == 3] = 5
        scores[difficulties == 4] = 3
        scores[difficulties == 5] = 1

        return scores

    def score_recipes(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any],
            weights: Optional[Dict[str, float]] = None
    ) -> List[Dict[str, Any]]:
        """
        核心暴露方法：执行全局的组合打分排序流水线。
        1. 向量化计算各个维度的单项子得分
        2. 应用 WeightsConfig 线性加权求总分
        3. 组装明细并按总分降序排序
        """
        if not recipes:
            return []

        weights_config = WeightsConfig.from_dict(weights)

        logger.info("=" * 60)
        logger.info("开始软评分（混合相似度评估）...")
        logger.info(f"待评分食谱数: {len(recipes)}")
        logger.info(
            f"权重配置: cosine={weights_config.cosine_similarity}, cuisine={weights_config.cuisine_match}, time={weights_config.time_score}, calorie={weights_config.calorie_score}, difficulty={weights_config.difficulty_score}")
        logger.info("=" * 60)

        # 构建数据帧，便于后续基于 Pandas 的向量化计算
        recipe_df = pd.DataFrame(recipes)

        # 1. 画像向量匹配 (余弦相似度)
        family_vector = self._build_family_taste_vector(family_info)
        logger.info(f"家庭口味向量: {family_vector}")

        normalized_features = self._normalize_recipe_features(recipe_df)
        cosine_scores = self._compute_cosine_similarity_batch(family_vector, normalized_features)

        # 2. 其他维度专项打分
        cuisine_scores = self._score_by_cuisine(recipe_df, family_info)
        time_scores = self._score_by_time_euclidean(recipe_df, family_info)
        calorie_scores = self._score_by_calorie_euclidean(recipe_df, family_info)
        difficulty_scores = self._score_by_difficulty(recipe_df, family_info)

        # 3. 线性加权求和得出最终分
        final_scores = (
                cosine_scores * weights_config.cosine_similarity +
                cuisine_scores * weights_config.cuisine_match +
                time_scores * weights_config.time_score +
                calorie_scores * weights_config.calorie_score +
                difficulty_scores * weights_config.difficulty_score
        )

        # 4. 组装结果对象，附带各个维度的得分明细以便于调试或提供给前端展示解释
        scored_recipes = []
        for idx, recipe in enumerate(recipes):
            scored_recipes.append({
                "recipe": recipe,
                "score": float(final_scores[idx]),
                "score_breakdown": {
                    "cosine_similarity": float(cosine_scores[idx]),
                    "cuisine_match": float(cuisine_scores[idx]),
                    "time_score": float(time_scores[idx]),
                    "calorie_score": float(calorie_scores[idx]),
                    "difficulty_score": float(difficulty_scores[idx]),
                },
                "warnings": []  # 预留给后续交通灯告警逻辑填入
            })

        # 按综合分数从高到低排序
        scored_recipes.sort(key=lambda x: x["score"], reverse=True)

        logger.info(f"评分完成，最高分: {scored_recipes[0]['score']:.2f}，最低分: {scored_recipes[-1]['score']:.2f}")
        logger.info("=" * 60)

        return scored_recipes

    def get_top_n_recipes(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any],
            n: int = 20,
            weights: Optional[Dict[str, float]] = None
    ) -> List[Dict[str, Any]]:
        """便捷方法：打分并截断返回 Top N 结果"""
        scored = self.score_recipes(recipes, family_info, weights)
        return scored[:n]

    def recommend_for_members(
            self,
            recipes: List[Dict[str, Any]],
            family_info: Dict[str, Any]
    ) -> Dict[int, List[Dict[str, Any]]]:
        """
        面向单人的个性化推荐接口（对应分餐模式 Mode A）。
        核心逻辑：不取家庭均值，而是用每个成员自身的画像向量独立与菜品计算余弦相似度并排序。
        返回结果: { 成员ID: [推荐菜品列表 Top10] }
        """
        member_recommendations: Dict[int, List[Dict[str, Any]]] = {}

        for member in family_info.get("members", []):
            member_id = member.get("member_id")
            # 独立提取单人特征向量
            member_taste = np.array([
                member.get("spiciness_level", 0) / 5.0,
                member.get("sweetness_level", 3) / 5.0,
                member.get("saltiness_level", 3) / 5.0,
                member.get("activity_level", 2) / 4.0,
                member.get("weight", 65) / 150.0,
                member.get("height", 170) / 200.0,
            ])

            recipe_df = pd.DataFrame(recipes)
            normalized_features = self._normalize_recipe_features(recipe_df)
            # 计算该成员专属的匹配分
            similarities = self._compute_cosine_similarity_batch(member_taste, normalized_features)

            member_scores = []
            for idx, recipe in enumerate(recipes):
                member_scores.append({
                    "recipe": recipe,
                    "score": float(similarities[idx]),
                    "warnings": []
                })

            # 单人排序并截取 Top10
            member_scores.sort(key=lambda x: x["score"], reverse=True)
            member_recommendations[member_id] = member_scores[:10]

        return member_recommendations