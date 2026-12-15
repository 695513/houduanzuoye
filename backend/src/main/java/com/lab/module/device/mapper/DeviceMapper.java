package com.lab.module.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.module.device.entity.Device;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface DeviceMapper extends BaseMapper<Device> {

    /**
     * 原子状态迁移：仅当设备当前状态等于 expectedStatus 时才更新为 newStatus。
     * 返回受影响行数，调用方据此判断 CAS 是否成功（并发防超借的核心）。
     */
    @Update("UPDATE device SET status = #{newStatus} WHERE id = #{id} AND status = #{expectedStatus}")
    int updateStatusIfOld(@Param("id") Long id,
                          @Param("expectedStatus") String expectedStatus,
                          @Param("newStatus") String newStatus);
}
