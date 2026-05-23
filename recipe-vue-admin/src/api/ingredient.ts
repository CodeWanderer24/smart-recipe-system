import request from "@/utils/request";

/**
 * 食材基础信息
 */
export interface Ingredient {
  id?: number;
  name: string;
  category: string;
  energyKcal: number;
  proteinG: number;
  fatG: number;
  carbsG: number;
  sodiumMg: number;
  purineMg?: number;
  giValue?: number;
  allergenTags?: string | string[];
  religiousTags?: string | string[];
  substituteTags?: string | string[];
}

export interface IngredientQuery {
  pageNo?: number;
  pageSize?: number;
  keyword?: string;
  category?: string;
}

export interface IngredientFullQuery extends IngredientQuery {
  minKcal?: number;
  maxKcal?: number;
  maxGiValue?: number;
  minProtein?: number;
  allergenTag?: string;
}

/**
 * 分页获取食材列表
 */
export function getIngredientPage(params: IngredientQuery) {
  return request({
    url: "/ingredient/page",
    method: "get",
    params
  });
}

/**
 * 多维度精确富查询食材
 */
export function getIngredientQueryPage(params: IngredientFullQuery) {
  return request({
    url: "/ingredient/query",
    method: "get",
    params
  });
}

/**
 * 获取食材详情
 */
export function getIngredientDetail(id: number) {
  return request({
    url: `/ingredient/${id}`,
    method: "get"
  });
}

/**
 * 关键字远程搜索食材 (最多20条)
 */
export function searchIngredients(keyword: string) {
  return request({
    url: "/ingredient/search",
    method: "get",
    params: { keyword }
  });
}

/**
 * 获取所有食材分类
 */
export function getIngredientCategories() {
  return request({
    url: "/ingredient/categories",
    method: "get"
  });
}

/**
 * 新增食材
 */
export function addIngredient(data: Ingredient) {
  return request({
    url: "/ingredient/add",
    method: "post",
    data: data
  });
}

/**
 * 修改食材
 */
export function updateIngredient(data: Ingredient) {
  return request({
    url: "/ingredient/update",
    method: "put",
    data: data
  });
}

/**
 * 删除食材
 */
export function deleteIngredient(id: number) {
  return request({
    url: `/ingredient/delete/${id}`,
    method: "delete"
  });
}
