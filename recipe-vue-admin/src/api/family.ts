import request from "@/utils/request";

/**
 * 家庭组查询参数
 */
export interface FamilyQuery {
  pageNo?: number;
  pageSize?: number;
  /** 家庭名称（模糊搜索） */
  familyName?: string;
}

/**
 * 家庭组展示对象（含创建者昵称）
 */
export interface FamilyVO {
  id: number;
  creatorId: number;
  familyName: string;
  kitchenAppliances: string[];
  createTime: string;
  isDeleted: number;
  /** 创建者（群主）昵称 */
  creatorNickname: string;
}

/**
 * 家庭成员基础信息
 */
export interface FamilyMemberItem {
  id: number;
  familyId: number;
  userId?: number;
  roleName: string;
  gender: number;
  birthDate: string;
  height: number;
  weight: number;
  activityLevel: number;
  specialStage: number;
  updateTime: string;
}

/**
 * 家庭详情 VO（包含成员列表）
 */
export interface FamilyDetailVO extends FamilyVO {
  members: FamilyMemberItem[];
}

/**
 * 家庭全局饮食禁忌分析 VO
 */
export interface FamilyGlobalRestrictionVO {
  globalAllergens: string[];
  globalPickyEatingList: string[];
  globalChronicDiseases: string[];
  analyzedMemberCount: number;
}

/**
 * 分页查询家庭列表
 */
export function getFamilyPage(params: FamilyQuery) {
  return request({
    url: "/family/page",
    method: "get",
    params
  });
}

/**
 * 查询家庭详情及成员名单
 * @param id 家庭ID
 */
export function getFamilyDetail(id: number) {
  return request({
    url: `/family/detail/${id}`,
    method: "get"
  });
}

/**
 * 一键获取家庭全局饮食红线并集分析
 * @param id 家庭ID
 */
export function getFamilyGlobalRestrictions(id: number) {
  return request({
    url: `/family/global-restrictions/${id}`,
    method: "get"
  });
}
