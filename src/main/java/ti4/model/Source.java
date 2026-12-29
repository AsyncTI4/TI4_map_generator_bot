package ti4.model;

import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.SourceEmojis;
import ti4.service.emoji.TI4Emoji;

public class Source {

    public enum ComponentSource {
        // IF YOU ADD A VALUE TO THE ENUM
        //   please also add and complete the corresponding entry in the \resources\data\sources\sources.json file
        // IF YOU CHANGE THE ENUM VALUE FOR A SOURCE
        //   then you must change that value for all occurrences in .json files (including sources.json)
        //   any oversight of an occurrence will make the bot unable to complete Mapper.loadData() at start up, and thus
        // a bunch of Mapper Map objects will be empty
        // IF YOU ARE LOOKING FOR ALL OCCURRENCES OF A SOURCE ACROSS THE .json FILES
        //   then you can run the '/search sources' which also look for occurrences (for now it counts occurrences by
        // folder)
        //   (or you can use the search functionality of your IDE ofc)

        // official
        base,
        pok,
        codex1,
        codex2,
        codex3,
        codex4,
        thunders_edge,
        twilights_fall,
        tf_br,

        // big homebrew
        ds,
        absol,
        franken,
        uncharted_space,
        monuments,
        blue_reverie,
        tk_destroyer_cup,
        tk_nova_cup,
        twilight_ds,
        pally,

        // lil homebrew
        lazax,
        action_deck_2,
        keleresplus,
        little_omega,
        project_pi,
        lost_star_charts_of_ixth,
        flagshipping,
        promises_promises,
        wftv,
        viability_patch,
        beans,
        endlesst,
        theodisi,
        gamma,
        black_spectrum,
        addiction,
        oplusplus,
        expanded_fracture,
        muaat_mania,
        erwans_gambit,
        secrets_only,
        goose,
        thirtyk,
        frmisc,
        stellar_tiles,
        bigcityleif,
        restrategising,

        // async homebrew
        draft,
        admins,
        pbd100,
        pbd500,
        pbd1000,
        testsource,
        pbd2000,
        fow,
        dane_leaks,

        // personal projs
        somno,
        ignis_aurora,
        asteroid,
        cryypter,
        voices_of_the_council,
        cpti,
        oath_of_kings,
        miltymod,
        luminous,
        holytispoon,
        salliance,
        spice_thyme,
        nomadfalcon,
        unfulvio,
        andcat,
        sigma,
        byz_agendas,
        memephilosopher,
        omega_phase,
        fowplus,
        untangled_space,
        combosloth,
        newdawn,
        deepreaches,
        merford,

        // eronous' stuff
        eronous,
        riftset,
        ascendant_sun,

        // legacy values that have to stick around for a while to make sure games work
        deprecated,

        // catchall
        other;

        public String toString() {
            return super.toString().toLowerCase();
        }

        /**
         * Converts a string identifier to the corresponding ComponentSource enum value.
         *
         * @param id the string identifier
         * @return the ComponentSource enum value, or null if not found
         */
        public static ComponentSource fromString(String id) {
            for (ComponentSource source : values()) {
                if (source.toString().equals(id)) {
                    return source;
                }
            }
            return null;
        }

        public boolean isOfficial() {
            return switch (this) {
                case base, pok, codex1, codex2, codex3, codex4, thunders_edge, twilights_fall -> true;
                default -> false;
            };
        }

        public boolean isPok() {
            return switch (this) {
                case base, pok, codex1, codex2, codex3, codex4 -> true;
                default -> false;
            };
        }

        public boolean isTe() {
            return switch (this) {
                case base, pok, codex1, codex2, codex3, codex4, thunders_edge -> true;
                default -> false;
            };
        }

        public boolean isDs() {
            return switch (this) {
                case base, pok, codex1, codex2, codex3, codex4, ds, thunders_edge, uncharted_space -> true;
                default -> false;
            };
        }

        public boolean isBr() {
            return switch (this) {
                case base, pok, codex1, codex2, codex3, codex4, blue_reverie, thunders_edge -> true;
                default -> false;
            };
        }

