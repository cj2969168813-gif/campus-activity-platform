package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.admin.common.PageResult;
import com.example.admin.entity.SysLog;
import com.example.admin.mapper.SysLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LogService {

    private final SysLogMapper logMapper;

    public PageResult<SysLog> list(int page, int size, String username, String module) {
        Page<SysLog> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<>();
        if (username != null && !username.isEmpty()) {
            wrapper.like(SysLog::getUsername, username);
        }
        if (module != null && !module.isEmpty()) {
            wrapper.like(SysLog::getModule, module);
        }
        wrapper.orderByDesc(SysLog::getCreateTime);
        IPage<SysLog> result = logMapper.selectPage(pageParam, wrapper);
        return PageResult.of(result.getTotal(), result.getRecords());
    }

    public SysLog getById(Long id) {
        return logMapper.selectById(id);
    }
}
