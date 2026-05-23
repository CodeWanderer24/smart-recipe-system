/**
 * utils/pages.js
 * 全局页面路径常量管理中心
 *
 * 规范：
 *  - 所有页面路由集中在此维护，页面间跳转统一使用此文件导出的常量
 *  - 修改页面路径时，只需改此处，全局生效，无需逐文件搜索替换
 *  - 常量命名格式：PAGE_模块名_页面名（全大写下划线分隔）
 *
 * 使用示例：
 *  import { PAGE_LOGIN, PAGE_INDEX } from '@/utils/pages.js';
 *  import nav from '@/utils/nav.js';
 *  nav.toLogin();
 *
 * @author chenxu
 */

// =====================================================
// TabBar 主页面（必须与 pages.json 中 tabBar.list 一致）
// =====================================================

/** 首页 - 智能推荐 */
export const PAGE_INDEX = '/pages/index/index';

/** 家庭档案页 */
export const PAGE_FAMILY = '/pages/family/index';

/** 购物清单页 */
export const PAGE_LIST = '/pages/list/index';

/** 个人中心页 */
export const PAGE_MINE = '/pages/mine/index';

// =====================================================
// 非 TabBar 页面（普通页面，可入栈）
// =====================================================

/** 登录页 */
export const PAGE_LOGIN = '/pages/login/index';

// =====================================================
// 家庭模块相关页面
// =====================================================

/** 成员档案编辑页（参数：?memberId=xx&familyId=xx，新增时不传 memberId） */
export const PAGE_MEMBER_EDIT = '/pages/family/member-edit';

/** 成员详情展示页（参数：?memberId=xx） */
export const PAGE_MEMBER_DETAIL = '/pages/family/member-detail';

// =====================================================
// 食谱模块相关页面（待开发，提前占位）
// =====================================================

/** 食谱详情页（参数：?recipeId=xx） */
export const PAGE_RECIPE_DETAIL = '/pages/recipe/detail';

/** AI 智能管家聊天页 */
export const PAGE_CHAT = '/pages/chat/index';

/** 沉浸式烹饪模式页 */
export const PAGE_COOKING = '/pages/recipe/cooking';

export const PAGE_RECORD = '/pages/record/index'

// =====================================================
// 导出全量路径 Map（用于调试或动态跳转场景）
// =====================================================
export const PAGE_MAP = {
  INDEX: PAGE_INDEX,
  FAMILY: PAGE_FAMILY,
  LIST: PAGE_LIST,
  MINE: PAGE_MINE,
  LOGIN: PAGE_LOGIN,
  MEMBER_EDIT: PAGE_MEMBER_EDIT,
  MEMBER_DETAIL: PAGE_MEMBER_DETAIL,
  RECIPE_DETAIL: PAGE_RECIPE_DETAIL,
  CHAT: PAGE_CHAT,
  COOKING: PAGE_COOKING,
  RECORD: PAGE_RECORD,
};

export default PAGE_MAP;
