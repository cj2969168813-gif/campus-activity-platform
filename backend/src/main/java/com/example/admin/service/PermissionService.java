package com.example.admin.service;

import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.dto.PermissionDTO;
import com.example.admin.entity.SysPermission;
import com.example.admin.mapper.SysPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PermissionService {

    private final SysPermissionMapper permissionMapper;

    public List<SysPermission> tree() {
        return permissionMapper.selectTree();
    }

    public List<SysPermission> list() {
        return permissionMapper.selectList(null);
    }

    public SysPermission getById(Long id) {
        return permissionMapper.selectById(id);
    }

    @Transactional
    public void create(PermissionDTO dto) {
        SysPermission exist = permissionMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getCode, dto.getCode())
        );
        if (exist != null) {
            throw new BusinessException("Permission code already exists");
        }

        SysPermission permission = new SysPermission();
        permission.setParentId(dto.getParentId() != null ? dto.getParentId() : 0L);
        permission.setCode(dto.getCode());
        permission.setName(dto.getName());
        permission.setType(dto.getType() != null ? dto.getType() : "menu");
        permission.setPath(dto.getPath());
        permission.setComponent(dto.getComponent());
        permission.setIcon(dto.getIcon());
        permission.setSort(dto.getSort() != null ? dto.getSort() : 0);
        permission.setCreateTime(LocalDateTime.now());
        permissionMapper.insert(permission);
    }

    @Transactional
    public void update(Long id, PermissionDTO dto) {
        SysPermission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException("Permission not found");
        }

        if (dto.getParentId() != null) permission.setParentId(dto.getParentId());
        if (dto.getCode() != null) permission.setCode(dto.getCode());
        if (dto.getName() != null) permission.setName(dto.getName());
        if (dto.getType() != null) permission.setType(dto.getType());
        if (dto.getPath() != null) permission.setPath(dto.getPath());
        if (dto.getComponent() != null) permission.setComponent(dto.getComponent());
        if (dto.getIcon() != null) permission.setIcon(dto.getIcon());
        if (dto.getSort() != null) permission.setSort(dto.getSort());
        permissionMapper.updateById(permission);
    }

    @Transactional
    public void delete(Long id) {
        permissionMapper.deleteById(id);
    }
}
