import request from "@/utils/request";

/**
 * 获取所有厨房家电字典
 */
export function getApplianceList() {
  return request({
    url: "/appliance/list", // 假设后端提供了这个接口
    method: "get"
  });
}