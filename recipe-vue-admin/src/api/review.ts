import request from "@/utils/request";

/**
 * 评论基础信息
 */
export interface Review {
  id?: number;
  recipeId?: number;
  recipeName?: string;
  userId?: number;
  userNickname?: string;
  rating?: number;
  content?: string;
  images?: string[];
  auditStatus?: number;
  createTime?: string;
}

export interface ReviewQuery {
  pageNo?: number;
  pageSize?: number;
  recipeName?: string;
  userId?: number;
  auditStatus?: number;
}

/**
 * 分页获取待审核评论列表
 */
export function getReviewAuditPage(params: ReviewQuery) {
  return request({
    url: "/review/audit/page",
    method: "get",
    params
  });
}

/**
 * 更新评论审核状态
 */
export function updateReviewStatus(id: number, status: number) {
  return request({
    url: `/review/audit/status/${id}/${status}`,
    method: "put"
  });
}