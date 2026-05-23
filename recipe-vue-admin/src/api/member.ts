import request from "@/utils/request";

/**
 * 家庭成员聚合保存 DTO
 * 聚合了生理基础表 (family_member) 和 饮食画像表 (member_dietary_profile) 的所有字段
 */
export interface MemberSaveDTO {
  /** 成员ID（新增时不传，修改时必传） */
  id?: number;
  /** 所属家庭ID（必传） */
  familyId: number;
  /** 关联的系统用户ID（选传） */
  userId?: number;
  /** 成员称呼 */
  roleName: string;
  /** 性别（1:男，0:女） */
  gender: number;
  /** 出生日期 */
  birthDate: string;
  /** 身高（cm） */
  height: number;
  /** 体重（kg） */
  weight: number;
  /** 日常活动强度（1:极轻，2:轻度，3:中度，4:重度） */
  activityLevel: number;
  /** 特殊生理阶段（0:无，1:孕期，2:哺乳期，3:青少年发育期） */
  specialStage: number;
  /** 核心健康目标 */
  healthGoals: string[];
  /** 慢性病史 */
  chronicDiseases: string[];
  /** 过敏原 */
  allergens: string[];
  /** 宗教/饮食信仰 */
  religiousDiet: string;
  /** 菜系偏好 */
  cuisinePrefs: string[];
  /** 辣度偏好（0~3） */
  spicinessLevel: number;
  /** 酸甜度偏好（1~5） */
  sweetnessLevel: number;
  /** 咸淡度偏好（1~5） */
  saltinessLevel: number;
  /** 挑食清单 */
  pickyEatingList: string[];
  /** 近期空腹血糖 */
  latestFbg?: number;
  /** 近期收缩压 */
  latestSbp?: number;
  /** 近期舒张压 */
  latestDbp?: number;
}

/**
 * 成员画像展示 VO
 */
export interface MemberProfileVO {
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
  healthGoals: string[];
  chronicDiseases: string[];
  allergens: string[];
  religiousDiet: string;
  cuisinePrefs: string[];
  spicinessLevel: number;
  sweetnessLevel: number;
  saltinessLevel: number;
  pickyEatingList: string[];
  latestFbg?: number;
  latestSbp?: number;
  latestDbp?: number;
}

/**
 * 局部更新体征 DTO
 */
export interface MemberBasicUpdateDTO {
  id: number;
  height?: number;
  weight?: number;
  activityLevel?: number;
  specialStage?: number;
}

/**
 * 保存或修改家庭成员（聚合保存生理+画像两张表）
 */
export function saveOrUpdateMember(data: MemberSaveDTO) {
  return request({
    url: "/member/save",
    method: "post",
    data
  });
}

/**
 * 查询家庭成员画像详情
 * @param id 成员的唯一ID
 */
export function getMemberProfile(id: number) {
  return request({
    url: `/member/profile/${id}`,
    method: "get"
  });
}

/**
 * 局部更新成员基础体征
 */
export function updateMemberBasicMetrics(data: MemberBasicUpdateDTO) {
  return request({
    url: "/member/metrics",
    method: "put",
    data
  });
}

/**
 * 删除家庭成员
 * @param id 成员ID
 */
export function deleteMember(id: number) {
  return request({
    url: `/app/member/delete/${id}`,
    method: "delete"
  });
}
