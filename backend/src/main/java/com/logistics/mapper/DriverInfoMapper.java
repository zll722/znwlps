package com.logistics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.logistics.entity.DriverInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface DriverInfoMapper extends BaseMapper<DriverInfo> {

    @Select("SELECT di.* FROM t_driver_info di " +
            "JOIN t_user u ON di.user_id = u.id " +
            "WHERE di.online_status = 1 AND di.auth_status = 1 AND u.status = 1 " +
            "AND di.current_lat IS NOT NULL AND di.current_lng IS NOT NULL " +
            "AND (6371 * acos(cos(radians(#{lat})) * cos(radians(di.current_lat)) * " +
            "cos(radians(di.current_lng) - radians(#{lng})) + " +
            "sin(radians(#{lat})) * sin(radians(di.current_lat)))) < #{maxDistKm}")
    List<DriverInfo> findNearbyOnlineDrivers(@Param("lat") BigDecimal lat,
                                              @Param("lng") BigDecimal lng,
                                              @Param("maxDistKm") BigDecimal maxDistKm);
}
