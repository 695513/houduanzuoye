package com.lab.common.cache;

import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Invocation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceCacheEvictInterceptorTest {

    private final LocalQueryCache queryCache = mock(LocalQueryCache.class);
    private final DeviceCacheEvictInterceptor interceptor = new DeviceCacheEvictInterceptor(queryCache);

    private Invocation invocation(String statementId) throws Exception {
        Executor executor = mock(Executor.class);
        MappedStatement statement = mock(MappedStatement.class);
        when(statement.getId()).thenReturn(statementId);
        when(executor.update(any(MappedStatement.class), any())).thenReturn(1);
        return new Invocation(executor,
                Executor.class.getMethod("update", MappedStatement.class, Object.class),
                new Object[]{statement, null});
    }

    @Test
    @DisplayName("写拦截器：设备表的写操作会失效设备缓存")
    void deviceWriteEvicts() throws Throwable {
        interceptor.intercept(invocation("com.lab.module.device.mapper.DeviceMapper.updateById"));
        verify(queryCache).evictAll();
    }

    @Test
    @DisplayName("写拦截器：其他表的写操作不影响设备缓存")
    void otherWriteDoesNotEvict() throws Throwable {
        interceptor.intercept(invocation("com.lab.module.borrow.mapper.BorrowOrderMapper.insert"));
        verify(queryCache, never()).evictAll();
    }

    @Test
    @DisplayName("写拦截器：处于事务中时延迟到事务结束后再失效，避免提交前被重新加载旧值")
    void evictDeferredUntilAfterCommit() throws Throwable {
        TransactionSynchronizationManager.initSynchronization();
        try {
            interceptor.intercept(invocation("com.lab.module.device.mapper.DeviceMapper.updateById"));
            verify(queryCache, never()).evictAll();

            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(s -> s.afterCompletion(0));
            verify(queryCache).evictAll();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
