package com.cmbchina.versioneffort.infrastructure;

import com.cmbchina.versioneffort.application.VersionEffortWriter;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/** 注册版本耗时写入组件。 */
@Configuration
@MapperScan(basePackageClasses = VersionEffortMapper.class)
public class VersionEffortConfiguration {
    /** 复用模板服务管理库连接池和事务管理器。 */
    @Bean
    public VersionEffortWriter versionEffortWriter(VersionEffortMapper mapper, PlatformTransactionManager manager) {
        return new VersionEffortWriter(mapper, manager);
    }
}
