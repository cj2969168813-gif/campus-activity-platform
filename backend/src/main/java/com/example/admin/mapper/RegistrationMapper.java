package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.Registration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface RegistrationMapper extends BaseMapper<Registration> {
    @Select("SELECT * FROM c_registration WHERE user_id = #{userId} ORDER BY registration_time DESC")
    List<Registration> selectByUserId(Long userId);

    @Select("SELECT * FROM c_registration WHERE activity_id = #{activityId} ORDER BY registration_time DESC")
    List<Registration> selectByActivityId(Long activityId);

    @Select("SELECT COUNT(*) FROM c_registration WHERE activity_id = #{activityId} AND status != 3")
    int countActiveByActivityId(Long activityId);

    @Select("SELECT COUNT(*) FROM c_registration WHERE status != 3")
    int countActive();

    @Select("SELECT COUNT(*) FROM c_registration WHERE DATE(registration_time) = CURDATE()")
    int countToday();
}
