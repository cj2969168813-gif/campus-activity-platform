package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.UserInterest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserInterestMapper extends BaseMapper<UserInterest> {

    @Select("SELECT interest_tag FROM c_user_interest WHERE user_id = #{userId} ORDER BY weight DESC")
    List<String> selectTagsByUserId(@Param("userId") Long userId);

    @Select("SELECT DISTINCT interest_tag FROM c_user_interest WHERE user_id = #{userId}")
    List<String> selectDistinctTagsByUserId(@Param("userId") Long userId);
}
