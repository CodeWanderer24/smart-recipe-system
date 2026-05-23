/**
 * utils/api.js
 * 全局接口汇总 - 按业务模块分组管理
 *
 * 所有接口路径在此统一维护，避免路径散落在各页面中。
 * 每个页面按需 import 对应模块的方法即可。
 *
 * @author chenxu
 */

import http from './request.js';

// =====================================================
// C 端认证模块
// =====================================================
export const authApi = {
  /** 发送手机验证码（演示模式直接返回验证码） */
  sendCode: (phone) => http.post('/app/auth/code', { phone }),

  /** 手机号+验证码登录/注册（有则登录，无则注册） */
  login: (phone, code) => http.post('/app/auth/login', { phone, code }),
};

// =====================================================
// C 端家庭模块
// =====================================================
export const familyApi = {
  /** 获取"我的家庭"（含成员完整画像列表，首次自动创建） */
  getMyFamily: () => http.get('/app/family/my'),
  
    /** 更新"我的家庭"（名称和家电） */
    updateMyFamily: (data) => http.put('/app/family/update', data),
};

// =====================================================
// C 端成员模块
// =====================================================
export const memberApi = {
  /** 保存/更新家庭成员（含越权校验）。id 为空=新增，不为空=修改 */
  save: (data) => http.post('/app/member/save', data),

  /** 删除家庭成员 */
  remove: (id) => http.delete(`/app/member/delete/${id}`),

  /** 获取成员完整画像详情（复用 Web 端接口） */
  getProfile: (id) => http.get(`/member/profile/${id}`),
};

// =====================================================
// C 端食谱模块
// =====================================================
export const recipeApi = {
  /** 多维度查询分页食谱（支持菜名、难度、卡路里、GI等组合过滤） */
  queryPage: (params) => http.get('/recipe/query', params),

  /** 获取所有的有效菜系列表字典 */
  getCuisineTypes: () => http.get('/recipe/cuisine-types'),

  /** 获取食谱详情（参数：recipeId） */
  getDetail: (recipeId) => http.get(`/recipe/detail/${recipeId}`),
};

// =====================================================
// C 端购物清单模块
// =====================================================
export const shoppingApi = {
  /** 获取今日购物清单（根据当日餐单生成） */
  getToday: () => http.get('/shopping-list/today'),

  /** 获取当前用户的最新购物清单 (MVP 版将自动生成) */
  getLatest: () => http.get('/shopping-list/latest'),

  /** 获取指定日期的购物清单 */
  getByDate: (planDate) => http.get('/shopping-list/date', { params: { planDate } }),
  
    /** 获取聚合后的购物清单（按超市区域分类） */
    getAggregatedItems: () => http.get('/shopping-list/aggregated'),

  /** 修改清单内某一食材的勾选状态 */
  toggleItemStatus: (listId, itemIndex, newStatus) =>
    http.post(`/shopping-list/toggle?listId=${listId}&itemIndex=${itemIndex}&newStatus=${newStatus}`),

  /** 根据选中的菜谱生成购物清单 */
  generateFromRecipes: (recipeIds) => http.post('/shopping-list/generate', { recipeIds })
  
};

// =====================================================
// C 端 AI 推荐模块
// =====================================================
export const recommendApi = {
  /** 一键生成AI配餐方案（根据家庭画像智能推荐3菜1汤，带红绿灯预警） */
  generateMealPlan: (mealType = 3) => http.post('/app/recommend/generate', null, { params: { mealType } }),

  /** 智能替换指定食谱（寻找同品类、热量相近的替代菜品） */
  substituteRecipe: (recipeId) => http.post(`/app/recommend/substitute/${recipeId}`)
};

// =====================================================
// C 端 AI 问答模块
// =====================================================
export const chatApi = {
  /** AI智能问答（支持家庭上下文的个性化建议） */
  ask: (data) => http.post('/app/chat/ask', data),
  
  /** AI流式问答（SSE打字机效果） */
  streamAsk: (question) => http.get('/app/chat/stream', { params: { question } })
};

/**
 * AI 智能问答
 * @param {Object} data - { question: string, history: array }
 * @returns {Promise} - { answer: string, sources: array }
 */
export const chatAsk = async (data) => {
  try {
    const result = await http.post('/app/chat/ask', data);
    // 后端直接返回 data 字段的内容
    return result;
  } catch (error) {
    console.error('AI问答请求失败:', error);
    throw error;
  }
};

// =====================================================
// C 端食谱计划模块
// =====================================================
export const dietPlanApi = {
  /** 保存今日食谱计划 */
  saveTodayPlan: (data) => http.post('/app/diet-plan/save', data)
};

// =====================================================
// C 端饮食打卡模块
// =====================================================
export const recordApi = {
  /** 健康打卡 */
  checkin: (data) => http.post('/app/record/checkin', data),

  /** 获取今日打卡记录 */
  getTodayRecords: () => http.get('/app/record/today'),

  /** 获取指定日期打卡记录 */
  getRecordsByDate: (date) => http.get('/app/record/date', { date }) 
};

// =====================================================
// 通用工具模块
// =====================================================
export const commonApi = {
  /** 上传文件（头像、食谱封面等） */
  uploadFile: (filePath, name = 'file', formData = {}) => http.upload('/common/upload', filePath, name, formData)
};


// =====================================================
// C 端评价模块 (UGC)
// =====================================================
export const reviewApi = {
  /** 提交评价 */
  submit: (data) => http.post('/app/comment/submit', data),

  /** 拉取指定食谱的评价列表 */
  getList: (recipeId) => http.get(`/app/comment/list/${recipeId}`),
};


// =====================================================
// C 端营养统计模块
// =====================================================
export const statsApi = {
  getToday: () => http.get('/app/stats/today'),
  getByDate: (date) => http.get('/app/stats/date', { date })
};



