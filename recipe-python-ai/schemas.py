from typing import List, Optional, Dict, Any, Union
from pydantic import BaseModel, Field
from enum import Enum


class ErrorCode(int, Enum):
    SUCCESS = 200
    CANDIDATE_POOL_EMPTY = 1001
    LLM_SERVICE_TIMEOUT = 1002
    INVALID_REQUEST = 1003
    FAMILY_NOT_FOUND = 1004
    MEMBER_NOT_FOUND = 1005


class WeightsDTO(BaseModel):
    cosine_similarity: float = Field(0.4, alias="cosineSimilarity", description="口味相似度权重")
    cuisine_match: float = Field(0.25, alias="cuisineMatch", description="菜系匹配权重")
    time_score: float = Field(0.15, alias="timeScore", description="烹饪时间权重")
    calorie_score: float = Field(0.15, alias="calorieScore", description="热量匹配权重")
    difficulty_score: float = Field(0.05, alias="difficultyScore", description="难度权重")

    class Config:
        populate_by_name = True

    @classmethod
    def default_weights(cls) -> "WeightsDTO":
        return cls()

    @classmethod
    def busy_mode(cls) -> "WeightsDTO":
        return cls(cosine_similarity=0.25, cuisine_match=0.15, time_score=0.40, calorie_score=0.15, difficulty_score=0.05)

    @classmethod
    def health_mode(cls) -> "WeightsDTO":
        return cls(cosine_similarity=0.30, cuisine_match=0.15, time_score=0.10, calorie_score=0.35, difficulty_score=0.10)

    @classmethod
    def taste_mode(cls) -> "WeightsDTO":
        return cls(cosine_similarity=0.50, cuisine_match=0.30, time_score=0.10, calorie_score=0.05, difficulty_score=0.05)


class MemberProfile(BaseModel):
    member_id: Optional[Union[int, str]] = Field(None, alias="memberId", description="成员ID（兼容Java的String序列化）")
    role_name: str = Field("", alias="roleName", description="成员称呼")
    gender: int = Field(1, description="性别（1:男，0:女）")
    height: Optional[float] = Field(None, description="身高（cm）")
    weight: Optional[float] = Field(None, description="体重（kg）")
    activity_level: Optional[int] = Field(None, alias="activityLevel", description="日常活动强度")
    special_stage: Optional[int] = Field(None, alias="specialStage", description="特殊生理阶段")
    health_goals: List[str] = Field(default_factory=list, alias="healthGoals", description="核心健康目标")
    chronic_diseases: List[str] = Field(default_factory=list, alias="chronicDiseases", description="慢性病史")
    allergens: List[str] = Field(default_factory=list, description="过敏原")
    religious_diet: str = Field("NONE", alias="religiousDiet", description="宗教/饮食信仰")
    cuisine_prefs: List[str] = Field(default_factory=list, alias="cuisinePrefs", description="菜系偏好")
    spiciness_level: int = Field(0, alias="spicinessLevel", description="辣度偏好")
    sweetness_level: int = Field(3, alias="sweetnessLevel", description="甜度偏好")
    saltiness_level: int = Field(3, alias="saltinessLevel", description="咸度偏好")
    picky_eating_list: List[str] = Field(default_factory=list, alias="pickyEatingList", description="挑食清单")
    latest_fbg: Optional[float] = Field(None, alias="latestFbg", description="近期空腹血糖")
    latest_sbp: Optional[int] = Field(None, alias="latestSbp", description="近期收缩压")
    latest_dbp: Optional[int] = Field(None, alias="latestDbp", description="近期舒张压")

    class Config:
        populate_by_name = True
        from_attributes = True

    def get_member_id_int(self) -> Optional[int]:
        if self.member_id is None:
            return None
        return int(self.member_id) if isinstance(self.member_id, str) else self.member_id


class RecommendRequest(BaseModel):
    family_id: int = Field(..., alias="familyId", description="家庭ID")
    meal_type: int = Field(3, alias="mealType", description="餐别: 1=早餐, 2=午餐, 3=晚餐, 4=加餐")
    target_count: int = Field(3, alias="targetCount", description="目标菜品数量")
    mode: str = Field("B", description="A=基底+外挂模式, B=传统合餐模式")
    members: List[MemberProfile] = Field(default_factory=list, description="家庭成员画像列表（Push模式核心数据）")
    kitchen_appliances: List[str] = Field(default_factory=list, alias="kitchenAppliances", description="厨房设备列表")
    weights: Optional[WeightsDTO] = Field(None, description="动态权重配置（上下文感知推荐）")

    class Config:
        populate_by_name = True


