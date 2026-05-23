/**
 * 数据字典映射
 */

// 菜系类型映射
export const CUISINE_TYPE = {
  SICHUAN: { label: '川湘（麻辣）', type: 'danger' },
  ZHEJIANG: { label: '江浙（清淡）', type: 'success' },
  CANTONESE: { label: '粤菜（原味）', type: 'primary' },
  NORTHERN: { label: '北方菜（咸香）', type: 'warning' },
  WESTERN: { label: '西式简餐', type: 'info' },
  COMMON: { label: '家常菜', type: 'info' }
};

// 难度等级映射
export const DIFFICULTY_LEVEL = {
  1: { label: '简单', type: 'success' },
  2: { label: '中等', type: 'warning' },
  3: { label: '困难', type: 'danger' }
};

// 用户状态映射
export const USER_STATUS = {
  1: { label: '正常', type: 'success' },
  0: { label: '封禁', type: 'danger' }
};

// 活动强度映射
export const ACTIVITY_LEVEL = {
  1: { label: '极轻（久坐）', type: 'info' },
  2: { label: '轻度', type: 'success' },
  3: { label: '中度', type: 'warning' },
  4: { label: '重度（体力）', type: 'danger' }
};

// 特殊生理阶段映射
export const SPECIAL_STAGE = {
  0: { label: '无', type: 'info' },
  1: { label: '孕期', type: 'warning' },
  2: { label: '哺乳期', type: 'warning' },
  3: { label: '青少年发育期', type: 'primary' }
};

// 厨房设施映射
export const KITCHEN_APPLIANCE = {
  OVEN: { label: '🔥 烤箱', type: 'danger' },
  AIR_FRYER: { label: '💨 空气炸锅', type: 'success' },
  MICROWAVE: { label: '📡 微波炉', type: 'primary' },
  STEAMER: { label: '♨️ 蒸锅', type: 'warning' },
  INDUCTION_COOKER: { label: '⚡ 电磁炉', type: 'info' },
  RICE_COOKER: { label: '🍚 电饭锅', type: 'info' }
};

// 健康目标映射
export const HEALTH_GOAL = {
  FAT_LOSS: { label: '减脂', type: 'danger' },
  MUSCLE: { label: '增肌', type: 'success' },
  MAINTAIN: { label: '维持', type: 'info' },
  LOWER_BP: { label: '降压', type: 'primary' },
  SUGAR_CTRL: { label: '控糖', type: 'warning' }
};

// 慢性病史映射
export const CHRONIC_DISEASE = {
  DIABETES_2: { label: '二型糖尿病', type: 'danger' },
  HYPERTENSION: { label: '高血压', type: 'danger' },
  HYPERLIPIDEMIA: { label: '高血脂', type: 'warning' },
  GOUT: { label: '痛风', type: 'danger' },
  FATTY_LIVER: { label: '脂肪肝', type: 'warning' },
  ULCER: { label: '胃肠道溃疡', type: 'warning' }
};

// 菜系偏好映射
export const CUISINE_PREFERENCE = {
  SICHUAN: { label: '川湘（麻辣）', type: 'danger' },
  ZHEJIANG: { label: '江浙（清淡）', type: 'success' },
  CANTONESE: { label: '粤菜（原味）', type: 'primary' },
  NORTHERN: { label: '北方菜（咸香）', type: 'warning' },
  WESTERN: { label: '西式简餐', type: 'info' }
};

// 食谱状态映射
export const RECIPE_STATUS = {
  1: { label: '已上架', type: 'success' },
  0: { label: '已下架', type: 'info' }
};

// 获取字典项
export function getDictItem(dict: Record<string | number, any>, key: string | number) {
  return dict[key] || { label: String(key), type: 'info' };
}