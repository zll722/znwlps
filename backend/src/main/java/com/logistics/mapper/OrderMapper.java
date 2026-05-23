package com.logistics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.entity.Order;
import com.logistics.vo.NearbyOrderVO;
import com.logistics.vo.OrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("<script>" +
            "SELECT o.*, u.real_name AS user_name, " +
            "d.real_name AS driver_name, d.phone AS driver_phone, d.avatar AS driver_avatar " +
            "FROM t_order o " +
            "LEFT JOIN t_user u ON o.user_id = u.id " +
            "LEFT JOIN t_user d ON o.driver_id = d.id " +
            "WHERE o.deleted = 0 " +
            "<if test='userId != null'>AND o.user_id = #{userId} </if>" +
            "<if test='driverId != null'>AND o.driver_id = #{driverId} </if>" +
            "<if test='status != null'>AND o.status = #{status} </if>" +
            "<if test='statusList != null and statusList.size() > 0'>" +
            "AND o.status IN <foreach collection='statusList' item='s' open='(' separator=',' close=')'>#{s}</foreach> </if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (o.order_no LIKE CONCAT('%',#{keyword},'%') " +
            "OR u.real_name LIKE CONCAT('%',#{keyword},'%')) </if>" +
            "ORDER BY o.create_time DESC" +
            "</script>")
    IPage<OrderVO> selectOrderPage(Page<OrderVO> page,
                                    @Param("userId") Long userId,
                                    @Param("driverId") Long driverId,
                                    @Param("status") Integer status,
                                    @Param("statusList") List<Integer> statusList,
                                    @Param("keyword") String keyword);

    @Select("<script>" +
            "SELECT o.id, o.order_no, o.sender_address, o.receiver_address, o.weight, o.price, " +
            "o.item_type, o.sender_lat, o.sender_lng, o.receiver_lat, o.receiver_lng, " +
            "ROUND(6371 * acos(cos(radians(#{driverLat})) * cos(radians(o.sender_lat)) * " +
            "cos(radians(o.sender_lng) - radians(#{driverLng})) + " +
            "sin(radians(#{driverLat})) * sin(radians(o.sender_lat))), 2) AS distance_km " +
            "FROM t_order o " +
            "WHERE o.deleted = 0 AND o.status = 1 AND o.driver_id IS NULL " +
            "AND o.sender_lat IS NOT NULL AND o.sender_lng IS NOT NULL " +
            "<if test='itemTypes != null and itemTypes.size() > 0'>" +
            "AND o.item_type IN <foreach collection='itemTypes' item='t' open='(' separator=',' close=')'>#{t}</foreach> </if>" +
            "HAVING distance_km &lt;= #{maxDistKm} " +
            "ORDER BY distance_km ASC " +
            "LIMIT 20" +
            "</script>")
    List<NearbyOrderVO> findNearbyOrders(@Param("driverLat") BigDecimal driverLat,
                                          @Param("driverLng") BigDecimal driverLng,
                                          @Param("maxDistKm") BigDecimal maxDistKm,
                                          @Param("itemTypes") List<String> itemTypes);

    @Select("SELECT DATE(create_time) AS date, COUNT(*) AS count " +
            "FROM t_order WHERE deleted = 0 AND status != 6 " +
            "AND create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "GROUP BY DATE(create_time) ORDER BY date")
    List<Map<String, Object>> selectDailyOrderCount(@Param("days") int days);

    @Select("SELECT HOUR(create_time) AS hour, COUNT(*) AS count " +
            "FROM t_order WHERE deleted = 0 AND status != 6 " +
            "AND create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "GROUP BY HOUR(create_time) ORDER BY hour")
    List<Map<String, Object>> selectHourlyOrderCount(@Param("days") int days);
}
