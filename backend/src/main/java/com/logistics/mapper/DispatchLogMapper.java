package com.logistics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.entity.DispatchLog;
import com.logistics.vo.DispatchLogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DispatchLogMapper extends BaseMapper<DispatchLog> {

    @Select("SELECT dl.id, dl.order_id, o.order_no, dl.driver_id, u.real_name AS driver_name, " +
            "dl.strategy, dl.result, dl.fail_reason, dl.ai_advice, dl.retry_times, dl.create_time " +
            "FROM t_dispatch_log dl " +
            "LEFT JOIN t_order o ON dl.order_id = o.id " +
            "LEFT JOIN t_user u ON dl.driver_id = u.id " +
            "ORDER BY dl.create_time DESC")
    Page<DispatchLogVO> selectLogPage(Page<DispatchLogVO> page);
}
