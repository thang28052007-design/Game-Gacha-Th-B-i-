-- 1. Tạo Database tên là gacha_db
CREATE DATABASE IF NOT EXISTS gacha_db;
USE gacha_db;

-- 2. Xóa các bảng cũ nếu đã tồn tại để làm sạch dữ liệu
DROP TABLE IF EXISTS system_logs;
DROP TABLE IF EXISTS player_lineups;
DROP TABLE IF EXISTS inventory;
DROP TABLE IF EXISTS cards;
DROP TABLE IF EXISTS users;

-- 3. Tạo bảng users (Tài khoản người dùng)
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email_encrypted VARCHAR(500),
    phone_encrypted VARCHAR(500),
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    gems INT NOT NULL DEFAULT 1000,
    currency INT NOT NULL DEFAULT 1000,
    account_level INT NOT NULL DEFAULT 1,
    power_rating INT NOT NULL DEFAULT 0,
    login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_power_rating ON users (power_rating DESC);
CREATE INDEX idx_users_role ON users (role);

-- 4. Tạo bảng cards (Danh mục thẻ bài mẫu của hệ thống)
CREATE TABLE cards (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    rarity VARCHAR(20) NOT NULL,
    path VARCHAR(20) NOT NULL,
    atk INT NOT NULL,
    def INT NOT NULL,
    hp INT NOT NULL,
    special_ability VARCHAR(20) NOT NULL DEFAULT 'NONE',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_cards_rarity ON cards (rarity);
CREATE INDEX idx_cards_path ON cards (path);

-- 5. Tạo bảng inventory (Túi đồ thẻ bài của người chơi sở hữu)
CREATE TABLE inventory (
    username VARCHAR(100) NOT NULL,
    card_id VARCHAR(100) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    atk INT NOT NULL,
    def INT NOT NULL,
    hp INT NOT NULL,
    PRIMARY KEY (username, card_id),
    FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE,
    FOREIGN KEY (card_id) REFERENCES cards(id) ON DELETE CASCADE
);

-- 6. Tạo bảng player_lineups (Đội hình thi đấu của người chơi)
CREATE TABLE player_lineups (
    username VARCHAR(100) PRIMARY KEY,
    slot_1 VARCHAR(100),
    slot_2 VARCHAR(100),
    slot_3 VARCHAR(100),
    slot_4 VARCHAR(100),
    FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE
);

-- 7. Tạo bảng system_logs (Nhật ký hệ thống)
CREATE TABLE system_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    log_timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    username VARCHAR(100),
    action VARCHAR(100) NOT NULL,
    detail TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS'
);

CREATE INDEX idx_logs_timestamp ON system_logs (log_timestamp DESC);
CREATE INDEX idx_logs_username ON system_logs (username);

