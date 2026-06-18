package com.gacha.server;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import java.util.ArrayList;
import java.util.List;

/**
 * StageBattleEngine simulates a 3-wave auto-battler.
 * Calculate battle calculations on the server side and logs everything.
 */
public class StageBattleEngine {

    public static BattleResult simulateBattle(List<CardData> playerLineup) {
        List<WaveLog> waveLogs = new ArrayList<>();
        
        // Count paths for Vận Mệnh Kết Hợp (Path Resonance Bonus)
        int huyDietCount = 0;
        int baoHoCount = 0;
        int truPhuCount = 0;
        int hoaHopCount = 0;

        for (CardData card : playerLineup) {
            if (card != null) {
                if (card.getPath() == CardPath.HUY_DIET) huyDietCount++;
                else if (card.getPath() == CardPath.BAO_HO) baoHoCount++;
                else if (card.getPath() == CardPath.TRU_PHU) truPhuCount++;
                else if (card.getPath() == CardPath.HOA_HOP) hoaHopCount++;
            }
        }

        final boolean resonanceHuyDiet = (huyDietCount >= 2);
        final boolean resonanceBaoHo = (baoHoCount >= 2);
        final boolean resonanceSinhMenh = (truPhuCount >= 1 && hoaHopCount >= 1);

        // Wrap player cards in CombatCard wrapper to persist health and buffs across waves
        List<CombatCard> playerTeam = new ArrayList<>();
        for (CardData card : playerLineup) {
            if (card != null) {
                playerTeam.add(new CombatCard(card, resonanceHuyDiet, resonanceBaoHo, resonanceSinhMenh));
            }
        }

        if (playerTeam.isEmpty()) {
            BattleResult res = new BattleResult();
            res.setGameResult("LOSE");
            res.setReachedWave(1);
            WaveLog log = new WaveLog(1);
            log.addLog("Đội hình người chơi trống! Thất bại ngay lập tức!");
            res.getBattleDetails().add(log);
            return res;
        }

        int reachedWave = 1;
        boolean playerWon = false;

        // Wave 1 to 3
        for (int wave = 1; wave <= 3; wave++) {
            reachedWave = wave;
            WaveLog currentWaveLog = new WaveLog(wave);
            currentWaveLog.addLog("=== BẮT ĐẦU MỨC " + wave + " ===");

            // Initialize monsters for this wave
            List<CombatMonster> monsters = new ArrayList<>();
            if (wave == 1) {
                // Wave 1: 5 normal monsters
                for (int i = 1; i <= 5; i++) {
                    monsters.add(new CombatMonster("Quái thường " + i, 300, 50, 30, false, false));
                }
            } else if (wave == 2) {
                // Wave 2: 1 Elite + 2 normal monsters
                monsters.add(new CombatMonster("Quái Tinh Anh", 1500, 150, 100, true, false));
                monsters.add(new CombatMonster("Quái thường 1", 300, 50, 30, false, false));
                monsters.add(new CombatMonster("Quái thường 2", 300, 50, 30, false, false));
            } else {
                // Wave 3: 1 Boss monster
                monsters.add(new CombatMonster("Quái Boss tối cao", 5000, 350, 200, false, true));
            }

            int turn = 1;
            // Combat loop for this wave
            while (hasAliveMembers(playerTeam) && hasAliveMonsters(monsters)) {
                currentWaveLog.addLog("--- Lượt " + turn + " ---");

                // --- PLAYER CARDS TURN ---
                for (CombatCard card : playerTeam) {
                    if (card.isDead()) continue;
                    if (!hasAliveMonsters(monsters)) break; // All monsters already defeated

                    // Perform Action (Heal, Buff, or Attack)
                    if (card.specialAbility == SpecialAbility.HEAL && shouldHeal(playerTeam)) {
                        CombatCard lowestHpAlly = getLowestHpPercentageAlly(playerTeam);
                        int healAmount = (int) (card.atk * 1.5);
                        lowestHpAlly.heal(healAmount);
                        currentWaveLog.addLog(card.name + " (Lớp: TRÙ PHÚ) sử dụng HEAL hồi " + healAmount + " HP cho " + lowestHpAlly.name + " (HP hiện tại: " + lowestHpAlly.currentHp + "/" + lowestHpAlly.maxHp + ")");
                        
                        // Cộng Hưởng Sinh Mệnh: Hoa Hop card receives enhanced buff for next turn
                        if (resonanceSinhMenh) {
                            for (CombatCard c : playerTeam) {
                                if (!c.isDead() && c.path == CardPath.HOA_HOP) {
                                    c.hasEnhancedBuff = true;
                                    currentWaveLog.addLog("[Sinh Mệnh] " + c.name + " (Hòa Hợp) nhận Cộng Hưởng Sinh Mệnh: Tăng 15% hiệu lực buff ở lượt kế tiếp!");
                                }
                            }
                        }
                    } else if (card.specialAbility == SpecialAbility.BUFF && !card.hasBuffedThisTurn) {
                        CombatCard targetBuffAlly = getHighestAtkAlly(playerTeam);
                        
                        boolean enhanced = card.hasEnhancedBuff;
                        targetBuffAlly.applyBuff(2, enhanced); // ATK buff for 2 turns
                        
                        int buffPct = enhanced ? 45 : 30;
                        currentWaveLog.addLog(card.name + " (Lớp: HÒA HỢP) sử dụng BUFF tăng " + buffPct + "% ATK cho " + targetBuffAlly.name + "!");
                        
                        card.hasEnhancedBuff = false; // consume
                        card.hasBuffedThisTurn = true;
                        
                        // Buffers also do a basic attack
                        CombatMonster target = getFirstAliveMonster(monsters);
                        int damage = card.calculateAttackDamage(target.def);
                        target.takeDamage(damage);
                        currentWaveLog.addLog(card.name + " tấn công " + target.name + " gây " + damage + " sát thương (HP còn " + target.currentHp + "/" + target.maxHp + ")");
                    } else {
                        // Normal Attack
                        CombatMonster target = getFirstAliveMonster(monsters);
                        int damage = card.calculateAttackDamage(target.def);
                        target.takeDamage(damage);
                        currentWaveLog.addLog(card.name + " tấn công " + target.name + " gây " + damage + " sát thương (HP còn " + target.currentHp + "/" + target.maxHp + ")");
                    }
                }

                // Remove dead monsters
                monsters.removeIf(CombatMonster::isDead);

                // --- MONSTERS TURN ---
                if (hasAliveMonsters(monsters) && hasAliveMembers(playerTeam)) {
                    for (CombatMonster monster : monsters) {
                        if (monster.isDead()) continue;
                        if (!hasAliveMembers(playerTeam)) break; // All player cards defeated

                        if (monster.isBoss) {
                            // Boss attacks ALL alive player cards (AOE)
                            currentWaveLog.addLog("Boss " + monster.name + " sử dụng đòn đánh diện rộng càn quét đội hình!");
                            for (CombatCard card : playerTeam) {
                                if (card.isDead()) continue;
                                int damage = monster.calculateAttackDamage(card.def, card.path);
                                
                                // Redirection check for Bức Tường Bảo Hộ
                                boolean redirected = false;
                                if (resonanceBaoHo && card.currentHp < card.maxHp * 0.3 && card.path != CardPath.BAO_HO) {
                                    CombatCard tank = null;
                                    int maxDef = -1;
                                    for (CombatCard c : playerTeam) {
                                        if (!c.isDead() && c.path == CardPath.BAO_HO) {
                                            if (c.def > maxDef) {
                                                maxDef = c.def;
                                                tank = c;
                                            }
                                        }
                                    }
                                    if (tank != null && tank != card) {
                                        int shared = damage / 2;
                                        int remaining = damage - shared;
                                        
                                        tank.takeDamageDirect(shared);
                                        card.takeDamageDirect(remaining);
                                        
                                        currentWaveLog.addLog("[Bảo Hộ] " + tank.name + " gánh đỡ 50% sát thương (" + shared + ") cho " + card.name);
                                        currentWaveLog.addLog(monster.name + " càn quét gây " + remaining + " sát thương lên " + card.name + " (HP còn " + card.currentHp + "/" + card.maxHp + ") và " + shared + " sát thương lên Bảo Hộ " + tank.name + " (HP còn " + tank.currentHp + "/" + tank.maxHp + ")");
                                        redirected = true;
                                    }
                                }
                                
                                if (!redirected) {
                                    card.takeDamageDirect(damage);
                                    currentWaveLog.addLog(monster.name + " càn quét gây " + damage + " sát thương lên " + card.name + " (HP còn " + card.currentHp + "/" + card.maxHp + ")");
                                }
                            }
                        } else {
                            // Normal or Elite attacks a random alive player card
                            CombatCard target = getRandomAliveCard(playerTeam);
                            int damage = monster.calculateAttackDamage(target.def, target.path);
                            
                            // Redirection check for Bức Tường Bảo Hộ
                            boolean redirected = false;
                            if (resonanceBaoHo && target.currentHp < target.maxHp * 0.3 && target.path != CardPath.BAO_HO) {
                                CombatCard tank = null;
                                int maxDef = -1;
                                for (CombatCard c : playerTeam) {
                                    if (!c.isDead() && c.path == CardPath.BAO_HO) {
                                        if (c.def > maxDef) {
                                            maxDef = c.def;
                                            tank = c;
                                        }
                                    }
                                }
                                if (tank != null && tank != target) {
                                    int shared = damage / 2;
                                    int remaining = damage - shared;
                                    
                                    tank.takeDamageDirect(shared);
                                    target.takeDamageDirect(remaining);
                                    
                                    String monsterType = monster.isElite ? "Quái Tinh Anh" : "Quái thường";
                                    currentWaveLog.addLog("[Bảo Hộ] " + tank.name + " gánh đỡ 50% sát thương (" + shared + ") cho " + target.name);
                                    currentWaveLog.addLog(monsterType + " " + monster.name + " tấn công gây " + remaining + " sát thương lên " + target.name + " (HP còn " + target.currentHp + "/" + target.maxHp + ") và " + shared + " sát thương lên Bảo Hộ " + tank.name + " (HP còn " + tank.currentHp + "/" + tank.maxHp + ")");
                                    redirected = true;
                                }
                            }
                            
                            if (!redirected) {
                                target.takeDamageDirect(damage);
                                String monsterType = monster.isElite ? "Quái Tinh Anh" : "Quái thường";
                                currentWaveLog.addLog(monsterType + " " + monster.name + " tấn công " + target.name + " gây " + damage + " sát thương (HP còn " + target.currentHp + "/" + target.maxHp + ")");
                            }
                        }
                    }
                }

                // Decrement buffs duration at the end of the turn
                for (CombatCard card : playerTeam) {
                    card.decrementBuff();
                    card.hasBuffedThisTurn = false; // Reset buff action
                }

                turn++;
                if (turn > 100) { // Safety break
                    currentWaveLog.addLog("Trận đấu kéo dài quá lâu! Tự động kết thúc lượt đánh.");
                    break;
                }
            }

            // Check if player failed this wave
            if (!hasAliveMembers(playerTeam)) {
                currentWaveLog.addLog("Đội hình người chơi bị tiêu diệt hoàn toàn ở Mức " + wave + "!");
                waveLogs.add(currentWaveLog);
                break;
            }

            // Check if wave cleared
            if (!hasAliveMonsters(monsters)) {
                currentWaveLog.addLog("Mức " + wave + " HOÀN THÀNH!");
                if (wave == 3) {
                    playerWon = true;
                }
            }
            waveLogs.add(currentWaveLog);
        }

        BattleResult result = new BattleResult();
        result.setGameResult(playerWon ? "WIN" : "LOSE");
        result.setReachedWave(reachedWave);
        result.setBattleDetails(waveLogs);
        return result;
    }

