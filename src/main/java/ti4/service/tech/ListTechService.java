package ti4.service.tech;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.zealots.RhodunPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.ImperialHeritageHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosMutationHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperSCs;
import ti4.helpers.FoWHelper;
import ti4.helpers.RegexHelper;
import ti4.helpers.RelicHelper;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.StrategyCardModel;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.button.ReactionService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.homebrew.beans.NetrunnersAgent;
import ti4.service.regex.RegexService;

@UtilityClass
public class ListTechService {

    private static final Pattern Y = Pattern.compile("Y");
    private static final Pattern B = Pattern.compile("B");
    private static final Pattern R = Pattern.compile("R");
    private static final Pattern G = Pattern.compile("G");
    private static final Pattern X = Pattern.compile("X");
    private static final String PROPAGATION_CHOICE = "propagationChoice_";

    private record SpecialtyConversion(String planet, String specialty) {}

    @ButtonHandler("acquireATechWithSC")
    public void acquireATechWithSC(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        boolean first = buttonID.contains("first") || !buttonID.contains("_");
        if (FoWHelper.isFogQol01(game) && player.hasAbility("propagation") && player.getPrivateChannel() != null) {
            game.setStoredValue(PROPAGATION_CHOICE + player.getFaction(), "open");
            offerPropagationChoice(player, first);
            return;
        }
        acquireATechWithResources(event, game, player, true, first);
    }

    private static void offerPropagationChoice(Player player, boolean first) {
        String checker = player.factionButtonChecker();
        MessageHelper.sendMessageToChannelWithButtons(
                player.getPrivateChannel(),
                Msg.of("tech.propagation.choose")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                List.of(
                        Buttons.green(
                                checker + "propagationResearch_" + (first ? "first" : "again"),
                                Msg.of("common.researchTechnology.button"),
                                Lang.of(player)),
                        Buttons.gray(
                                checker + "propagationGainCC",
                                Msg.of("tech.propagation.gainTokens.button"),
                                Lang.of(player),
                                FactionEmojis.Nekro)));
    }

    @ButtonHandler("propagationResearch_")
    public void propagationResearch(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteMessage(event);
        if (!consumePropagationChoice(game, player)) return;
        acquireATechWithResources(event, game, player, true, buttonID.endsWith("first"));
    }

    @ButtonHandler("propagationGainCC")
    public void propagationGainCommandTokens(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        if (!consumePropagationChoice(game, player)) return;
        ButtonHelperSCs.nekroFollowTech(game, player, event);
    }

    private static boolean consumePropagationChoice(Game game, Player player) {
        String key = PROPAGATION_CHOICE + player.getFaction();
        if (game.getStoredValue(key).isEmpty()) return false;
        game.removeStoredValue(key);
        return true;
    }

    @ButtonHandler("acquireATech")
    public void acquireATech(ButtonInteractionEvent event, Game game, Player player) {
        acquireATechWithResources(event, game, player, false, true);
    }

    private void acquireATechWithResources(
            ButtonInteractionEvent event, Game game, Player player, boolean sc, boolean first) {
        acquireATech(event, game, player, sc, false, TechnologyType.mainFive, first);
    }

    @ButtonHandler("acquireAUnitUpgrade")
    public void acquireAUnitUpgrade(ButtonInteractionEvent event, Game game, Player player) {
        game.setComponentAction(true);
        List<Button> buttons = unitUpgradeButtons(game, player);
        String message = Msg.of("tech.techChoice.unitUpgrade")
                .withPlayer(player)
                .with("none", Arg.yesNo(buttons.isEmpty()))
                .build(Lang.of(player));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
    }

    public static List<Button> unitUpgradeButtons(Game game, Player player) {
        List<TechnologyModel> upgrades =
                getAllTechOfAType(game, TechnologyType.UNITUPGRADE.toString(), player, false, true);
        return getTechButtons(upgrades, player);
    }