        public boolean isTwilightFallish() {
            return switch (this) {
                case twilights_fall, tf_br, tk_destroyer_cup, tk_nova_cup, twilight_ds -> true;
                default -> false;
            };
        }

        public boolean isHiddenFromSearch() {
            return switch (this) {
                case deprecated, miltymod, lazax, little_omega, admins, dane_leaks -> true;
                case keleresplus, project_pi, asteroid, newdawn -> true;
                case pbd100, pbd500, pbd1000 -> true;
                default -> false;
            };
        }

        public boolean isHiddenFromSearch(ComponentSource source) {
            if (this == source) return false;

            return !isOfficial();
        }

        public TI4Emoji getRawEmoji() {
            return switch (this) {
                case absol -> SourceEmojis.Absol;
                case ds -> SourceEmojis.DiscordantStars;
                case uncharted_space -> SourceEmojis.UnchartedSpace;
                case blue_reverie -> SourceEmojis.BlueReverie;
                case eronous, riftset -> SourceEmojis.Eronous;
                case admins -> FactionEmojis.AdminsFaction;
                case ignis_aurora, pbd2000 -> SourceEmojis.IgnisAurora;
                case keleresplus -> SourceEmojis.KeleresPlus;
                case project_pi -> SourceEmojis.ProjectPi;
                case flagshipping -> SourceEmojis.Flagshipping;
                case promises_promises -> SourceEmojis.PromisesPromises;
                case miltymod -> SourceEmojis.MiltyMod;
                case lazax -> FactionEmojis.Lazax;
                case salliance -> SourceEmojis.StrategicAlliance;
                case monuments -> SourceEmojis.Monuments;
                case deepreaches -> SourceEmojis.DeepReaches;
                case tk_destroyer_cup -> SourceEmojis.TwilightKart;
                case tk_nova_cup -> SourceEmojis.TkNovaCup;
                case twilight_ds -> SourceEmojis.DiscordantStars;
                case restrategising -> SourceEmojis.Restrategising;
                default -> null;
            };
        }

        public String emoji() {
            TI4Emoji emoji = getRawEmoji();
            return emoji == null ? "" : emoji.toString();
        }

        /**
         * Switch to Source Model and \data\sources\ once they are completed
         * @return
         */
        public String prettyName() {
            return switch (this) {
                case base -> "Twilight Imperium 4th Edition (Base Game)";
                case pok -> "Prophecy of Kings [Expansion]";
                case codex1 -> "Codex 1 - Omega Techs";
                case codex2 -> "Codex 2 - Relics";
                case codex3 -> "Codex 3 - Naalu, Yin, Keleres";
                case codex4 -> "Codex 4 - Relics";
                case ds -> "Discordant Stars [Homebrew]";
                case blue_reverie -> "Blue Reverie [Homebrew]";
                case absol -> "Absol's Mod [Homebrew]";
                case flagshipping -> "Flagshipping [Homebrew]";
                case promises_promises -> "Promises Promises [Homebrew]";
                case franken -> "Franken Draft [Homebrew Game Mode]";
                case monuments -> "Monuments+ [Homebrew]";
                case omega_phase -> "Omega Phase [Homebrew]";
                case voices_of_the_council -> "Voices of the Council [Homebrew]";
                case theodisi -> "Lost Legacies [Homebrew]";
                case merford -> "Refracture Project";
                case gamma -> "Gamma Galaxies [Homebrew]";
                case black_spectrum -> "Black Spectrum [Homebrew]";
                case addiction -> "TI Addiction [Homebrew]";
                case oplusplus -> "O++ [Homebrew]";
                case goose -> "Homebrew from Goose [Homebrew]";
                case thirtyk -> "30k Content Lab / JMSC [Homebrew]";
                case frmisc -> "Miscellenious Franken Components [Homebrew]";
                case stellar_tiles -> "Stellar Tiles - Anomaly Art Variants [Homebrew]";
                case bigcityleif -> "BigCityLeif - Various Faction [Homebrew]";
                case secrets_only -> "Secrets Only [Homebrew Game Mode]";
                case restrategising -> "Zackkyew - 3rd faction techs [Homebrew]";
                default -> toString();
            };
        }
    }
}
