package ti4.service.option;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.model.GalacticEventModel;
import ti4.model.Mapper;

@RequiredArgsConstructor
public enum GalacticEventToggle {
    MINOR_FACTIONS(
            "minorFactions",
            "minor_factions",
            Game::isMinorFactionsMode,
            Game::setMinorFactionsMode,
            ResultKeys.MORE_TO_DO),
    HIDDEN_AGENDA("hiddenAgenda", "hidden_agenda", Game::isHiddenAgendaMode, Game::setHiddenAgendaMode),
    AGE_OF_EXPLORATION(
            "ageOfExploration", "age_exploration", Game::isAgeOfExplorationMode, Game::setAgeOfExplorationMode),
    TOTAL_WAR("totalWar", "total_war", Game::isTotalWarMode, Game::setTotalWarMode),
    DANGEROUS_WILDS(
            "DangerousWilds",
            "dangerous_wilds",
            Game::isDangerousWildsMode,
            Game::setDangerousWildsMode,
            "setup.events.dangerousWilds.result"),
    AGE_OF_FIGHTERS("AgeOfFighters", "age_fighters", Game::isAgeOfFightersMode, Game::setAgeOfFightersMode),
    MERCENARIES_FOR_HIRE(
            "MercenariesForHire", "mercenaries", Game::isMercenariesForHireMode, Game::setMercenariesForHireMode),
    ZEALOUS_ORTHODOXY(
            "ZealousOrthodoxy", "zealous_orthodoxy", Game::isZealousOrthodoxyMode, Game::setZealousOrthodoxyMode),
    CULTURAL_EXCHANGE_PROGRAM(
            "CulturalExchangeProgram",
            "cultural_exchange",
            Game::isCulturalExchangeProgramMode,
            Game::setCulturalExchangeProgramMode,
            "setup.events.culturalExchangeProgram.result"),
    RAPID_MOBILIZATION(
            "RapidMobilization",
            "mobilization",
            Game::isRapidMobilizationMode,
            Game::setRapidMobilizationMode,
            "setup.events.rapidMobilization.result"),
    COSMIC_PHENOMENAE("Cosmic", "cosmic_phenomenae", Game::isCosmicPhenomenaeMode, Game::setCosmicPhenomenaeMode),
    MONUMENTS_TO_THE_AGES("Monument", "monuments_ages", Game::isMonumentToTheAgesMode, Game::setMonumentToTheAgesMode),
    WEIRD_WORMHOLES("WeirdWormholes", "weird_wormholes", Game::isWeirdWormholesMode, Game::setWeirdWormholesMode),
    COSMIC_CONVERGENCE(
            "CosmicConvergence", "cosmic_convergence", Game::isCosmicConvergenceMode, Game::setCosmicConvergenceMode),
    WILD_WILD_GALAXY("WildGalaxy", "wild_wild_galaxy", Game::isWildWildGalaxyMode, Game::setWildWildGalaxyMode),
    CALL_OF_THE_VOID("CallOfTheVoid", "call_of_the_void", Game::isCallOfTheVoidMode, Game::setCallOfTheVoidMode),
    CONVENTIONS_OF_WAR_ABANDONED(
            "Conventions", "cowabunga", Game::isConventionsOfWarAbandonedMode, Game::setConventionsOfWarAbandonedMode),
    ADVENT_OF_THE_WAR_SUN(
            "AdventOfTheWarsun", "advent_war_sun", Game::isAdventOfTheWarsunMode, Game::setAdventOfTheWarsunMode),
    CIVILIZED_SOCIETY(
            "CivilizedSociety", "civilized_society", Game::isCivilizedSocietyMode, Game::setCivilizedSocietyMode),
    STELLAR_ATOMICS("StellarAtomics", "stellar_atomics", Game::isStellarAtomicsMode, Game::setStellarAtomicsMode),
    AGE_OF_COMMERCE("ageOfCommerce", "age_commerce", Game::isAgeOfCommerceMode, Game::setAgeOfCommerceMode),
    PLAYERS_CHOICE(
            "PlayersChoice",
            "players_choice",
            Game::isPlayersChoiceMode,
            GalacticEventToggle::setPlayersChoice,
            ResultKeys.MORE_TO_DO),
    ARTIFICIAL_GODS(
            "artificialGods",
            "age_of_articial_gods",
            Game::isArtificialGodsMode,
            Game::setArtificialGodsMode,
            ResultKeys.MORE_TO_DO);

    private final String mode;

    @Getter
    private final String eventId;

    private final Predicate<Game> enabled;
    private final BiConsumer<Game, Boolean> setter;
    private final String resultKey;

    GalacticEventToggle(String mode, String eventId, Predicate<Game> enabled, BiConsumer<Game, Boolean> setter) {
        this(mode, eventId, enabled, setter, ResultKeys.NOTHING_MORE_TO_DO);
    }

    public static Optional<GalacticEventToggle> fromMode(String mode) {
        return Arrays.stream(values())
                .filter(toggle -> toggle.mode.equalsIgnoreCase(mode))
                .findFirst();
    }

    public void set(Game game, boolean enable) {
        setter.accept(game, enable);
    }

    public Button button(Game game) {
        String idPrefix = "enableDaneMode_" + mode;
        if (enabled.test(game)) {
            return Buttons.red(
                    idPrefix + "_disable",
                    Msg.of("setup.events.disable.button").with("event", eventName()),
                    Lang.of(game));
        }
        return Buttons.green(
                idPrefix + "_enable", Msg.of("setup.events.enable.button").with("event", eventName()), Lang.of(game));
    }

    public String resultText(Game game, boolean enable) {
        String result = Msg.of(resultKey)
                .with("event", eventName())
                .with("state", enable ? "on" : "off")
                .build(game);
        return enable ? result + flavorQuote(game) : result;
    }

    private Arg.Value eventName() {
        return Arg.model(ModelType.GALACTIC_EVENT, eventId);
    }

    private String flavorQuote(Game game) {
        GalacticEventModel event = Mapper.getGalacticEvent(eventId);
        return event == null ? "" : event.flavorQuote(Lang.of(game));
    }

    private static void setPlayersChoice(Game game, boolean enable) {
        if (enable) {
            game.setPlayersChoiceMode(true);
        } else {
            PlayersChoiceEventService.disable(game);
        }
    }

    private static final class ResultKeys {
        private static final String NOTHING_MORE_TO_DO = "setup.events.result";
        private static final String MORE_TO_DO = "setup.events.resultBeforeMoreSetup";
    }
}
