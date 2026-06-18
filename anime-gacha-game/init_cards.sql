-- PostgreSQL Database Initialization Script for Anime Gacha Cards
-- Creates the Cards table and populates it with all 39 cards divided by Path and Rarity.

-- 1. Create Cards Table
CREATE TABLE IF NOT EXISTS Cards (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    rarity VARCHAR(20) NOT NULL,
    path VARCHAR(20) NOT NULL,
    atk INT NOT NULL,
    def INT NOT NULL,
    hp INT NOT NULL,
    special_ability VARCHAR(20) NOT NULL
);

-- 2. Populate Cards Table (39 entries)

-- --- NHÓM HỦY DIỆT (PATH: HUY_DIET, SPECIALABILITY: NONE) ---
-- Common (6 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HD_C1', 'HuyDietCommon1', 'COMMON', 'HUY_DIET', 280, 80, 140, 'NONE'),
('HD_C2', 'HuyDietCommon2', 'COMMON', 'HUY_DIET', 290, 70, 140, 'NONE'),
('HD_C3', 'HuyDietCommon3', 'COMMON', 'HUY_DIET', 275, 85, 140, 'NONE'),
('HD_C4', 'HuyDietCommon4', 'COMMON', 'HUY_DIET', 300, 60, 140, 'NONE'),
('HD_C5', 'HuyDietCommon5', 'COMMON', 'HUY_DIET', 285, 75, 140, 'NONE'),
('HD_C6', 'HuyDietCommon6', 'COMMON', 'HUY_DIET', 270, 90, 140, 'NONE');

-- Rare (5 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HD_R1', 'HuyDietRare1', 'RARE', 'HUY_DIET', 460, 120, 220, 'NONE'),
('HD_R2', 'HuyDietRare2', 'RARE', 'HUY_DIET', 480, 100, 220, 'NONE'),
('HD_R3', 'HuyDietRare3', 'RARE', 'HUY_DIET', 450, 130, 220, 'NONE'),
('HD_R4', 'HuyDietRare4', 'RARE', 'HUY_DIET', 470, 110, 220, 'NONE'),
('HD_R5', 'HuyDietRare5', 'RARE', 'HUY_DIET', 490, 90, 220, 'NONE');

-- Epic (4 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HD_E1', 'HuyDietEpic1', 'EPIC', 'HUY_DIET', 750, 200, 350, 'NONE'),
('HD_E2', 'HuyDietEpic2', 'EPIC', 'HUY_DIET', 780, 170, 350, 'NONE'),
('HD_E3', 'HuyDietEpic3', 'EPIC', 'HUY_DIET', 730, 220, 350, 'NONE'),
('HD_E4', 'HuyDietEpic4', 'EPIC', 'HUY_DIET', 800, 150, 350, 'NONE');

-- Legendary (3 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HD_L1', 'HuyDietLegendary1', 'LEGENDARY', 'HUY_DIET', 1300, 300, 600, 'NONE'),
('HD_L2', 'HuyDietLegendary2', 'LEGENDARY', 'HUY_DIET', 1350, 250, 600, 'NONE'),
('HD_L3', 'HuyDietLegendary3', 'LEGENDARY', 'HUY_DIET', 1400, 200, 600, 'NONE');


-- --- NHÓM TRÙ PHÚ (PATH: TRU_PHU, SPECIALABILITY: HEAL) ---
-- Common (2 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('TP_C1', 'TruPhuCommon1', 'COMMON', 'TRU_PHU', 80, 120, 300, 'HEAL'),
('TP_C2', 'TruPhuCommon2', 'COMMON', 'TRU_PHU', 90, 110, 300, 'HEAL');

-- Rare (2 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('TP_R1', 'TruPhuRare1', 'RARE', 'TRU_PHU', 130, 190, 480, 'HEAL'),
('TP_R2', 'TruPhuRare2', 'RARE', 'TRU_PHU', 120, 200, 480, 'HEAL');

-- Epic (1 entry)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('TP_E1', 'TruPhuEpic1', 'EPIC', 'TRU_PHU', 200, 320, 780, 'HEAL');

-- Legendary (1 entry)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('TP_L1', 'TruPhuLegendary1', 'LEGENDARY', 'TRU_PHU', 350, 550, 1300, 'HEAL');


-- --- NHÓM BẢO HỘ (PATH: BAO_HO, SPECIALABILITY: NONE) ---
-- Common (2 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('BH_C1', 'BaoHoCommon1', 'COMMON', 'BAO_HO', 70, 230, 200, 'NONE'),
('BH_C2', 'BaoHoCommon2', 'COMMON', 'BAO_HO', 80, 220, 200, 'NONE');

-- Rare (1 entry)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('BH_R1', 'BaoHoRare1', 'RARE', 'BAO_HO', 110, 370, 320, 'NONE');

-- Epic (2 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('BH_E1', 'BaoHoEpic1', 'EPIC', 'BAO_HO', 180, 620, 500, 'NONE'),
('BH_E2', 'BaoHoEpic2', 'EPIC', 'BAO_HO', 160, 640, 500, 'NONE');

-- Legendary (2 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('BH_L1', 'BaoHoLegendary1', 'LEGENDARY', 'BAO_HO', 250, 1100, 850, 'NONE'),
('BH_L2', 'BaoHoLegendary2', 'LEGENDARY', 'BAO_HO', 300, 1050, 850, 'NONE');


-- --- NHÓM HÒA HỢP (PATH: HOA_HOP, SPECIALABILITY: BUFF) ---
-- Common (3 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HH_C1', 'HoaHopCommon1', 'COMMON', 'HOA_HOP', 120, 180, 200, 'BUFF'),
('HH_C2', 'HoaHopCommon2', 'COMMON', 'HOA_HOP', 110, 190, 200, 'BUFF'),
('HH_C3', 'HoaHopCommon3', 'COMMON', 'HOA_HOP', 130, 170, 200, 'BUFF');

-- Rare (2 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HH_R1', 'HoaHopRare1', 'RARE', 'HOA_HOP', 180, 280, 340, 'BUFF'),
('HH_R2', 'HoaHopRare2', 'RARE', 'HOA_HOP', 200, 260, 340, 'BUFF');

-- Epic (1 entry)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HH_E1', 'HoaHopEpic1', 'EPIC', 'HOA_HOP', 300, 450, 550, 'BUFF');

-- Legendary (2 entries)
INSERT INTO Cards (id, name, rarity, path, atk, def, hp, special_ability) VALUES
('HH_L1', 'HoaHopLegendary1', 'LEGENDARY', 'HOA_HOP', 500, 750, 950, 'BUFF'),
('HH_L2', 'HoaHopLegendary2', 'LEGENDARY', 'HOA_HOP', 480, 770, 950, 'BUFF');
