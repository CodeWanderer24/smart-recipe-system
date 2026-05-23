import request from "@/utils/request";

/**
 * C端用户展示对象（已脱敏）
 */
export interface SysUserVO {
  id: number;
  /** 脱敏后的手机号 (e.g. 188****8888) */
  phone: string;
  nickname: string;
  /** 账号状态：1=正常，0=封禁 */
  status: number;
  createTime: string;
}

/**
 * 用户分页查询参数
 */
export interface UserQuery {
  pageNo?: number;
  pageSize?: number;
  /** 昵称（模糊搜索） */
  nickname?: string;
  /** 手机号（精确搜索） */
  phone?: string;
}

/**
 * 分页查询C端用户
 * 支持昵称模糊、手机号精确搜索。返回信息中手机号中心4位打码。
 */
export function getUserPage(params: UserQuery) {
  return request({
    url: "/user/page",
    method: "get",
    params,
  });
}

/**
 * 账号状态修改（封禁/解封）
 * @param id 用户唯一ID
 * @param status 新状态 (0:封禁, 1:正常)
 */
export function changeUserStatus(id: number, status: number) {
  return request({
    url: `/user/status/${id}/${status}`,
    method: "put",
  });
}

/**
 * 重置密码
 * 管理员强制重置用户密码为默认值 (123456)，并使其下线。
 * @param id 用户唯一ID
 */
export function resetUserPassword(id: number) {
  return request({
    url: `/user/password/${id}/reset`,
    method: "put",
  });
}
