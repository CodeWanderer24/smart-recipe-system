/**
 * utils/nav.js
 * 统一导航工具 - 封装 uni-app 所有跳转方式
 *
 * 功能：
 *  1. 按语义区分跳转类型（navigate / switchTab / redirectTo / reLaunch）
 *  2. 自动序列化对象参数为 URL Query String，无需手动拼接
 *  3. 提供携参跳转和无参跳转两种形式
 *  4. 导出命名式快捷方法（toLogin / toIndex 等），维护成本极低
 *
 * 跳转方式说明：
 *  - navigate  压栈跳转，可返回（适合详情页/编辑页等）
 *  - switchTab  切换 TabBar（只能跳 tabBar 页，不会压栈）
 *  - redirect   替换当前页（不可返回，适合 OAuth/中转页）
 *  - reLaunch   清空栈并跳转（适合「退出登录后回首页」「登录成功后回主页」）
 *
 * 使用示例：
 *  import nav from '@/utils/nav.js';
 *
 *  nav.navigate(PAGE_MEMBER_EDIT, { memberId: 123, familyId: 456 })
 *  nav.toLogin()
 *  nav.toIndex()
 *  nav.back()
 *  nav.back(2)  // 返回2层
 *
 * @author chenxu
 */

import {
  PAGE_INDEX,
  PAGE_FAMILY,
  PAGE_LIST,
  PAGE_MINE,
  PAGE_LOGIN,
  PAGE_MEMBER_EDIT,
  PAGE_MEMBER_DETAIL,
  PAGE_RECIPE_DETAIL,
  PAGE_RECORD,
} from './pages.js';

// =====================================================
// 工具函数：对象参数 → URL Query 字符串
// =====================================================

/**
 * 将对象参数序列化为 URL Query 字符串
 * 例如 { id: 1, name: '番茄' } => '?id=1&name=%E7%95%AA%E8%8C%84'
 * @param {object} params
 * @returns {string} 如 '?key=val&...'，无参数时返回空字符串
 */
function buildQuery(params = {}) {
  if (!params || typeof params !== 'object') return '';
  const entries = Object.entries(params).filter(
    ([, v]) => v !== undefined && v !== null && v !== ''
  );
  if (entries.length === 0) return '';
  return '?' + entries.map(([k, v]) => {
    // 处理对象类型参数，先转为 JSON 字符串再编码
    const value = typeof v === 'object' ? JSON.stringify(v) : v;
    return `${k}=${encodeURIComponent(value)}`;
  }).join('&');
}

// =====================================================
// 核心跳转方法
// =====================================================

const nav = {

  /**
   * 压栈跳转（保留当前页，可点返回键回来）
   * 适用：详情页、编辑页等子页面
   * @param {string} url    - 目标页面路径（使用 pages.js 导出的常量）
   * @param {object} params - 可选携带参数（自动序列化为 query string）
   */
  navigate(url, params = {}) {
    uni.navigateTo({ url: url + buildQuery(params) });
  },

  /**
   * 切换 TabBar 页（不压栈，只切换底部 Tab）
   * 适用：首页/家庭/清单/我的 四个 TabBar 页
   * 注意：无法携带参数（uni-app 限制）
   * @param {string} url - 目标 tab 页路径
   */
  switchTab(url) {
    uni.switchTab({ url });
  },

  /**
   * 替换当前页跳转（替换当前栈，不可返回）
   * 适用：登录中转页、OAuth 回调页等
   * @param {string} url    - 目标页面路径
   * @param {object} params - 可选携带参数
   */
  redirect(url, params = {}) {
    uni.redirectTo({ url: url + buildQuery(params) });
  },

  /**
   * 清空栈并跳转（关闭所有页面再打开目标页）
   * 适用：登录成功后跳首页、退出登录后跳登录页
   * @param {string} url    - 目标页面路径
   * @param {object} params - 可选携带参数
   */
  reLaunch(url, params = {}) {
    uni.reLaunch({ url: url + buildQuery(params) });
  },

  /**
   * 返回上级（或多级）页面
   * @param {number} delta - 返回的层数，默认 1
   */
  back(delta = 1) {
    uni.navigateBack({ delta });
  },

  // =====================================================
  // 语义化快捷跳转方法（最常用，可直接调用）
  // =====================================================

  /** 跳转到登录页（reLaunch 清栈，不可返回） */
  toLogin() {
    this.reLaunch(PAGE_LOGIN);
  },

  /** 登录成功后跳转首页（reLaunch 清栈，避免返回登录页） */
  toIndex() {
    this.reLaunch(PAGE_INDEX);
  },

  /** 切换到家庭Tab */
  toFamily() {
    this.switchTab(PAGE_FAMILY);
  },

  /** 切换到购物清单Tab */
  toList() {
    this.switchTab(PAGE_LIST);
  },

  /** 切换到个人中心Tab */
  toMine() {
    this.switchTab(PAGE_MINE);
  },

  /**
   * 跳转到成员档案编辑页
   * @param {object} params - { familyId, memberId }（memberId 为空则为新增模式）
   */
  toMemberEdit(params = {}) {
    this.navigate(PAGE_MEMBER_EDIT, params);
  },

  /**
   * 跳转到成员详情展示页
   * @param {number|string} memberId - 成员 ID
   */
  toMemberDetail(memberId) {
    this.navigate(PAGE_MEMBER_DETAIL, { memberId });
  },
  
  toRecord() {
    this.navigate(PAGE_RECORD);
  },

  /**
   * 跳转到食谱详情页
   * @param {number|string} recipeId - 食谱 ID
   */
  toRecipeDetail(recipeId) {
    this.navigate(PAGE_RECIPE_DETAIL, { recipeId });
  },
};

export default nav;