class FamilyProfile(BaseModel):
    family_id: int = Field(..., alias="familyId")
    family_name: str = Field("", alias="familyName")
    kitchen_appliances: List[str] = Field(default_factory=list, alias="kitchenAppliances")
    members: List[MemberProfile] = Field(default_factory=list)

    class Config:
        populate_by_name = True


class IngredientItem(BaseModel):
    ingredient_id: int = Field(..., alias="ingredientId")
    name: str
    amount_g: int = Field(..., alias="amountG")
    category: str

    class Config:
        populate_by_name = True


class RecipeBasic(BaseModel):
    recipe_id: int = Field(..., alias="recipeId")
    recipe_name: str = Field(..., alias="recipeName")
    cover_url: Optional[str] = Field(None, alias="coverUrl")
    cuisine_type: str = Field("", alias="cuisineType")
    spiciness_level: int = Field(0, alias="spicinessLevel")
    sweetness_level: int = Field(3, alias="sweetnessLevel")
    saltiness_level: int = Field(3, alias="saltinessLevel")
    req_appliance: Optional[str] = Field(None, alias="reqAppliance")
    prep_time_min: int = Field(0, alias="prepTimeMin")
    difficulty: int = Field(1)
    total_kcal: int = Field(0, alias="totalKcal")
    is_high_sodium: int = Field(0, alias="isHighSodium")
    is_high_gi: int = Field(0, alias="isHighGi")
    suit_special_stage: List[str] = Field(default_factory=list, alias="suitSpecialStage")

    class Config:
        populate_by_name = True


class RecipeDetail(RecipeBasic):
    cooking_steps: List[Dict[str, Any]] = Field(default_factory=list, alias="cookingSteps")
    ingredients: List[IngredientItem] = Field(default_factory=list, alias="ingredientList")

    class Config:
        populate_by_name = True


class WarningInfo(BaseModel):
    member_id: int = Field(..., alias="memberId")
    role_name: str = Field(..., alias="roleName")
    color: str
    reason: str

    class Config:
        populate_by_name = True


class RecipeWithWarning(BaseModel):
    recipe: RecipeDetail
    warnings: List[WarningInfo] = Field(default_factory=list)
    score: float = 0.0


class RecommendResponse(BaseModel):
    mode_a_base: Optional[RecipeDetail] = Field(None, alias="modeABase")
    mode_a_addons: Dict[str, RecipeDetail] = Field(default_factory=dict, alias="modeAAddons")
    mode_b_recipes: List[RecipeWithWarning] = Field(default_factory=list, alias="modeBRecipes")
    all_warnings: List[WarningInfo] = Field(default_factory=list, alias="allWarnings")

    class Config:
        populate_by_name = True


class SubstituteRequest(BaseModel):
    family_id: int = Field(..., alias="familyId")
    recipe_id: int = Field(..., alias="recipeId")

    class Config:
        populate_by_name = True


class SubstituteResponse(BaseModel):
    original_recipe: RecipeDetail = Field(..., alias="originalRecipe")
    substitute_recipe: RecipeDetail = Field(..., alias="substituteRecipe")
    reason: str

    class Config:
        populate_by_name = True


class ChatRequest(BaseModel):
    question: str
    family_id: Optional[int] = Field(None, alias="familyId")
    history: List[Dict[str, str]] = Field(default_factory=list)

    class Config:
        populate_by_name = True


class ChatResponse(BaseModel):
    answer: str
    sources: List[str] = Field(default_factory=list)


class PythonAiResult(BaseModel):
    code: int = Field(200, description="状态码: 200=成功, 1001=候选池被切空, 1002=LLM服务超时")
    msg: str = Field("success", description="状态信息")
    data: Optional[Any] = Field(None, description="响应数据")

    class Config:
        populate_by_name = True

    def is_success(self) -> bool:
        return self.code == 200

    @classmethod
    def success(cls, data: Any = None) -> "PythonAiResult":
        return cls(code=200, msg="success", data=data)

    @classmethod
    def error(cls, code: int, msg: str) -> "PythonAiResult":
        return cls(code=code, msg=msg, data=None)

    @classmethod
    def candidate_pool_empty(cls, msg: str = "根据您的全家禁忌，没有找到符合条件的菜品") -> "PythonAiResult":
        return cls(code=ErrorCode.CANDIDATE_POOL_EMPTY, msg=msg, data=None)

    @classmethod
    def llm_timeout(cls, msg: str = "AI服务响应超时，请稍后重试") -> "PythonAiResult":
        return cls(code=ErrorCode.LLM_SERVICE_TIMEOUT, msg=msg, data=None)
