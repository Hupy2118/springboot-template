package com.cmbchina.versioneffort.application;

import com.cmbchina.versioneffort.infrastructure.VersionEffortMapper;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 保留每个版本的第一条耗时记录。 */
public final class VersionEffortWriter {
    public enum Outcome {
        CREATED, ALREADY_RECORDED, CONFLICT
    }

    private final VersionEffortMapper mapper;
    private final TransactionTemplate transaction;

    /** 使用现有连接池的事务管理器。 */
    public VersionEffortWriter(VersionEffortMapper mapper, PlatformTransactionManager manager) {
        this.mapper = mapper;
        this.transaction = new TransactionTemplate(manager);
        this.transaction.setTimeout(5);
    }

    /** 在事务提交后返回首次写入确认，唯一键冲突时在原事务结束后读取。 */
    public Outcome record(VersionEffort effort) {
        try {
            transaction.executeWithoutResult(status -> {
                if (mapper.insert(effort) != 1) {
                    throw new DataRetrievalFailureException("版本耗时写入未影响一行。");
                }
            });
            return Outcome.CREATED;
        } catch (DuplicateKeyException exception) {
            VersionEffort saved = mapper.find(effort.getApplicationId(), effort.getVersionKey());
            if (saved == null) {
                throw new DataRetrievalFailureException("已有版本耗时记录暂不可读。", exception);
            }
            return saved.equals(effort) ? Outcome.ALREADY_RECORDED : Outcome.CONFLICT;
        }
    }
}