    @ButtonHandler("acquireAUnitTechWithInf")
    public void acquireAUnitTechWithInf(ButtonInteractionEvent event, Game game, Player player) {
        boolean sc = false;
        boolean firstTime = true;
        acquireATech(event, game, player, sc, false, List.of(TechnologyType.UNITUPGRADE), firstTime);
    }

    @ButtonHandler("entropicScar_")
    private static void gainTechFromScar(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "entropicScar_" + RegexHelper.techRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String tech = matcher.group("tech");
            TechnologyModel model = Mapper.getTech(tech);

            String error = null;
            boolean scepter = player.hasRelicReady("emelpar") || player.hasRelicReady("absol_emelpar");
            if (player.getStrategicCC() < 1 && !scepter) {
                error = Msg.of("tech.entropicScar.noTokens").withPlayer(player).build(game);
            } else if (model == null) {
                error = "Could not find tech: " + tech;
            } else if (player.hasTech(tech)) {
                error = Msg.of("tech.entropicScar.alreadyOwned")
                        .withPlayer(player)
                        .with("tech", model.localizedName(Lang.of(game)))
                        .build(game);
            } else {
                int tokensBefore = player.getStrategicCC();
                String msg = Msg.of("tech.entropicScar.gained")
                        .withPlayer(player)
                        .with("tech", model.getNameRepresentation(Lang.of(game)))
                        .with("scepter", Arg.yesNo(scepter))
                        .with("scrambledScepter", scepter ? RelicHelper.sillySpelling() : "")
                        .with("before", tokensBefore)
                        .with("after", tokensBefore - 1)
                        .build(game);
                if (!scepter) {
                    player.setStrategicCC(tokensBefore - 1);
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(
                            player, game, event, Msg.of("common.muaat.reason.entropicScar"));
                }
                player.addTech(tech);
                CommanderUnlockCheckService.checkAllPlayersInGame(game, "netrunners");
                NetrunnersAbilityHandler.resolveNeuralInstrumentsDebt(player, game, event);
                NetrunnersTechHandler.resolveDataMining(event, game, player, tech);
                NetrunnersAgent.offerAfterGainingTech(event, game, player, tech);
                NetrunnersUnitHandler.offerNimdaDeploy(game, player);
                ButtonHelperCommanders.resolveNekroCommanderCheck(player, tech, game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                ButtonHelper.deleteMessage(event);
            }

            if (error != null) {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), error);
            }
        });
    }

    public void acquireATech(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            boolean sc,
            boolean dwsBt,
            List<TechnologyType> techTypes,
            boolean first) {
        game.setComponentAction(!sc);
        String finsFactionCheckerPrefix = player.factionButtonChecker();
        game.setComponentAction(!sc);
        String techPrefix = finsFactionCheckerPrefix + "getAllTechOfType_";
        String techSuffix = dwsBt ? "_dwsbt" : "";

        if (sc || dwsBt) {
            boolean used = dwsBt || ButtonHelperSCs.addUsedSCPlayer(event.getMessageId(), game, player);
            StrategyCardModel scModel =
                    game.getStrategyCardModelByName("technology").orElse(null);
            if (!used
                    && scModel != null
                    && scModel.usesAutomationForSCID("pok7technology")
                    && !player.getFollowedSCs().contains(scModel.getInitiative())) {
                int scNum = scModel.getInitiative();
                player.addFollowedSC(scNum, event);
                ButtonHelperFactionSpecific.resolveVadenSCDebt(player, scNum, game, event);
                if (player.getStrategicCC() > 0) {
                    ButtonHelperCommanders.resolveMuaatCommanderFollowCheck(player, game, event, "Technology");
                }
                String message = ButtonHelperSCs.deductCC(game, player, scNum);
                ReactionService.addReaction(event, game, player, message);
            }

            if (first) {
                if (NetrunnersAbilityHandler.offerProxyNetwork(game, player)) {
                    return;
                }
                NetrunnersPromissoryHandler.sendSharedNetworkAccessReminder(game, player);
                ButtonHelperCommanders.yinCommanderSummary(player, game);
                ButtonHelperCommanders.veldyrCommanderSummary(player, game);
                String getAllButtonSpoof = "getAllTechOfType_allTechResearchable" + techSuffix;
                getAllTechOfType(event, player, getAllButtonSpoof, game, player.getCardsInfoThread());
                return;
            }
        }

        if (NetrunnersAbilityHandler.offerProxyNetwork(game, player)) {
            return;
        }
        NetrunnersPromissoryHandler.sendSharedNetworkAccessReminder(game, player);

        List<Button> buttons = new ArrayList<>();
        for (TechnologyType type : techTypes) {
            String id = techPrefix + type.toString() + techSuffix;
            if (techTypes.size() == 1 && type == TechnologyType.UNITUPGRADE) {
                id += "_inf";
            }
            String label = typeButtonLabel(type, Lang.of(player));
            switch (type) {
                case PROPULSION -> buttons.add(Buttons.blue(id, label, type.emoji()));
                case BIOTIC -> buttons.add(Buttons.green(id, label, type.emoji()));
                case CYBERNETIC -> buttons.add(Buttons.gray(id, label, type.emoji()));
                case WARFARE -> buttons.add(Buttons.red(id, label, type.emoji()));
                case UNITUPGRADE -> buttons.add(Buttons.gray(id, label, type.emoji()));
                default -> {}
            }
        }
        ButtonHelperCommanders.yinCommanderSummary(player, game);
        ButtonHelperCommanders.veldyrCommanderSummary(player, game);
        String message = Msg.of("tech.techChoice.type").withPlayer(player).build(Lang.of(player));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
    }

    private static String typeButtonLabel(TechnologyType type, SupportedLanguage lang) {
        if (type == TechnologyType.UNITUPGRADE) {
            return Msg.of("common.researchUnitUpgradeTechnology.button").build(lang);
        }
        return Msg.of("tech.techUse.freeTech.button")
                .with("type", type.toString())
                .build(lang);
    }

    public static String chooseTechnologyMessage(Player player) {
        return Msg.of("tech.techChoice.choose").withPlayer(player).build(Lang.of(player));
    }

    @ButtonHandler(value = "getAllTechOfType_", save = false)
    public static void getAllTechOfType(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        getAllTechOfType(event, player, buttonID, game, event.getMessageChannel());
    }

    private static void getAllTechOfType(
            ButtonInteractionEvent event, Player player, String buttonID, Game game, MessageChannel channel) {
        String techType = buttonID.replace("getAllTechOfType_", "");
        String payType = null;
        boolean dwsBt = techType.endsWith("_dwsbt");
        if (techType.contains("_")) {
            String[] split = techType.split("_");
            techType = split[0];
            payType = split[1];
        }
        if (payType == null) {
            payType = "normal";
        }

        if (NetrunnersAbilityHandler.offerProxyNetwork(game, player)) {
            if (!techType.contains("allTechResearchable")) {
                ButtonHelper.deleteMessage(event);
            }
            return;
        }

        List<Button> buttons = new ArrayList<>();
        if (techType.contains("allTechResearchable")) {
            for (TechnologyType type : TechnologyType.mainFive) {
                List<TechnologyModel> techs = getAllTechOfAType(game, type.toString(), player, dwsBt, true);
                buttons.addAll(getTechButtons(techs, player, payType));
            }
        } else {
            List<TechnologyModel> techs = getAllTechOfAType(game, techType, player, dwsBt);
            buttons.addAll(getTechButtons(techs, player, payType));
        }

        if (dwsBt) {
            buttons.add(Buttons.gray(
                    "acquireATechWithDwsBt_second", Msg.of("tech.getOtherTechnology.button"), Lang.of(game)));
        } else if (game.isComponentAction()) {
            buttons.add(Buttons.gray("acquireATech", Msg.of("tech.getOtherTechnology.button"), Lang.of(game)));
        } else {
            buttons.add(
                    Buttons.gray("acquireATechWithSC_second", Msg.of("tech.getOtherTechnology.button"), Lang.of(game)));
        }
        String message = chooseTechnologyMessage(player);
        if (RhodunPromissoryHandler.hasNote(player)) {
            String reminder = RhodunPromissoryHandler.reminder(player);
            if (player.getCardsInfoThread() != null
                    && channel.getId().equals(player.getCardsInfoThread().getId())) {
                message += "\n-# " + reminder;
            } else {
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), reminder);
            }
        }
        if (player.hasUnlockedBreakthrough("kyrobt") && !player.getActionCards().isEmpty()) {
            String reminder = Msg.of("tech.techChoice.strainDispersal").build(game);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), reminder);
            } else {
                message += "\n-# " + reminder;
            }
        }
        if (MigoPromissoryHandler.hasExtractionScience(player, game)) {
            String reminder = Msg.of("tech.techChoice.extractionScience").build(game);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), reminder);
            } else {
                message += "\n-# " + reminder;
            }
        }

        if (!techType.contains("allTechResearchable")) {
            ButtonHelper.deleteMessage(event);
        } else {
            message += Msg.of("tech.techChoice.prerequisitesNote")
                    .with("otherTech", Msg.of("tech.getOtherTechnology.button"))
                    .build(Lang.of(player));
        }
        MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
    }

    public static List<Button> getTechButtons(List<TechnologyModel> techs, Player player) {
        return getTechButtons(techs, player, "normal");
    }

    public static boolean isTechResearchable(TechnologyModel tech, Player player) {
        if ("resobsb".equals(tech.getAlias())) return false;
        if (isTechResearchable(tech, player, null)) {
            return true;
        }
        if (!MigoPromissoryHandler.hasExtractionScience(player, player.getGame())) {
            return false;
        }

        Game game = player.getGame();
        for (String planetId : player.getPlanets()) {
            if (player.getExhaustedPlanets().contains(planetId)
                    && !(player.hasTech("pa") || player.hasTech("absol_pa"))) {
                continue;
            }
            Planet planet = game.getPlanetsInfo().get(planetId);
            if (planet == null || !ButtonHelper.checkForTechSkips(game, planetId)) {
                continue;
            }
            for (String specialty : planet.getTechSpecialities()) {
                if (isTechResearchable(tech, player, new SpecialtyConversion(planetId, specialty))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isTechResearchable(
            TechnologyModel tech, Player player, SpecialtyConversion specialtyConversion) {
        Game game = player.getGame();
        String requirements = tech.getRequirements().orElse("");
        int wilds = 0;
        if (ImperialHeritageHandler.hasLegendaryAbility(player)) wilds++;
        if (player.hasUnlockedBreakthrough("kyrobt") && !player.getActionCards().isEmpty()) {
            wilds++;
        }
        if (tech.isUnitUpgrade() && player.hasRelic("beans_buried_supercomputer")) {
            wilds++;
        }
        if (ButtonHelperCommanders.getVeldyrCommanderTechs(player, game, false).contains(tech.getAlias())) {
            wilds++;
        }
        if (player.getPurgedTechs().contains(tech.getAlias())) {
            return false;
        }
        if (ButtonHelperCommanders.getVeldyrCommanderTechs(player, game, true).contains(tech.getAlias())) {
            return true;
        }
        if (player.hasAbility("riftmeld") && tech.isUnitUpgrade()) {
            String unit = tech.getBaseUpgrade().orElse("").replace("2", "");
            for (UnitKey uk :
                    player.getNomboxTile().getSpaceUnitHolder().getUnits().keySet()) {
                if (player.getNomboxTile().getSpaceUnitHolder().getUnitCount(uk) <= 0) continue;
                if (unit.startsWith(uk.unitType().getValue())) return true;
            }
        }
        if (player.hasAbility("trade_secrets")
                && tech.isUnitUpgrade()
                && IronSalvageRelicHandler.hasSalvageForUnitUpgrade(
                        player, tech.getBaseUpgrade().orElse(""))) {
            return true;
        }
        Set<TechnologyType> synergies = player.getSynergies();
        for (TechnologyType synergy : synergies) {
            requirements = switch (synergy) {
                case PROPULSION -> requirements.replace("B", "X");
                case BIOTIC -> requirements.replace("G", "X");
                case CYBERNETIC -> requirements.replace("Y", "X");
                case WARFARE -> requirements.replace("R", "X");
                default -> requirements;
            };
        }

        for (String planet : player.getPlanets()) {
            if (player.getExhaustedPlanets().contains(planet)
                    && !(player.hasTech("pa") || player.hasTech("absol_pa"))) {
                continue;
            }
            Planet unitHolder = game.getPlanetsInfo().get(planet);
            if (unitHolder == null) {
                continue;
            }
            if (ButtonHelper.checkForTechSkips(game, planet)) {
                List<String> techTypes = unitHolder.getTechSpecialities();
                for (String type : techTypes) {
                    if (specialtyConversion != null
                            && specialtyConversion.planet().equals(planet)
                            && specialtyConversion.specialty().equalsIgnoreCase(type)) {
                        wilds++;
                        if (player.hasAbility("ancient_knowledge")) {
                            wilds++;
                        }
                        continue;
                    }
                    if (game.playerHasLeaderUnlockedOrAlliance(player, "zealotscommander")) {
                        wilds++;
                    } else {
                        if (synergies.stream()
                                .anyMatch(synergy -> synergy.name().equalsIgnoreCase(type))) {
                            requirements = X.matcher(requirements).replaceFirst("");
                            if (player.hasAbility("ancient_knowledge")) {
                                requirements = X.matcher(requirements).replaceFirst("");
                            }
                            continue;
                        }
                        if ("propulsion".equalsIgnoreCase(type)) {
                            requirements = B.matcher(requirements).replaceFirst("");
                            if (player.hasAbility("ancient_knowledge")) {
                                requirements = B.matcher(requirements).replaceFirst("");
                            }
                        }
                        if ("biotic".equalsIgnoreCase(type)) {
                            requirements = G.matcher(requirements).replaceFirst("");
                            if (player.hasAbility("ancient_knowledge")) {
                                requirements = G.matcher(requirements).replaceFirst("");
                            }
                        }
                        if ("warfare".equalsIgnoreCase(type)) {
                            requirements = R.matcher(requirements).replaceFirst("");
                            if (player.hasAbility("ancient_knowledge")) {
                                requirements = R.matcher(requirements).replaceFirst("");
                            }
                        }
                        if ("cybernetic".equalsIgnoreCase(type)) {
                            requirements = Y.matcher(requirements).replaceFirst("");
                            if (player.hasAbility("ancient_knowledge")) {
                                requirements = Y.matcher(requirements).replaceFirst("");
                            }
                        }
                    }
                }
            }
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "yincommander")) {
            if (synergies.contains(TechnologyType.valueOf("BIOTIC"))) {
                requirements = X.matcher(requirements).replaceFirst("");
            } else {
                requirements = G.matcher(requirements).replaceFirst("");
            }
            if (ButtonHelperCommanders.getVeldyrCommanderTechs(player, game, true)
                    .contains(tech.getAlias())) {
                requirements = "";
            }
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "kollecccommander")) {
            requirements = B.matcher(requirements).replaceFirst("");
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "dihmohncommander")) {
            requirements = R.matcher(requirements).replaceFirst("");
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "augerscommander")) {
            requirements = Y.matcher(requirements).replaceFirst("");
        }
        if (tech.isUnitUpgrade() && TheodisiMonumentsHandler.getReadyWarzonePlanet(game, player) != null) {
            wilds++;
        }
        if (tech.getFirstType() == TechnologyType.UNITUPGRADE) {
            if (player.hasTechReady("aida") || player.hasTechReady("absol_aida")) {
                wilds++;
            }
            if (player.hasAbility("battle_tested")) {
                wilds++;
            }
        } else if (player.hasAbility("analytical")) {
            wilds++;
        }

        if (player.hasRelicReady("prophetstears") || player.hasRelicReady("absol_prophetstears")) {
            wilds++;
        }
        wilds += ArcanumUnitHandler.getReadyRuneboundCount(game, player);

        // All sources of pre-requisites below can also apply via synergy.
        // - Replace all synergies that the player has with a simple "X"

        for (String techID : player.getTechs()) {
            TechnologyModel playerTech = Mapper.getTech(techID);
            if (playerTech == null) continue;
            for (TechnologyType type : playerTech.getTypes()) {
                int prerequisiteCount = TechnologyType.mainFour.contains(type)
                                && game.playerHasLeaderUnlockedOrAlliance(player, "revenantvanguardcommander")
                                && playerTech.getRequirements().isEmpty()
                        ? 2
                        : 1;
                for (int i = 0; i < prerequisiteCount; i++) {
                    if (synergies.contains(type)) {
                        requirements = X.matcher(requirements).replaceFirst("");
                        continue;
                    }
                    switch (type) {
                        case BIOTIC -> requirements = G.matcher(requirements).replaceFirst("");
                        case WARFARE -> requirements = R.matcher(requirements).replaceFirst("");
                        case PROPULSION ->
                            requirements = B.matcher(requirements).replaceFirst("");
                        case CYBERNETIC ->
                            requirements = Y.matcher(requirements).replaceFirst("");
                        case UNITUPGRADE -> {
                            if (game.playerHasLeaderUnlockedOrAlliance(player, "kjalengardcommander")) {
                                wilds++;
                            }
                        }
                        default -> {}
                    }
                }
            }
        }

        if (ButtonHelper.isLawInPlay(game, "schematics")
                && ("ws".equalsIgnoreCase(tech.getAlias())
                        || "ws".equalsIgnoreCase(tech.getBaseUpgrade().orElse("beh")))) {
            for (Player p2 : game.getRealPlayers()) {
                for (String t2 : p2.getTechs()) {
                    TechnologyModel tech2 = Mapper.getTech(t2);
                    if ("ws".equalsIgnoreCase(tech2.getAlias())
                            || "ws".equalsIgnoreCase(tech2.getBaseUpgrade().orElse("beh"))) {
                        return true;
                    }
                }
            }
        }

        return requirements.length() <= wilds;
    }

    public static List<Button> getTechButtons(List<TechnologyModel> techs, Player player, String buttonPrefixType) {
        List<Button> techButtons = new ArrayList<>();

        techs.sort(TechnologyModel.sortByTechRequirements);

        String idPrefix = player.factionButtonChecker()
                + switch (buttonPrefixType.toLowerCase()) {
                    case "normal", "res", "nekro", "nopay", "free", "inf", "shareknowledge", "dwsbt" -> "getTech_";
                    default -> "swapTechs__" + buttonPrefixType + "__";
                };
        String idSuffix = switch (buttonPrefixType.toLowerCase()) {
            case "nekro", "nopay" -> "__noPay";
            case "free" -> "__noPay__comp";
            case "inf" -> "__inf";
            case "dwsbt" -> "__dwsbt";
            case "shareknowledge" -> "__shareKnowledge";
            default -> "";
        };

        for (TechnologyModel tech : techs) {
            String techName = tech.localizedName(Lang.of(player));
            String techID = tech.getAlias();
            String buttonID = idPrefix + techID + idSuffix;
            String emoji = tech.getCondensedReqsEmojis(true);

            techButtons.add(
                    switch (tech.getFirstType()) {
                        case PROPULSION -> Buttons.blue(buttonID, techName, emoji);
                        case BIOTIC -> Buttons.green(buttonID, techName, emoji);
                        case WARFARE -> Buttons.red(buttonID, techName, emoji);
                        default -> Buttons.gray(buttonID, techName, emoji);
                    });
        }
        return techButtons;
    }

    public static List<TechnologyModel> getAllTechOfAType(Game game, String techType, Player player) {
        return getAllTechOfAType(game, techType, player, false, false);
    }

    public static List<TechnologyModel> getAllTechOfAType(
            Game game, String techType, Player player, boolean deepwroughtbt) {
        return getAllTechOfAType(game, techType, player, deepwroughtbt, false);
    }

    public static List<TechnologyModel> getAllTechOfAType(
            Game game, String techType, Player player, boolean deepwroughtbt, boolean hasToBeResearchable) {

        return getAllTechOfAType(game, techType, player, deepwroughtbt, hasToBeResearchable, false);
    }

    public static List<TechnologyModel> getAllTechOfAType(
            Game game,
            String techType,
            Player player,
            boolean deepwroughtbt,
            boolean hasToBeResearchable,
            boolean deepwroughthero) {
        Set<String> technologyDeck = new HashSet<>(game.getTechnologyDeck());
        List<TechnologyModel> validTechs = Mapper.getTechs().values().stream()
                .filter(tech -> technologyDeck.contains(tech.getAlias()))
                .filter(tech -> !(tech.getFaction().isPresent() && deepwroughtbt))
                .filter(tech -> !(tech.getTypes().contains(TechnologyType.UNITUPGRADE) && deepwroughtbt))
                .filter(tech -> tech.isType(techType)
                        || game.getStoredValue("colorChange" + tech.getAlias()).equalsIgnoreCase(techType))
                .filter(tech -> !player.getPurgedTechs().contains(tech.getAlias()))
                .filter(tech -> !KryxosMutationHandler.isRepeatableTechnology(tech.getAlias())
                        || KryxosMutationHandler.hasAvailableMutation(player, tech.getAlias()))
                .filter(tech -> !player.hasTech(tech.getAlias())
                        || deepwroughthero
                        || KryxosMutationHandler.isRepeatableTechnology(tech.getAlias()))
                .filter(tech -> tech.getFaction().isEmpty()
                        || "".equalsIgnoreCase(tech.getFaction().get())
                        || (deepwroughthero && player.hasTech(tech.getAlias()))
                        || (player.hasTech(tech.getAlias())
                                && KryxosMutationHandler.isRepeatableTechnology(tech.getAlias()))
                        || player.getNotResearchedFactionTechs().contains(tech.getAlias()))
                .filter(tech -> !hasToBeResearchable || isTechResearchable(tech, player))
                .toList();

        List<TechnologyModel> techs2 = new ArrayList<>();
        for (TechnologyModel tech : validTechs) {
            boolean addTech = true;
            if (tech.isUnitUpgrade()) {
                List<String> researchedTechs = new ArrayList<>();
                researchedTechs.addAll(player.getTechs());
                researchedTechs.addAll(player.getNotResearchedFactionTechs());
                for (String factionTech : researchedTechs) {
                    TechnologyModel fTech = Mapper.getTech(factionTech);
                    if (fTech != null
                            && !fTech.getAlias().equalsIgnoreCase(tech.getAlias())
                            && fTech.isUnitUpgrade()
                            && fTech.getBaseUpgrade().orElse("bleh").equalsIgnoreCase(tech.getAlias())) {
                        addTech = false;
                    }
                }
            }
            if (addTech) {
                techs2.add(tech);
            }
        }
        return techs2;
    }

    public static List<TechnologyModel> getAllNonFactionUnitUpgradeTech(Game game, Player player) {
        List<TechnologyModel> techs = new ArrayList<>();
        for (TechnologyModel tech : getAllNonFactionUnitUpgradeTech(game)) {
            if (player.hasTech(tech.getAlias())) {
                techs.add(tech);
            }
        }
        return techs;
    }

    public static List<TechnologyModel> getAllNonFactionUnitUpgradeTech(Game game) {
        List<TechnologyModel> techs = new ArrayList<>();
        for (TechnologyModel tech : Mapper.getTechs().values()) {
            if (tech.isUnitUpgrade()
                    && tech.getFaction().isEmpty()
                    && game.getTechnologyDeck().contains(tech.getAlias())) {
                techs.add(tech);
            }
        }
        return techs;
    }
}
