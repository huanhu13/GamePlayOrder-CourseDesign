-- =============================================================
-- 游戏陪玩订单评价系统 · 演示数据脚本（MySQL 8.0）
-- 依赖：先执行 db/schema.sql
-- 用法：mysql -uroot -p gameplayorder < db/seed.sql
-- 账号说明：下列账号口令均为 123456，库中存的是 PBKDF2 加盐摘要
-- =============================================================
USE gameplayorder;

-- 用户：1 管理员、2 普通用户、3~8 陪玩师账号
INSERT INTO `user` (username, password, nickname, phone, role, create_time) VALUES
('admin',    'pbkdf2$120000$AQEBAQEBAQEBAQEBAQEBAQ==$uZ7XpcFQQATO7klI5+J7b99uquUwEKmCrKJVTDcnT34=', '系统管理员', '13800000000', 2, NOW()),
('zhangsan', 'pbkdf2$120000$AgICAgICAgICAgICAgICAg==$kLj8gSohqw+qqUlrVykaoquYiTbUm4fv/gnBU0k6XWY=', '张三',      '13800000001', 0, NOW()),
('lisi',     'pbkdf2$120000$AwMDAwMDAwMDAwMDAwMDAw==$WeIgs7wDNISjZZpA44aPIaTlcookjpesQX9FZ5VVab8=', '李四',      '13800000002', 1, NOW()),
('xiaolu',   'pbkdf2$120000$BAQEBAQEBAQEBAQEBAQEBA==$Z7ghXAxXzVGhAWsQWUjWnzkZTKPiMfqVPlOEfg38TL8=', '小鹿',      '13800000003', 1, NOW()),
('atai',     'pbkdf2$120000$BQUFBQUFBQUFBQUFBQUFBQ==$GrbwTRxnogePcYYcxI5HDNjKg7v8toY5LOOcHFpKwlQ=', '阿泰',      '13800000004', 1, NOW()),
('laok',     'pbkdf2$120000$BgYGBgYGBgYGBgYGBgYGBg==$Egqj3AgYyBMC7CzV/jIkGhKpKGJy+XHCFuohnmzYsRc=', '老K',       '13800000005', 1, NOW()),
('naitang',  'pbkdf2$120000$BwcHBwcHBwcHBwcHBwcHBw==$9KI7aNgepV3BZFCCW/98lxuOWvERpoaJvmi31/JuATc=', '奶糖',      '13800000006', 1, NOW()),
('daoke',    'pbkdf2$120000$CAgICAgICAgICAgICAgICA==$xAXtqbYVpR0Df5dGmnKRgVIkoc8V42RXu4zIR3cPCWE=', '刀客',      '13800000007', 1, NOW());

-- 陪玩师：6 位已通过审核，1 位待审核（用于演示管理员审核流程）
INSERT INTO playmate (user_id, game_name, area, price, intro, status, avg_score) VALUES
(3, '王者荣耀', '微信区·王者50星', 30.00, '国服打野，带你上分，节奏安排明白', 1, 0.0),
(4, '王者荣耀', 'QQ区·巅峰2000分', 38.00, '主玩中单法师，五杀收割机，声音好听不骂人', 1, 4.9),
(5, '英雄联盟', '电一·大师段位',   45.00, '前青训队员，ADC 专精，可教学意识与补刀', 1, 4.8),
(6, '和平精英', '微信区·战神',     32.00, '稳如老狗刚枪王，四排带飞，吃鸡率七成', 1, 4.9),
(7, '原神',     '全角色满命',      25.00, '深渊满星代打，圣遗物搭配规划，声音治愈', 1, 5.0),
(8, '永劫无间', '双排·宗师',       40.00, '妖刀姬天花板，连招教学，带你上宗师', 1, 4.7),
(2, '英雄联盟', '电一·钻石',       28.00, '刚申请入驻，等待管理员审核', 0, 0.0);

-- 订单：覆盖全部 6 种状态 —— 0 待接单、1 已接单、2 进行中、3 待评价、4 已完成（含评价与结算）、5 已取消
INSERT INTO orders (order_no, user_id, playmate_id, order_time, appoint_time, hours, total_money, remark, status, finish_time) VALUES
('GP20261130101500000001', 2, 1, DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 2 HOUR), 2, 60.00, '想练打野节奏', 0, NULL),
('GP20261130101600000002', 2, 2, DATE_SUB(NOW(), INTERVAL 1 HOUR),   DATE_ADD(NOW(), INTERVAL 1 HOUR), 3, 114.00, '中单对线细节', 2, NULL),
('GP20261129190000000003', 2, 2, DATE_SUB(NOW(), INTERVAL 1 DAY),    DATE_SUB(NOW(), INTERVAL 20 HOUR), 3, 114.00, '四排吃鸡', 4, DATE_SUB(NOW(), INTERVAL 18 HOUR)),
('GP20261128190000000004', 2, 3, DATE_SUB(NOW(), INTERVAL 2 DAY),    DATE_SUB(NOW(), INTERVAL 44 HOUR), 1, 45.00, '临时有事取消', 5, NULL),
('GP20261201103000000005', 2, 1, DATE_SUB(NOW(), INTERVAL 4 HOUR),   DATE_ADD(NOW(), INTERVAL 3 HOUR), 2, 60.00, '已接单，等开打', 1, NULL),
('GP20261201104500000006', 2, 4, DATE_SUB(NOW(), INTERVAL 1 DAY),    DATE_SUB(NOW(), INTERVAL 3 HOUR), 2, 64.00, '打完了还没评价', 3, DATE_SUB(NOW(), INTERVAL 2 HOUR));

-- 已完成订单的评价（5 星）
INSERT INTO review (order_id, user_id, playmate_id, score, content, create_time) VALUES
(3, 2, 2, 5, '节奏带得稳，逆风局也能翻，下次还找他', DATE_SUB(NOW(), INTERVAL 17 HOUR));

-- 已完成订单的结算：114.00 × (1 - 0.20) = 91.20
INSERT INTO settlement (order_id, total_money, platform_rate, playmate_income, settle_time) VALUES
(3, 114.00, 0.20, 91.20, DATE_SUB(NOW(), INTERVAL 17 HOUR));
