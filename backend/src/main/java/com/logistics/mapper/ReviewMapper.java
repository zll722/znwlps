package com.logistics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.logistics.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    @Select("SELECT r.driver_id, u.real_name AS driver_name, " +
            "AVG(r.rating) AS avg_rating, COUNT(r.id) AS review_count " +
            "FROM t_review r JOIN t_user u ON r.driver_id = u.id " +
            "GROUP BY r.driver_id, u.real_name " +
            "ORDER BY avg_rating DESC LIMIT #{limit}")
    List<Map<String, Object>> selectDriverRatings(@Param("limit") int limit);
}
