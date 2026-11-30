package com.lab.module.borrow.task;

import com.lab.module.borrow.service.BorrowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 借用单逾期扫描。
 * <p>
 * 数据模型里 OVERDUE 是"超过 due_at 由系统标记"的状态，这个任务就是那个"系统"。
 * 每小时整点跑一次；单条失败不影响其他单，异常只记日志，不往上抛。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BorrowOverdueTask {

    private final BorrowService borrowService;

    @Scheduled(cron = "0 0 * * * *")
    public void markOverdue() {
        try {
            int count = borrowService.markOverdue();
            if (count > 0) {
                log.info("逾期扫描完成，标记 {} 条", count);
            }
        } catch (Exception e) {
            // 扫描失败不应该影响业务接口，记录后等下一轮重试
            log.error("逾期扫描失败", e);
        }
    }
}
