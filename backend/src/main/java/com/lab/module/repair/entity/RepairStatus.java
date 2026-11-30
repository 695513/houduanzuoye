package com.lab.module.repair.entity;

/**
 * 维修工单状态机。
 */
public enum RepairStatus {

    /** 已报修，待派单 */
    REPORTED,
    /** 已派单 */
    ASSIGNED,
    /** 维修完成，待验收 */
    FIXED,
    /** 已验收关闭 */
    CLOSED,
    /** 已取消 */
    CANCELLED;

    public boolean canTransferTo(RepairStatus target) {
        return switch (this) {
            case REPORTED -> target == ASSIGNED || target == CANCELLED;
            case ASSIGNED -> target == FIXED || target == CANCELLED;
            case FIXED -> target == CLOSED;
            case CLOSED, CANCELLED -> false;
        };
    }
}
