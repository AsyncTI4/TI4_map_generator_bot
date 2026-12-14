package ti4.service.game;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.model.Mapper;
import ti4.service.emoji.SourceEmojis;

@UtilityClass
public class GameModeService {

    public static String modeName(Game game, String mode) {
        if (Lang.of(game).isEnglish()) return mode;
        if (mode.equals(SourceEmojis.TI4PoK + "Normal"))
            return SourceEmojis.TI4PoK
                    + Texts.getBean().render(Msg.of("common.conclusion.mode.normal"), Lang.of(game), game);
        if (mode.equals(SourceEmojis.TI4BaseGame + "Base Game"))
            return SourceEmojis.TI4BaseGame
                    + Texts.getBean().render(Msg.of("common.conclusion.mode.base"), Lang.of(game), game);
        return switch (mode) {
            case "Base Game" -> Texts.getBean().render(Msg.of("common.conclusion.mode.base"), Lang.of(game), game);
            case "Extra Secret" -> Texts.getBean().render(Msg.of("common.summary.mode.extra"), Lang.of(game), game);
            case "Spin Mode" -> Texts.getBean().render(Msg.of("common.summary.mode.spin"), Lang.of(game), game);
            case "No Fracture" -> Texts.getBean().render(Msg.of("common.summary.mode.noFracture"), Lang.of(game), game);
            case "Thunder's Edge Demo" ->
                Texts.getBean().render(Msg.of("common.summary.mode.demo"), Lang.of(game), game);

            case "Community" -> Texts.getBean().render(Msg.of("common.conclusion.mode.community"), Lang.of(game), game);
            case "FoW" -> Texts.getBean().render(Msg.of("common.conclusion.mode.fog"), Lang.of(game), game);
            case "Alliance" -> Texts.getBean().render(Msg.of("common.conclusion.mode.alliance"), Lang.of(game), game);
            case "Homebrew" -> Texts.getBean().render(Msg.of("common.conclusion.mode.homebrew"), Lang.of(game), game);
            case "HomebrewSC", "Homebrew Strategy Cards" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.strategies"), Lang.of(game), game);
            case "AC Deck 2", "Action Card Deck 2" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.deck"), Lang.of(game), game);
            case "Omega Phase" -> Texts.getBean().render(Msg.of("common.conclusion.mode.omega"), Lang.of(game), game);
            case "Priority Track" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.track"), Lang.of(game), game);
            case "No Support Swaps", "No Support Swap" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.swap"), Lang.of(game), game);
            case "Secrets Only" -> Texts.getBean().render(Msg.of("common.conclusion.mode.only"), Lang.of(game), game);
            case "Tactical Fog" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.tactical"), Lang.of(game), game);
            case "Players' Choice" ->
                Texts.getBean().render(Msg.of("common.conclusion.mode.choice"), Lang.of(game), game);
            default ->
                Mapper.getGalacticEvents().values().stream()
                        .filter(event -> mode.equalsIgnoreCase(event.getName()))
                        .findFirst()
                        .map(event -> Mapper.getLocalizedText()
                                .field(ModelType.GALACTIC_EVENT, event.getAlias(), "name", mode, Lang.of(game)))
                        .orElse(mode);
        };
    }

