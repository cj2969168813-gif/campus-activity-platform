package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.Activity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {
    @Select("SELECT * FROM c_activity WHERE status = 1 ORDER BY is_recommended DESC, create_time DESC")
    List<Activity> selectRecommended();

    @Select("SELECT * FROM c_activity WHERE status = 1 AND start_time > NOW() ORDER BY start_time ASC")
    List<Activity> selectUpcoming();

    @Select("SELECT * FROM c_activity WHERE organizer_id = #{organizerId} ORDER BY create_time DESC")
    List<Activity> selectByOrganizer(Long organizerId);

    @Select("SELECT COUNT(*) FROM c_activity WHERE status = 2")
    int countOngoing();

    @Select("SELECT COUNT(*) FROM c_activity WHERE DATE(create_time) = CURDATE()")
    int countTodayCreated();

    @Select("SELECT COUNT(*) FROM c_activity WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)")
    int countWeekCreated();
}
