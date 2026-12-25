package ti4.helpers;

import static java.util.Map.*;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Constants {
    // Staff Pings
    public static final String chassitId = "183213554445320192";
    public static final String eronousId = "465241936408608769";
    public static final String tspId = "150809002974904321";
    public static final String jazzId = "228999251328368640";
    public static final String prisonerOneId = "481860200169472030";
    private static final String bltId = "757405214398480486";
    public static final String gedsDeadId = "586504147746947090";
    public static final String sigmaId = "214326507458396161";
    public static final String bambamId = "487030345812672523";
    public static final List<String> honoraryJazz = List.of("1153503280706625606", tspId);
    public static final String jabberwockyId = "455013002953883651";
    public static final String solaxId = "380689512621277185";
    public static final String andcatId = "238933125072158720";
    public static final String privateStaticVoidId = "148195684644814848";
    public static final String lazikId = "206450549371961346";
    public static final String niuId = "339399043740467200";

    // Server IDs
    public static final String ASYNCTI4_HUB_SERVER_ID = "943410040369479690";

    public static final Map<String, String> EMOJI_FARM_SERVERS = ofEntries(
            entry("1155639926675746886", "Emoji Farm 1"),
            entry("1156671516784730314", "Emoji Farm 2"),
            entry("1156686770436591637", "Emoji Farm 3"),
            entry("1158956227829706762", "Emoji Farm 4"),
            entry("1158956387376828507", "Emoji Farm 5"),
            entry("1158956545019760750", "Emoji Farm 6"),
            entry("1158956865875615836", "Emoji Farm 7"),
            entry("1158956969290383360", "Emoji Farm 8"),
            entry("1164297443379249302", "Emoji Farm 9"),
            entry("1164298025603190864", "Emoji Farm 10"),
            entry("1171620536833560676", "Emoji Farm 11"),
            entry("1180152020582289478", "Emoji Farm 12"),
            entry("1180160763353124864", "Emoji Farm 13"),
            entry("1197344983531913267", "Emoji Farm 14"),
            entry("1220415501608681512", "Emoji Farm 15"),
            entry("1220415609725124660", "Emoji Farm 16"),
            entry("1220415693837832212", "Emoji Farm 17"),
            entry("1243245147551170582", "Emoji Farm 18"),
            entry("1303437221361352715", "Emoji Farm 19"));

    public static String lazikPing() {
        return "<@" + lazikId + ">";
    }

    public static String niuPing() {
        return "<@" + niuId + ">";
    }

    public static String jazzPing() {
        return "<@" + jazzId + ">";
    }

    public static String jabberwockyPing() {
        return "<@" + jabberwockyId + ">";
    }

    public static String bltPing() {
        return "<@" + bltId + ">";
    }

    public static String solaxPing() {
        return "<@" + solaxId + ">";
    }

    public static String privateStaticVoidPing() {
        return "<@" + privateStaticVoidId + ">";
    }

    // Standard Thread Names
    public static final String NEW_PLAYER_THREAD_NAME = "Info for Players new to AsyncTI4";

    // Other People IDs
    public static final String cagesId = "203608548440014848";
    public static final String bortId = "154000388121559040";
    public static final String dicecordId = "572698679618568193";

    // Game Modes
    public static final String BASE_GAME_MODE = "base_game_mode";
    public static final String THUNDERS_EDGE_MODE = "thunders_edge_mode";
    public static final String TWILIGHTS_FALL_MODE = "twilights_fall_mode";
    public static final String COMMUNITY_MODE = "community_mode";
    public static final String ALLIANCE_MODE = "alliance_mode";
    public static final String FOW_OPTIONS = "fow_options";
    public static final String FOW_MODE = "fow_mode";
    public static final String LIGHT_FOG_MODE = "light_fog_mode";
    public static final String CPTI_EXPLORE_MODE = "cpti_explore_mode";
    public static final String RED_TAPE_MODE = "red_tape_mode";
    public static final String HOMEBREW_SC_MODE = "homebrew_sc_mode";
    public static final String SPIN_MODE = "spin_mode";
    public static final String ABSOL_MODE = "absol_mode";
    public static final String PROMISES_PROMISES = "promises_promises";
    public static final String FLAGSHIPPING = "flagshipping";
    public static final String DISCORDANT_STARS_MODE = "discordant_stars_mode";
    public static final String BLUE_REVERIE_MODE = "blue_reverie_mode";
    public static final String UNCHARTED_SPACE_STUFF = "uncharted_space_stuff";
    public static final String LOST_LEGACIES_TILES = "lost_legacies_tiles";
    public static final String REFRACTURE_MODE = "refracture_mode";
    public static final String TWILIGHT_DS = "twilight_ds";
    public static final String TWILIGHT_KART = "twilight_kart";
    public static final String TK_DESTROYER_CUP = "tk_destroyer_cup";
    public static final String TK_NOVA_CUP = "tk_nova_cup";
    public static final String TF_BR = "tf_br";

    // other stuff
    public static final String READY_TO_PASS_BAG = "ready_to_pass_bag";
    public static final String OPLUSPLUS_COUNCIL_CONFIRMED = "oplusplus_council_confirmed";
    public static final String TEN_MIN_REMINDER = "ten_min_reminder";
    public static final String PREFERS_DISTANCE = "prefers_distance";
    public static final String AUTO_PASS_WHENS_N_AFTERS = "auto_pass_whens_n_afters";
    public static final String DRAFT_HAND = "franken_personal_bag";
    public static final String DRAFT_BAG = "franken_bag_to_pass";
    public static final String DRAFT_QUEUE = "franken_items_to_draft";
    public static final String SHOW_GAME = "show_game";
    public static final String ONLY_LAST_MONTH = "only_last_month";
    public static final String LAST_N_DAYS = "last_n_days";
    public static final String FOWGM = "fowgm";
    public static final String FRACTURE = "fracture";
    public static final String TEMPORARY_PING_DISABLE = "temporary_ping_disable";
    public static final String ADD_ALLIANCE_MEMBER = "add_alliance_member";
    public static final String REMOVE_ALLIANCE_MEMBER = "remove_alliance_member";
    public static final String ADD_TEAMMATE = "add_teammate";
    public static final String REMOVE_TEAMMATE = "remove_teammate";
    public static final String SPIN = "spin";
    public static final String SPIN_LIST = "list";
    public static final String SPIN_ADD = "add";
    public static final String SPIN_REMOVE = "remove";
    public static final String SPIN_EXECUTE = "execute";
    public static final String OFFER_AUTOPASS_OPTIONS = "offer_autopass_options";
    public static final String OFFER_AFKTIME_OPTIONS = "offer_afktime_options";
    public static final String SURVEY = "survey";
    public static final String MESSAGE_MY_GAMES = "message_my_games";
    public static final String PING_GAME = "ping_game";
    public static final String WIPE_TURN_TIME = "wipe_turn_time";
    public static final String ALLIANCE_MEMBERS = "alliance_members";
    public static final String AFK_HOURS = "afk_hours";
    public static final String FOW_CATEGORY = "fow_category";
    public static final String SWORDS_TO_PLOWSHARES = "swords_to_plowshares";
    public static final String WORMHOLE_RESEARCH_FOR = "wormhole_research_for";
    public static final String ELIMINATE = "eliminate";
    public static final String FIX_SO_DECK = "fix_so_deck";
    public static final String REVISE_LAW = "revise_law";
    public static final String ADD_CONTROL_TOKEN = "add_control_token";
    public static final String EXHAUST_SC = "exhaust_sc";
    public static final String SET_THREAD_NAME = "set_thread_name";
    public static final String THREAD_NAME = "thread_name";
    public static final String SHOW_UNSCORED_SOS = "show_unscored_sos";
    public static final String SHOW_GAME_INFO = "show_game_info";
    public static final String SHOW_MONUMENT = "show_monument";
    public static final String GAME_NAME = "game_name";
    public static final String SCENARIO = "scenario";
    public static final String CONTROL_GAME_CREATION = "control_game_creation";
    public static final String ALLOW_GAME_CREATION = "allow_game_creation";
    public static final String GAME_CUSTOM_NAME = "game_custom_name";
    public static final String LAST_IMAGE_FILE_NAME = "last_image_file_name";
    public static final String AVERNUS = "avernus";
    public static final String OCEANUS = "oceanus";
    public static final String BROKENPLANET1 = "brokenplanet1";
    public static final String BROKENPLANET2 = "brokenplanet2";
    public static final String BROKENPLANET3 = "brokenplanet3";
    public static final String BROKENPLANET4 = "brokenplanet4";
    public static final String BROKENPLANET5 = "brokenplanet5";
    public static final String BROKENPLANET6 = "brokenplanet6";
    public static final String BUTTON_PRESS_COUNT = "button_press_count";
    public static final String EVENT_SEQUENCE_COUNTER = "event_sequence_counter";
    public static final String PENDING_SUB_EVENTS_JSON = "pending_sub_events_json";
    public static final String LAST_PLAYER_STATE_JSON = "last_player_state_json";
    public static final String PENDING_MOVEMENT_STATE = "pending_movement_state";
    public static final String JUST_UNITS = "just_units";
    public static final String THUNDERSEDGE = "thundersedge";
    public static final String ROLE_FOR_COMMUNITY = "roleForCommunity";
    public static final String PLAYER_PRIVATE_CHANNEL = "playerPrivateChannel";
    public static final String CHANNEL_FOR_COMMUNITY = "channelForCommunity";
    public static final String NOTEPAD = "notepad";
    public static final String DISPLAY_TYPE = "display_type";
    public static final String MAP_SEGMENT = "map_segment";
    public static final String SHOW_AS = "show_as";
    public static final String SHOW_AS_DISTANCE = "show_as_distance";
    public static final String SHOW_AS_WHOLE_MAP = "show_as_whole_map";
    public static final String CONFIRM = "confirm";
    public static final String PUBLISH = "publish";
    public static final String NAALU_AGENT = "naalu_agent";
    public static final String WARFARE_ACTION = "warfare_action";
    public static final String L1_HERO = "l1_hero";
    public static final String NOMAD_COIN = "nomad_coin";
    public static final String QUEUE_SO = "queue_so";
    public static final String SHOW_BUBBLES = "show_bubbles";
    public static final String TRANSACTION_METHOD = "transaction_method";
    public static final String SHOW_GEARS = "show_gears";
    public static final String ONE_WAY_ADJACENCY = "one_way_adjacency";
    public static final String WORMHOLE_TOKEN_MERGE = "wormhole_token_merge";
    public static final String SHOW_BANNERS = "show_banners";
    public static final String SHOW_HEX_BORDERS = "show_hex_borders";
    public static final String VOLTRON_STYLE = "voltron_style";
    public static final String HOMEBREW_MODE = "homebrew_mode";
    public static final String UNDO_BUTTON = "undo_button";
    public static final String FAST_SC_FOLLOW = "fast_sc_follow";
    public static final String PURGED_FRAGMENTS = "purged_fragment";
    public static final String PURGED_MAP_TILES = "purged_map_tiles";
    public static final String DOMINUS_ORB = "dominus_orb";
    public static final String COMPONENT_ACTION = "component_action";
    public static final String JUST_PLAYED_COMPONENT_AC = "just_played_component_ac";
    public static final String ACTIVATION_COUNT = "activation_count";
    public static final String SHUTDOWN = "shutdown";
    public static final String PLANET_ID = "planet_id";
    public static final String PLANET_NAME = "planet_name";
    public static final String PLANET_TILE_ID = "planet_tile_id";
    public static final String PLANET_ALIASES = "planet_aliases";
    public static final String PLANET_POSITION_X = "planet_position_x";
    public static final String PLANET_POSITION_Y = "planet_position_y";
    public static final String PLANET_RESOURCES = "planet_resources";
    public static final String PLANET_INFLUENCE = "planet_influence";
    public static final String PLANET_TYPE = "planet_type";
    public static final String PLANET_TECH_SKIPS = "planet_tech_skips";
    public static final String PLANET_LEGENDARY_NAME = "planet_legendary_name";
    public static final String PLANET_LEGENDARY_TEXT = "planet_legendary_text";
    public static final String PLANET_FACTION_HOMEWORLD = "planet_faction_homeworld";
    public static final String PLANET_SHORT_NAME = "planet_short_name";
    public static final String TILE_ID = "tile_id";
    public static final String TILE_NAME = "tile_name";
    public static final String TILE_ALIASES = "tile_aliases";
    public static final String TILE_IMAGE = "tile_image";
    public static final String TILE_PLANET_IDS = "tile_planet_ids";
    public static final String TILE_TYPE = "tile_type";
    public static final String TILE_TOKEN_LOCATIONS = "tile_token_locations";
    public static final String TILE_WORMHOLES = "tile_wormholes";
    public static final String RESET_EMOJI_CACHE = "reset_emoji_cache";
    public static final String RESET_IMAGE_CACHE = "reset_image_cache";
    public static final String RELOAD_MAPPER_OBJECTS = "reload_mapper_objects";
    public static final String STATISTICS = "statistics";
    public static final String LOG_MESSAGE = "log_message";
    public static final String SET_GAME = "set_game";
    public static final String REVERSE_SPEAKER_ORDER = "reverse_speaker_order";
    public static final String ADD_BORDER_ANOMALY = "add_border_anomaly";
    public static final String REMOVE_BORDER_ANOMALY = "remove_border_anomaly";
    public static final String INIT_TSPMAP = "init_tspmap";
    public static final String REMOVE_PLAYER = "remove_player";
    public static final String PLAYER_NAME = "player_name";
    public static final String PLAYER_COUNT_FOR_MAP = "player_count_for_map";
    public static final String SC_COUNT_FOR_MAP = "sc_count_for_map";
    public static final String VP_COUNT = "vp_count";
    public static final String JOIN = "join";
    public static final String START_SCENARIO = "start_scenario";
    public static final String ADD = "add";
    public static final String COMPARE_ACTIVITY_TIMES = "compare_activity_times";
    public static final String REPLACE = "replace";
    public static final String LEAVE = "leave";
    public static final String REMOVE = "remove";
    public static final String SWAP = "swap";
    public static final String PROMOTE_TARGET = "promote_target";
    public static final String PROMOTE_RANK = "promote_rank";
    public static final String PROMOTE_DEMOTE = "promote_demote";
    public static final String FIN_SEPARATOR = "finSep";

    public static final String SET_SETTING = "setting";
    public static final String SET_UNIT_CAP = "set_unit_cap";
    public static final String SETTING_NAME = "setting_name";
    public static final String SETTING_VALUE = "setting_value";
    public static final String SETTING_TYPE = "setting_type";

    public static final String TOKEN_INGRESS = "token_ingress.png";
    public static final String TOKEN_EGRESS = "token_egress.png";
    public static final String TOKEN_FRACTURE = "token_fracture_async.png";
    public static final String TOKEN_BREACH_ACTIVE = "token_breachActive.png";
    public static final String TOKEN_BREACH_INACTIVE = "token_breachInactive.png";
    public static final String TOKEN_SEVERED = "token_severed.png";

    public static final String DRAW_SPECIFIC_SO_FOR_PLAYER = "draw_specific_so_for_player";
    public static final String DRAW_SPECIFIC_SO = "draw_specific_so";

    public static final String SAVE_GAMES = "save_games";
    public static final String SAVE_GAME = "save_game";

    /* From \data\ */
    public static final String SEARCH_ABILITIES = "abilities";
    public static final String SEARCH_PLOTS = "plots";
    public static final String SEARCH_BREAKTHROUGHS = "breakthroughs";
    public static final String SEARCH_GALACTIC_EVENTS = "galactic_events";
    public static final String SEARCH_ACTION_CARDS = "action_cards";
    public static final String SEARCH_AGENDAS = "agendas";
    public static final String SEARCH_ATTACHMENTS = "attachments";
    // no /search colors yet, but there is /help sample_colors
    // no /search combat_modifiers yet
    public static final String SEARCH_DECKS = "decks";
    public static final String SEARCH_EVENTS = "events";
    public static final String SEARCH_EXPLORES = "explores";
    public static final String SEARCH_FACTIONS = "factions";
    public static final String SEARCH_FACTION_COMPONENTS = "faction_components";
    // no /search franken_errata yet
    // no /search generic_cards yet
    public static final String SEARCH_LEADERS = "leaders";
    public static final String SEARCH_MONUMENTS = "monuments";
    public static final String SEARCH_GENOMES = "genomes";
    public static final String SEARCH_PARADIGMS = "paradigms";
    // no /search map_templates yet
    public static final String SEARCH_PROMISSORY_NOTES = "promissory_notes";
    public static final String SEARCH_PUBLIC_OBJECTIVES = "public_objectives";
    public static final String SEARCH_RELICS = "relics";
    public static final String SEARCH_SECRET_OBJECTIVES = "secret_objectives";
    public static final String SEARCH_SOURCES = "sources";
    // no /search strategy_card_sets yet
    public static final String SEARCH_STRATEGY_CARDS = "strategy_cards";
    public static final String SEARCH_TECHS = "techs";
    public static final String SEARCH_TOKENS = "tokens";
    public static final String SEARCH_UNITS = "units";
    /* From \resources\ */
    public static final String SEARCH_EMOJIS = "emojis";
    public static final String SEARCH_TILES = "tiles";
    public static final String SEARCH_PLANETS = "planets";
    /* From others */
    public static final String SEARCH_COMMANDS = "commands";
    public static final String SEARCH_GAMES = "games";
    public static final String SEARCH_MY_GAMES = "my_games";
    public static final String STATISTICS_FACTION_GAMES = "faction_games";
    public static final String STATISTICS_POLITICS_POSITION = "politics_position";
    public static final String SEARCH_FOR_GAME = "for_game";
    public static final String SEARCH_MY_TITLES = "my_titles";
    public static final String SEARCH_WINNING_PATH = "winning_path_games";
    public static final String LIST_WINNING_PATHS = "winning_path_counts";

    public static final String FIX_THE_FRANKENS = "fix_the_frankens";
    public static final String RELOAD_GAME = "reload_game";
    public static final String CREATE_GAME = "create";
    public static final String DELETE_GAME = "delete_game";
    public static final String POSITION = "position";
    public static final String TILE_NAME_2 = "tile_name_2";
    public static final String TILE_NAME_3 = "tile_name_3";
    public static final String TILE_NAME_4 = "tile_name_4";
    public static final String TILE_NAME_5 = "tile_name_5";
    public static final String TILE_NAME_TO = "tile_name_to";
    public static final String EXTRA_RINGS = "extra_rings";

    public static final String HELP = "help";
    public static final String HELP_DOCUMENTATION = "documentation";
    public static final String SETUP_TEMPLATES = "setup_templates";

    public static final String PRESET = "preset";
    public static final String MAP_TEMPLATE = "map_template";
    public static final String SLICE_1 = "slice_1";
    public static final String SLICE_2 = "slice_2";
    public static final String SLICE_3 = "slice_3";
    public static final String SLICE_4 = "slice_4";
    public static final String SLICE_5 = "slice_5";
    public static final String SLICE_6 = "slice_6";
    public static final String SLICE_7 = "slice_7";
    public static final String SLICE_8 = "slice_8";

    public static final String UNIT = "unit";
    public static final String UNIT_CAP = "unit_cap";
    public static final String EVERYONE = "everyone";
    public static final String TOKEN = "token";
    public static final String UNIT_NAMES = "unit_names";
    public static final String UNIT_NAME = "unit_name";
    public static final String CHANGE_TO_BASE_GAME = "change_to_base_game";
    public static final String START_PHASE = "start_phase";
    public static final String SPECIFIC_PHASE = "specific_phase";
    public static final String REMOVE_CODEX_AC = "remove_codex_ac";
    public static final String PRIORITIZE_DAMAGED = "prioritize_damaged";
    public static final String UNIT_NAMES_TO = "unit_names_to";
    public static final String UNIT_NAMES_FROM = "unit_names_from";
    public static final String UNIT_NAMES_FROM_2 = "unit_names_from_2";
    public static final String UNIT_NAMES_FROM_3 = "unit_names_from_3";
    public static final String UNIT_NAMES_FROM_4 = "unit_names_from_4";
    public static final String TILE_NAME_FROM = "tile_name_from";
    public static final String TILE_NAME_FROM_2 = "tile_name_from_2";
    public static final String TILE_NAME_FROM_3 = "tile_name_from_3";
    public static final String TILE_NAME_FROM_4 = "tile_name_from_4";
    public static final String COLOR = "color";
    public static final String HUE = "hue";
    public static final String DECAL_HUE = "decal_category";
    public static final String SEARCH_WARRANT = "search_warrant";
    public static final String ADD_CUSTOM_ADJACENT_TILES = "add_custom_adjacent_tiles";
    public static final String ADD_FOG_TILE = "add_fog_tile";
    public static final String ADD_VISION_TOKEN = "add_vision_token";
    public static final String REMOVE_VISION_TOKEN = "remove_vision_token";
    public static final String TOKEN_FOWVISION_PNG = "token_fowvision.png";
    public static final String ADD_ADJACENCY_OVERRIDE = "add_adjacency_override";
    public static final String REMOVE_ADJACENCY_OVERRIDE = "remove_adjacency_override";
    public static final String REMOVE_ALL_ADJACENCY_OVERRIDES = "remove_all_adjacency_overrides";
    public static final String ADD_ADJACENCY_OVERRIDE_LIST = "add_adjacency_override_list";
    public static final String ADJACENCY_OVERRIDES_LIST = "adjacency_list";
    public static final String REMOVE_FOG_TILE = "remove_fog_tile";
    public static final String REMOVE_CUSTOM_ADJACENT_TILES = "remove_custom_adjacent_tiles";
    public static final String REMOVE_ALL_CUSTOM_ADJACENT_TILES = "remove_all_custom_adjacent_tiles";
    public static final String ADD_TILE = "add_tile";
    public static final String ROTATE_HYPERLANE = "rotate_hyperlane";
    public static final String ROTATION = "rotation";
    public static final String ADD_TILE_RANDOM = "add_tile_random";
    public static final String RANDOM_TYPE = "random_type";
    public static final String INCLUDE_ERONOUS_TILES = "eronous_tiles";
    public static final String INCLUDE_ECHOES_OF_YGGDRASIL_TILES = "echoes_of_yggdrasil_tiles";
    public static final String DRAW_ONLY = "draw_only";
    public static final String ADD_TILE_LIST_RANDOM = "add_tile_list_random";
    public static final String IMPORT_MAP_JSON = "import_json";
    public static final String EXPORT_MAP_JSON = "export_json";
    public static final String IMPORT_DECK_CONFIG = "import_deck_config";
    public static final String INTERACTIVE_BUILDER = "interactive_builder";
    public static final String ADD_CC = "add_cc";
    public static final String ADD_CC_FROM_TACTICS = "add_cc_from_tactics";
    public static final String CC = "cc";
    public static final String CC_USE = "cc_use";
    public static final String ADD_CONTROL = "add_control";
    public static final String ADD_TOKEN = "add_token";
    public static final String REMOVE_TOKEN = "remove_token";
    public static final String REMOVE_CC = "remove_cc";
    public static final String REMOVE_CONTROL = "remove_control";
    public static final String REMOVE_ALL_CC = "remove_all_cc";
    public static final String REMOVE_TILE = "remove_tile";
    public static final String ADD_TILE_LIST = "add_tile_list";
    public static final String ADD_FRONTIER_TOKENS = "add_frontier_tokens";
    public static final String ADD_UNITS = "add_units";
    public static final String LAND_UNITS = "land_units";
    public static final String ADD_UNIT_DAMAGE = "add_sustain_damage";
    public static final String MOVE_UNITS = "move_units";
    public static final String NO_MAPGEN = "no_mapgen";
    public static final String REMOVE_UNITS = "remove_units";
    public static final String REMOVE_UNIT_DAMAGE = "remove_sustain_damage";
    public static final String REMOVE_ALL_UNITS = "remove_all_units";
    public static final String REMOVE_ALL_UNIT_DAMAGE = "remove_all_sustain_damage";
    public static final String SPACE = "space";
    public static final String COMMAND = "command_";
    public static final String SWEEP = "sweep_";
    public static final String CONTROL = "control_";
    public static final String GF = "gf";
    public static final String FF = "ff";
    public static final String BULK_GF = "_tkn_gf.png";
    public static final String BULK_FF = "_tkn_ff.png";
    public static final String COLOR_GF = "_gf.png";
    public static final String COLOR_FF = "_ff.png";

    public static final String UNIT_DD = "_dd.png";
    public static final String UNIT_DD_EYE = "_dd_eyes.png";
    public static final int EYE_CHANCE = 1000;

    public static final String SETUP6 = "setup6";
    public static final String SETUP8 = "setup8";
    public static final String MALLICE = "mallicelocked";
    public static final String MR = "mr";
    public static final List<String> MECATOLS = List.of(MR, "nn", "ll", "rexatolmec", "ordinianc4", "mrte", "mc");
    public static final List<String> MECATOL_SYSTEMS = List.of("18", "fin1", "fin2", "rexmec", "112", "8100");

    public static final int SPACE_RADIUS = 115;
    public static final int RADIUS = 45;
    public static final Point SPACE_CENTER_POSITION = new Point(172, 150);
    public static final Point TOKEN_PLANET_POSITION = new Point(244, 100); // 55, 5
    public static final Point MIRAGE_TRIPLE_POSITION = new Point(110, 245);
    public static final String SLEEPER = "sleeper";
    public static final String DMZ = "dmz";
    public static final String DMZ_LARGE = "dmz_large";
    public static final String WORLD_DESTROYED = "worlddestroyed";
    public static final String GLEDGE_CORE = "gledgecore";

    // Token planets: planets which are tokens placed on the tile
    public static final String MIRAGE = "mirage";
    private static final String OASIS = "oasis";
    private static final String CRADLE = "cradle";
    private static final String ILLUSION = "illusion";
    private static final String PHANTASM = "phantasm";
    private static final String CINERON = "cineron";
    private static final String SKARNATH = "skarnath";
    private static final String LETHARA = "lethara";
    private static final String GYRAXIS = "gyraxis";
    private static final String LOST_STATION = "loststation";
    private static final String ILLUSTRION = "illustrion";
    private static final String CHARON_TOKEN = "charontoken";
    private static final String LIBERTALIA = "libertalia";
    private static final String APOLLO = "apollo";
    private static final String MINERVA = "minerva";
    private static final String TERMINUS = "terminus";
    public static final List<String> TOKEN_PLANETS = List.of(
            MIRAGE,
            OASIS,
            CRADLE,
            ILLUSION,
            PHANTASM,
            CINERON,
            SKARNATH,
            LETHARA,
            GYRAXIS,
            LOST_STATION,
            ILLUSTRION,
            CHARON_TOKEN,
            LIBERTALIA,
            AVERNUS,
            OCEANUS,
            THUNDERSEDGE,
            APOLLO,
            MINERVA,
            TERMINUS,
            BROKENPLANET1,
            BROKENPLANET2,
            BROKENPLANET3,
            BROKENPLANET4,
            BROKENPLANET5,
            BROKENPLANET6);

    public static final String FRONTIER = "frontier";

    public static final String CREATION_DATE_TIME = "creation_date_time";
    public static final String CREATION_DATE = "creation_date";
    public static final String LAST_MODIFIED_DATE = "last_modified_date";
    public static final String ROUND = "round";

    public static final String COMBAT_INFO = "info";
    public static final String COMBAT_ROLL = "combat_roll";
    public static final String COMBAT_MODIFIERS = "mods";
    public static final String COMBAT_EXTRA_ROLLS = "extrarolls";
    public static final String SYSTEM_INFO = "system_info";
    public static final String DIPLO_SYSTEM = "diplo_system";

    public static final String NOVA_SEED = "nova_seed";
    public static final String DESTROY_OTHER_UNITS = "destroy_other_units";
    public static final String REMATCH = "rematch";
    public static final String CLONE_GAME = "clone_game";
    public static final String SLEEPER_TOKEN = "sleeper_token";
    public static final String LIZHO_TRAP = "lizho_trap";
    public static final String LIZHO_TRAP_CARDS = "lizho_trap_cards";
    public static final String LIZHO_TRAP_PLANETS = "lizho_trap_planets";
    public static final String LIZHO_TRAP_ID = "trap_id";
    public static final String LIZHO_REVEAL_TRAP = "lizho_reveal_trap";
    public static final String LIZHO_SWAP_TRAP = "lizho_swap_trap";
    public static final String STELLAR_CONVERTER = "stellar_converter";
    public static final String EXPEDITION_WIN_RATES = "expedition_win_rates";
    public static final String TWILIGHTS_FALL_SPLICE_WIN_RATES = "tf_splice_win_rates";
    public static final String SLICE_TILE_WIN_RATES = "slice_tile_win_rates";
    public static final String MILTY_SLICE_FEATURES = "milty_slice_features";
    public static final String PLANET_WIN_RATES = "planet_win_rates";
    public static final String SUPPORT_WIN_RATES = "support_win_rates";
    public static final String SCORING = "scoring";
    public static final String POK_ONLY = "pok_only";
    public static final String POK_COMPARE = "pok_compare";
    public static final String SEND_DEBT = "send_debt";
    public static final String DEBT_COUNT = "debt_count";
    public static final String REMOVE_DEBT = "remove_debt";
    public static final String DEBT = "debt";
    public static final String DEBT_POOL = "debt_pool";
    public static final String DEBT_DEFAULT_POOL = "Debt Account";
    public static final String VADEN_DEBT_POOL = "Shark Loans";
    public static final String NETRUNNERS_DEBT_POOL = "Hacker Man";
    public static final String ION_TOKEN_FLIP = "ion_storm_flip";
    public static final String TOKEN_SLEEPER_PNG = "token_sleeper.png";
    public static final String LIZHO_TRAP_PNG = "attachment_lizhotrap.png";
    public static final String LIZHO = "lizho";
    public static final String WORLD_DESTROYED_PNG = "token_worlddestroyed.png";
    public static final String THEODISI_WORLD_DESTROYED_PNG = "token_theodisi_worlddestroyed.png";
    public static final String TOKEN_ION_ALPHA_PNG = "token_ionalpha.png";
    public static final String TOKEN_ION_BETA_PNG = "token_ionbeta.png";
    public static final String SWAP_SYSTEMS = "swap_systems";
    public static final String MOVE_ALL_UNITS = "move_all_units";
    public static final String ADJUST_ROUND_NUMBER = "adjust_round_number";

    public static final String MAHACT_CC = "mahact_cc";
    public static final String ADD_CC_TO_FS = "mahact_cc_to_fs";
    public static final String REMOVE_CC_FROM_FS = "mahact_cc_from_fs";
    public static final String SPECIAL = "special";
    public static final String BOUNTIES = "bounties";
    public static final String FOW = "fow";
    public static final String FOW_SYSTEMS = "fow_systems";
    public static final String FOG_FILTER = "fog_filter";
    public static final String FOG_VIEW = "fog_view";
    public static final String FOG_OVERVIEW_BOXES = "fog_overview_boxes";
    public static final String FOG_OVERVIEW_REACH = "fog_overview_reach";
    public static final String FOG_OVERVIEW_CODES = "fog_overview_codes";
    public static final String FOG_GHOST_HEXES = "fog_ghost_hexes";
    public static final String CHECK_CHANNELS = "check_channels";
    public static final String PING_SYSTEM = "system";
    public static final String TARGET_PLANET_PING = "target_planet";
    public static final String TARGET_SYSTEM_PING = "target_system";
    public static final String TARGET_PLAYER_PING = "target_player";
    public static final String FOW_MAP_GROUP = "map";
    public static final String FOW_MAP_SEGMENT = "segment";
    public static final String FOW_MAP_OVERVIEW = "overview";
    public static final String LABEL = "label";
    public static final String MESSAGE = "message";
    public static final String LAST_TIME_GAMES_CHECKED = "last_time_games_checked";
    public static final String AUTO_PING = "auto_ping";
    public static final String FOW_FILTER_DARK_GREY = "Dark grey (default)";
    public static final String FOW_FILTER_FROG = "Frog";
    public static final String FOW_FILTER_SEPIA = "Sepia";
    public static final String FOW_FILTER_WHITE = "White";
    public static final String FOW_FILTER_PINK = "Pink";
    public static final String FOW_FILTER_PURPLE = "Purple";

    // milty draft stuff
    public static final String MILTY = "milty";
    public static final String QUICKSTART = "quickstart";
    public static final String SLICE_COUNT = "slice_count";
    public static final String FACTION_COUNT = "faction_count";
    public static final String BAN_COMMODITIES = "ban_commodities";
    public static final String BAN_FLEET = "ban_fleet";
    public static final String BAN_HS = "ban_hs";
    public static final String BAN_STARTING_TECH = "ban_starting_tech";
    public static final String ANOMALIES_CAN_TOUCH = "anomalies_can_touch";
    public static final String INCLUDE_DS_TILES = "include_ds_tiles";
    public static final String INCLUDE_DS_FACTIONS = "include_ds_factions";
    public static final String INCLUDE_BR_FACTIONS = "include_br_factions";
    public static final String USE_MAP_TEMPLATE = "use_map_template";

    // /custom command
    public static final String CUSTOM = "custom";

    public static final String ADD_AGENDA_TO_GAME = "add_agenda_from_game";
    public static final String ADD_AC_TO_GAME = "add_ac_to_game";
    public static final String ADD_SO_TO_GAME = "add_so_to_game";
    public static final String ADD_PO_TO_GAME = "add_po_to_game";
    public static final String ADD_SC_TO_GAME = "add_sc_to_game";

    public static final String REMOVE_AGENDA_FROM_GAME = "remove_agenda_from_game";
    public static final String REMOVE_AC_FROM_GAME = "remove_ac_from_game";
    public static final String REMOVE_SO_FROM_GAME = "remove_so_from_game";
    public static final String REMOVE_PO_FROM_GAME = "remove_po_from_game";
    public static final String REMOVE_SC_FROM_GAME = "remove_sc_from_game";
    public static final String REMOVE_RELIC_FROM_GAME = "remove_relic_from_game";

    public static final String SET_PO_DECK = "set_po_deck";
    public static final String SET_PO_DECK_STAGE1_LIST = "stage1_ids";
    public static final String SET_PO_DECK_STAGE2_LIST = "stage2_ids";
    public static final String SET_PO_DECK_SHUFFLE = "shuffle";

    public static final String SO_ID = "so_id";
    public static final String AGENDA_ID = "agenda_id";
    public static final String CURRENT_AGENDA_INFO = "current_agenda_info";
    public static final String CURRENT_ACDRAWSTATUS_INFO = "current_acdrawstatus_info";
    public static final String AGENDA_VOTE_INFO = "agenda_vote_info";
    public static final String CHECK_REACTS_INFO = "check_reacts_info";
    public static final String GAME_STATS = "game_stats";
    public static final String PLAYER_STORED_VALUES = "player_stored_values";
    public static final String THALNOS_UNITS = "thalnos_units";
    public static final String DISPLACED_UNITS_SYSTEM = "displaced_units_system";
    public static final String DISPLACED_UNITS_ACTIVATION = "displaced_units_activation";
    public static final String DISPLACED_UNITS_ACTIVATION_NEW = "displaced_units_activation_new";
    public static final String AC_ID = "ac_id";

    public static final String EXPEDITION_TECHSKIP = "expedition_skip";
    public static final String EXPEDITION_TRADEGOODS = "expedition_tgs";
    public static final String EXPEDITION_FIVERES = "expedition_5r";
    public static final String EXPEDITION_FIVEINF = "expedition_5i";
    public static final String EXPEDITION_SECRET = "expedition_so";
    public static final String EXPEDITION_ACTIONCARDS = "expedition_acs";

    public static final String INACTIVE_LEADER = "hero_unplay";
    public static final String ACTIVE_LEADER = "hero_play";
    public static final String UNLOCK_LEADER = "unlock";
    public static final String LOCK_LEADER = "lock";
    public static final String EXHAUST_LEADER = "exhaust";
    public static final String REFRESH_LEADER = "ready";
    public static final String PURGE_LEADER = "purge";
    public static final String LEADER_ADD = "leader_add";
    public static final String LEADER_REMOVE = "leader_remove";
    public static final String LEADER_1 = "leader_1";
    public static final String LEADER_2 = "leader_2";
    public static final String LEADER_3 = "leader_3";
    public static final String LEADER_4 = "leader_4";
    public static final String PURGE_SO = "purge_so";
    public static final String ADD_LEADER = "add";
    public static final String LEADERS = "leaders";
    public static final String SC = "sc";

    public static final String LEADERSHIP_PRIMARY = "leadership_primary";
    public static final String DIPLOMACY_PRIMARY = "diplomacy_primary";
    public static final String POLITICS_PRIMARY = "politics_primary";
    public static final String CONSTRUCTION_PRIMARY = "construction_primary";
    public static final String TRADE_PRIMARY = "trade_primary";
    public static final String WARFARE_PRIMARY = "warfare_primary";
    public static final String TECHNOLOGY_PRIMARY = "technology_primary";
    public static final String IMPERIAL_PRIMARY = "imperial_primary";
    public static final String CUSTOM_PRIMARY = "custom_primary";

    public static final String LEADERSHIP_SECONDARY = "leadership_secondary";
    public static final String DIPLOMACY_SECONDARY = "diplomacy_secondary";
    public static final String POLITICS_SECONDARY = "politics_secondary";
    public static final String CONSTRUCTION_SECONDARY = "construction_secondary";
    public static final String TRADE_SECONDARY = "trade_secondary";
    public static final String WARFARE_SECONDARY = "warfare_secondary";
    public static final String TECHNOLOGY_SECONDARY = "technology_secondary";
    public static final String IMPERIAL_SECONDARY = "imperial_secondary";
    public static final String CUSTOM_SECONDARY = "custom_secondary";

    public static final String GAME = "game";
    public static final String MAP = "map";
    public static final String INFO = "info";
    public static final String GAME_INFO = "game_info";
    public static final String SHUFFLE_EXPLORES = "shuffle_explores";
    public static final String CHANGE_TYPE = "change_type";
    public static final String START_FRANKEN_DRAFT = "start_franken_draft";

    public static final String FORCE_BAG_PASS = "franken_force_bag_pass";
    public static final String FRANKEN_EDIT = "franken_edit";
    public static final String FRANKEN_EDIT_ACTION = "edit_action";
    public static final String FRANKEN_ITEM = "item";

    public static final String SHOW_BAG = "show_bag";
    public static final String PN_RESET = "reset";
    public static final String UNDO = "undo";
    public static final String SET_ORDER = "set_order";
    public static final String PASSED = "passed";
    public static final String SC_PLAYED = "sc_played";
    public static final String SC_FOLLOW = "sc_follow";
    public static final String SC_PLAY = "sc_play";
    public static final String SC_UNPLAY = "sc_unplay";
    public static final String UNPASS = "unpass";
    public static final String SC_PICK = "sc_pick";
    public static final String SC_UNPICK = "sc_unpick";
    public static final String PASS = "pass";
    public static final String TURN_END = "turn_end";
    public static final String TURN_START = "turn_start";
    public static final String SPEAKER = "speaker";
    public static final String TYRANT = "tyrant";
    public static final String ACTIVE_PLAYER = "active_player";
    public static final String ACTIVE_SYSTEM = "active_system";
    public static final String LAST_ACTIVE_PLAYER_PING = "last_active_player_ping";
    public static final String LAST_ACTIVE_PLAYER_CHANGE = "last_active_player_change";

    public static final String TABLE_TALK_CHANNEL = "table_talk_channel";
    public static final String MAIN_GAME_CHANNEL = "main_game_channel";
    public static final String SAVED_CHANNEL = "saved_channel";
    public static final String SAVED_MESSAGE = "saved_message";
    public static final String BOT_MAP_CHANNEL = "bot_map_channel";
    public static final String CHANNEL1 = "channel1";
    public static final String CHANNEL2 = "channel2";
    public static final String CHANNEL3 = "channel3";
    public static final String CHANNEL4 = "channel4";
    public static final String CHANNEL5 = "channel5";
    public static final String CHANNEL6 = "channel6";
    public static final String CHANNEL7 = "channel7";
    public static final String CHANNEL8 = "channel8";
    public static final String ROLE1 = "role1";
    public static final String ROLE2 = "role2";
    public static final String ROLE3 = "role3";
    public static final String ROLE4 = "role4";
    public static final String ROLE5 = "role5";
    public static final String ROLE6 = "role6";
    public static final String ROLE7 = "role7";
    public static final String ROLE8 = "role8";
    public static final String PLAYER1 = "player1";
    public static final String PLAYER2 = "player2";
    public static final String PLAYER3 = "player3";
    public static final String PLAYER4 = "player4";
    public static final String PLAYER5 = "player5";
    public static final String PLAYER6 = "player6";
    public static final String PLAYER7 = "player7";
    public static final String PLAYER8 = "player8";
    public static final String PLAYER = "player";
    public static final String SO_SCORE_FROM_HAND = "so_score_hand_";
    public static final String AC_PLAY_FROM_HAND = "ac_play_from_hand_";
    public static final String AC_PING_PICK = "acPingPick_";
    public static final String AC_PING_PLANET = "acPingPlanet";
    public static final String AC_PING_SYSTEM = "acPingSystem";
    public static final String AC_PING_PLAYER = "acPingPlayer";
    public static final String AC_PING_ROUTE = "acPingRoute_";
    public static final String SLING_RELAY = "sling_relay";
    public static final String PO_SCORING = "po_scoring_";
    public static final String PO_NO_SCORING = "po_no_scoring";
    public static final String SO_NO_SCORING = "so_no_scoring";
    public static final String PLAYER_FACTION = "player_or_faction";
    public static final String FACTION_COLOR = "faction_or_color";
    public static final String EXPEDITION = "expedition";
    public static final String TARGET_FACTION_OR_COLOR = "target_faction_or_color";
    public static final String TARGET_PLAYER = "target_player";
    public static final String TECH_TYPE = "tech_type";
    public static final String STATS = "stats";
    public static final String SEND_TG = "send_tg";
    public static final String SEND_COMMODITIES = "send_commodities";
    public static final String SETUP = "setup";
    public static final String SETUP_BETA = "setup_beta";
    public static final String SETUP_BOT_PLAYER = "setup_bot_player";
    public static final String SETUP_STARTING_FLEET = "setup_starting_fleet";
    public static final String WEIRD_GAME_SETUP = "weird_game_setup";
    public static final String GALACTIC_EVENTS_SETUP = "galactic_events_setup";
    public static final String CUSTOMIZATION = "customization";
    public static final String CHANGE_COLOR = "change_color";
    public static final String SAMPLE_COLORS = "sample_colors";
    public static final String SAMPLE_DECALS = "sample_decals";
    public static final String CORRECT_FACTION = "correct_faction";
    public static final String GAME_CHANNEL_SETUP = "game_channel_setup";
    public static final String PLANETS = "planets";
    public static final String PLANETS_EXHAUSTED = "planets_exhausted";
    public static final String PLANETS_ABILITY_EXHAUSTED = "planets_ability_exhausted";
    public static final String PLANET = "planet";
    public static final String PLANET2 = "planet2";
    public static final String PLANET3 = "planet3";
    public static final String PLANET4 = "planet4";
    public static final String PLANET5 = "planet5";
    public static final String PLANET6 = "planet6";
    public static final String TECH = "tech";
    public static final String SPENT_THINGS = "spent_things";
    public static final String BOMBARD_UNITS = "bombard_units";
    public static final String TRANSACTION_ITEMS = "transaction_items";
    public static final String TEAMMATE_IDS = "teammate_ids";
    public static final String TECH_EXHAUSTED = "tech_exhausted";
    public static final String TECH_PURGED = "tech_purged";
    public static final String TECH2 = "tech2";
    public static final String TECH3 = "tech3";
    public static final String TECH4 = "tech4";
    public static final String UNIT_TECH = "unit_tech";
    public static final String TACTICAL = "tactical_cc";
    public static final String FLEET = "fleet_cc";
    public static final String STRATEGY = "strategy_cc";
    public static final String TG = "trade_goods";
    public static final String ACTUAL_HITS = "actual_hits";
    public static final String EXPECTED_HITS_TIMES_10 = "expected_hits_times_10";
    public static final String TOTAL_EXPENSES = "total_expenses";
    public static final String BONUS_SCORED_SECRETS = "bonus_scored_secrets";
    public static final String TURN_COUNT = "turn_count";
    public static final String COMMODITIES = "commodities";
    public static final String PERSONAL_PING_INTERVAL = "personal_ping_interval";
    public static final String COMMODITIES_TOTAL = "commodities_total";
    public static final String COMMODITIES_BASE = "commodities_base";
    public static final String STASIS_INFANTRY = "stasis_infantry";
    public static final String STASIS_FIGHTERS = "stasis_fighters";
    public static final String MARK_FOLLOWED = "mark_followed";
    public static final String AUTO_SABO_PASS_MEDIAN = "auto_sabo_pass_median";
    public static final String FACTION = "faction";
    public static final String FACTION2 = "faction2";
    public static final String FACTION3 = "faction3";
    public static final String FACTION4 = "faction4";
    public static final String FACTION5 = "faction5";
    public static final String FACTION6 = "faction6";
    public static final String AC = "action_cards";
    public static final String HYDROMORPHIC_CARDS = "hydromorphic_cards";
    public static final String TOME_CARDS = "tome_cards";
    public static final String TOME_CARD_IN_PLAY = "tome_card_in_play";
    public static final String TOME_CARDS_INITIALIZED = "tome_cards_initialized";
    public static final String HYDROMORPHIC_CARD_ID = "hydromorphic_card_id";
    public static final String HYDROMORPHIC_CARD = "hydromorphic_card";
    public static final String ACTION_CARD = "action_card";
    public static final String AC_DECK = "ac_deck";
    public static final String STAGE_1_PUBLIC_DECK = "s1_public_deck";
    public static final String STAGE_2_PUBLIC_DECK = "s2_public_deck";
    public static final String EXPLORATION_DECKS = "exploration_decks";
    public static final String AC_DISCARDED = "action_cards_discarded";
    public static final String AC_STATUS = "action_cards_status";
    public static final String AC_PLAYED = "action_cards_played";
    public static final String AC_PURGED = "action_cards_purged";
    public static final String SO = "secret_objectives";
    public static final String PRODUCED_UNITS = "produced_units";
    public static final String MESSAGEID_FOR_SABOS = "messageid_for_sabos";
    public static final String SECRET_OBJECTIVE = "secret_objective";
    public static final String SO_DECK = "so_deck";
    public static final String SO_SCORED = "secret_objectives_scored";
    public static final String CRF = "cultural_relic_fragment";
    public static final String HRF = "hazardous_relic_fragment";
    public static final String IRF = "industrial_relic_fragment";
    public static final String VRF = "void_relic_fragment";
    public static final String STRATEGY_CARD = "strategy_card";
    public static final String STRATEGY_CARD_SET = "strategy_card_set";
    public static final String CAPTURE = "capture";
    public static final String SC2 = "2nd_choice";
    public static final String SC3 = "3rd_choice";
    public static final String SC4 = "4th_choice";
    public static final String SC5 = "5th_choice";
    public static final String SC6 = "6th_choice";
    public static final String STRAT_PINGS = "strat_pings";
    public static final String DUMMY = "dummy";
    public static final String BOT_PLAYER = "bot_player";
    public static final String NPC = "npc";

    public static final String NUMBER_OF_TURNS = "number_of_turns";
    public static final String TOTAL_TURN_TIME = "total_turn_time";

    public static final String TXT = ".txt";
    public static final String JPG = ".jpg";
    public static final String PNG = ".png";
    public static final String ADMIN = "admin";
    public static final String NAALU_PN = "gift";
    public static final String NAALU = "naalu";

    public static final String LAW = "law";
    public static final String LAW_INFO = "law_info";
    public static final String SENT_AGENDAS = "sent_agenda";
    public static final String DISCARDED_AGENDAS = "discarded_agendas";
    public static final String AGENDAS = "agendas";
    public static final String MANDATES = "mandates";
    public static final String AGENDA_DECK = "agenda_deck";
    public static final String AGENDA = "agenda";
    public static final String SHOW_REMAINING = "show_remaining";
    public static final String RELIC_DRAW_SPECIFIC = "draw_specific";
    public static final String DRAW = "draw";
    public static final String RELIC_DRAW = "draw";
    public static final String ALSO_DRAW_RELIC = "also_draw_relic";
    public static final String RELIC_EXHAUST = "exhaust";
    public static final String RELIC_REFRESH = "ready";
    public static final String RELIC_PURGE = "purge";
    public static final String SHUFFLE_BACK = "shuffle_back";
    public static final String ADD_BACK_INTO_DECK = "add_back_into_deck";
    public static final String ADD_CODEX_RELICS = "add_codex_relics";
    public static final String RELIC_INFO = "info";
    public static final String PUT_TOP = "put_top";
    public static final String PUT_BOTTOM = "put_bottom";
    public static final String PUT_IN_DECK = "put_in_deck";
    public static final String PUT_ON_BOTTOM = "put_on_bottom";
    public static final String SHUFFLE_AGENDAS = "shuffle_deck";
    public static final String RESET_AGENDAS = "reset_deck";
    public static final String RESET_DRAW_STATE_FOR_AGENDAS = "reset_draw_state_for_deck";
    public static final String PUT_DISCARD_BACK_INTO_DECK = "put_discard_back_into_deck";
    public static final String LOOK_AT_TOP = "look_at_top";
    public static final String LOOK_AT_BOTTOM = "look_at_bottom";
    public static final String LOOK = "look";
    public static final String REVEAL = "reveal";
    public static final String REVEAL_FROM_BOTTOM = "reveal_from_bottom";
    public static final String ADD_LAW = "add_law";
    public static final String REMOVE_LAW = "remove_law";
    public static final String SHOW_DISCARDED = "show_discarded";
    public static final String ELECTED = "elected";

    public static final String STATUS = "status";
    public static final String SYSTEM = "system";
    public static final String CLEANUP = "cleanup";
    public static final String PERSONAL_CLEANUP = "personal_cleanup";
    public static final String REVEAL_STAGE1 = "po_reveal_stage1";
    public static final String REVEAL_SPECIFIC_STAGE1 = "reveal_specific_stage1";
    public static final String REVEAL_SPECIFIC_STAGE2 = "reveal_specific_stage2";
    public static final String SETUP_PEAKABLE_OBJECTIVES = "setup_peakable_objectives";
    public static final String NUMBER_OF_OBJECTIVES = "number_of_objectives";
    public static final String NUMBER_OF_STAGE1_OBJECTIVES = "number_of_stage1_objectives";
    public static final String NUMBER_OF_STAGE2_OBJECTIVES = "number_of_stage2_objectives";
    public static final String SWAP_STAGE2 = "swap_stage2";
    public static final String SWAP_STAGE1 = "swap_stage1";
    public static final String LOCATION1 = "location1";
    public static final String STAGE_1_OR_2 = "stage_1_or_2";
    public static final String SHUFFLE_BACK_IN_UNREVEALED_OBJ = "shuffle_back_in_unrevealed_obj";
    public static final String LOCATION2 = "location2";
    public static final String PEEK_AT_STAGE1 = "peek_at_stage1";
    public static final String PEEK_AT_STAGE2 = "peek_at_stage2";

    // Omega Phase bot commands and parameters
    public static final String OMEGA_PHASE_COMMAND = "omegaphase";
    public static final String SETUP_VOTC = "setup_voice_of_the_council";
    public static final String ASSIGN_PLAYER_TO_VOTC = "assign_player_to_votc";
    public static final String ASSIGN_PLAYER_PRIORITY = "assign_player_priority";
    public static final String CLEAR_PRIORITY_TRACK = "clear_priority_track";
    public static final String PRINT_PRIORITY_TRACK = "print_priority_track";
    public static final String PEEK_AT_NEXT_OBJECTIVE = "peek_at_next_objective";
    public static final String PRINT_OMEGA_PHASE_RULES = "print_omega_phase_rules";
    public static final String PRIORITY_POSITION = "priority_position";
    public static final String VOICE_OF_THE_COUNCIL_ID = "voice_of_the_council_omegaphase";
    public static final String RESET_VOICE_OF_THE_COUNCIL = "reset_voice_of_the_council";
    public static final String ELECT_VOICE_OF_THE_COUNCIL = "elect_voice_of_the_council";
    public static final String IMPERIUM_REX_ID = "imperium_rex_omegaphase";
    public static final String RESET_OMEGA_PHASE_OBJECTIVES = "reset_objectives";
    // Omega Phase state keys
    public static final String PRIORITY_TRACK = "priority_track";
    public static final String OMEGA_PHASE_MODE = "omega_phase_mode";

    // Other Priority Track implementations
    public static final String PRIORITY_TRACK_MODE = "priority_track_mode";

    public static final String ADD_CUSTOM = "po_add_custom";
    public static final String MAKE_SO_INTO_PO = "so_into_po";
    public static final String SO_TO_PO = "so_to_po";
    public static final String REMOVE_CUSTOM = "po_remove_custom";
    public static final String DISCARD_SPECIFIC_AGENDA = "discard_specific_agenda";
    public static final String REVEAL_STAGE2 = "po_reveal_stage2";
    public static final String SCORE_OBJECTIVE = "po_score";
    public static final String UNSCORE_OBJECTIVE = "po_unscore";
    public static final String UNREVEAL_OBJECTIVE = "po_unreveal";
    public static final String SHUFFLE_OBJECTIVE_BACK = "po_shuffle_back";
    public static final String PO_ID = "public_id";
    public static final String PO_NAME = "public_name";
    public static final String PO_VP_WORTH = "public_vp_worth";
    public static final String REVEALED_PO = "revealedPublicObjectives";
    public static final String CUSTOM_PO_VP = "customPublicVP";
    public static final String SCORED_PO = "scoredPublicObjectives";
    public static final String CUSTOM_ADJACENT_TILES = "customAdjacentTiles";
    public static final String ADJACENCY_OVERRIDES = "adjacencyOverrides";
    public static final String CUSTOM_HYPERLANE_DATA = "customHyperlaneData";
    public static final String PRIMARY_TILE = "primary_tile";
    public static final String BORDER_TILE = "border_tile";
    public static final String SECONDARY_TILE = "secondary_tile";
    public static final String ADJACENT_TILES = "adjacent_tiles";
    public static final String BORDER_TYPE = "border_anomaly_type";
    public static final String TWO_WAY = "two_way";
    public static final String PO1 = "publicObjectives1";
    public static final String PO2 = "publicObjectives2";
    public static final String PO1PEAKABLE = "publicObjectives1peakable";
    public static final String SAVED_BUTTONS = "saved_buttons";
    public static final String PO2PEAKABLE = "publicObjectives2peakable";
    public static final String PO1PEEKED = "publicObjectives1Peeked";
    public static final String PO2PEEKED = "publicObjectives2Peeked";
    public static final String PRIMARY_TILE_DIRECTION = "primary_tile_direction";
    public static final String INCLUDE_SCORED = "include_scored";
    public static final String SO_LIST_SCORED = "list_scored";

    public static final String TURN_ORDER = "turn_order";
    public static final String AVERAGE_TURN_STATS = "average_turn_stats";
    public static final String VOTE_COUNT = "vote_count";
    public static final String SC_TRADE_GOODS = "sc_trade_goods";
    public static final String SC_COUNT = "sc_count";

    public static final String COUNT = "count";
    public static final String RESULT = "result";
    public static final String SECRET_OBJECTIVE_ID = "secret_objective_id";
    public static final String DRAW_SO = "draw";
    public static final String ONLY_PHASE = "only_phase";
    public static final String DEAL_SO = "deal";
    public static final String DEAL_TO_ALL = "deal_to_all";
    public static final String SHOW_SO = "show";
    public static final String SHOW_ALL = "show_all";
    public static final String SHOW_ALL_TO_ALL = "show_all_to_all";
    public static final String SHOW_TO_ALL = "show_to_all";
    public static final String CARDS_AC = "ac";
    public static final String CARDS_SO = "so";
    public static final String CARDS_PN = "pn";
    public static final String DISCARD_SO = "discard";
    public static final String SCORE_SO = "score";
    public static final String UNSCORE_SO = "unscore";
    public static final String SHORT_PN_DISPLAY = "short_pn_display";
    public static final String LONG_PN_DISPLAY = "long_pn_display";
    public static final String DM_CARD_INFO = "dm_card_info";
    public static final String CUSTODIAN_VP = "token_custodianvp.png";

    public static final String ACTION_CARD_ID = "action_card_id";
    public static final String DRAW_AC = "draw";
    public static final String DRAW_SPECIFIC_AC = "draw_specific_ac";
    public static final String MAKE_AC_COPIES = "make_ac_copies";
    public static final String SHUFFLE_AC_DECK = "shuffle_deck";
    public static final String SHOW_AC = "show";
    public static final String DISCARD_AC = "discard";
    public static final String PURGE_AC = "purge";
    public static final String DISCARD_AC_RANDOM = "discard_random";
    public static final String PLAY_AC = "play";
    public static final String PICK_AC_FROM_DISCARD = "pick_from_discard";
    public static final String PICK_AC_FROM_PURGED = "pick_from_purged";
    public static final String SHUFFLE_AC_BACK_INTO_DECK = "shuffle_back_into_deck";
    public static final String SHUFFLE_AC_FROM_HAND = "shuffle_from_hand";
    public static final String REVEAL_AND_PUT_AC_INTO_DISCARD = "reveal_and_put_into_discard";
    public static final String SEND_AC = "send";
    public static final String SEND_AC_RANDOM = "send_random";
    public static final String SHOW_AC_DISCARD_LIST = "show_discard_list";
    public static final String SHOW_AC_PURGED_LIST = "show_purged_list";
    public static final String SHOW_AC_REMAINING_CARD_COUNT = "show_remaining_card_count";
    public static final String SHOW_GARBOZIA_AC = "show_garbozia";

    public static final String PROMISSORY_NOTE_ID = "promissory_note_id";
    public static final String PROMISSORY_NOTES = "promissory_notes";
    public static final String PROMISSORY_NOTES_OWNED = "promissory_notes_owned";
    public static final String PROMISSORY_NOTES_PLAY_AREA = "promissory_notes_play_area";
    public static final String SHOW_PN = "show";
    public static final String PLAY_PN = "play";
    public static final String SEND_PN = "send";
    public static final String PURGE_PN = "purge";
    public static final String PURGED_PN = "purged_pn";

    public static final String TECH_ADD = "add";
    public static final String TECH_REMOVE = "remove";
    public static final String TECH_PURGE = "purge";
    public static final String TECH_UNPURGE = "unpurge";
    public static final String TECH_EXHAUST = "exhaust";
    public static final String TECH_REFRESH = "ready";

    public static final String PLANET_ADD = "add";
    public static final String PLANET_REMOVE = "remove";
    public static final String PLANET_EXHAUST = "exhaust";
    public static final String PLANET_REFRESH = "ready";
    public static final String PLANET_REFRESH_ALL = "ready_all";
    public static final String PLANET_EXHAUST_ALL = "exhaust_all";
    public static final String PLANET_EXHAUST_ABILITY = "legendary_exhaust_ability";
    public static final String PLANET_REFRESH_ABILITY = "legendary_ready_ability";
    public static final String PLANET_INFO = "info";
    public static final String PLANET_MOVE_TOKEN_PLANET = "move_token_planet";

    public static final String EXPLORE = "explore";
    public static final String CULTURAL = "cultural";
    public static final String INDUSTRIAL = "industrial";
    public static final String HAZARDOUS = "hazardous";
    public static final String EXPLORE_CARD_ID = "explore_card_id";
    public static final String SHUFFLE_BACK_INTO_DECK = "shuffle_back_into_deck";
    public static final String DISCARD_FROM_DECK = "discard_from_deck";
    public static final String SHUFFLE_INTO_DECK_FROM_HAND = "shuffle_into_deck";
    public static final String DRAW_AND_DISCARD = "draw_and_discard";
    public static final String TRAIT = "trait";
    public static final String RESET = "reset";
    public static final String INSTANT = "instant";
    public static final String ATTACH = "attach";
    public static final String FRAGMENT = "fragment";
    public static final String DISCARDED_EXPLORES = "discarded_explores";
    public static final String SEND_FRAGMENT = "send_fragment";
    public static final String USE = "use";
    public static final String PURGE_FRAGMENTS = "purge_fragments";
    public static final String SHOW_PURGED_FRAGMENTS = "show_purged_fragments";
    public static final String FRAGMENTS = "fragments";
    public static final String LIST_FRAGMENTS = "list_fragments";
    public static final String RELIC = "relic";
    public static final String RELIC_ALL = "relic_all";
    public static final String RELIC_DECK = "relic_deck";
    public static final String RELICS = "relics";
    public static final String EXHAUSTED_RELICS = "exhausted_relics";
    public static final String ENIGMATIC_DEVICE = "enigmaticdevice";

    public static final String WARFARE = "warfare";
    public static final String PROPULSION = "propulsion";
    public static final String CYBERNETIC = "cybernetic";
    public static final String BIOTIC = "biotic";
    public static final String WEAPON = "weapon";
    public static final String UNIT_UPGRADE = "unitupgrade";

    public static final String PRIVATE_CHANNEL = "-private";

    public static final String LEADER = "leader";
    public static final String AGENT = "agent";
    public static final String COMMANDER = "commander";
    public static final String HERO = "hero";
    public static final String ENVOY = "envoy";
    private static final List<String> leaderList = new ArrayList<>();

    static {
        leaderList.add(AGENT);
        leaderList.add(COMMANDER);
        leaderList.add(HERO);
        leaderList.add(ENVOY);
    }

    // Twilight's Fall
    public static final String TF_ABILITY = "tf_ability";
    public static final String TF_UNIT_UPGRADE = "tf_unit_upgrade";
    public static final String TF_GENOME = "tf_genome";
    public static final String TF_PARADIGM = "tf_paradigm";
    public static final String TF_EDICT = "tf_edict";

    public static final String HS_TILE_POSITION = "hs_tile_position";

    public static final String ATTACHMENT_TITANSPN_PNG = "attachment_titanspn.png";
    public static final String ATTACHMENT_IIHQ_1 = "attachment_custodiavigilia_1.png";
    public static final String ATTACHMENT_IIHQ_2 = "attachment_custodiavigilia_2.png";
    public static final String TERRAFORM = "terraform";
    public static final String CUSTODIAN_TOKEN = "custodian";
    public static final String CONSULATE_TOKEN = "consulate";
    public static final String CUSTODIAN_TOKEN_PNG = "token_custodian.png";
    public static final String SWAP_SC = "swap_sc";
    public static final String KELERES_HERO_MENTAK = "keleres_hero_mentak";
    public static final String BOTHELPER = "bothelper";
    public static final String SERVERPROMOTE = "server_promote";
    public static final String CREATE_GAME_CHANNELS = "create_game_channels";
    public static final String CREATE_GAME_BUTTON = "create_game_button";
    public static final String CREATE_FOW_GAME_BUTTON = "create_fow_game_button";
    public static final String CREATE_FOW_GAME_CHANNELS = "create_fow_game_channels";
    public static final String IMPORT_TTPG = "import_ttpg";
    public static final String TTPG_FILE_NAME = "ttpg_file_name";
    public static final String GAME_FUN_NAME = "game_fun_name";
    public static final String CATEGORY = "category";
    public static final String SEND_JSON_TO_S3 = "send_games_to_s3";
    public static final String SERVER_LIMIT_STATS = "server_limit_stats";
    public static final String END = "end";
    public static final String GAME_HAS_ENDED = "game_has_ended";
    public static final String ARCHIVE_OLD_THREADS = "archive_old_threads";
    public static final String CREATE_TILE = "create_tile";
    public static final String CREATE_PLANET = "create_planet";
    public static final String RE_EXPORT_TILES = "re_export_tiles";
    public static final String THREAD_COUNT = "thread_count";
    public static final String LIST_OLD_CHANNELS = "list_old_channels";
    public static final String LIST_DEAD_GAMES = "list_dead_games";
    public static final String LIST_SLASH_COMMANDS_USED = "list_slash_commands_used";
    public static final String LIST_TITLES_GIVEN = "list_titles_given";
    public static final String LIST_OLD_THREADS = "list_old_threads";
    public static final String ACTIONS_CHANNEL_SUFFIX = "-actions";
    public static final String CARDS_INFO_THREAD_PREFIX = "Cards Info-";
    public static final String BAG_INFO_THREAD_PREFIX = "Draft Bag-";
    public static final String BOT_CHANNEL_SUFFIX = "-bot-map-updates";
    public static final String PING = "ping";
    public static final String PING_ACTIVE_PLAYER = "active_player";
    public static final String WHISPER = "whisper";
    public static final String MSG = "msg";
    public static final String OVERRIDE_FOW = "override_fow";
    public static final String OVERRIDE_EXPLORE_OWNERSHIP_REQ = "override_explore_ownership_req";
    public static final String ANON = "anon";
    public static final String ANNOUNCE = "announce";
    public static final String ENDED_GAMES = "ended_games";
    public static final String TEXT_SIZE = "text_size";
    public static final String FIX_CHANNEL_PERMISSIONS = "fix_channel_permissions";
    public static final String CATEGORY_CHANNEL_COUNT = "category_channel_count";
    public static final String BEGIN_VIDEO_GEN = "begin_video_gen";
    public static final String INCLUDE_SUBCOMMANDS = "include_subcommands";
    public static final String INCLUDE_OPTIONS = "include_options";
    public static final String CARDS_INFO = "cards_info";
    public static final String FRANKEN = "franken";
    public static final String FRANKEN2 = "franken2";
    public static final String FRANKENDRAZ = "frankendraz";
    public static final String CHECK_PRIVATE_COMMUNICATIONS = "check_private_communications";

    // DRAFTS
    public static final String BAG_DRAFT = "bag_draft";
    public static final String MILTY_DRAFT_MANAGER = "milty_draft_manager";
    public static final String MILTY_DRAFT_SETTINGS = "milty_draft_settings";
    public static final String DRAFT_MANAGER = "draft_manager";
    public static final String DRAFT_SYSTEM_SETTINGS = "draft_system_settings";
    public static final String FRANKEN_DRAFT_SETTINGS = "franken_draft_settings";
    public static final String BASE_GAME_MINI_MILTY_SETTINGS = "base_game_mini_milty_settings";
    public static final String DRAFT = "draft";

    // groups
    public static final String DRAFT_MANAGE = "manage";
    public static final String DRAFT_FACTION = "faction";
    public static final String DRAFT_PUBLIC_SNAKE = "public_snake";
    public static final String DRAFT_SEAT = "seat";
    public static final String DRAFT_SLICE = "slice";
    public static final String DRAFT_SPEAKER_ORDER = "speaker_order";
    public static final String DRAFT_MANTIS_TILE = "mantis_tile";
    public static final String DRAFT_ANDCAT_REF_PACKAGES = "andcat_ref_packages";

    // subcommands
    public static final String DRAFT_MANAGE_DEBUG = "debug";
    public static final String DRAFT_MANAGE_VALIDATE = "validate";
    public static final String DRAFT_MANAGE_START = "start";
    public static final String DRAFT_MANAGE_CAN_END = "can_end";
    public static final String DRAFT_MANAGE_END = "end";
    public static final String DRAFT_MANAGE_POST_DRAFT_WORK = "post_draft_work";
    public static final String DRAFT_MANAGE_CAN_SETUP_PLAYERS = "can_setup_players";
    public static final String DRAFT_MANAGE_SETUP_PLAYERS = "setup_players";
    public static final String DRAFT_MANAGE_ADD_DRAFTABLE = "add_draftable";
    public static final String DRAFT_MANAGE_REMOVE_DRAFTABLE = "remove_draftable";
    public static final String DRAFT_MANAGE_SET_ORCHESTRATOR = "set_orchestrator";
    public static final String DRAFT_MANAGE_ADD_PLAYER = "add_player";
    public static final String DRAFT_MANAGE_REMOVE_PLAYER = "remove_player";
    public static final String DRAFT_MANAGE_LIST_PLAYERS = "list_players";
    public static final String DRAFT_MANAGE_CLEAR_MISSING_PLAYERS = "clear_missing_players";
    public static final String DRAFT_MANAGE_ADD_ALL_GAME_PLAYERS = "add_all_game_players";
    public static final String DRAFT_MANAGE_SWAP_PLAYERS = "swap_players";
    public static final String DRAFT_MANAGE_REPLACE_PLAYER = "replace_player";
    public static final String DRAFT_MANAGE_MAKE_PICK = "make_pick";
    public static final String DRAFT_MANAGE_UNPICK = "unpick";
    public static final String DRAFT_MANAGE_CUSTOM_COMMAND = "custom_draftable_command";
    public static final String DRAFT_MANAGE_CUSTOM_ORCHESTRATOR_COMMAND = "custom_orchestrator_command";
    public static final String DRAFT_MANAGE_SETUP_DRAFT = "setup_draft";
    public static final String DRAFT_MANAGE_SETUP_NUCLEUS = "setup_nucleus";
    public static final String DRAFT_FACTION_ADD = "add";
    public static final String DRAFT_FACTION_REMOVE = "remove";
    public static final String DRAFT_FACTION_SET_KELERES_FLAVOR = "set_keleres_flavor";
    public static final String DRAFT_PUBLIC_SNAKE_SET_ORDER = "set_order";
    public static final String DRAFT_PUBLIC_SNAKE_SET_CURRENT_PLAYER = "set_current_player";
    public static final String DRAFT_PUBLIC_SNAKE_SET_DRAFT_DIRECTION = "set_draft_direction";
    public static final String DRAFT_PUBLIC_SNAKE_SEND_BUTTONS = "send_buttons";
    public static final String DRAFT_SEAT_SET_SEAT_COUNT = "set_seat_count";
    public static final String DRAFT_SEAT_SET_FOR_MAP = "set_for_map";
    public static final String DRAFT_SLICE_MODIFY_SLICE = "modify_slice";
    public static final String DRAFT_SLICE_ADD_SLICE = "add_slice";
    public static final String DRAFT_SLICE_REMOVE_SLICE = "remove_slice";
    public static final String DRAFT_SPEAKER_ORDER_SET_PICK_COUNT = "set_pick_count";
    public static final String DRAFT_MANTIS_TILE_START_BUILDING = "start_building";
    public static final String DRAFT_MANTIS_TILE_CONFIGURE = "configure";
    public static final String DRAFT_MANTIS_TILE_SET_TILES = "set_tiles";
    public static final String DRAFT_ANDCAT_ADD_PACKAGE = "add_package";
    public static final String DRAFT_ANDCAT_REMOVE_PACKAGE = "remove_package";
    public static final String DRAFT_ANDCAT_MODIFY_PACKAGE = "modify_package";
    public static final String DRAFT_ANDCAT_SET_PLAYER_CHOICES = "set_player_choices";
    public static final String DRAFT_ANDCAT_CLEAR_PLAYER_CHOICES = "clear_player_choices";

    // options
    public static final String FORCE_OPTION = "force";
    public static final String ADD_DRAFTABLE_OPTION = "add_draftable_type";
    public static final String SET_ORCHESTRATOR_OPTION = "set_orchestrator_type";
    public static final String SAVE_DATA_OPTION = "save_data";
    public static final String UNKNOWN_DRAFT_USER_ID_OPTION = "unknown_user_id";
    public static final String DRAFTABLE_TYPE_OPTION = "draftable_type";
    public static final String DRAFTABLE_CHOICE_KEY_OPTION = "draftable_choice_key";
    public static final String DRAFT_COMMAND_OPTION = "command_key";
    public static final String DRAFT_FACTION_OPTION = "draft_faction";
    public static final String KELERES_FLAVOR_OPTION = "keleres_flavor";
    public static final String DRAFT_DIRECTION_FORWARD_OPTION = "forward";
    public static final String SEAT_COUNT_OPTION = "num_seats";
    public static final String DRAFT_SLICE_OPTION = "slice_name";
    public static final String DRAFT_TILE_1_OPTION = "tile_1";
    public static final String DRAFT_TILE_2_OPTION = "tile_2";
    public static final String DRAFT_TILE_3_OPTION = "tile_3";
    public static final String DRAFT_TILE_4_OPTION = "tile_4";
    public static final String DRAFT_TILE_5_OPTION = "tile_5";
    public static final String DRAFT_TILE_6_OPTION = "tile_6";
    public static final String DRAFT_TILE_7_OPTION = "tile_7";
    public static final String DRAFT_TILE_8_OPTION = "tile_8";
    public static final String DRAFT_TILE_9_OPTION = "tile_9";
    public static final String DRAFT_NEW_SLICE_OPTION = "new_slice_name";
    public static final String PICK_COUNT_OPTION = "pick_count";
    public static final String PLAYER_PICKS_OPTION = "pick";
    public static final String PACKAGE_KEY_OPTION = "package_key";
    public static final String HOMESYSTEM_FACTION_OPTION = "homesystem_faction";
    public static final String STARTING_FLEET_FACTION_OPTION = "starting_fleet_faction";
    public static final String PRIORITY_NUMBER_FACTION_OPTION = "priority_number_faction";
    public static final String LOCK_CHOICES_OPTION = "lock_choices";

    // ABILITY, TECH, AGENT, COMMANDER, HERO, MECH, FLAGSHIP, COMMODITIES, PN, HOMESYSTEM, STARTINGTECH, STARTINGFLEET,
    // BLUETILE, REDTILE, DRAFTORDER
    public static final String ABILITY_LIMIT = "ability_limit";
    public static final String TECH_LIMIT = "tech_limit";
    public static final String AGENT_LIMIT = "agent_limit";
    public static final String COMMANDER_LIMIT = "commander_limit";
    public static final String HERO_LIMIT = "hero_limit";
    public static final String MECH_LIMIT = "mech_limit";
    public static final String FLAGSHIP_LIMIT = "flagship_limit";
    public static final String COMMODITIES_LIMIT = "commodities_limit";
    public static final String PN_LIMIT = "pn_limit";
    public static final String HOMESYSTEM_LIMIT = "homesystem_limit";
    public static final String STARTINGTECH_LIMIT = "startingtech_limit";
    public static final String STARTINGFLEET_LIMIT = "startingfleet_limit";
    public static final String BLUETILE_LIMIT = "bluetile_limit";
    public static final String REDTILE_LIMIT = "redtile_limit";
    public static final String BREAKTHROUGH_LIMIT = "breakthrough_limit";
    public static final String FIRSTPICK_LIMIT = "firstpick_limit";
    public static final String LATERPICK_LIMIT = "laterpick_limit";

    public static final String ABILITY = "ability";
    public static final String ABILITY_EXHAUST = "exhaust_ability";
    public static final String ABILITY_READY = "ready_ability";
    public static final String BAN = "ban";
    public static final String DRAFT_LIMITS = "draft_limits";
    public static final String BAN_ABILITY = "ban_ability";
    public static final String BAN_FACTION = "ban_faction";
    public static final String FRANKEN_BUILD_MAP = "build_map";
    public static final String ABILITY_1 = "ability_1";
    public static final String ABILITY_2 = "ability_2";
    public static final String ABILITY_3 = "ability_3";
    public static final String ABILITY_4 = "ability_4";
    public static final String ABILITY_5 = "ability_5";
    public static final String ABILITIES = "abilities";
    public static final String EXHAUSTED_ABILITIES = "exhausted_abilities";
    public static final String ABILITY_INFO = "ability_info";
    public static final String ABILITY_ADD = "ability_add";
    public static final String ABILITY_REMOVE = "ability_remove";
    public static final String RELIC_LOOK_AT_TOP = "look_at_top";
    public static final String CARDS_INFO_THREAD_CHANNEL_ID = "cards_info_thread_channel_id";
    public static final String DRAFT_BAG_INFO_THREAD_CHANNEL_ID = "draft_bag_info_thread_channel_id";
    public static final String LATEST_COMMAND = "latest_command";
    public static final String BORDER_ANOMALIES = "border_anomalies";
    public static final String LATEST_OUTCOME_VOTED_FOR = "latest_outcome_voted_for";
    public static final String LATEST_AFTER_MSG = "latest_after_msg";
    public static final String LATEST_WHEN_MSG = "latest_when_msg";
    public static final String LATEST_TRANSACTION_MSG = "latest_transaction_msg";
    public static final String PHASE_OF_GAME = "phase_of_game";
    public static final String ALL_SLASH_COMMANDS = "all_slash_commands";
    public static final String PLAYERS_WHO_HIT_PERSISTENT_NO_AFTER = "players_who_hit_persistent_no_after";
    public static final String PLAYERS_WHO_HIT_PERSISTENT_NO_WHEN = "players_who_hit_persistent_no_when";
    public static final String HACK_ELECTION_STATUS = "hack_election_status";
    public static final String CC_N_PLASTIC_LIMIT = "cc_n_plastic_limit";
    public static final String DRAFT_MODE = "draft_mode";
    public static final String BAN_LIST = "ban_list";
    public static final String BOT_ALL_REACTS = "bot_all_reacts";
    public static final String BOT_FACTION_REACTS = "bot_faction_reacts";
    public static final String BOT_COLOR_REACTS = "bot_color_reacts";
    public static final String BOT_STRAT_REACTS = "bot_strat_reacts";
    public static final String HAS_HAD_A_STATUS_PHASE = "has_had_a_status_phase";
    public static final String BOT_SHUSHING = "bot_shushing";
    public static final String RELIC_SEND = "send";
    public static final String FOLLOWED_SC = "followed_sc";

    // Installation constants

    public static final String STATS_USERNAME = "userName";
    public static final String STATS_FACTION = "faction";
    public static final String STATS_COLOR = "color";
    public static final String STATS_VP = "vp";
    public static final String STATS_CC = "cc";
    public static final String STATS_SPEAKER = "speaker";
    public static final String STATS_SC = "sc";
    public static final String STATS_PASSED = "passed";
    public static final String STATS_SO = "so";
    public static final String SC3_ASSIGN_SPEAKER_BUTTON_ID_PREFIX = "sc_3_assign_speaker_to_";

    public static final String VERBOSITY = "verbosity";
    public static final String VERBOSITY_VERBOSE = "verbose";
    private static final String VERBOSITY_AVERAGE = "average";
    private static final String VERBOSITY_MINIMAL = "minimal";
    public static final List<String> VERBOSITY_OPTIONS =
            List.of(VERBOSITY_VERBOSE, VERBOSITY_AVERAGE, VERBOSITY_MINIMAL);

    public static final List<String> CALL_OF_THE_HAUNTED_LEADERS = List.of(
            "revenantstonebornagent",
            "revenantoblivioncommander",
            "revenantkairnhero",
            "revenantardentiaagent",
            "revenantxytheriscommander",
            "revenantthroneshero",
            "revenantscrapyardagent",
            "revenantponthouscommander",
            "revenantmyrrhero",
            "revenantarcanumagent",
            "revenantvanguardcommander",
            "revenantkryxoshero",
            "revenantverydithagent",
            "revenantveylorcommander",
            "revenantthurvialihero",
            "revenantxytherisagent",
            "revenantmyrrcommander");

    public static final String BETA_TEST_MODE = "beta_test_mode";
    public static final String CC_LIMIT = "cc_limit";
    public static final String AGE_OF_EXPLORATION_MODE = "age_of_exploration_mode";
    public static final String FACILITIES_MODE = "facilities_mode";
    public static final String MINOR_FACTIONS_MODE = "minor_factions_mode";
    public static final String HIDDEN_AGENDA_MODE = "hidden_agenda_mode";
    public static final String AGE_OF_COMMERCE_MODE = "age_of_commerce_mode";
    public static final String ARTIFICIAL_GODS_MODE = "artificial_gods_mode";
    public static final String TOTAL_WAR_MODE = "total_war_mode";
    public static final String DANGEROUS_WILDS_MODE = "dangerous_wilds_mode";
    public static final String CIVILIZED_SOCIETY_MODE = "civilized_society_mode";
    public static final String AGE_OF_FIGHTERS_MODE = "age_of_fighters_mode";
    public static final String MERCENARIES_FOR_HIRE_MODE = "mercenaries_for_hire_mode";
    public static final String ADVENT_OF_THE_WARSUN_MODE = "advent_of_the_warsun_mode";
    public static final String ZEALOUS_ORTHODOXY_MODE = "zealous_orthodoxy_mode";
    public static final String CULTURAL_EXCHANGE_PROGRAM_MODE = "cultural_exchange_program_mode";
    public static final String CONVENTIONS_OF_WAR_ABANDONED_MODE = "conventions_of_war_abandoned_mode";
    public static final String RAPID_MOBILIZATION_MODE = "rapid_mobilization_mode";
    public static final String MONUMENTS_TO_THE_AGES_MODE = "monuments_to_the_ages_mode";
    public static final String MONUMENTS_MODE = "monuments_mode";
    public static final String COSMIC_PHENOMENAE_MODE = "cosmic_phenomenae_mode";
    public static final String COSMIC_CONVERGENCE_MODE = "cosmic_convergence_mode";
    public static final String MUAAT_MANIA_MODE = "muaat_mania_mode";
    public static final String WEIRD_WORMHOLES_MODE = "weird_wormholes_mode";
    public static final String NO_FRACTURE = "no_fracture";
    public static final String CALL_OF_THE_VOID_MODE = "call_of_the_void_mode";
    public static final String WILD_WILD_GALAXY_MODE = "wild_wild_galaxy_mode";
    public static final String FEAST_OR_FAMINE_MODE = "feast_or_famine_mode";
    public static final String SECRETS_ONLY_MODE = "secrets_only_mode";
    public static final String TACTICAL_FOG_MODE = "tactical_fog_mode";
    public static final String STELLAR_ATOMICS_MODE = "stellar_atomics_mode";
    public static final String PLAYERS_CHOICE_MODE = "players_choice_mode";
    public static final String NO_SWAP_MODE = "no_swap_mode";
    public static final String VEILED_HEART_MODE = "veiled_heart_mode";
    public static final String LORE_MODE = "lore_mode";
    public static final String LIMITED_WHISPERS_MODE = "limited_whispers_mode";
    public static final String WHISPERS_ENABLED = "whispers_enabled";
    public static final String WHISPERS_DISABLED = "whispers_disabled";
    public static final String ORDINIAN_C1_MODE = "ordinian_c1_mode";
    public static final String LIBERATION_C4_MODE = "liberation_c4_mode";
    public static final String ERWANS_GAMBIT_MODE = "erwans_gambit_mode";
    public static final String FAKE_COMMANDERS = "fake_commanders";
    public static final String UPDATE_THREAD_ARCHIVE_TIME = "update_thread_archive_time";
    public static final String THREAD_SEARCH_STRING = "thread_search_string";
    public static final String AUTO_ARCHIVE_DURATION = "auto_archive_duration";
    public static final String ALL_INFO = "all_info";

    public static final String BUTTON = "button";
    public static final String BUTTON_TEXT = "button_text";
    public static final String GENERIC_BUTTON_ID_PREFIX = "generic_button_id_";
    public static final String TIGL_GAME = "is_tigl_game";
    public static final String NORMAL_GAME = "normal_game";
    public static final String INCLUDE_ALIASES = "include_aliases";
    public static final String SEARCH = "search";
    public static final String FIND = "find";
    public static final String SEARCH_TYPE = "type";
    public static final String BENTOR_HAS_FOUND_CFRAG = "has_found_cfrag";
    public static final String BENTOR_HAS_FOUND_HFRAG = "has_found_hfrag";
    public static final String BENTOR_HAS_FOUND_IFRAG = "has_found_ifrag";
    public static final String BENTOR_HAS_FOUND_UFRAG = "has_found_ufrag";
    public static final String LANEFIR_ATS_COUNT = "ats_count";
    public static final String SET_PLANET_COMMS = "set_planet_comms";
    public static final String PILLAGE_COUNT = "pillage_count";
    public static final String SARWEEN_COUNT = "sarween_count";
    public static final String GHOST_COMMANDER_COUNT = "ghost_commander_count";
    public static final String MAGEN_INFANTRY_COUNT = "magen_infantry_count";
    public static final String DACXIVE_COUNT = "dacxive_count";
    public static final String YIN_SPINNER_COUNT = "yin_spinner_count";
    public static final String PATH_TOKEN_COUNT = "path_token_count";
    public static final String HONOR_COUNT = "honor_count";
    public static final String DISHONOR_COUNT = "dishonor_count";
    public static final String STEELBALANCE_COUNT = "steelbalance_count";
    public static final String STARBALANCE_COUNT = "starbalance_count";
    public static final String HARVEST_COUNT = "harvest_count";
    public static final String GLEDGE_CORE_PNG = "token_ds_gledgecore.png";
    public static final String DS_COMMAND = "ds";
    public static final String TF_COMMAND = "tf";
    public static final String NAALU_COMMANDER = "naalu_commander";
    public static final String MOVE_CREUSS_WORMHOLE = "move_creuss_wormhole";
    public static final String MOVE_COATL = "move_coatl";
    public static final String GARDEN_WORLDS = "garden_worlds";
    public static final String GARDEN_WORLDS_PNG = "attachment_garden_worlds.png";
    public static final String CREUSS_TOKEN_NAME = "creuss_token_name";
    public static final String IS_MY_TURN = "is_my_turn";
    public static final String SET_DECK = "set_deck";
    public static final String DECK_NAME = "deck_name";
    public static final String PN_REMOVE = "pn_remove";
    public static final String PN_ADD = "pn_add";
    public static final String FLIP_GRACE = "flip_grace";
    public static final String DRAW_RANDOM_ABILITY = "draw_random_ability";
    public static final String RADICAL_ADVANCEMENT = "radical_advancement";
    public static final String DO_EDICT_PHASE = "edict_phase";
    public static final String SPLICE_TYPE = "splice_type";
    public static final String REVERSE_SPLICE = "reverse_splice";
    public static final String START_NEW_SPLICE = "start_new_splice";
    public static final String ADD_TO_SPLICE = "add_to_splice";
    public static final String GALVANIZE = "galvanize";
    public static final String SKULLS = "skulls";
    public static final String FIX_COLORS = "fix_colors";
    public static final String GUILD_AGENTS = "guild_agents";
    public static final String DRAW_RANDOM_UNIT = "draw_random_unit";
    public static final String DRAW_RANDOM_GENOME = "draw_random_genome";
    public static final String DRAW_RANDOM_BLUE_TILE = "draw_random_blue_tile";
    public static final String SET_POLICY = "set_policy";
    public static final String SET_PEOPLE = "set_people";
    public static final String SET_ENVIRONMENT = "set_environment";
    public static final String SET_ECONOMY = "set_economy";
    public static final String SIGIL = "token_ds_sigil.png";
    public static final String IMAGE_GEN_COUNT = "image_gen_count";
    public static final String RUN_DATA_MIGRATIONS = "run_data_migrations";
    public static final String ENDED_DATE = "ended_date";
    public static final String REPLACEMENT_MADE = "replacement_made";
    public static final String GLOBAL_AVERAGE_TURN_TIME = "global_average_turn_time";
    public static final String DICE_LUCK = "dice_luck";
    public static final String HITS_PER_TURN = "hits_per_turn";
    public static final String LIFETIME_RECORD = "lifetime_record";
    public static final String FACTION_RECORD_OF_TECH = "faction_record_of_tech";
    public static final String FACTION_RECORD_OF_SCPICK = "faction_record_of_scpick";
    public static final String FACTION_TOP_COLORS = "faction_top_colors";
    public static final String FOW_ENDED_STATS = "ended_stats";
    public static final String ACTION_CARD_STATS = "action_card_stats";
    public static final String SPENDS = "spends";
    public static final String TOP_LIMIT = "top_limit";
    public static final String MINIMUM_NUMBER_OF_TURNS = "minimum_number_of_turns";
    public static final String MINIMUM_NUMBER_OF_EXPECTED_HITS = "minimum_number_of_expected_hits";
    public static final String UNITS_OWNED = "units_owned";
    public static final String UNIT_ID = "unit_id";
    public static final String UNIT_ID_1 = "unit_id_1";
    public static final String UNIT_ID_2 = "unit_id_2";
    public static final String UNIT_ID_3 = "unit_id_3";
    public static final String UNIT_ID_4 = "unit_id_4";
    public static final String UNIT_ID_5 = "unit_id_5";
    public static final String UNIT_REMOVE = "unit_remove";
    public static final String UNIT_ADD = "unit_add";
    public static final String BREAKTHROUGH_ADD = "breakthrough_add";
    public static final String BREAKTHROUGH_REMOVE = "breakthrough_remove";
    public static final String UNIT_INFO = "unit_info";
    public static final String CLEAR_DEBT = "clear_debt";
    public static final String CHANGE_DEBT_ICON = "change_debt_icon";
    public static final String MECH_ID = "mech";
    public static final String FLAGSHIP_ID = "flagship";
    public static final String OBSERVER = "observer";
    public static final String AMOUNT = "amount";
    public static final String REMOVE_TITLE = "remove_title";
    public static final String EDIT_TRACK_RECORD = "edit_track_record";
    public static final String PLAYER_GAMES = "player_games";
    public static final String IGNORE_ABORTED = "ignore_abandoned";
    public static final String EPHEMERAL = "ephemeral";
    public static final String SET_GAME_LIMIT = "set_game_limit";
    public static final String SET_STATS_TRACKED_USER = "set_stats_tracked_user";
    public static final String TITLE = "title";
    public static final String ADD_REMOVE = "add_remove";

    public static final String COMBAT = "combat";

    public static final String MOD_OPPONENT_TEKKLAR_PLAYER_OWNER = "opponent_tekklar_player_owner";
    public static final String MOD_OPPONENT_STOLEN_TECH = "opponent_stolen_faction_tech";
    public static final String MOD_OPPONENT_FRAG = "opponent_frag";
    public static final String MOD_PLANET_MR_LEGEND_HOME = "planet_mr_legendary_home";
    public static final String MOD_OPPONENT_PO_EXCLUSIVE_SCORED = "po_opponent_exclusively_scored";
    public static final String MOD_DESTROYERS = "destroyers";
    public static final String MOD_OPPONENT_UNIT_TECH = "opponent_unit_tech";
    public static final String MOD_OPPONENT_FACTION_TECH = "opponent_faction_tech";
    public static final String MOD_HAS_FRAGILE = "has_ability_fragile";
    public static final String MOD_OPPONENT_NO_CC_FLEET = "opponent_no_cc_fleet";
    public static final String MOD_UNITS_TWO_MATCHING_NOT_FF = "units_two_matching_not_ff";
    public static final String MOD_ADJACENT_MECH = "adjacent_mech";
    public static final String MOD_OPPONENT_NON_FIGHTER_SHIP = "opponent_non_fighter_ship";
    public static final String MOD_OPPONENT_SHIP = "opponent_ship";
    public static final String MOD_VERYDITH_FLAGSHIP = "opponent_cc_in_system";

    public static final String MIGRATION_NAME = "migration_name";
    public static final String RUN_MANUAL_DATA_MIGRATION = "run_manual_data_migration";
    public static final String CRON_NAME = "cron_name";
    public static final String RUN_CRON = "run_cron";
    public static final String MMR_HISTORY = "mmr_history";
    public static final String GAME_MMR = "game_mmr";
    public static final String UPLOAD_RECENT_GAME_STATS = "upload_recent_game_stats";

    public static final String HELIOS_ATTACHMENT_1 = "attachment_helios1.png";
    public static final String HELIOS_ATTACHMENT_2 = "attachment_helios2.png";
    public static final String PLOT_CARDS = "plot_cards";
    public static final String PLOT_FACTIONS = "plot_factions";

    public static final String BREAKTHROUGH_CMD = "breakthrough";
    public static final String BREAKTHROUGH_LOCK = "lock";
    public static final String BREAKTHROUGH_UNLOCK = "unlock";
    public static final String BREAKTHROUGH_EXHAUST = "exhaust";
    public static final String BREAKTHROUGH_READY = "ready";
    public static final String BREAKTHROUGH_SET_TG = "set_tg";
    public static final String BREAKTHROUGH_ACTIVATE = "activate";
    public static final String BREAKTHROUGH = "breakthrough";
    public static final String BREAKTHROUGH_EXH = "breakthrough_exh";
    public static final String BREAKTHROUGH_UNL = "breakthrough_unl";
    public static final String BREAKTHROUGH_ACTV = "breakthrough_actv";
    public static final String BREAKTHROUGH_TGS = "breakthrough_tgs";

    public static final String BREAKTHROUGHS = "breakthroughs";
    public static final String BREAKTHROUGH_EXH_MAP = "breakthrough_exh_map";
    public static final String BREAKTHROUGH_UNL_MAP = "breakthrough_unl_map";
    public static final String BREAKTHROUGH_ACTV_MAP = "breakthrough_actv_map";
    public static final String BREAKTHROUGH_TGS_MAP = "breakthrough_tgs_map";

    public static final String AC_DECK_ID = "ac_deck_id";
    public static final String SO_DECK_ID = "so_deck_id";
    public static final String STAGE_1_PUBLIC_DECK_ID = "stage_1_public_deck_id";
    public static final String STAGE_2_PUBLIC_DECK_ID = "stage_2_public_deck_id";
    public static final String RELIC_DECK_ID = "relic_deck_id";
    public static final String AGENDA_DECK_ID = "agenda_deck_id";
    public static final String EXPLORATION_DECK_ID = "exploration_deck_id";
    public static final String STATS_ANCHOR_LOCATION = "stats_anchor_location";
    public static final String STATS_TRACKED_USER_ID = "stats_tracked_user_id";
    public static final String STATS_TRACKED_USER_NAME = "stats_tracked_user_name";
    public static final String SET_STATS_ANCHOR = "set_stats_anchor";
    public static final String IGNORE_ENDED_GAMES = "ignore_ended_games";
    public static final String MEDIAN_TURN_TIME = "median_turn_time";
    public static final String SHOW_MEDIAN = "show_median";
    public static final String SHOW_AVERAGE_TURN_TIME = "show_average_turn_time";
    public static final String SHOW_SECONDARIES = "show_secondaries";

    public static final String OLRADIN_MECH_RES_PNG = "attachment_olradin_mech_res.png";
    public static final String OLRADIN_MECH_INF_PNG = "attachment_olradin_mech_inf.png";
    public static final String ULTIMATE_AUTHORITY_INF_PNG = "attachment_ultimate_authority_inf.png";
    public static final String VOX_SENTINELS_PNG = "attachment_vox_sentinels.png";
    public static final String VERYDITH_ATTACHMENT_PNG = "attachment_verydithposresinf.png";
    public static final String EXAMPLES_ONLY = "examples_only";
    public static final String HOW_TO_MOVE_UNITS = "how_to_move_units";
    public static final String IS_ASTEROID_FIELD = "is_asteroid_field";
    public static final String IS_SUPERNOVA = "is_supernova";
    public static final String IS_NEBULA = "is_nebula";
    public static final String IS_GRAVITY_RIFT = "is_gravity_rift";
    public static final String TECHNOLOGY_DECK = "technology_deck";
    public static final Object TECHNOLOGY = "technology";
    public static final String TECH_DECK_ID = "tech_deck_id";
    public static final String PINGED_SYSTEMS = "pinged_systems";
    public static final String DRAW_BLUE_BACK_TILE = "draw_blue_back_tile";
    public static final String DRAW_RED_BACK_TILE = "draw_red_back_tile";
    public static final String ADD_OMEN_DIE = "add_omen_die";
    public static final String KYRO_HERO = "kyro_hero";
    public static final String INCLUDE_ALL_ASYNC_TILES = "include_all_async_tiles";
    public static final String MOD_NEBULA_DEFENDER = "nebula_defender";
    public static final String COMBAT_ROLL_TYPE = "rolltype";
    public static final String DEVELOPER = "developer";
    public static final String FACTION_EMOJI = "faction_emoji";
    public static final String FACTION_IMAGE_URL = "faction_image_url";
    public static final String SET_FACTION_ICON = "set_faction_icon";
    public static final String SET_FACTION_DISPLAY_NAME = "set_faction_display_name";
    public static final String SET_HOMESYSTEM_POS = "set_hs_position";
    public static final String FRANKEN_FACTION_NAME = "franken_faction_suffix";
    public static final String FORCE = "force";
    public static final String REVEAL_SPECIFIC = "reveal_specific";
    public static final String DECAL_SET = "decal_set";
    public static final String CHANGE_UNIT_DECAL = "change_unit_decal";
    public static final String FRANKEN_MODE = "franken_mode";
    public static final String SHOW_UNIT_TAGS = "show_unit_tags";
    public static final String UNIT_SOURCE = "unit_source";
    public static final String EVENT = "event";
    public static final String ADD_EVENT = "add_event";
    public static final String EVENT_ID = "event_id";
    public static final String SHUFFLE_EVENTS = "shuffle_events";
    public static final String EVENT_DECK = "event_deck";
    public static final String EVENTS = "events";
    public static final String DISCARDED_EVENTS = "discarded_events";
    public static final String EVENT_DECK_ID = "event_deck_id";
    public static final String RESET_EVENTS = "reset_events";
    public static final String REMOVE_EVENT = "remove_event";
    public static final String EVENTS_IN_EFFECT = "events_in_effect";
    public static final String CHECK_DISTANCE = "check_distance";
    public static final String CHECK_ALL_DISTANCE = "check_all_distance";
    public static final String MAX_DISTANCE = "max_distance";
    public static final String SHOW_DISTANCES = "show_distances";
    public static final String FACTION_TECH = "faction_tech";
    public static final String FACTION_TECH_ADD = "faction_tech_add";
    public static final String FACTION_TECH_REMOVE = "faction_tech_remove";
    public static final String MOD_TEMP_ONE_ROUND = "ONE_ROUND";
    public static final String MOD_TEMP_ONE_UNIT_ABILITY_ROLL = "ONE_UNIT_ABILITY_ROLL";
    public static final String MOD_TEMP_ONE_TACTICAL_ACTION = "ONE_TACTICAL_ACTION";
    public static final String MOD_TEMP_ONE_COMBAT = "ONE_COMBAT";
    public static final String PLAYER_TEMP_MODS = "PLAYER_TEMP_MODS";
    public static final String PLAYER_NEW_TEMP_MODS = "PLAYER_NEW_TEMP_MODS";
    public static final String ARCHIVE_CHANNELS = "archive_channels";
    public static final String CHANNEL_EXPORT = "channel_export";
    public static final String START_CHANNEL_EXPORT = "start";
    public static final String CANCEL_CHANNEL_EXPORT = "cancel";
    public static final String RESUME_CHANNEL_EXPORT = "resume";
    public static final String LOG_CHANNEL_EXPORT = "log";
    public static final String INFO_CHANNEL_EXPORT = "info";
    public static final String EXPORT_ID = "export_id";
    public static final String EXPORT_MAX_SIZE_MB = "max_size_mb";
    public static final String CHANNEL = "channel";
    public static final String INCLUDE_THREADS = "include_threads";
    public static final String INCLUDE_MEDIA = "include_media";
    public static final String EXPORT_FORMAT = "format";
    public static final String EXPORT_AFTER = "after";
    public static final String EXPORT_BEFORE = "before";
    public static final String MILTYMOD_MODE = "miltymod_mode";
    public static final String EVENT_PLAY = "play";
    public static final String INCLUDE_RAW_STRING = "include_raw_string";
    public static final String RESTORE_GAME = "restore_game";
    public static final String SAVE_FILE = "save_file";
    public static final String GAMES = "games";
    public static final String GAMES_WITH_FACTIONS = "games_with_factions";
    public static final String GAME_STATISTIC = "game_statistic";
    public static final String PLAYER_STATISTIC = "player_statistic";
    public static final String COMMUNITY = "community";
    public static final String UNDO_OPTION = "undo";
    public static final String SHOW_GAME_MODES = "show_game_modes";
    public static final String MAX_SO_COUNT = "max_so_count";
    public static final String REFRESH_RELIC_INFO = "refreshRelicInfo";
    public static final String REFRESH_LEADER_INFO = "refreshLeaderInfo";
    public static final String REFRESH_UNIT_INFO = "refreshUnitInfo";
    public static final String REFRESH_ALL_UNIT_INFO = "refreshUnitInfoAll";
    public static final String REFRESH_TECH_INFO = "refreshTechInfo";
    public static final String REFRESH_BREAKTHROUGH_INFO = "refreshBreakthroughInfo";
    public static final String REFRESH_PLANET_INFO = "refreshPlanetInfo";
    public static final String SERVER_GAME_STATS = "server_game_stats";
    public static final String START_COMBAT = "start_combat";
    public static final String COMBAT_TYPE = "combat_type";
    public static final String SHOW_FULL_COMPONENT_TEXT = "show_full_component_text";
    public static final String ELIMINATED = "eliminated";
    public static final String PLANET_FLAVOUR_TEXT = "planet_flavour_text";
    public static final String SOURCE = "source";
    public static final String INJECT_RULES_LINKS = "inject_rules_links";
    public static final String LANGUAGE_TAG = "language_tag";
    public static final String FACTION_DISPLAY_NAME = "faction_display_name";
    public static final String USER = "user";
    public static final String SHOW_MAP_SETUP = "show_map_setup";
    public static final String SHOW_HAND = "show_hand";
    public static final String BAG_DRAFT_STATUS_MESSAGE_ID = "bag_draft_status_message_id";
    public static final String SHOW_ALL_UNITS = "show_all_units";
    public static final String GAME_LAUNCH_THREAD_ID = "game_launch_thread_id";
    public static final String GAME_TAGS = "game_tags";
    public static final String SHOW_UNPLAYED_AC = "show_unplayed_ac";
    public static final String TIGL_RANK = "tigl_rank";
    public static final String TIGL = "tigl";
    public static final String TIGL_CHANGE_NICKNAME = "change_nickname";
    public static final String TIGL_REPORT_MANUALLY = "report_manually";
    public static final String TIGL_USER_RANKS = "user_ranks";
    public static final String TIGL_ENABLE = "enable";
    public static final String TIGL_MODE = "mode";
    public static final String TIGL_INIT_RANKS = "init_ranks";
    public static final String TIGL_INCLUDE_HISTORY = "include_history";
    public static final String TIGL_NICKNAME = "nickname";
    public static final String TIGL_FRACTURED_TAG = "TIGL Fractured";
    public static final String LAZAX = "lazax";
    public static final String LAZAX_MY_POINTS = "my_points";
    public static final String LAZAX_TOP_100 = "top_100";
    public static final String LAZAX_DELEGATION_LEADERBOARD = "delegation_leaderboard";
    public static final String PUBLIC = "public";
    public static final String SHOW_GAME_IDS = "show_game_ids";
    public static final String SEARCH_NAMES = "search_names";
    public static final String SEARCH_TAGS = "search_tags";
    public static final String SEARCH_USERS = "search_users";
    public static final String SEARCH_RULES = "rules";
    public static final String EXTRA_SECRET_MODE = "extra_secret_mode";
    public static final String VOTC_MODE = "votc_mode";
    public static final String OPTIONS = "options";
    public static final String SHOW_FULL_TEXT = "show_full_text";
    public static final String STARTED_DATE = "started_date";
    public static final String MODIFY_UNITS = "modify_units";
    public static final String SHOW_OWNED_PNS_IN_PLAYER_AREA = "show_owned_pns_in_player_area";
    public static final String SECONDS = "seconds";
    public static final String MOVE_TILE = "move_tile";
    public static final String TRANSACTION = "transaction";
    public static final String TRANSACTION_START = "transaction_start";
    public static final String ALL = "ALL";
    public static final String COEXIST = "coexist";

    public static final String ABILITY_DECK_ID = "ability_deck_id";
    public static final String GENOME_DECK_ID = "genome_deck_id";
    public static final String PARADIGM_DECK_ID = "paradigm_deck_id";
    public static final String UNITUPGRADE_DECK_ID = "unitupgrade_deck_id";
}
