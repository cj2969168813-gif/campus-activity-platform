package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.UserBehavior;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserBehaviorMapper extends BaseMapper<UserBehavior> {

    @Select("SELECT DISTINCT behavior_type FROM c_user_behavior WHERE user_id = #{userId}")
    List<String> selectBehaviorTypesByUserId(@Param("userId") Long userId);

    @Select("SELECT activity_id FROM c_user_behavior WHERE user_id = #{userId} AND behavior_type IN ('register', 'checkin')")
    List<Long> selectRegisteredActivityIds(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM c_user_behavior WHERE user_id = #{userId} AND behavior_type = #{behaviorType}")
    int countBehaviorByType(@Param("userId") Long userId, @Param("behaviorType") String behaviorType);
}
