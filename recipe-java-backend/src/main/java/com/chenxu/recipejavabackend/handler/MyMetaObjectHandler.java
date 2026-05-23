package com.chenxu.recipejavabackend.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 自动填充处理器
 * 负责自动填充所有 Entity 中带有 @TableField(fill = FieldFill.INSERT / INSERT_UPDATE) 的字段，
 * 例如：create_time、update_time
 *
 * @author chenxu
 */
@Slf4j
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    /**
     * 执行 INSERT 操作时自动填充
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        log.debug("MyMetaObjectHandler => insertFill start ...");
        LocalDateTime now = LocalDateTime.now();
        // 填充 create_time（仅在字段值为 null 时才填充，避免覆盖手动设置的值）
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        // 填充 update_time
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
    }

    /**
     * 执行 UPDATE 操作时自动填充
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        log.debug("MyMetaObjectHandler => updateFill start ...");
        // 只更新 update_time
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }
}
