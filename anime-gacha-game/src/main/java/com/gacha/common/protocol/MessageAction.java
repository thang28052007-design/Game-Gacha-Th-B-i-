package com.gacha.common.protocol;

/**
 * Protocol actions for socket communication messages.
 * Defines all request/response action types used between client and server.
 */
public final class MessageAction {
    // --- Authentication ---
    public static final String LOGIN = "login";
    public static final String LOGIN_RESULT = "loginResult";
    public static final String REGISTER = "register";
    public static final String REGISTER_RESULT = "registerResult";

    // --- Chat ---
    public static final String CHAT = "chat";

    // --- Gacha (existing) ---
    public static final String OPEN_CARD = "openCard";
    public static final String OPEN_CARD_RESULT = "openCardResult";
    public static final String GET_COLLECTION = "getCollection";
    public static final String GET_COLLECTION_RESULT = "getCollectionResult";
    public static final String GET_LEADERBOARD = "getLeaderboard";
    public static final String GET_LEADERBOARD_RESULT = "getLeaderboardResult";
    public static final String GET_INVENTORY = "get_inventory";
    public static final String GET_INVENTORY_RESULT = "get_inventory_result";
    public static final String GET_LINEUP = "get_lineup";
    public static final String GET_LINEUP_RESULT = "get_lineup_result";
    public static final String SAVE_LINEUP = "save_lineup";
    public static final String SAVE_LINEUP_RESULT = "save_lineup_result";
    public static final String CHEAT_ADD_GEMS = "cheat_add_gems";
    public static final String CHEAT_ALL_CARDS = "cheat_all_cards";
    public static final String CHEAT_RESULT = "cheat_result";

    // --- CRUD Cards (Admin) ---
    public static final String CARD_FIND_ALL = "card_find_all";
    public static final String CARD_FIND_ALL_RESULT = "card_find_all_result";
    public static final String CARD_CREATE = "card_create";
    public static final String CARD_CREATE_RESULT = "card_create_result";
    public static final String CARD_UPDATE = "card_update";
    public static final String CARD_UPDATE_RESULT = "card_update_result";
    public static final String CARD_DELETE = "card_delete";
    public static final String CARD_DELETE_RESULT = "card_delete_result";
    public static final String CARD_SEARCH = "card_search";
    public static final String CARD_SEARCH_RESULT = "card_search_result";

    // --- CRUD Users (Admin) ---
    public static final String USER_FIND_ALL = "user_find_all";
    public static final String USER_FIND_ALL_RESULT = "user_find_all_result";
    public static final String USER_CREATE = "user_create";
    public static final String USER_CREATE_RESULT = "user_create_result";
    public static final String USER_UPDATE = "user_update";
    public static final String USER_UPDATE_RESULT = "user_update_result";
    public static final String USER_DELETE = "user_delete";
    public static final String USER_DELETE_RESULT = "user_delete_result";
    public static final String USER_SEARCH = "user_search";
    public static final String USER_SEARCH_RESULT = "user_search_result";

    // --- Import/Export ---
    public static final String EXPORT_CARDS_XML = "export_cards_xml";
    public static final String EXPORT_CARDS_XML_RESULT = "export_cards_xml_result";
    public static final String IMPORT_CARDS_XML = "import_cards_xml";
    public static final String IMPORT_CARDS_XML_RESULT = "import_cards_xml_result";

    // --- Dashboard ---
    public static final String GET_DASHBOARD = "get_dashboard";
    public static final String GET_DASHBOARD_RESULT = "get_dashboard_result";

    private MessageAction() {}
}