    private static boolean hasAliveMembers(List<CombatCard> team) {
        for (CombatCard c : team) {
            if (!c.isDead()) return true;
        }
        return false;
    }

    private static boolean hasAliveMonsters(List<CombatMonster> monsters) {
        for (CombatMonster m : monsters) {
            if (!m.isDead()) return true;
        }
        return false;
    }

    private static boolean shouldHeal(List<CombatCard> team) {
        for (CombatCard c : team) {
            if (!c.isDead() && c.currentHp < c.maxHp * 0.8) {
                return true;
            }
        }
        return false;
    }

    private static CombatCard getLowestHpPercentageAlly(List<CombatCard> team) {
        CombatCard target = null;
        double minPercent = 1.1;
        for (CombatCard c : team) {
            if (!c.isDead()) {
                double pct = (double) c.currentHp / c.maxHp;
                if (pct < minPercent) {
                    minPercent = pct;
                    target = c;
                }
            }
        }
        return target;
    }

    private static CombatCard getHighestAtkAlly(List<CombatCard> team) {
        CombatCard target = null;
        int maxAtk = -1;
        for (CombatCard c : team) {
            if (!c.isDead() && c.atk > maxAtk) {
                maxAtk = c.atk;
                target = c;
            }
        }
        return target;
    }

