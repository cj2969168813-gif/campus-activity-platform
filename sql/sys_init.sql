-- =============================================
-- 系统管理模块 - 数据库初始化脚本
-- =============================================

USE campus_activity;

-- =============================================
-- 1. 用户表 (sys_user)
-- =============================================
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码',
    nickname VARCHAR(50) COMMENT '昵称',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '手机号',
    avatar VARCHAR(255) COMMENT '头像URL',
    status TINYINT DEFAULT 1 COMMENT '状态: 0禁用 1启用',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记: 0未删除 1已删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='系统用户表';

-- =============================================
-- 2. 角色表 (sys_role)
-- =============================================
CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    code VARCHAR(50) NOT NULL COMMENT '角色编码',
    name VARCHAR(50) NOT NULL COMMENT '角色名称',
    description VARCHAR(200) COMMENT '描述',
    status TINYINT DEFAULT 1 COMMENT '状态: 0禁用 1启用',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='系统角色表';

-- =============================================
-- 3. 权限表 (sys_permission)
-- =============================================
CREATE TABLE IF NOT EXISTS sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    parent_id BIGINT DEFAULT 0 COMMENT '父权限ID',
    code VARCHAR(100) NOT NULL COMMENT '权限编码',
    name VARCHAR(50) NOT NULL COMMENT '权限名称',
    type VARCHAR(20) DEFAULT 'menu' COMMENT '权限类型: menu/button',
    path VARCHAR(200) COMMENT '路由路径',
    component VARCHAR(200) COMMENT '组件路径',
    icon VARCHAR(50) COMMENT '图标',
    sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='系统权限表';

-- =============================================
-- 4. 用户角色关联表 (sys_user_role)
-- =============================================
CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='用户角色关联表';

-- =============================================
-- 5. 角色权限关联表 (sys_role_permission)
-- =============================================
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_role_permission (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='角色权限关联表';

-- =============================================
-- 6. 数据字典表 (sys_dict)
-- =============================================
CREATE TABLE IF NOT EXISTS sys_dict (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    type VARCHAR(50) NOT NULL COMMENT '字典类型',
    code VARCHAR(50) NOT NULL COMMENT '字典编码',
    label VARCHAR(100) NOT NULL COMMENT '字典标签',
    value VARCHAR(100) NOT NULL COMMENT '字典值',
    sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态: 0禁用 1启用',
    remark VARCHAR(200) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_type_code (type, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='数据字典表';

-- =============================================
-- 7. 操作日志表 (sys_log)
-- =============================================
CREATE TABLE IF NOT EXISTS sys_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(50) COMMENT '用户名',
    module VARCHAR(100) COMMENT '模块',
    operation VARCHAR(100) COMMENT '操作',
    method VARCHAR(200) COMMENT '方法',
    ip VARCHAR(50) COMMENT 'IP地址',
    location VARCHAR(100) COMMENT '地理位置',
    params TEXT COMMENT '请求参数',
    result TEXT COMMENT '返回结果',
    duration INT COMMENT '耗时(毫秒)',
    status TINYINT DEFAULT 1 COMMENT '状态: 0失败 1成功',
    error_message TEXT COMMENT '错误信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='操作日志表';

-- =============================================
-- 初始化数据
-- =============================================

-- 插入默认管理员 (密码: admin123)
INSERT INTO sys_user (username, password, nickname, email, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt2rjOa', 'Administrator', 'admin@example.com', 1);

-- 插入角色
INSERT INTO sys_role (code, name, description, status) VALUES
('SUPER_ADMIN', '超级管理员', '拥有所有权限', 1),
('ADMIN', '管理员', '管理系统的普通管理员', 1),
('USER', '普通用户', '普通用户角色', 1);

-- 插入权限
INSERT INTO sys_permission (parent_id, code, name, type, path, component, icon, sort) VALUES
(0, 'dashboard', '首页', 'menu', '/dashboard', 'dashboard', 'HomeFilled', 1),
(0, 'system', '系统管理', 'menu', '/system', null, 'Setting', 2),
(2, 'system:user', '用户管理', 'menu', '/system/user', 'system/user/index', 'User', 1),
(2, 'system:role', '角色管理', 'menu', '/system/role', 'system/role/index', 'Role', 2),
(2, 'system:permission', '权限管理', 'menu', '/system/permission', 'system/permission/index', 'Permission', 3),
(2, 'system:dict', '字典管理', 'menu', '/system/dict', 'system/dict/index', 'Dict', 4),
(0, 'monitor', '监控管理', 'menu', '/monitor', null, 'Monitor', 3),
(7, 'monitor:log', '操作日志', 'menu', '/monitor/log', 'monitor/log/index', 'Log', 1),
(0, 'tool', '系统工具', 'menu', '/tool', null, 'Tool', 4),
(9, 'tool:generator', '代码生成', 'menu', '/tool/generator', 'tool/generator/index', 'Generator', 1),
(0, 'campus', '校园管理', 'menu', '/campus', null, 'School', 5),
(11, 'campus:activity', '活动管理', 'menu', '/campus/activity', 'campus/activity/index', 'Activity', 1);

-- 分配角色给管理员
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1);

-- 分配权限给超级管理员
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission WHERE deleted = 0;

-- 插入字典数据
INSERT INTO sys_dict (type, code, label, value, sort, status) VALUES
('user_status', 'enabled', '启用', '1', 1, 1),
('user_status', 'disabled', '禁用', '0', 2, 1),
('role_status', 'enabled', '启用', '1', 1, 1),
('role_status', 'disabled', '禁用', '0', 2, 1),
('activity_type', 'academic', '学术讲座', 'academic', 1, 1),
('activity_type', 'sports', '体育运动', 'sports', 2, 1),
('activity_type', 'art', '文艺活动', 'art', 3, 1),
('activity_type', 'practice', '社会实践', 'practice', 4, 1),
('activity_type', 'other', '其他', 'other', 5, 1),
('activity_status', 'draft', '草稿', '0', 1, 1),
('activity_status', 'open', '报名中', '1', 2, 1),
('activity_status', 'closed', '已结束', '2', 3, 1),
('activity_status', 'cancelled', '已取消', '3', 4, 1);
