package com.gacha.server;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import java.util.ArrayList;
import java.util.List;

/**
 * LineupEvaluator implements server-side calculations for Squad Power Rating
 * and Squad Tier (S, A, B, C) based on base stats, rarity multipliers, and
 * composition synergy.
 */
public class LineupEvaluator {

    public static class Resonance {
        private final String code;
        private final String name;
        private final String description;

        public Resonance(String code, String name, String description) {
            this.code = code;
            this.name = name;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getName() { return name; }
        public String getDescription() { return description; }
    }

    public static EvaluationResult evaluate(List<CardData> cards) {
        double totalRawPower = 0;
        int attackCount = 0;
        int supportCount = 0;
        int healerOrBufferCount = 0;

        int huyDietCount = 0;
        int baoHoCount = 0;
        int truPhuCount = 0;
        int hoaHopCount = 0;

        for (CardData card : cards) {
            if (card == null) continue;

            // 1. Base Score = ATK + DEF + (HP / 2)
            double baseScore = card.getAtk() + card.getDef() + (card.getHp() / 2.0);

            // 2. Rarity Multiplier
            double rarityMult = 1.0;
            if (card.getRarity() != null) {
                switch (card.getRarity().toUpperCase()) {
                    case "LEGENDARY":
                        rarityMult = 2.0;
                        break;
                    case "EPIC":
                        rarityMult = 1.5;
                        break;
                    case "RARE":
                        rarityMult = 1.2;
                        break;
                    case "COMMON":
                    default:
                        rarityMult = 1.0;
                        break;
                }
            }

            totalRawPower += baseScore * rarityMult;

            // 3. Classify Path
            if (card.getPath() == CardPath.HUY_DIET) {
                attackCount++;
                huyDietCount++;
            } else {
                supportCount++;
                if (card.getPath() == CardPath.BAO_HO) {
                    baoHoCount++;
                } else if (card.getPath() == CardPath.TRU_PHU) {
                    truPhuCount++;
                    healerOrBufferCount++;
                } else if (card.getPath() == CardPath.HOA_HOP) {
                    hoaHopCount++;
                    healerOrBufferCount++;
                }
            }
        }

        // Synergy Multiplier Calculation
        double synergyMultiplier = 1.0;
        String synergyBonusStr = "x1.0";
        String message = "Đội hình hoạt động ở mức cơ bản.";

        if (attackCount >= 1 && healerOrBufferCount >= 1) {
            synergyMultiplier = 1.25;
            synergyBonusStr = "+25%";
            message = "Đội hình cân bằng tốt giữa Tấn công và Hỗ trợ!";
        } else if (attackCount == 0 || supportCount == 0) {
            synergyMultiplier = 0.85;
            synergyBonusStr = "-15%";
            if (attackCount == 0) {
                message = "Cảnh báo: Đội hình thiếu hoàn toàn sát thương chủ lực!";
            } else {
                message = "Cảnh báo: Đội hình thiếu hoàn toàn hỗ trợ bảo vệ!";
            }
        } else if (healerOrBufferCount == 0) {
            message = "Đội hình có chống chịu nhưng thiếu vị trí hồi máu hoặc buff!";
        }

        int finalPower = (int) Math.round(totalRawPower * synergyMultiplier);

        // 4. Squad Tier classification
        String tier;
        if (finalPower >= 10000) {
            tier = "S";
        } else if (finalPower >= 6500) {
            tier = "A";
        } else if (finalPower >= 3500) {
            tier = "B";
        } else {
            tier = "C";
        }

        // Detect active resonances
        List<Resonance> activeResonances = new ArrayList<>();
        if (huyDietCount >= 2) {
            activeResonances.add(new Resonance("SONG_HANH_HUY_DIET", "Song Hành Hủy Diệt", "Tăng 15% ATK toàn đội."));
        }
        if (baoHoCount >= 2) {
            activeResonances.add(new Resonance("BUC_TUONG_BAO_HO", "Bức Tường Bảo Hộ", "Tăng 20% DEF toàn đội. Thẻ Bảo Hộ đỡ 50% sát thương cho đồng đội dưới 30% HP."));
        }
        if (truPhuCount >= 1 && hoaHopCount >= 1) {
            activeResonances.add(new Resonance("CONG_HUONG_SINH_MENH", "Cộng Hưởng Sinh Mệnh", "Tăng 10% HP tổng thể. Tăng 15% hiệu lực buff sau khi Trù Phú hồi máu."));
        }

        return new EvaluationResult(finalPower, tier, synergyBonusStr, message, activeResonances);
    }

    public static class EvaluationResult {
        private final int finalPower;
        private final String tier;
        private final String synergyBonus;
        private final String message;
        private final List<Resonance> activeResonances;

        public EvaluationResult(int finalPower, String tier, String synergyBonus, String message, List<Resonance> activeResonances) {
            this.finalPower = finalPower;
            this.tier = tier;
            this.synergyBonus = synergyBonus;
            this.message = message;
            this.activeResonances = activeResonances;
        }

        public int getFinalPower() {
            return finalPower;
        }

        public String getTier() {
            return tier;
        }

        public String getSynergyBonus() {
            return synergyBonus;
        }

        public String getMessage() {
            return message;
        }

        public List<Resonance> getActiveResonances() {
            return activeResonances;
        }
    }
}
