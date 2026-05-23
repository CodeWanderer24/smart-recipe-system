/*
 * Smart Recipe System - 数据库初始化脚本
 * 适用版本：MySQL 8.0+
 * 字符集：utf8mb4 (支持全字符)
 */

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS `smart_recipe_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `smart_recipe_db`;

-- 清理旧表（如果存在）
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `sys_user`, `family`, `family_member`, `member_dietary_profile`, `ingredient_base`, `recipe`, `recipe_ingredient_rel`, `diet_record`, `recipe_comment`, `family_private_recipe`, `shopping_list`, `diet_plan`, `daily_nutrition_stats`, `user_points_badge`;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------
-- 1. 用户账号主表 (用于登录鉴权)
-- ----------------------------
CREATE TABLE `sys_user` (
  `id` BIGINT NOT NULL COMMENT '用户唯一ID (建议雪花算法)',
  `phone` VARCHAR(11) NOT NULL COMMENT '手机号 (登录账号)',
  `password` VARCHAR(255) NOT NULL COMMENT '密码 (BCrypt加密)',
  `nickname` VARCHAR(50) DEFAULT NULL COMMENT '微信/系统昵称',
  `status` TINYINT DEFAULT '1' COMMENT '账号状态 (1:正常, 0:封禁)',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户账号主表';

-- ----------------------------
-- 2. 家庭组主表 (公共资源约束)
-- ----------------------------
CREATE TABLE `family` (
  `id` BIGINT NOT NULL,
  `creator_id` BIGINT NOT NULL COMMENT '创建者ID',
  `family_name` VARCHAR(50) DEFAULT NULL COMMENT '家庭名称',
  `kitchen_appliances` JSON DEFAULT NULL COMMENT '厨房硬件清单: ["OVEN","AIR_FRYER"]',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `is_deleted` TINYINT DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家庭组主表';

-- ----------------------------
-- 3. 家庭成员基础生理表 (计算BMR/TDEE依据)
-- ----------------------------
CREATE TABLE `family_member` (
  `id` BIGINT NOT NULL,
  `family_id` BIGINT NOT NULL COMMENT '关联家庭ID',
  `user_id` BIGINT DEFAULT NULL COMMENT '关联账号ID (可选)',
  `role_name` VARCHAR(20) NOT NULL COMMENT '成员称呼 (如:父亲)',
  `gender` TINYINT NOT NULL COMMENT '1:男, 0:女',
  `birth_date` DATE NOT NULL COMMENT '出生日期',
  `height` DECIMAL(5,2) NOT NULL COMMENT '身高(cm)',
  `weight` DECIMAL(5,2) NOT NULL COMMENT '体重(kg)',
  `activity_level` TINYINT NOT NULL COMMENT '1:极轻, 2:轻, 3:中, 4:重',
  `special_stage` TINYINT DEFAULT '0' COMMENT '0:无, 1:孕期, 2:哺乳期, 3:发育期',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_family_id` (`family_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家庭成员基础生理表';

-- ----------------------------
-- 4. 成员饮食画像与病理表 (推荐算法核心依据)
-- ----------------------------
CREATE TABLE `member_dietary_profile` (
  `member_id` BIGINT NOT NULL COMMENT '关联成员ID',
  `health_goals` JSON NOT NULL COMMENT '健康目标: ["FAT_LOSS","MUSCLE"]',
  `chronic_diseases` JSON DEFAULT NULL COMMENT '慢性病: ["DIABETES_2","GOUT"]',
  `allergens` JSON NOT NULL COMMENT '过敏原: ["PEANUT","SEAFOOD"]',
  `religious_diet` VARCHAR(20) DEFAULT 'NONE' COMMENT '宗教禁忌',
  `cuisine_prefs` JSON DEFAULT NULL COMMENT '菜系偏好: ["SICHUAN","CANTONESE"]',
  `spiciness_level` TINYINT NOT NULL COMMENT '辣度滑块 (0-3)',
  `sweetness_level` TINYINT NOT NULL COMMENT '甜度滑块 (1-5)',
  `saltiness_level` TINYINT NOT NULL COMMENT '咸度滑块 (1-5)',
  `picky_eating_list` JSON DEFAULT NULL COMMENT '挑食清单: ["香菜","大葱"]',
  `latest_fbg` DECIMAL(4,1) DEFAULT NULL COMMENT '空腹血糖',
  `latest_sbp` SMALLINT DEFAULT NULL COMMENT '收缩压',
  `latest_dbp` SMALLINT DEFAULT NULL COMMENT '舒张压',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成员饮食画像与病理表';

-- ----------------------------
-- 5. 食材营养原子库 (最小判定单元)
-- ----------------------------
CREATE TABLE `ingredient_base` (
  `id` BIGINT NOT NULL,
  `name` VARCHAR(50) NOT NULL COMMENT '食材名',
  `category` VARCHAR(20) DEFAULT NULL COMMENT '类别: 肉类/蔬菜',
  `energy_kcal` DECIMAL(6,2) NOT NULL COMMENT '每100g热量',
  `protein_g` DECIMAL(5,2) NOT NULL COMMENT '蛋白质(g)',
  `fat_g` DECIMAL(5,2) NOT NULL COMMENT '脂肪(g)',
  `carbs_g` DECIMAL(5,2) NOT NULL COMMENT '碳水(g)',
  `sodium_mg` DECIMAL(6,2) NOT NULL COMMENT '钠(mg)',
  `purine_mg` DECIMAL(6,2) NOT NULL COMMENT '嘌呤(mg)',
  `gi_value` DECIMAL(4,1) NOT NULL COMMENT 'GI值',
  `allergen_tags` JSON DEFAULT NULL COMMENT '包含过敏原',
  `religious_tags` JSON DEFAULT NULL COMMENT '宗教禁忌标签',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='食材营养原子库';

-- ----------------------------
-- 6. 结构化食谱主表 (对齐画像字段)
-- ----------------------------
CREATE TABLE `recipe` (
  `id` BIGINT NOT NULL,
  `recipe_name` VARCHAR(100) NOT NULL COMMENT '菜名',
  `cover_url` VARCHAR(255) DEFAULT NULL COMMENT '封面图',
  `cuisine_type` VARCHAR(30) DEFAULT NULL COMMENT '所属菜系',
  `spiciness_level` TINYINT NOT NULL COMMENT '辣度 (0-3)',
  `sweetness_level` TINYINT NOT NULL COMMENT '甜度 (1-5)',
  `saltiness_level` TINYINT NOT NULL COMMENT '咸度 (1-5)',
  `req_appliance` VARCHAR(50) DEFAULT NULL COMMENT '所需硬件',
  `prep_time_min` SMALLINT NOT NULL COMMENT '耗时',
  `suit_special_stage` JSON DEFAULT NULL COMMENT '适宜特殊阶段',
  `difficulty_level` TINYINT NOT NULL DEFAULT 1 COMMENT '烹饪难度 (1:简单,2:中等,3:困难)',
  `cooking_steps` JSON NOT NULL COMMENT '图文步骤',
  `total_kcal` SMALLINT NOT NULL DEFAULT 0 COMMENT '总热量',
  `is_high_sodium` TINYINT DEFAULT '0' COMMENT '是否高钠',
  `is_high_gi` TINYINT DEFAULT '0' COMMENT '是否高GI',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='结构化食谱主表';

-- ----------------------------
-- 7. 食谱-食材关联表 (桥梁)
-- ----------------------------
CREATE TABLE `recipe_ingredient_rel` (
  `id` BIGINT NOT NULL,
  `recipe_id` BIGINT NOT NULL,
  `ingredient_id` BIGINT NOT NULL,
  `amount_g` SMALLINT NOT NULL COMMENT '所需克数',
  `process_method` VARCHAR(50) DEFAULT NULL COMMENT '食材处理方式',
  `is_substitutable` TINYINT DEFAULT '0' COMMENT '是否可平替',
  PRIMARY KEY (`id`),
  KEY `idx_recipe_id` (`recipe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='食谱食材关联表';

-- ----------------------------
-- 8. 饮食打卡记录表 (核心反馈数据)
-- ----------------------------
CREATE TABLE `diet_record` (
  `id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `family_id` BIGINT NOT NULL,
  `meal_date` DATE NOT NULL,
  `meal_type` TINYINT NOT NULL COMMENT '1:早, 2:午, 3:晚, 4:加',
  `recipe_id` BIGINT DEFAULT NULL,
  `custom_food_name` VARCHAR(50) DEFAULT NULL,
  `intake_portion` DECIMAL(3,1) DEFAULT '1.0' COMMENT '摄入比例',
  `real_kcal` SMALLINT DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_date` (`user_id`, `meal_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饮食打卡记录表';

-- ----------------------------
-- 9. UGC评分评价表
-- ----------------------------
CREATE TABLE `recipe_comment` (
  `id` BIGINT NOT NULL,
  `recipe_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `rating` TINYINT NOT NULL COMMENT '1-5星',
  `content` VARCHAR(500) DEFAULT NULL,
  `img_urls` JSON DEFAULT NULL,
  `audit_status` TINYINT DEFAULT '0' COMMENT '0:待审, 1:过',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='UGC评分评价表';

-- ----------------------------
-- 10. 家庭私房菜谱表
-- ----------------------------
CREATE TABLE `family_private_recipe` (
  `id` BIGINT NOT NULL,
  `family_id` BIGINT NOT NULL,
  `creator_id` BIGINT NOT NULL,
  `recipe_name` VARCHAR(100) NOT NULL,
  `ingredients_json` JSON NOT NULL COMMENT '简易食材清单',
  `steps_text` TEXT,
  `estimated_kcal` SMALLINT DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家庭私房菜谱表';

-- ----------------------------
-- 11. 购物清单任务表
-- ----------------------------
CREATE TABLE `shopping_list` (
  `id` BIGINT NOT NULL,
  `family_id` BIGINT NOT NULL,
  `plan_date` DATE NOT NULL,
  `items_json` JSON NOT NULL COMMENT '清单快照',
  `status` TINYINT DEFAULT '0' COMMENT '0:未完, 1:已完',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物清单任务表';

-- ----------------------------
-- 12. 长期饮食规划表 (日程)
-- ----------------------------
CREATE TABLE `diet_plan` (
  `id` BIGINT NOT NULL,
  `family_id` BIGINT NOT NULL,
  `plan_date` DATE NOT NULL,
  `meal_type` TINYINT NOT NULL,
  `recipe_ids_json` JSON NOT NULL COMMENT '菜谱ID集合',
  `total_kcal` SMALLINT NOT NULL,
  `status` TINYINT DEFAULT '0',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_family_date` (`family_id`, `plan_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='长期饮食规划表';

-- ----------------------------
-- 13. 每日营养统计表 (报表加速)
-- ----------------------------
CREATE TABLE `daily_nutrition_stats` (
  `id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `stat_date` DATE NOT NULL,
  `total_intake_kcal` SMALLINT DEFAULT '0',
  `protein_intake` DECIMAL(5,2) DEFAULT '0.00',
  `fat_intake` DECIMAL(5,2) DEFAULT '0.00',
  `carbs_intake` DECIMAL(5,2) DEFAULT '0.00',
  `target_kcal` SMALLINT NOT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_user_date` (`user_id`, `stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日营养统计表';

-- ----------------------------
-- 14. 积分与勋章表 (游戏化)
-- ----------------------------
CREATE TABLE `user_points_badge` (
  `id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `points_balance` INT DEFAULT '0',
  `badges_json` JSON DEFAULT NULL,
  `last_checkin_date` DATE DEFAULT NULL,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分与勋章表';