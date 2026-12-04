package com.cmbchina.versioneffort.infrastructure;

import com.cmbchina.versioneffort.application.VersionEffort;
import org.apache.ibatis.annotations.Param;

/** 独立维护模板服务的版本耗时表。 */
public interface VersionEffortMapper {
    /** 记录首次成功推送时的耗时，入库时间由数据库生成。 */
    int insert(VersionEffort effort);

    /** 获取应用版本已有记录，用于区分幂等重试和冲突。 */
    VersionEffort find(@Param("applicationId") String applicationId, @Param("versionKey") String versionKey);
}
