package com.lab.module.borrow.entity;

/**
 * 借用单状态机。哪些跳转合法集中写在这里，Service 只调用 canTransferTo。
 */
public enum BorrowStatus {

    /** 待审批 */
    PENDING,
    /** 已通过 */
    APPROVED,
    /** 已驳回 */
    REJECTED,
    /** 已借出（学生正在使用） */
    BORROWED,
    /** 待验收：学生已提交归还，设备交回实验室等管理员验收 */
    RETURNING,
    /** 已归还（验收通过） */
    RETURNED,
    /** 已撤销 */
    CANCELLED,
    /** 逾期 */
    OVERDUE;

    public boolean canTransferTo(BorrowStatus target) {
        return switch (this) {
            case PENDING -> target == APPROVED || target == REJECTED || target == CANCELLED;
            case APPROVED -> target == BORROWED || target == CANCELLED;
            // 借出中：学生可提交归还申请，管理员也可当场登记归还，逾期由定时任务标记
            case BORROWED -> target == RETURNING || target == RETURNED || target == OVERDUE;
            // 逾期单同样允许学生补提交归还
            case OVERDUE -> target == RETURNING || target == RETURNED;
            // 待验收：管理员验收通过转 RETURNED，验收不通过退回 BORROWED
            case RETURNING -> target == RETURNED || target == BORROWED;
            case RETURNED, REJECTED, CANCELLED -> false;
        };
    }

    public boolean isFinal() {
        return this == RETURNED || this == REJECTED || this == CANCELLED;
    }
}
