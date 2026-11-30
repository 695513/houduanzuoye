package com.lab.module.device.entity;

/**
 * 设备状态。数据库里存字符串，Java 里用枚举，避免魔法值到处飞。
 */
public enum DeviceStatus {

    /** 可借用 */
    AVAILABLE,
    /** 已借出 */
    BORROWED,
    /** 维修中 */
    REPAIRING,
    /** 已报废 */
    SCRAPPED;

    public static boolean isValid(String status) {
        for (DeviceStatus value : values()) {
            if (value.name().equals(status)) {
                return true;
            }
        }
        return false;
    }
}
