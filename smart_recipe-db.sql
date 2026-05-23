create table if not exists appliance
(
    id          bigint       not null comment '主键ID'
        primary key,
    name        varchar(50)  not null comment '家电名称',
    icon_url    varchar(255) null comment '图标URL',
    description varchar(200) null comment '用途简述',
    constraint idx_name
        unique (name)
)
    comment '厨房家电字典表' charset = utf8mb4;

create table if not exists ingredient_base
(
    id              bigint        not null
        primary key,
    name            varchar(50)   not null comment '食材名',
    category        varchar(20)   null comment '类别: 肉类/蔬菜',
    energy_kcal     decimal(6, 2) not null comment '每100g热量',
    protein_g       decimal(5, 2) not null comment '蛋白质(g)',
    fat_g           decimal(5, 2) not null comment '脂肪(g)',
    carbs_g         decimal(5, 2) not null comment '碳水(g)',
    sodium_mg       decimal(8, 2) null,
    purine_mg       decimal(6, 2) not null comment '嘌呤(mg)',
    gi_value        decimal(4, 1) not null comment 'GI值',
    allergen_tags   json          null comment '包含过敏原',
    religious_tags  json          null comment '宗教禁忌标签',
    substitute_tags json          null comment '替换标签',
    constraint idx_name
        unique (name)
)
    comment '食材营养原子库' charset = utf8mb4;

create table if not exists recipe
(
    id                 bigint                    not null
        primary key,
    recipe_name        varchar(100)              not null comment '菜名',
    cover_url          varchar(255)              null comment '封面图',
    cuisine_type       varchar(30)               null comment '所属菜系',
    spiciness_level    tinyint                   not null comment '辣度 (0-3)',
    sweetness_level    tinyint                   not null comment '甜度 (1-5)',
    saltiness_level    tinyint                   not null comment '咸度 (1-5)',
    req_appliance      bigint                    null comment '所需硬件ID',
    prep_time_min      smallint                  not null comment '耗时',
    suit_special_stage json                      null comment '适宜特殊阶段',
    difficulty_level   tinyint       default 1   not null comment '烹饪难度 (1:简单,2:中等,3:困难)',
    cooking_steps      json                      not null comment '图文步骤',
    total_kcal         smallint      default 0   not null comment '总热量',
    is_high_sodium     tinyint       default 0   null comment '是否高钠',
    is_high_gi         tinyint       default 0   null comment '是否高GI',
    status             tinyint       default 1   null comment '状态 (0:下架/草稿, 1:上架)',
    view_count         int           default 0   null comment '浏览量',
    collect_count      int           default 0   null comment '收藏量',
    rating_score       decimal(3, 1) default 5.0 null comment '平均评分',
    constraint fk_recipe_appliance
        foreign key (req_appliance) references appliance (id)
)
    comment '结构化食谱主表' charset = utf8mb4;

create table if not exists recipe_ingredient_rel
(
    id               bigint            not null
        primary key,
    recipe_id        bigint            not null,
    ingredient_id    bigint            not null,
    amount_g         smallint          not null comment '所需克数',
    process_method   varchar(50)       null comment '食材处理方式',
    is_substitutable tinyint default 0 null comment '是否可平替',
    constraint fk_rel_ingredient
        foreign key (ingredient_id) references ingredient_base (id),
    constraint fk_rel_recipe
        foreign key (recipe_id) references recipe (id)
)
    comment '食谱食材关联表' charset = utf8mb4;

create index idx_recipe_id
    on recipe_ingredient_rel (recipe_id);

create table if not exists special_stage
(
    id          bigint       not null comment '主键ID'
        primary key,
    code        varchar(30)  not null comment '阶段编码(用于程序引用)',
    name        varchar(50)  not null comment '阶段名称(用于前端展示)',
    description varchar(200) null comment '阶段说明',
    constraint idx_code
        unique (code)
)
    comment '特殊人群/阶段字典表' charset = utf8mb4;

