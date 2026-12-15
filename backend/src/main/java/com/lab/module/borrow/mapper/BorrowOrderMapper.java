package com.lab.module.borrow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.module.borrow.entity.BorrowOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface BorrowOrderMapper extends BaseMapper<BorrowOrder> {

    /**
     * 带旧状态条件的更新（状态机 CAS）：只有单据当前状态仍是 expectedStatus 时才落库，
     * 避免两个并发请求同时读到同一旧状态、各自流转一次造成重复流转。
     * 只更新非空字段，返回受影响行数。
     */
    @Update("""
            <script>
            UPDATE borrow_order
            <set>
              <if test="order.status != null">status = #{order.status},</if>
              <if test="order.approveBy != null">approve_by = #{order.approveBy},</if>
              <if test="order.approveAt != null">approve_at = #{order.approveAt},</if>
              <if test="order.rejectReason != null">reject_reason = #{order.rejectReason},</if>
              <if test="order.dueAt != null">due_at = #{order.dueAt},</if>
              <if test="order.returnAt != null">return_at = #{order.returnAt},</if>
              <if test="order.renewCount != null">renew_count = #{order.renewCount},</if>
            </set>
            WHERE id = #{order.id} AND status = #{expectedStatus}
            </script>
            """)
    int updateByIdAndStatus(@Param("order") BorrowOrder order, @Param("expectedStatus") String expectedStatus);
}
