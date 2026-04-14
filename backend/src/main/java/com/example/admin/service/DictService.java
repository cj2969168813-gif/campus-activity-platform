package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.dto.DictDTO;
import com.example.admin.entity.SysDict;
import com.example.admin.mapper.SysDictMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DictService {

    private final SysDictMapper dictMapper;

    public PageResult<SysDict> list(int page, int size, String type, String label) {
        Page<SysDict> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<>();
        if (type != null && !type.isEmpty()) {
            wrapper.eq(SysDict::getType, type);
        }
        if (label != null && !label.isEmpty()) {
            wrapper.like(SysDict::getLabel, label);
        }
        wrapper.orderByAsc(SysDict::getType, SysDict::getSort);
        IPage<SysDict> result = dictMapper.selectPage(pageParam, wrapper);
        return PageResult.of(result.getTotal(), result.getRecords());
    }

    public List<String> getTypes() {
        LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(SysDict::getType).groupBy(SysDict::getType);
        List<SysDict> dicts = dictMapper.selectList(wrapper);
        return dicts.stream().map(SysDict::getType).toList();
    }

    public List<SysDict> getByType(String type) {
        return dictMapper.selectList(
            new LambdaQueryWrapper<SysDict>()
                .eq(SysDict::getType, type)
                .eq(SysDict::getStatus, 1)
                .orderByAsc(SysDict::getSort)
        );
    }

    public SysDict getById(Long id) {
        return dictMapper.selectById(id);
    }

    @Transactional
    public void create(DictDTO dto) {
        SysDict exist = dictMapper.selectOne(
            new LambdaQueryWrapper<SysDict>()
                .eq(SysDict::getType, dto.getType())
                .eq(SysDict::getCode, dto.getCode())
        );
        if (exist != null) {
            throw new BusinessException("Dict code already exists in this type");
        }

        SysDict dict = new SysDict();
        dict.setType(dto.getType());
        dict.setCode(dto.getCode());
        dict.setLabel(dto.getLabel());
        dict.setValue(dto.getValue());
        dict.setSort(dto.getSort() != null ? dto.getSort() : 0);
        dict.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        dict.setRemark(dto.getRemark());
        dict.setCreateTime(LocalDateTime.now());
        dictMapper.insert(dict);
    }

    @Transactional
    public void update(Long id, DictDTO dto) {
        SysDict dict = dictMapper.selectById(id);
        if (dict == null) {
            throw new BusinessException("Dict not found");
        }

        if (dto.getType() != null) dict.setType(dto.getType());
        if (dto.getCode() != null) dict.setCode(dto.getCode());
        if (dto.getLabel() != null) dict.setLabel(dto.getLabel());
        if (dto.getValue() != null) dict.setValue(dto.getValue());
        if (dto.getSort() != null) dict.setSort(dto.getSort());
        if (dto.getStatus() != null) dict.setStatus(dto.getStatus());
        if (dto.getRemark() != null) dict.setRemark(dto.getRemark());
        dictMapper.updateById(dict);
    }

    @Transactional
    public void delete(Long id) {
        dictMapper.deleteById(id);
    }
}
