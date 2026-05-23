import request from '@/utils/request';

/**
 * 登录请求体参数
 */
export interface LoginParams {
  phone?: string;
  password?: string;
  code?: string;
  username?: string; // 兼容
}

/**
 * 注册请求体参数
 */
export interface RegisterParams {
  phone: string;
  password?: string;
  nickname?: string;
}

/**
 * 登录接口
 * @param data 
 * @returns 
 */
export function login(data: LoginParams) {
  // 根据接口文档假设的 API 路径 
  return request({
    url: '/admin/login',
    method: 'post',
    data
  });
}

/**
 * 注册接口
 * @param data 
 * @returns 
 */
export function register(data: RegisterParams) {
  return request({
    url: '/admin/register',
    method: 'post',
    data
  });
}

/**
 * 登出接口
 * @returns 
 */
export function logout() {
  return request({
    url: '/admin/logout',
    method: 'post'
  });
}

// 仅保留基础的鉴权功能，移除验证码