create table if not exists sys_user
(
    id          bigint                             not null comment '用户唯一ID (建议雪花算法)'
        primary key,
    phone       varchar(11)                        not null comment '手机号 (登录账号)',
    password    varchar(255)                       not null comment '密码 (BCrypt加密)',
    nickname    varchar(50)                        null comment '微信/系统昵称',
    status      tinyint  default 1                 null comment '账号状态 (1:正常, 0:封禁)',
    create_time datetime default CURRENT_TIMESTAMP null comment '注册时间',
    update_time datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP comment '最后修改时间',
    constraint idx_phone
        unique (phone)
)
    comment '用户账号主表' charset = utf8mb4;

create table if not exists daily_nutrition_stats
(
    id                bigint                                  not null
        primary key,
    user_id           bigint                                  not null,
    stat_date         date                                    not null,
    total_intake_kcal smallint      default 0                 null,
    protein_intake    decimal(5, 2) default 0.00              null,
    fat_intake        decimal(5, 2) default 0.00              null,
    carbs_intake      decimal(5, 2) default 0.00              null,
    target_kcal       smallint                                not null,
    create_time       datetime      default CURRENT_TIMESTAMP null,
    constraint idx_user_date
        unique (user_id, stat_date),
    constraint fk_stats_user
        foreign key (user_id) references sys_user (id)
)
    comment '每日营养统计表' charset = utf8mb4;

create table if not exists family
(
    id                 bigint                             not null
        primary key,
    creator_id         bigint                             not null comment '创建者ID',
    family_name        varchar(50)                        null comment '家庭名称',
    kitchen_appliances json                               null comment '厨房硬件清单: ["OVEN","AIR_FRYER"]',
    create_time        datetime default CURRENT_TIMESTAMP null,
    is_deleted         tinyint  default 0                 null comment '逻辑删除',
    constraint fk_family_creator
        foreign key (creator_id) references sys_user (id)
)
    comment '家庭组主表' charset = utf8mb4;

create table if not exists diet_plan
(
    id              bigint                             not null
        primary key,
    family_id       bigint                             not null,
    plan_date       date                               not null,
    meal_type       tinyint                            not null,
    recipe_ids_json json                               not null comment '菜谱ID集合',
    total_kcal      smallint                           not null,
    status          tinyint  default 0                 null,
    create_time     datetime default CURRENT_TIMESTAMP null,
    constraint fk_plan_family
        foreign key (family_id) references family (id)
)
    comment '长期饮食规划表' charset = utf8mb4;

create index idx_family_date
    on diet_plan (family_id, plan_date);

create table if not exists diet_record
(
    id               bigint                                  not null
        primary key,
    user_id          bigint                                  not null,
    family_id        bigint                                  not null,
    meal_date        date                                    not null,
    meal_type        tinyint                                 not null comment '1:早, 2:午, 3:晚, 4:加',
    recipe_id        bigint                                  null,
    custom_food_name varchar(50)                             null,
    intake_portion   decimal(3, 1) default 1.0               null comment '摄入比例',
    real_kcal        smallint                                null,
    create_time      datetime      default CURRENT_TIMESTAMP null,
    constraint fk_record_family
        foreign key (family_id) references family (id),
    constraint fk_record_recipe
        foreign key (recipe_id) references recipe (id),
    constraint fk_record_user
        foreign key (user_id) references sys_user (id)
)
    comment '饮食打卡记录表' charset = utf8mb4;

create index idx_user_date
    on diet_record (user_id, meal_date);

create table if not exists family_appliance_rel
(
    id           bigint not null
        primary key,
    family_id    bigint not null,
    appliance_id bigint not null,
    constraint fk_fam_app_appliance
        foreign key (appliance_id) references appliance (id),
    constraint fk_fam_app_family
        foreign key (family_id) references family (id)
)
    comment '家庭拥有电器关联表';

