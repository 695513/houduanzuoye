package com.lab.common.cache;

import lombok.RequiredArgsConstructor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * MyBatis 写拦截器：任何对 device 表的写操作（新增/修改/删除，以及借用、维修流程里改设备状态）
 * 都会让设备查询缓存整体失效，避免「刚借出、列表还显示可借」的脏读。
 * 处于事务中时延迟到事务提交后再失效，防止提交前被其他线程重新加载旧值。
 */
@Component
@RequiredArgsConstructor
@Intercepts(@Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}))
public class DeviceCacheEvictInterceptor implements Interceptor {

    private static final String DEVICE_MAPPER_PREFIX = "com.lab.module.device.mapper.DeviceMapper";

    private final LocalQueryCache queryCache;

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
        Object result = invocation.proceed();
        String id = statement.getId();
        if (id != null && id.startsWith(DEVICE_MAPPER_PREFIX)) {
            evictAfterCommit();
        }
        return result;
    }

    private void evictAfterCommit() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    queryCache.evictAll();
                }
            });
        } else {
            queryCache.evictAll();
        }
    }
}
