-- =============================================
-- 智能校园活动生态平台 - 数据库初始化脚本
-- =============================================

CREATE DATABASE IF NOT EXISTS campus_activity DEFAULT CHARACTER SET utf8 COLLATE utf8_unicode_ci;

USE campus_activity;

-- =============================================
-- 1. 用户表扩展 (在原有sys_user基础上)
-- =============================================
CREATE TABLE IF NOT EXISTS c_activity_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    real_name VARCHAR(50) COMMENT '真实姓名',
    student_no VARCHAR(20) COMMENT '学号',
    college VARCHAR(100) COMMENT '学院',
    major VARCHAR(100) COMMENT '专业',
    user_type TINYINT DEFAULT 1 COMMENT '用户类型: 1学生 2组织者 3管理员',
    interests VARCHAR(500) COMMENT '兴趣标签,逗号分隔',
    avatar VARCHAR(255) COMMENT '头像URL',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_id (user_id),
    INDEX idx_user_type (user_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='校园用户扩展表';

-- =============================================
-- 2. 活动表 (c_activity)
-- =============================================
CREATE TABLE IF NOT EXISTS c_activity (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    title VARCHAR(200) NOT NULL COMMENT '活动标题',
    cover_image VARCHAR(500) COMMENT '封面图片',
    content TEXT COMMENT '活动详情(富文本)',
    summary VARCHAR(500) COMMENT '活动摘要(AI生成)',
    poster_url VARCHAR(500) COMMENT '生成的海报URL',
    organizer_id BIGINT NOT NULL COMMENT '组织者ID',
    activity_type VARCHAR(50) COMMENT '活动类型: 学术/文艺/体育/志愿服务/其他',
    location VARCHAR(200) COMMENT '活动地点',
    max_participants INT DEFAULT 0 COMMENT '最大参与人数,0不限',
    current_participants INT DEFAULT 0 COMMENT '当前报名人数',
    start_time DATETIME NOT NULL COMMENT '活动开始时间',
    end_time DATETIME NOT NULL COMMENT '活动结束时间',
    registration_start DATETIME COMMENT '报名开始时间',
    registration_end DATETIME COMMENT '报名结束时间',
    status TINYINT DEFAULT 1 COMMENT '状态: 0草稿 1报名中 2进行中 3已结束 4已取消',
    is_recommended TINYINT DEFAULT 0 COMMENT '是否推荐: 0否 1是',
    recommendation_score DOUBLE DEFAULT 0 COMMENT '推荐评分',
    tags VARCHAR(200) COMMENT '活动标签,逗号分隔',
    view_count INT DEFAULT 0 COMMENT '浏览次数',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_organizer (organizer_id),
    INDEX idx_status (status),
    INDEX idx_start_time (start_time),
    INDEX idx_is_recommended (is_recommended)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='活动表';

-- =============================================
-- 3. 活动报名表 (c_registration)
-- =============================================
CREATE TABLE IF NOT EXISTS c_registration (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    status TINYINT DEFAULT 1 COMMENT '状态: 1已报名 2已签到 3已取消',
    registration_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
    cancel_time DATETIME COMMENT '取消时间',
    checkin_time DATETIME COMMENT '签到时间',
    checkin_code VARCHAR(100) COMMENT '签到二维码内容',
    remarks VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_activity_user (activity_id, user_id),
    INDEX idx_activity (activity_id),
    INDEX idx_user (user_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='活动报名表';

-- =============================================
-- 4. 用户行为记录表 (c_user_behavior)
-- =============================================
CREATE TABLE IF NOT EXISTS c_user_behavior (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    activity_id BIGINT COMMENT '活动ID',
    behavior_type VARCHAR(50) NOT NULL COMMENT '行为类型: view/browse/register/checkin/share/like/comment',
    behavior_value VARCHAR(500) COMMENT '行为值(如:停留时长,评分等)',
    context JSON COMMENT '上下文信息(时间/地点/设备等)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user (user_id),
    INDEX idx_activity (activity_id),
    INDEX idx_behavior_type (behavior_type),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='用户行为记录表';

-- =============================================
-- 5. 推荐记录表 (c_recommendation_log)
-- =============================================
CREATE TABLE IF NOT EXISTS c_recommendation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    activity_id BIGINT NOT NULL COMMENT '推荐的活动ID',
    recommendation_type VARCHAR(50) NOT NULL COMMENT '推荐类型: collaborative/content/hybrid/context',
    score DOUBLE COMMENT '推荐得分',
    position INT COMMENT '推荐位置',
    is_clicked TINYINT DEFAULT 0 COMMENT '是否点击',
    is_registered TINYINT DEFAULT 0 COMMENT '是否报名',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user (user_id),
    INDEX idx_activity (activity_id),
    INDEX idx_recommendation_type (recommendation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='推荐记录表';

-- =============================================
-- 6. AI生成记录表 (c_ai_generation)
-- =============================================
CREATE TABLE IF NOT EXISTS c_ai_generation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    activity_id BIGINT COMMENT '关联活动ID',
    generation_type VARCHAR(50) NOT NULL COMMENT '生成类型: summary/poster/qrcode',
    input_data JSON COMMENT '输入数据',
    output_data JSON COMMENT '输出数据(生成结果)',
    prompt_text TEXT COMMENT '使用的Prompt',
    model_version VARCHAR(50) COMMENT '模型版本',
    status TINYINT DEFAULT 0 COMMENT '状态: 0生成中 1成功 2失败',
    error_message VARCHAR(500) COMMENT '错误信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_activity (activity_id),
    INDEX idx_generation_type (generation_type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='AI生成记录表';

-- =============================================
-- 7. 动态二维码表 (c_dynamic_qr)
-- =============================================
CREATE TABLE IF NOT EXISTS c_dynamic_qr (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    qr_content VARCHAR(500) NOT NULL COMMENT '二维码内容',
    valid_start DATETIME NOT NULL COMMENT '有效开始时间',
    valid_end DATETIME NOT NULL COMMENT '有效结束时间',
    current_signature VARCHAR(200) COMMENT '当前签名',
    refresh_interval INT DEFAULT 60 COMMENT '刷新间隔(秒)',
    is_active TINYINT DEFAULT 1 COMMENT '是否激活',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_activity (activity_id),
    INDEX idx_valid_time (valid_start, valid_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='动态二维码表';

-- =============================================
-- 8. 活动分类表 (c_activity_category)
-- =============================================
CREATE TABLE IF NOT EXISTS c_activity_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(50) NOT NULL COMMENT '分类名称',
    code VARCHAR(50) NOT NULL COMMENT '分类编码',
    icon VARCHAR(100) COMMENT '图标',
    sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态: 0禁用 1启用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='活动分类表';

-- =============================================
-- 9. 用户兴趣标签表 (c_user_interest)
-- =============================================
CREATE TABLE IF NOT EXISTS c_user_interest (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    interest_tag VARCHAR(50) NOT NULL COMMENT '兴趣标签',
    weight DOUBLE DEFAULT 1.0 COMMENT '权重',
    source VARCHAR(20) DEFAULT 'behavior' COMMENT '来源: behavior/manual',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_tag (user_id, interest_tag),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='用户兴趣标签表';

-- =============================================
-- 初始化数据
-- =============================================

-- 插入活动分类
INSERT INTO c_activity_category (name, code, icon, sort, status) VALUES
('学术讲座', 'academic', 'book', 1, 1),
('文艺活动', 'art', 'art', 2, 1),
('体育运动', 'sports', 'sports', 3, 1),
('志愿服务', 'volunteer', 'heart', 4, 1),
('科技创新', 'tech', 'tech', 5, 1),
('职业发展', 'career', 'career', 6, 1),
('其他', 'other', 'other', 7, 1);

-- 插入测试组织者用户
INSERT INTO c_activity_user (user_id, real_name, student_no, college, major, user_type) VALUES
(1, '张三', '2021001001', '计算机学院', '软件工程', 2);

-- 插入测试活动
INSERT INTO c_activity (title, cover_image, content, summary, organizer_id, activity_type, location, max_participants, start_time, end_time, registration_start, registration_end, status, is_recommended, tags) VALUES
('2024年春季校园马拉松', 'https://example.com/marathon.jpg', '春季校园马拉松活动详情...', '春季校园马拉松等你来参加！', 1, 'sports', '学校操场', 500, '2024-04-15 08:00:00', '2024-04-15 12:00:00', '2024-03-01 00:00:00', '2024-04-10 23:59:59', 1, 1, '运动,健康,春季'),
('AI与大模型前沿技术讲座', 'https://example.com/ai.jpg', '分享AI和大模型最新发展趋势...', '探索AI前沿,了解大模型最新进展', 1, 'academic', '图书馆报告厅', 200, '2024-04-20 14:00:00', '2024-04-20 17:00:00', '2024-03-15 00:00:00', '2024-04-18 23:59:59', 1, 1, 'AI,技术,讲座'),
('校园音乐节', 'https://example.com/music.jpg', '校园音乐节精彩纷呈...', '青春旋律,校园音乐节', 1, 'art', '大学生活动中心', 1000, '2024-05-01 18:00:00', '2024-05-01 22:00:00', '2024-04-01 00:00:00', '2024-04-28 23:59:59', 1, 0, '音乐,演出,欢乐');