    private static CombatMonster getFirstAliveMonster(List<CombatMonster> monsters) {
        for (CombatMonster m : monsters) {
            if (!m.isDead()) return m;
        }
        return null;
    }

    private static CombatCard getRandomAliveCard(List<CombatCard> team) {
        List<CombatCard> alive = new ArrayList<>();
        for (CombatCard c : team) {
            if (!c.isDead()) {
                alive.add(c);
            }
        }
        if (alive.isEmpty()) return null;
        int index = (int) (Math.random() * alive.size());
        return alive.get(index);
    }

    // --- Inner Combat Helper Classes ---

    private static class CombatCard {
        String name;
        int maxHp;
        int currentHp;
        int atk;
        int def;
        CardPath path;
        SpecialAbility specialAbility;
        
        int buffDuration = 0;
        boolean hasBuffedThisTurn = false;
        boolean hasEnhancedBuff = false;
        boolean isBuffEnhanced = false;

        CombatCard(CardData card, boolean resHuyDiet, boolean resBaoHo, boolean resSinhMenh) {
            this.name = card.getName();
            this.maxHp = card.getHp();
            this.atk = card.getAtk();
            this.def = card.getDef();
            this.path = card.getPath();
            this.specialAbility = card.getSpecialAbility();
            
            // Apply path resonance multiplier buffs
            if (resHuyDiet) {
                this.atk = (int) Math.round(this.atk * 1.15); // +15% ATK
            }
            if (resBaoHo) {
                this.def = (int) Math.round(this.def * 1.20); // +20% DEF
            }
            if (resSinhMenh) {
                this.maxHp = (int) Math.round(this.maxHp * 1.10); // +10% HP
            }
            
            this.currentHp = this.maxHp;
        }

