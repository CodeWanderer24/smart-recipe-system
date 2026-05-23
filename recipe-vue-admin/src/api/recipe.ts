import request from "@/utils/request";

/**
 * 食谱-食材关联表单
 */
export interface RecipeIngredientRel {
  ingredientId: number;
  ingredientName?: string;
  amountG?: number;
  processMethod?: string;
  isSubstitutable?: number;
}

/**
 * 食谱表单数据
 */
export interface RecipeForm {
  id?: number;
  recipeName: string;
  cuisineType?: string;
  difficulty?: number;
  spicinessLevel?: number;
  sweetnessLevel?: number; // 甜度
  saltinessLevel?: number; // 咸度
  reqAppliance?: string;   // 所需厨具
  prepTimeMin?: number;    // 总烹饪耗时
  coverUrl?: string;
  status?: number;         // 0下架 1上架
  cookingSteps?: any[];    // 烹饪步骤
  ingredientList?: RecipeIngredientRel[];
}

export interface RecipeQuery {
  pageNo?: number;
  pageSize?: number;
  keyword?: string;
  cuisineType?: string;
}

export interface RecipeFullQuery extends RecipeQuery {
  difficulty?: number;
  maxSpicinessLevel?: number;
  maxPrepTime?: number;
  minKcal?: number;
  maxKcal?: number;
  isHighSodium?: number;
  isHighGi?: number;
  reqAppliance?: string;
}

/**
 * 分页获取食谱列表
 */
export function getRecipePage(params: RecipeQuery) {
  return request({
    url: "/recipe/page",
    method: "get",
    params
  });
}

/**
 * 多维度精确富查询食谱
 */
export function getRecipeQueryPage(params: RecipeFullQuery) {
  return request({
    url: "/recipe/query",
    method: "get",
    params
  });
}

/**
 * 获取食谱详情 (包括食材与营养面板)
 */
export function getRecipeDetail(id: number) {
  return request({
    url: `/recipe/detail/${id}`,
    method: "get"
  });
}

/**
 * 获取所有不重复菜系列表
 */
export function getCuisineTypes() {
  return request({
    url: "/recipe/cuisine-types",
    method: "get"
  });
}

/**
 * 新增食谱
 */
export function saveRecipe(data: RecipeForm) {
  return request({
    url: "/recipe/save",
    method: "post",
    data
  });
}

/**
 * 修改食谱
 */
export function updateRecipe(data: RecipeForm) {
  return request({
    url: "/recipe/update",
    method: "put",
    data
  });
}

/**
 * 修改食谱状态
 */
export function updateRecipeStatus(id: number, status: number) {
  return request({
    url: `/recipe/status/${id}/${status}`,
    method: "put"
  });
}

/**
 * 删除食谱
 */
export function deleteRecipe(id: number) {
  return request({
    url: `/recipe/delete/${id}`,
    method: "delete"
  });
}