    public static Set<String> getModes(Game game) {
        Set<String> enabledModes = Stream.<Map.Entry<String, Supplier<Boolean>>>of(
                        Map.entry("Normal", game::isNormalGame),
                        Map.entry("Veiled Heart", game::isVeiledHeartMode),
                        Map.entry("Action Card Deck 2", game::isAcd2),
                        Map.entry("Franken", game::isFrankenGame),
                        Map.entry("Alliance", game::isAllianceMode),
                        Map.entry("Community", (Supplier<Boolean>) game::isCommunityMode),
                        Map.entry("TIGL", game::isCompetitiveTIGLGame),
                        Map.entry("Fog of War", game::isFowMode),
                        Map.entry("Light Fog", game::isLightFogMode),
                        Map.entry("Absol", game::isAbsolMode),
                        Map.entry("Discordant Stars", game::isDiscordantStarsMode),
                        Map.entry("Blue Reverie", game::isBlueReverieMode),
                        Map.entry("Uncharted Space", game::isUnchartedSpaceStuff),
                        Map.entry("Refracture", game::isRefractureMode),
                        Map.entry("Milty Mod", game::isMiltyModMode),
                        Map.entry("Promises, Promises", game::isPromisesPromisesMode),
                        Map.entry("Flagshipping", game::isFlagshippingMode),
                        Map.entry("Red Tape", game::isRedTapeMode),
                        Map.entry("Omega Phase", game::isOmegaPhaseMode),
                        Map.entry("Homebrew", game::hasHomebrew),
                        Map.entry("Homebrew Strategy Cards", game::isHomebrewSCMode),
                        Map.entry("Extra Secret", game::isExtraSecretMode),
                        Map.entry("Voice of the Council", game::isVotcMode),
                        Map.entry("Base Game", game::isBaseGameMode),
                        Map.entry("Prophecy of Kings", game::isProphecyOfKings),
                        Map.entry("Thunder's Edge", () -> game.isThundersEdge() && !game.isThundersEdgeDemo()),
                        Map.entry("Thunder's Edge Demo", game::isThundersEdgeDemo),
                        Map.entry("Twilight's Fall", game::isTwilightsFallMode),
                        // isTwilightKart is deprecated. Once removed, just check isTkDestroyerCup
                        Map.entry(
                                "Twilight Kart: Destroyer Cup", () -> game.isTwilightKart() || game.isTkDestroyerCup()),
                        Map.entry("Twilight Kart: Nova Cup", game::isTkNovaCup),
                        Map.entry("Twilight Discordant Stars", game::isTwilightDS),
                        Map.entry("WhiteTF", game::isTfBr),
                        Map.entry("Age of Exploration", game::isAgeOfExplorationMode),
                        Map.entry("Facilities", game::isFacilitiesMode),
                        Map.entry("Minor Factions", game::isMinorFactionsMode),
                        Map.entry("Total War", game::isTotalWarMode),
                        Map.entry("Dangerous Wilds", game::isDangerousWildsMode),
                        Map.entry("Civilized Society", game::isCivilizedSocietyMode),
                        Map.entry("Age of Fighters", game::isAgeOfFightersMode),
                        Map.entry("Mercenaries for Hire", game::isMercenariesForHireMode),
                        Map.entry("Advent of the Warsun", game::isAdventOfTheWarsunMode),
                        Map.entry("Cultural Exchange Program", game::isCulturalExchangeProgramMode),
                        Map.entry("Conventions of War Abandoned", game::isConventionsOfWarAbandonedMode),
                        Map.entry("Rapid Mobilization", game::isRapidMobilizationMode),
                        Map.entry("Weird Wormholes", game::isWeirdWormholesMode),
                        Map.entry("Cosmic Phenomenae", game::isCosmicPhenomenaeMode),
                        Map.entry("Cosmic Convergence", game::isCosmicConvergenceMode),
                        Map.entry("Muaat Mania", game::isMuaatManiaMode),
                        Map.entry("Call of the Void", game::isCallOfTheVoidMode),
                        Map.entry("Monument to the Ages", game::isMonumentToTheAgesMode),
                        Map.entry("Monuments+", game::isMonumentsMode),
                        Map.entry("Wild, Wild Galaxy", game::isWildWildGalaxyMode),
                        Map.entry("Feast or Famine", game::isFeastOrFamineMode),
                        Map.entry("Secrets Only", game::isSecretsOnlyMode),
                        Map.entry("Tactical Fog", game::isTacticalFogMode),
                        Map.entry("Zealous Orthodoxy", game::isZealousOrthodoxyMode),
                        Map.entry("Stellar Atomics", game::isStellarAtomicsMode),
                        Map.entry("Players' Choice", game::isPlayersChoiceMode),
                        Map.entry("No Support Swap", game::isNoSwapMode),
                        Map.entry("Age of Commerce", game::isAgeOfCommerceMode),
                        Map.entry("Hidden Agenda", game::isHiddenAgendaMode),
                        Map.entry("Ordinian", game::isOrdinianC1Mode),
                        Map.entry("Liberation", game::isLiberationC4Mode),
                        Map.entry("Erwan's Gambit", game::isErwansGambitMode),
                        Map.entry("No Fracture", game::isNoFractureMode))
                .filter(entry -> entry.getValue().get())
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(HashSet::new));

        if (game.getSpinMode() != null && !"OFF".equalsIgnoreCase(game.getSpinMode())) {
            enabledModes.add("Spin Mode");
        }

        PriorityTrackHelper.PriorityTrackMode priorityTrackMode = game.getPriorityTrackMode();
        if (priorityTrackMode != null && priorityTrackMode != PriorityTrackHelper.PriorityTrackMode.NONE) {
            enabledModes.add("Priority Track (" + priorityTrackMode.name() + ")");
        }

        enabledModes.addAll(game.getTags());

        return enabledModes;
    }
}