        boolean isDead() {
            return currentHp <= 0;
        }

        void takeDamageDirect(int damage) {
            if (path == CardPath.BAO_HO) {
                damage = (int) (damage * 0.7); // 30% damage reduction
            }
            this.currentHp = Math.max(0, this.currentHp - damage);
        }

        void heal(int amount) {
            this.currentHp = Math.min(this.maxHp, this.currentHp + amount);
        }

        void applyBuff(int duration, boolean enhanced) {
            this.buffDuration = duration;
            this.isBuffEnhanced = enhanced;
        }

        void decrementBuff() {
            if (buffDuration > 0) {
                buffDuration--;
            }
        }

        int getEffectiveAtk() {
            if (buffDuration > 0) {
                double mult = isBuffEnhanced ? 1.45 : 1.30; // 45% or 30% ATK buff
                return (int) (atk * mult);
            }
            return atk;
        }

        int calculateAttackDamage(int enemyDef) {
            return Math.max(10, getEffectiveAtk() - enemyDef);
        }
    }

    private static class CombatMonster {
        String name;
        int maxHp;
        int currentHp;
        int atk;
        int def;
        boolean isElite;
        boolean isBoss;

        CombatMonster(String name, int hp, int atk, int def, boolean isElite, boolean isBoss) {
            this.name = name;
            this.maxHp = hp;
            this.currentHp = hp;
            this.atk = atk;
            this.def = def;
            this.isElite = isElite;
            this.isBoss = isBoss;
        }

        boolean isDead() {
            return currentHp <= 0;
        }

        void takeDamage(int damage) {
            this.currentHp = Math.max(0, this.currentHp - damage);
        }

        int calculateAttackDamage(int targetDef, CardPath targetPath) {
            int damage;
            if (isElite) {
                damage = (int) (atk * 1.2) - targetDef;
            } else {
                damage = atk - targetDef;
            }
            return Math.max(10, damage);
        }
    }

    // --- Output Data Classes ---

    public static class BattleResult {
        private String gameResult;
        private int reachedWave;
        private List<WaveLog> battleDetails = new ArrayList<>();

        public String getGameResult() {
            return gameResult;
        }

        public void setGameResult(String gameResult) {
            this.gameResult = gameResult;
        }

        public int getReachedWave() {
            return reachedWave;
        }

        public void setReachedWave(int reachedWave) {
            this.reachedWave = reachedWave;
        }

        public List<WaveLog> getBattleDetails() {
            return battleDetails;
        }

        public void setBattleDetails(List<WaveLog> battleDetails) {
            this.battleDetails = battleDetails;
        }
    }

    public static class WaveLog {
        private int wave;
        private List<String> logs = new ArrayList<>();

        public WaveLog(int wave) {
            this.wave = wave;
        }

        public int getWave() {
            return wave;
        }

        public void setWave(int wave) {
            this.wave = wave;
        }

        public List<String> getLogs() {
            return logs;
        }

        public void setLogs(List<String> logs) {
            this.logs = logs;
        }

        public void addLog(String log) {
            this.logs.add(log);
        }
    }
}