create table if not exists family_member
(
    id             bigint                             not null
        primary key,
    family_id      bigint                             not null comment '关联家庭ID',
    user_id        bigint                             null comment '关联账号ID (可选)',
    role_name      varchar(20)                        not null comment '成员称呼 (如:父亲)',
    gender         tinyint                            not null comment '1:男, 0:女',
    birth_date     date                               null,
    height         decimal(5, 2)                      null,
    weight         decimal(5, 2)                      null,
    activity_level tinyint                            not null comment '1:极轻, 2:轻, 3:中, 4:重',
    special_stage  bigint                             null,
    update_time    datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint fk_member_family
        foreign key (family_id) references family (id),
    constraint fk_member_stage
        foreign key (special_stage) references special_stage (id),
    constraint fk_member_user
        foreign key (user_id) references sys_user (id)
)
    comment '家庭成员基础生理表' charset = utf8mb4;

create index idx_family_id
    on family_member (family_id);

create table if not exists family_private_recipe
(
    id               bigint                             not null
        primary key,
    family_id        bigint                             not null,
    creator_id       bigint                             not null,
    recipe_name      varchar(100)                       not null,
    ingredients_json json                               not null comment '简易食材清单',
    steps_text       text                               null,
    estimated_kcal   smallint                           null,
    create_time      datetime default CURRENT_TIMESTAMP null,
    constraint fk_private_creator
        foreign key (creator_id) references sys_user (id),
    constraint fk_private_family
        foreign key (family_id) references family (id)
)
    comment '家庭私房菜谱表' charset = utf8mb4;

create table if not exists member_dietary_profile
(
    member_id         bigint                                not null comment '关联成员ID'
        primary key,
    health_goals      json                                  not null comment '健康目标: ["FAT_LOSS","MUSCLE"]',
    chronic_diseases  json                                  null comment '慢性病: ["DIABETES_2","GOUT"]',
    allergens         json                                  not null comment '过敏原: ["PEANUT","SEAFOOD"]',
    religious_diet    varchar(20) default 'NONE'            null comment '宗教禁忌',
    cuisine_prefs     json                                  null comment '菜系偏好: ["SICHUAN","CANTONESE"]',
    spiciness_level   tinyint                               not null comment '辣度滑块 (0-3)',
    sweetness_level   tinyint                               not null comment '甜度滑块 (1-5)',
    saltiness_level   tinyint                               not null comment '咸度滑块 (1-5)',
    picky_eating_list json                                  null comment '挑食清单: ["香菜","大葱"]',
    latest_fbg        decimal(4, 1)                         null comment '空腹血糖',
    latest_sbp        smallint                              null comment '收缩压',
    latest_dbp        smallint                              null comment '舒张压',
    update_time       datetime    default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint fk_profile_member
        foreign key (member_id) references family_member (id)
)
    comment '成员饮食画像与病理表' charset = utf8mb4;

create table if not exists recipe_comment
(
    id           bigint                             not null
        primary key,
    recipe_id    bigint                             not null,
    user_id      bigint                             not null,
    rating       tinyint                            not null comment '1-5星',
    content      varchar(500)                       null,
    img_urls     json                               null,
    audit_status tinyint  default 0                 null comment '0:待审, 1:过',
    create_time  datetime default CURRENT_TIMESTAMP null,
    constraint fk_comment_recipe
        foreign key (recipe_id) references recipe (id),
    constraint fk_comment_user
        foreign key (user_id) references sys_user (id)
)
    comment 'UGC评分评价表' charset = utf8mb4;

create table if not exists shopping_list
(
    id          bigint                             not null
        primary key,
    family_id   bigint                             not null,
    plan_date   date                               not null,
    items_json  json                               not null comment '清单快照',
    status      tinyint  default 0                 null comment '0:未完, 1:已完',
    create_time datetime default CURRENT_TIMESTAMP null,
    update_time datetime                           null comment '最后更新时间',
    constraint fk_shopping_family
        foreign key (family_id) references family (id)
)
    comment '购物清单任务表' charset = utf8mb4;

create table if not exists user_points_badge
(
    id                bigint                             not null
        primary key,
    user_id           bigint                             not null,
    points_balance    int      default 0                 null,
    badges_json       json                               null,
    last_checkin_date date                               null,
    update_time       datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint idx_user_id
        unique (user_id),
    constraint fk_badge_user
        foreign key (user_id) references sys_user (id)
)
    comment '积分与勋章表' charset = utf8mb4;

