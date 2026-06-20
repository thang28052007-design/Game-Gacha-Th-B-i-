package com.gacha.common.protocol;

/**
 * Data model for a character Card, shared between client and server.
 * Includes combat stats, path class, and special abilities.
 */
public class CardData {
    private String cardId;
    private String name;
    private String rarity;
    private int quantity;

    // Combat Stats & Class Attributes
    private int atk;
    private int def;
    private int hp;
    private CardPath path;
    private SpecialAbility specialAbility;

    public CardData() {}

    public CardData(String cardId, String name, String rarity) {
        this.cardId = cardId;
        this.name = name;
        this.rarity = rarity;
        this.quantity = 1;
        this.path = CardPath.HUY_DIET;
        this.specialAbility = SpecialAbility.NONE;
    }

    public CardData(String cardId, String name, String rarity, int quantity) {
        this.cardId = cardId;
        this.name = name;
        this.rarity = rarity;
        this.quantity = quantity;
        this.path = CardPath.HUY_DIET;
        this.specialAbility = SpecialAbility.NONE;
    }

    public CardData(String cardId, String name, String rarity, int quantity, int atk, int def, int hp, CardPath path, SpecialAbility specialAbility) {
        this.cardId = cardId;
        this.name = name;
        this.rarity = rarity;
        this.quantity = quantity;
        this.atk = atk;
        this.def = def;
        this.hp = hp;
        this.path = path;
        this.specialAbility = specialAbility;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRarity() {
        return rarity;
    }

    public void setRarity(String rarity) {
        this.rarity = rarity;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void incrementQuantity() {
        this.quantity++;
    }

    public int getAtk() {
        return atk;
    }

    public void setAtk(int atk) {
        this.atk = atk;
    }

    public int getDef() {
        return def;
    }

    public void setDef(int def) {
        this.def = def;
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = hp;
    }

    public CardPath getPath() {
        return path;
    }

    public void setPath(CardPath path) {
        this.path = path;
    }

    public SpecialAbility getSpecialAbility() {
        return specialAbility;
    }

    public void setSpecialAbility(SpecialAbility specialAbility) {
        this.specialAbility = specialAbility;
    }

    public String getImagePath() {
        return getImagePath(this.cardId);
    }

    public static String getImagePath(String cardId) {
        if (cardId == null) return null;
        String fileName = cardId.toLowerCase().replace("_", "") + ".png";
        String path = "/com/gacha/client/images/" + fileName;
        
        // Check if the specific image file exists
        try {
            java.net.URL url = CardData.class.getResource(path);
            if (url != null) {
                return path;
            }
            url = Thread.currentThread().getContextClassLoader().getResource("com/gacha/client/images/" + fileName);
            if (url != null) {
                return path;
            }
            ClassLoader cl = CardData.class.getClassLoader();
            if (cl != null) {
                url = cl.getResource("com/gacha/client/images/" + fileName);
                if (url != null) {
                    return path;
                }
            }
        } catch (Exception ignored) {}
        
        // Fallback to one of the 3 existing character images based on path prefix
        if (cardId.startsWith("HD")) {
            int num = 1;
            try {
                String numStr = cardId.replaceAll("[^0-9]", "");
                if (!numStr.isEmpty()) {
                    num = (Integer.parseInt(numStr) - 1) % 3 + 1;
                }
            } catch (Exception ignored) {}
            return "/com/gacha/client/images/hdl" + num + ".png";
        } else if (cardId.startsWith("TP")) {
            return "/com/gacha/client/images/hdl2.png";
        } else if (cardId.startsWith("BH")) {
            return "/com/gacha/client/images/hdl3.png";
        } else if (cardId.startsWith("HH")) {
            return "/com/gacha/client/images/hdl1.png";
        }
        
        return "/com/gacha/client/images/card_back.png";
    }

    @Override
    public String toString() {
        return "CardData{" +
                "cardId='" + cardId + '\'' +
                ", name='" + name + '\'' +
                ", rarity='" + rarity + '\'' +
                ", quantity=" + quantity +
                ", atk=" + atk +
                ", def=" + def +
                ", hp=" + hp +
                ", path=" + path +
                ", specialAbility=" + specialAbility +
                '}';
    }
}
