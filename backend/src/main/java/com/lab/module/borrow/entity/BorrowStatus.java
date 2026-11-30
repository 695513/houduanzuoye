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
    /** 已借出 */
    BORROWED,
    /** 已归还 */
    RETURNED,
    /** 已撤销 */
    CANCELLED,
    /** 逾期 */
    OVERDUE;

    public boolean canTransferTo(BorrowStatus target) {
        return switch (this) {
            case PENDING -> target == APPROVED || target == REJECTED || target == CANCELLED;
            case APPROVED -> target == BORROWED || target == CANCELLED;
            case BORROWED -> target == RETURNED || target == OVERDUE;
            case OVERDUE -> target == RETURNED;
            case RETURNED, REJECTED, CANCELLED -> false;
        };
    }

    public boolean isFinal() {
        return this == RETURNED || this == REJECTED || this == CANCELLED;
    }
}