-- 8. Thêm sẵn 39 thẻ mẫu của game gacha
INSERT INTO cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HD_C1', 'HuyDietCommon1', 'COMMON', 'HUY_DIET', 280, 80, 140, 'NONE'),
('HD_C2', 'HuyDietCommon2', 'COMMON', 'HUY_DIET', 290, 70, 140, 'NONE'),
('HD_C3', 'HuyDietCommon3', 'COMMON', 'HUY_DIET', 275, 85, 140, 'NONE'),
('HD_C4', 'HuyDietCommon4', 'COMMON', 'HUY_DIET', 300, 60, 140, 'NONE'),
('HD_C5', 'HuyDietCommon5', 'COMMON', 'HUY_DIET', 285, 75, 140, 'NONE'),
('HD_C6', 'HuyDietCommon6', 'COMMON', 'HUY_DIET', 270, 90, 140, 'NONE'),
('HD_R1', 'HuyDietRare1', 'RARE', 'HUY_DIET', 460, 120, 220, 'NONE'),
('HD_R2', 'HuyDietRare2', 'RARE', 'HUY_DIET', 480, 100, 220, 'NONE'),
('HD_R3', 'HuyDietRare3', 'RARE', 'HUY_DIET', 450, 130, 220, 'NONE'),
('HD_R4', 'HuyDietRare4', 'RARE', 'HUY_DIET', 470, 110, 220, 'NONE'),
('HD_R5', 'HuyDietRare5', 'RARE', 'HUY_DIET', 490, 90, 220, 'NONE'),
('HD_E1', 'HuyDietEpic1', 'EPIC', 'HUY_DIET', 750, 200, 350, 'NONE'),
('HD_E2', 'HuyDietEpic2', 'EPIC', 'HUY_DIET', 780, 170, 350, 'NONE'),
('HD_E3', 'HuyDietEpic3', 'EPIC', 'HUY_DIET', 730, 220, 350, 'NONE'),
('HD_E4', 'HuyDietEpic4', 'EPIC', 'HUY_DIET', 800, 150, 350, 'NONE'),
('HD_L1', 'HuyDietLegendary1', 'LEGENDARY', 'HUY_DIET', 1300, 300, 600, 'NONE'),
('HD_L2', 'HuyDietLegendary2', 'LEGENDARY', 'HUY_DIET', 1350, 250, 600, 'NONE'),
('HD_L3', 'HuyDietLegendary3', 'LEGENDARY', 'HUY_DIET', 1400, 200, 600, 'NONE'),
('TP_C1', 'TruPhuCommon1', 'COMMON', 'TRU_PHU', 80, 120, 300, 'HEAL'),
('TP_C2', 'TruPhuCommon2', 'COMMON', 'TRU_PHU', 90, 110, 300, 'HEAL'),
('TP_R1', 'TruPhuRare1', 'RARE', 'TRU_PHU', 130, 190, 480, 'HEAL'),
('TP_R2', 'TruPhuRare2', 'RARE', 'TRU_PHU', 120, 200, 480, 'HEAL'),
('TP_E1', 'TruPhuEpic1', 'EPIC', 'TRU_PHU', 200, 320, 780, 'HEAL'),
('TP_L1', 'TruPhuLegendary1', 'LEGENDARY', 'TRU_PHU', 350, 550, 1300, 'HEAL'),
('BH_C1', 'BaoHoCommon1', 'COMMON', 'BAO_HO', 70, 230, 200, 'NONE'),
('BH_C2', 'BaoHoCommon2', 'COMMON', 'BAO_HO', 80, 220, 200, 'NONE'),
('BH_R1', 'BaoHoRare1', 'RARE', 'BAO_HO', 110, 370, 320, 'NONE'),
('BH_E1', 'BaoHoEpic1', 'EPIC', 'BAO_HO', 180, 620, 500, 'NONE'),
('BH_E2', 'BaoHoEpic2', 'EPIC', 'BAO_HO', 160, 640, 500, 'NONE'),
('BH_L1', 'BaoHoLegendary1', 'LEGENDARY', 'BAO_HO', 250, 1100, 850, 'NONE'),
('BH_L2', 'BaoHoLegendary2', 'LEGENDARY', 'BAO_HO', 300, 1050, 850, 'NONE'),
('HH_C1', 'HoaHopCommon1', 'COMMON', 'HOA_HOP', 120, 180, 200, 'BUFF'),
('HH_C2', 'HoaHopCommon2', 'COMMON', 'HOA_HOP', 110, 190, 200, 'BUFF'),
('HH_C3', 'HoaHopCommon3', 'COMMON', 'HOA_HOP', 130, 170, 200, 'BUFF'),
('HH_R1', 'HoaHopRare1', 'RARE', 'HOA_HOP', 180, 280, 340, 'BUFF'),
('HH_R2', 'HoaHopRare2', 'RARE', 'HOA_HOP', 200, 260, 340, 'BUFF'),
('HH_E1', 'HoaHopEpic1', 'EPIC', 'HOA_HOP', 300, 450, 550, 'BUFF'),
('HH_L1', 'HoaHopLegendary1', 'LEGENDARY', 'HOA_HOP', 500, 750, 950, 'BUFF'),
('HH_L2', 'HoaHopLegendary2', 'LEGENDARY', 'HOA_HOP', 480, 770, 950, 'BUFF');
