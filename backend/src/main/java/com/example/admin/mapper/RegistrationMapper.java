package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.Registration;
import com.example.admin.dto.RegistrationVO;
import com.example.admin.dto.UserRegistrationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface RegistrationMapper extends BaseMapper<Registration> {
    @Select("SELECT * FROM c_registration WHERE user_id = #{userId} ORDER BY registration_time DESC")
    List<Registration> selectByUserId(Long userId);

    @Select("SELECT * FROM c_registration WHERE activity_id = #{activityId} ORDER BY registration_time DESC")
    List<Registration> selectByActivityId(Long activityId);

    @Select("SELECT r.*, u.username, u.nickname, u.phone " +
            "FROM c_registration r " +
            "LEFT JOIN sys_user u ON r.user_id = u.id " +
            "WHERE r.activity_id = #{activityId} " +
            "ORDER BY r.registration_time DESC " +
            "LIMIT #{offset}, #{size}")
    List<RegistrationVO> selectByActivityIdWithUser(@Param("activityId") Long activityId,
                                                    @Param("offset") int offset,
                                                    @Param("size") int size);

    @Select("SELECT COUNT(*) FROM c_registration WHERE activity_id = #{activityId}")
    int countByActivityId(Long activityId);

    @Select("SELECT COUNT(*) FROM c_registration WHERE activity_id = #{activityId} AND status != 3")
    int countActiveByActivityId(Long activityId);

    @Select("SELECT COUNT(*) FROM c_registration WHERE status != 3")
    int countActive();

    @Select("SELECT COUNT(*) FROM c_registration WHERE DATE(registration_time) = CURDATE()")
    int countToday();

    @Select("SELECT r.id as registration_id, r.activity_id, a.title, a.cover_image, a.activity_type, " +
            "a.location, a.start_time, a.end_time, a.max_participants, a.current_participants, " +
            "r.status, r.registration_time, r.checkin_time, r.cancel_time, r.checkin_code, r.remarks " +
            "FROM c_registration r " +
            "LEFT JOIN c_activity a ON r.activity_id = a.id " +
            "WHERE r.user_id = #{userId} AND r.status != 3 " +
            "ORDER BY a.start_time ASC")
    List<UserRegistrationVO> selectUserRegistrationsWithActivity(Long userId);
}
