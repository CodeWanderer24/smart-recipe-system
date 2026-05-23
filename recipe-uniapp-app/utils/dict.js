/**
 * utils/dict.js
 * 前端本地字典常量 - 与后端枚举保持一致
 *
 * 用于成员编辑表单中的下拉/多选/标签选项数据源。
 * 避免硬编码在各页面中，统一维护。
 *
 * @author chenxu
 */

/** 健康目标选项 */
export const HEALTH_GOALS = [
  { value: 'FAT_LOSS', label: '减脂瘦身' },
  { value: 'MUSCLE', label: '增肌塑形' },
  { value: 'MAINTAIN', label: '维持体重' },
  { value: 'LOWER_BP', label: '降压调理' },
  { value: 'SUGAR_CTRL', label: '控糖管理' },
];

/** 慢性病史选项 */
export const CHRONIC_DISEASES = [
  { value: 'DIABETES_2', label: '二型糖尿病' },
  { value: 'HYPERTENSION', label: '高血压' },
  { value: 'HYPERLIPIDEMIA', label: '高血脂' },
  { value: 'GOUT', label: '痛风' },
  { value: 'FATTY_LIVER', label: '脂肪肝' },
  { value: 'ULCER', label: '胃肠溃疡' },
];

/** 过敏原预设选项（用户也可自由输入） */
export const ALLERGEN_PRESETS = [
  { value: 'PEANUT', label: '花生' },
  { value: 'SEAFOOD', label: '海鲜' },
  { value: 'LACTOSE', label: '乳糖' },
  { value: 'SOY', label: '大豆' },
  { value: 'GLUTEN', label: '麸质' },
];

/** 宗教/饮食信仰选项 */
export const RELIGIOUS_DIETS = [
  { value: 'NONE', label: '无' },
  { value: 'HALAL', label: '清真' },
  { value: 'VEGAN', label: '纯素食' },
  { value: 'OVO_LACTO', label: '蛋奶素' },
];

/** 菜系偏好选项 */
export const CUISINE_PREFS = [
  { value: 'SICHUAN', label: '川湘麻辣' },
  { value: 'ZHEJIANG', label: '江浙清淡' },
  { value: 'CANTONESE', label: '粤菜原味' },
  { value: 'NORTHERN', label: '北方咸鲜' },
  { value: 'WESTERN', label: '西式简餐' },
];

/** 活动强度选项 */
export const ACTIVITY_LEVELS = [
  { value: 1, label: '极轻（久坐办公）' },
  { value: 2, label: '轻度（偶尔走动）' },
  { value: 3, label: '中度（日常运动）' },
  { value: 4, label: '重度（体力劳动）' },
];

/** 特殊生理阶段选项 */
export const SPECIAL_STAGES = [
  { value: 0, label: '无' },
  { value: 1, label: '孕期' },
  { value: 2, label: '哺乳期' },
  { value: 3, label: '青少年发育期' },
];

/** 厨房设施选项 */
export const KITCHEN_APPLIANCES =[
  { value: 'OVEN', label: '烤箱' },
  { value: 'AIR_FRYER', label: '空气炸锅' },
  { value: 'MICROWAVE', label: '微波炉' },
  { value: 'STEAMER', label: '蒸锅' },
  { value: 'INDUCTION_COOKER', label: '电磁炉' },
  { value: 'RICE_COOKER', label: '电饭锅' }
];

/**
 * 根据 value 从字典数组中查找 label
 */
export function getDictLabel(dict, value) {
  const item = dict.find(d => d.value === value);
  return item ? item.label : (value !== undefined && value !== null ? value : '-');
}

/**
 * 根据 values 数组从字典数组中查找所有 labels
 */
export function getDictLabels(dict, values) {
  if (!values || !Array.isArray(values)) return [];
  return values.map(v => getDictLabel(dict, v));
}
