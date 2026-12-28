package ti4.helpers;

import static org.apache.commons.lang3.StringUtils.abbreviate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.apache.commons.lang3.function.Consumers;
import software.amazon.awssdk.utils.StringUtils;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisLeaderHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.BlueReverieRelicHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKRelics;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.helpers.thundersedge.TeHelperBreakthroughs;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.RelicModel;
import ti4.model.TechnologyModel;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.DeepgloomService;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;
import ti4.service.explore.BlueReverieArtifactService;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.game.MonumentsService;
import ti4.service.leader.PlayHeroService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.objectives.CustomObjective;
import ti4.service.relic.BookOfLatviniaService;
import ti4.service.relic.MutagenService;
import ti4.service.relic.QuantumEntanglerService;
import ti4.service.relic.SilverFlameService;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.DestroyUnitService;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.TurnActionLog;

@UtilityClass
public class ComponentActionHelper {

    public static List<Button> getAllPossibleCompButtons(Game game, Player p1, GenericInteractionCreateEvent event) {
        String factionChecker = "FFCC_" + p1.getFaction() + "_";
        String prefix = "componentActionRes_";
        List<Button> compButtons = new ArrayList<>();
        if (MonumentsButtonHandler.canUseYinMonument(game, p1)) {
            compButtons.add(MonumentsButtonHandler.getYinMonumentButton(p1));
        }
        // techs
        for (String tech : p1.getTechs()) {
            if (!p1.getExhaustedTechs().isEmpty() && p1.getExhaustedTechs().contains(tech)) {
                continue;
            }
            TechnologyModel techRep = Mapper.getTechs().get(tech);
            String techName = techRep.localizedName(Lang.of(game));
            String techEmoji = techRep.getCondensedReqsEmojis(true);
            String techText = techRep.getText();

            boolean detAgeOfExp = ("det".equalsIgnoreCase(tech) || "absol_det".equalsIgnoreCase(tech))
                    && game.isAgeOfExplorationMode();

            boolean x89Conventions = ("x89".equalsIgnoreCase(tech) || "x89c4".equalsIgnoreCase(tech))
                    && game.isConventionsOfWarAbandonedMode()
                    && !ButtonHelper.getButtonsForConventions(p1, game).isEmpty();
            if (techText.contains("ACTION") || detAgeOfExp || x89Conventions) {
                if ("aovaettirys".equalsIgnoreCase(tech)) {
                    if (VaettirTechHandler.canUseYggdrasilsSacrifice(game, p1)) {
                        compButtons.add(VaettirTechHandler.getSacrificeButton(p1));
                    }
                    continue;
                }
                if ("tharcanumbg".equalsIgnoreCase(tech) && !ArcanumTechHandler.canUseSealOfRevelation(game)) {
                    continue;
                }
                if ("thobliviong".equalsIgnoreCase(tech) && !OblivionTechHandler.canUseMirroredMemories(game, p1)) {
                    continue;
                }
                if ("tharcanumpmb".equalsIgnoreCase(tech)
                        && !ArcanumPrimordialTechHandler.canUsePowerWordPlaneShift(game, p1)) {
                    continue;
                }
                if ("lgf".equals(tech) && !p1.controlsMecatol(false)) {
                    continue;
                }
                if ("vtx".equals(tech)
                        && ButtonHelperFactionSpecific.getUnitButtonsForVortex(p1, game)
                                .isEmpty()) {
                    continue;
                }
                if ("tf-fabrication".equalsIgnoreCase(tech)
                        || "tf-orbitaldrop".equalsIgnoreCase(tech)
                        || "tf-mantlecracking".equalsIgnoreCase(tech)
                        || "tf-stalltactics".equalsIgnoreCase(tech)) {
                    continue;
                }
                Button tButton = Buttons.red(
                        factionChecker + "exhaustTech_" + tech,
                        Msg.of("turn.actionMenu.exhaust.button").with("name", techName),
                        Lang.of(game),
                        techEmoji);
                compButtons.add(tButton);
            }
        }
        if (game.isStellarAtomicsMode()
                && game.isRevealed(CustomObjective.STELLAR_ATOMICS)
                && game.isScoredBy(CustomObjective.STELLAR_ATOMICS, p1.getUserID())) {
            compButtons.add(Buttons.red(
                    factionChecker + prefix + "stellarAtomicsAction_",
                    Msg.of("turn.actionMenu.atomics.button"),
                    Lang.of(game)));
        }
        if (game.isMercenariesForHireMode()) {
            if (game.getStoredValue("mercCommander").isEmpty()) {
                game.setStoredValue("mercCommander", UnusedCommanderHelper.getUnusedCommander(game));
            }
            compButtons.add(Buttons.red(
                    factionChecker + prefix + "mercenariesForHireAction_",
                    Msg.of("turn.actionMenu.mercenary.button")
                            .with("name", UnusedCommanderHelper.topMercenaryName(game)),
                    Lang.of(game)));
        }
        if (ButtonHelper.getNumberOfStarCharts(p1) > 1) {
            compButtons.add(Buttons.red(
                    factionChecker + prefix + "doStarCharts_", Msg.of("turn.actionMenu.charts.button"), Lang.of(game)));
        }
        if (MutagenService.getMutagenCount(p1) > 1) {
            compButtons.add(Buttons.red(
                    factionChecker + prefix + "doMutagens_", Msg.of("turn.actionMenu.mutagens.button"), Lang.of(game)));
        }
        if (p1.hasRelic("volatile_mutagenics")) {
            compButtons.add(Buttons.red(
                    factionChecker + prefix + "doVolatileMutagenics_",
                    Msg.of("turn.actionMenu.volatile.button"),
                    Lang.of(game)));
        }

        if (game.isTotalWarMode() && ButtonHelperActionCards.getAllCommsInHS(p1, game) > 9) {
            Button tButton = Buttons.gray(
                    factionChecker + prefix + "doTotalWarPoint_",
                    Msg.of("turn.actionMenu.totalWar.button"),
                    Lang.of(game));
            compButtons.add(tButton);
        }

        for (BreakthroughModel bt : p1.getBreakthroughModels()) {
            if (bt != null && bt.hasActionAbility()) {
                if (p1.hasReadyBreakthrough(bt.getAlias())) {
                    boolean validAction = switch (bt.getAlias()) {
                        case "arborecbt" ->
                            game.getTileMap().values().stream().anyMatch(Tile.tileHasPlayersInfAndCC(p1));
                        case "crimsonbt" -> true;
                        case "mahactbt" -> !p1.getTechs().isEmpty();
                        case "ardentiabt" ->
                            game.getRealPlayers().stream()
                                    .anyMatch(otherPlayer -> otherPlayer != p1
                                            && !ButtonHelper.getTilesWithYourCC(otherPlayer, game, event)
                                                    .isEmpty());
                        case "ashenbt" -> AshenBreakthroughHandler.hasEligibleTarget(game, p1);
                        case "scrapyardbt" -> ScrapyardBreakthroughHandler.hasCapturedUnits(p1);
                        case "stonebornbt", "stonebornbtunleashed" ->
                            !p1.getFragments().isEmpty();
                        case "saarbt" ->
                            game.getTileMap().values().stream()
                                    .filter(Tile::isAsteroidField)
                                    .anyMatch(Tile.tileHasPlayerShips(p1));
                        case "deepwroughtbt" -> true;
                        default -> true;
                    };

                    if (validAction) {
                        TI4Emoji btEmoji = bt.getFactionEmoji();
                        Button btButton = Buttons.green(
                                factionChecker + prefix + "exhaustBT_" + bt.getAlias(),
                                ("scrapyardbt".equals(bt.getAlias())
                                                ? Msg.of("common.actionMenu.use.button")
                                                : Msg.of("turn.actionMenu.exhaust.button"))
                                        .with("name", bt.localizedName(Lang.of(game))),
                                Lang.of(game),
                                btEmoji);
                        compButtons.add(btButton);
                    }
                }
            }
        }
        List<String> implementedLegendaryPlanets = new ArrayList<>(List.of("avernus", "fabricatestation", "lethara"));
        for (String planet : implementedLegendaryPlanets) {
            String prettyPlanet = Mapper.getPlanet(planet).localizedName(Lang.of(game));
            if (p1.getPlanets().contains(planet)
                    && !p1.getExhaustedPlanetsAbilities().contains(planet)
                    && (!"fabricatestation".equals(planet) || p1.hasTech("tharcanumpmy"))) {
                compButtons.add(Buttons.green(
                        factionChecker + "planetAbilityExhaust_" + planet,
                        Msg.of("turn.actionMenu.planet.button").with("name", prettyPlanet),
                        Lang.of(game)));
            }
        }

        compButtons.addAll(IxthLegendaryButtonHandler.getComponentActionButtons(game, p1));

        // Leaders
        for (Leader leader : p1.getLeaders()) {
            if (!leader.isExhausted() && !leader.isLocked() && !leader.isActive()) {
                String leaderID = leader.getId();

                LeaderModel leaderModel = Mapper.getLeader(leaderID);
                if (leaderModel == null) {
                    continue;
                }

                String leaderName = leaderModel.localizedName(Lang.of(game));

                TI4Emoji factionEmoji = LeaderEmojis.getLeaderEmoji(leader);
                if (leaderModel.hasActionWindow() || leaderModel.isSsruu()) {
                    if (leaderModel.isSsruu()) {
                        String led = "muaatagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Muaat"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "naaluagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Naalu"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "arborecagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Arborec"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "crimsonagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Crimson"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "zephyrionagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Zephyrion"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "zephyrionagentlegacy";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Zephyrion"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "ralnelagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Ralnel"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "bentoragent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Bentor"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "kolumeagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Kolume"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }

                        led = "axisagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Axis"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "xxchaagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Xxcha"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "onyxxaagent";
                        if (p1.hasExternalAccessToLeader(led)) {
                            Button lButton = Buttons.gray(
                                    factionChecker + prefix + "leader_" + led,
                                    copyAgentLabel(game, leaderName, "Onyxxa"),
                                    factionEmoji);
                            compButtons.add(lButton);
                        }
                        led = "yssarilagent";
                        Button lButton = Buttons.gray(
                                factionChecker + prefix + "leader_" + led,
                                abbreviate(
                                        Msg.of("turn.actionMenu.manualAgent.button")
                                                .with("leader", leaderName)
                                                .build(game),
                                        80),
                                factionEmoji);
                        compButtons.add(lButton);
                        if (ButtonHelperFactionSpecific.doesAnyoneElseHaveJr(game, p1)) {
                            Button jrButton = Buttons.gray(
                                    factionChecker + "yssarilAgentAsJr",
                                    Msg.of("turn.actionMenu.copyJr.button").with("name", leaderName),
                                    Lang.of(game),
                                    factionEmoji);
                            compButtons.add(jrButton);
                        }

                    } else {
                        Button lButton = Buttons.gray(
                                factionChecker + prefix + "leader_" + leaderID,
                                abbreviate(
                                        Msg.of("turn.actionMenu.leader.button")
                                                .with("name", leaderName)
                                                .with("type", StringUtils.capitalize(leaderModel.getType()))
                                                .build(game),
                                        80),
                                factionEmoji);
                        compButtons.add(lButton);
                    }
                }
            }
        }
        boolean hasMahactCommander = game.playerHasLeaderUnlockedOrAlliance(p1, "mahactcommander")
                || game.playerHasLeaderUnlockedOrAlliance(p1, "mahactcommander_y");
        if (hasMahactCommander
                && p1.getTacticalCC() > 0
                && !ButtonHelper.getTilesWithYourCC(p1, game, event).isEmpty()) {

            Button lButton = Buttons.gray(
                    factionChecker + "mahactCommander",
                    Msg.of("common.mahactCommander.button"),
                    Lang.of(game),
                    FactionEmojis.Mahact);
            compButtons.add(lButton);
        }
        if (p1.hasUnit("tk-heartofdominium") && p1.getTacticalCC() > 0) {
            List<Tile> tiles = ButtonHelper.getTilesOfPlayersSpecificUnits(game, p1, UnitType.Flagship);
            if (tiles.stream().anyMatch(t -> CommandCounterHelper.hasCC(p1, t))) {
                Button lButton = Buttons.gray(
                        factionChecker + "mahactCommander",
                        Msg.of("turn.actionMenu.heart.button"),
                        Lang.of(game),
                        UnitEmojis.flagship);
                compButtons.add(lButton);
            }
        }

        // Relics
        if (p1.hasRelicReady("half_moonphase")) {
            compButtons.add(AeternaAbilityHandler.getHalfMoonButton(p1));
        }
        boolean enigmaticSeen = false;
        for (String relic : p1.getRelics()) {
            if (List.of(
                            "full_moonphase",
                            "waxing_moonphase",
                            "waning_moonphase",
                            "new_moonphase",
                            "half_moonphase",
                            "lunar_eclipse_moonphase")
                    .contains(relic)) {
                continue;
            }
            RelicModel relicData = Mapper.getRelic(relic);
            if (relicData == null) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("turn.actionMenu.missingRelic").build(game));
                continue;
            }
            if ("temporaldissidence".equals(relic)) {
                continue;
            }
            if ("quantum_entangler".equalsIgnoreCase(relic)
                    && (game.getAllRelics().size() < 3 || game.getRealPlayers().size() < 2)) {
                continue;
            }
            if (ThirtyKRelics.handlesComponentAction(relic)) {
                ThirtyKRelics.componentActionButton(game, p1, relic, factionChecker + prefix)
                        .ifPresent(compButtons::add);
                continue;
            }

            if (Constants.ENIGMATIC_DEVICE.equalsIgnoreCase(relic)
                    || (!relic.contains("starchart")
                            && !MutagenService.isMutagen(relic)
                            && !"volatile_mutagenics".equals(relic)
                            && relicData.hasActionAbility())) {
                Button rButton;
                if (Constants.ENIGMATIC_DEVICE.equalsIgnoreCase(relic)) {
                    if (enigmaticSeen) {
                        continue;
                    }
                    String label = Msg.of("turn.actionMenu.device").build(game);
                    if (game.isTwilightsFallMode()) {
                        if (p1.getTechs().contains("wavelength")
                                && p1.getTechs().contains("antimatter")) {
                            label += " " + Msg.of("turn.actionMenu.tokens").build(game);
                        } else {
                            label += " " + Msg.of("turn.actionMenu.tech").build(game);
                        }
                    }
                    rButton = Buttons.red(factionChecker + prefix + "relic_" + relic, label);
                    enigmaticSeen = true;
                } else {
                    List<String> exhaustRelics = List.of(
                            "titanprototype",
                            "absol_jr",
                            "circletofthevoid",
                            "endurance_steroids",
                            "the_incursion_gate",
                            "ancient_radar",
                            "horn_of_the_abyss");
                    if (exhaustRelics.contains(relic.toLowerCase())) {
                        if (!p1.getExhaustedRelics().contains(relic)) {
                            // Availability probe only - must not use the filtered builder, which appends a
                            // Blind Target button (never empty in fog) and used to clobber shared state.
                            if (!"circletofthevoid".equalsIgnoreCase(relic)
                                    || ButtonHelperActionCards.hasCircletTargets(game, p1)) {
                                rButton = Buttons.blue(
                                        factionChecker + prefix + "relic_" + relic,
                                        Msg.of("turn.actionMenu.exhaust.button")
                                                .with("name", relicData.localizedName(Lang.of(game))),
                                        Lang.of(game));
                            } else {
                                continue;
                            }
                        } else {
                            continue;
                        }
                    } else {
                        rButton = Buttons.red(
                                factionChecker + prefix + "relic_" + relic,
                                Msg.of("common.actionMenu.purge.button")
                                        .with("name", relicData.localizedName(Lang.of(game))),
                                Lang.of(game));
                    }
                }
                // TODO: the relic id is stellarconverter; does this "no targets" check ever match?
                if ("stellar_converter".equalsIgnoreCase(relic)
                        && ButtonHelper.getButtonsForStellar(p1, game).isEmpty()) {
                    continue;
                }
                compButtons.add(rButton);
            }
        }

        // PNs
        for (String pn : p1.getPromissoryNotes().keySet()) {
            PromissoryNoteModel prom = Mapper.getPromissoryNote(pn);
            if (pn != null
                    && prom != null
                    && prom.getOwner() != null
                    && game.getPNOwner(pn) != p1
                    && !prom.getOwner().equalsIgnoreCase(p1.getFaction())
                    && !prom.getOwner().equalsIgnoreCase(p1.getColor())
                    && !p1.getPromissoryNotesInPlayArea().contains(pn)
                    && prom.getText() != null) {
                String pnText = prom.getText();
                if (pnText.toLowerCase().contains("action:")
                        && !"bmf".equalsIgnoreCase(pn)
                        && !"acq".equalsIgnoreCase(pn)
                        && !"bapnconc".equalsIgnoreCase(pn)) {
                    PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get(pn);
                    String pnName = pnModel.localizedName(Lang.of(game));
                    Button pnButton = Buttons.red(
                            factionChecker + prefix + "pn_" + pn,
                            Msg.of("common.actionMenu.use.button").with("name", pnName),
                            Lang.of(game));
                    compButtons.add(pnButton);
                }
            }
            if (prom == null) {
                MessageHelper.sendMessageToChannel(
                        p1.getCorrectChannel(),
                        p1.getRepresentationUnfogged() + " you have a null promissory note " + pn
                                + ". Please use `/pn purge` after reporting it.");
                PromissoryNoteHelper.sendPromissoryNoteInfo(game, p1, false);
            }
        }

        if (game.isErwansGambitMode() && getTilePlayerCanTurnInBounty(game, p1) != null) {
            compButtons.add(Buttons.green(
                    factionChecker + prefix + "turnInBounty",
                    Msg.of("turn.actionMenu.bounty.button"),
                    Lang.of(game),
                    UnitEmojis.Galvanized));
        }

        // Abilities
        if (p1.hasAbility("star_forge")
                && (p1.getStrategicCC() > 0 || p1.hasRelicReady("emelpar"))
                && (!CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p1, UnitType.Warsun)
                                .isEmpty()
                        || game.isTwilightsFallMode())) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_starForge",
                    Mapper.getAbility("star_forge").localizedName(Lang.of(game)),
                    FactionEmojis.Muaat);
            compButtons.add(abilityButton);
        }
        if (p1.hasAbility("meditation")
                && (p1.getStrategicCC() > 0 || p1.hasRelicReady("emelpar"))
                && !p1.getExhaustedTechs().isEmpty()) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_meditation",
                    Mapper.getAbility("meditation").localizedName(Lang.of(game)),
                    FactionEmojis.kolume);
            compButtons.add(abilityButton);
        }
        if (p1.hasAbility("orbital_drop") && (p1.getStrategicCC() > 0 || p1.hasRelicReady("emelpar"))) {
            compButtons.add(Buttons.green(
                    factionChecker + prefix + "ability_orbitalDrop",
                    Mapper.getAbility("orbital_drop").localizedName(Lang.of(game)),
                    FactionEmojis.Sol));
        }
        if (p1.hasAbility("contraband_auction") && !p1.getExhaustedAbilities().contains("contraband_auction")) {
            compButtons.add(Buttons.green(
                    factionChecker + prefix + "ability_Contraband",
                    Mapper.getAbility("contraband_auction").localizedName(Lang.of(game))));
        }
        if (game.playerHasLeaderUnlockedOrAlliance(p1, "tyriscommander")) {
            TyrisLeaderHandler.addCommanderActionButton(p1, factionChecker, prefix, compButtons);
        }
        if (p1.hasAbility("mutineers")
                && (game.isFowMode()
                        || !ButtonHelperAbilities.getTilesToMutineers(game, p1).isEmpty())
                && (p1.getStrategicCC() > 0 || p1.hasRelicReady("emelpar"))) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_mutineers",
                    Mapper.getAbility("mutineers").localizedName(Lang.of(game)),
                    FactionEmojis.sarcosa);
            compButtons.add(abilityButton);
        }
        if (ButtonHelperSCs.findUsedFacilities(game, p1).contains("facilitycorefactory")) {
            Button abilityButton = Buttons.green(
                    factionChecker + "corefacilityAction", Msg.of("turn.actionMenu.core.button"), Lang.of(game));
            compButtons.add(abilityButton);
        }
        if (p1.hasLeader("pharadncommander")
                && !p1.hasLeaderUnlocked("pharadncommander")
                && ButtonHelperCommanders.getPharadnCommanderUnlockButtons(p1, game)
                                .size()
                        > 5) {
            Button abilityButton = Buttons.green(
                    "unlockPharadnCommander",
                    Msg.of("turn.actionMenu.commander.button"),
                    Lang.of(game),
                    FactionEmojis.pharadn);
            compButtons.add(abilityButton);
        }
        if (p1.hasUnit("lanefir_mech")
                && !p1.getFragments().isEmpty()
                && ButtonHelper.getNumberOfUnitsOnTheBoard(game, p1, "mech", true) < 4) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_lanefirMech",
                    Msg.of("turn.actionMenu.forMech.button"),
                    Lang.of(game),
                    FactionEmojis.lanefir);
            compButtons.add(abilityButton);
        }
        if (p1.hasAbility("mantle_cracking")
                && !ButtonHelperAbilities.getMantleCrackingButtons(p1, game).isEmpty()) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_mantlecracking",
                    Mapper.getAbility("mantle_cracking").localizedName(Lang.of(game)),
                    FactionEmojis.gledge);
            compButtons.add(abilityButton);
        }
        if (p1.hasAbility("stall_tactics") && !p1.getActionCards().isEmpty()) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_stallTactics",
                    Mapper.getAbility("stall_tactics").localizedName(Lang.of(game)),
                    FactionEmojis.Yssaril);
            compButtons.add(abilityButton);
        }
        if (p1.hasAbility("fabrication") && !p1.getFragments().isEmpty()) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_fabrication",
                    Msg.of("turn.actionMenu.forToken.button"),
                    Lang.of(game),
                    FactionEmojis.Naaz);
            compButtons.add(abilityButton);
        }
        if (p1.hasAbility("ritual_of_ascension")
                && (p1.getFragments().size() >= 2 || TheodisiMonumentsHandler.hasAsterithFragmentChoice(game, p1))) {
            compButtons.add(ArcanumAbilityHandler.getRitualOfAscensionButton(event, game, p1));
        }
        if (p1.hasAbility("puppetsoftheblade")
                && p1.getPlotCardsFactions().values().stream().anyMatch(ary -> ary != null && !ary.isEmpty())) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_puppetsoftheblade",
                    Msg.of("turn.actionMenu.obsidian.button"),
                    Lang.of(game),
                    FactionEmojis.Obsidian);
            compButtons.add(abilityButton);
        }

        if (p1.hasAbility("classified_developments")) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_classifieddevelopments",
                    Msg.of("turn.actionMenu.weapon.button"),
                    Lang.of(game),
                    FactionEmojis.belkosea);
            compButtons.add(abilityButton);
        }
        if (ArdentiaAbilityHandler.canUseBorrowedAuthority(p1, game)) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_borrowedAuthority",
                    Mapper.getAbility("borrowed_authority").localizedName(Lang.of(game)),
                    FactionEmojis.ardentia);
            compButtons.add(abilityButton);
        }

        // Other "abilities"
        if (p1.hasUnit("muaat_flagship")
                && p1.getStrategicCC() > 0
                && !CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p1, UnitType.Flagship)
                        .isEmpty()) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_muaatFS",
                    Msg.of("turn.actionMenu.flagship.button"),
                    Lang.of(game),
                    FactionEmojis.Muaat);
            compButtons.add(abilityButton);
        }
        if (p1.getUnitsOwned().contains("sigma_muaat_flagship_1")
                && p1.getStrategicCC() > 0
                && !CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p1, UnitType.Flagship)
                        .isEmpty()) {
            Button abilityButton = Buttons.green(
                    factionChecker + prefix + "ability_muaatFSsigma",
                    Msg.of("turn.actionMenu.flagship.button"),
                    Lang.of(game),
                    FactionEmojis.Muaat);
            compButtons.add(abilityButton);
        }

        // Monuments
        if (game.isMonumentsMode()) {
            if (MonumentsService.isMonumentReady(game, p1, "ta_monument")) {
                compButtons.add(BeansMonumentHandler.getTaMonumentButton(p1));
            }
            if (MonumentsService.isMonumentReady(game, p1, "crystellum_monument")
                    && p1.getNombox().getUnitCount(UnitType.Fighter, p1) >= 3) {
                compButtons.add(BeansMonumentHandler.getCrystellumMonumentButton(p1));
            }
            if (MonumentsService.isMonumentOnBoard(game, p1, "argent_monument")
                    && MonumentsService.isMonumentReady(game, p1, "argent_monument")) {
                compButtons.add(MonumentsPoKButtonHandler.getPhoenixCauldronButton(p1));
            }
            if (MonumentsService.isMonumentOnBoard(game, p1, "titans_monument")
                    && MonumentsService.isMonumentReady(game, p1, "titans_monument")) {
                compButtons.add(MonumentsPoKButtonHandler.getScepterButton(p1));
            }
            if (MonumentsService.isMonumentOnBoard(game, p1, "mortheus_monument")
                    && MonumentsService.isMonumentReady(game, p1, "mortheus_monument")) {
                compButtons.add(MonumentsDSButtonHandler.getMirrorforgeButton(p1));
            }
        }

        // Get Relic
        if (p1.enoughFragsForRelic()
                || !TheodisiMonumentsHandler.getAsterithRelicButtons(game, p1).isEmpty()) {
            Button getRelicButton = Buttons.green(
                    factionChecker + prefix + "getRelic_", Msg.of("common.actionMenu.get.button"), Lang.of(game));
            if (p1.hasAbility("a_new_edifice")) {
                getRelicButton = Buttons.green(
                        factionChecker + prefix + "getRelic_", Msg.of("turn.actionMenu.explore.button"), Lang.of(game));
            }
            compButtons.add(getRelicButton);
        } else {
            Button arcanumCommanderRelicButton = ArcanumLeadersHandler.getArcanumCommanderGetRelicButton(game, p1);
            if (arcanumCommanderRelicButton != null) {
                compButtons.add(arcanumCommanderRelicButton);
            }
        }

        // ACs
        if (!IsPlayerElectedService.isPlayerElected(game, p1, "censure")
                && !IsPlayerElectedService.isPlayerElected(game, p1, "absol_censure")) {
            List<Button> acButtons = ActionCardHelper.getActionPlayActionCardButtons(p1);
            compButtons.addAll(acButtons);
        }

        // absol
        if (IsPlayerElectedService.isPlayerElected(game, p1, "absol_minswar")
                && !game.getStoredValue("absolMOW").contains(p1.getFaction())) {
            Button absolButton = Buttons.gray(
                    factionChecker + prefix + "absolMOW_", Msg.of("turn.actionMenu.minister.button"), Lang.of(game));
            compButtons.add(absolButton);
        }
        // Generic
        Button genButton = Buttons.gray(
                factionChecker + prefix + "generic_", Msg.of("turn.actionMenu.generic.button"), Lang.of(game));
        compButtons.add(genButton);
        compButtons.add(Buttons.cancelDeleteButtons(Lang.of(game)));

        return compButtons;
    }

    private static String copyAgentLabel(Game game, String leaderName, String faction) {
        return abbreviate(
                Msg.of("turn.actionMenu.copy")
                        .with("leader", leaderName)
                        .with(
                                "faction",
                                Mapper.getLocalizedText()
                                        .field(
                                                ModelType.FACTION,
                                                faction.toLowerCase(),
                                                "shortName",
                                                faction,
                                                Lang.of(game)))
                        .build(game),
                80);
    }

    public static boolean shouldExhaustBreakthroughOnPress(String breakthroughID) {
        return !"scrapyardbt".equalsIgnoreCase(breakthroughID);
    }

    @ButtonHandler("componentActionRes_")
    public static void resolvePressedCompButton(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        String prefix = "componentActionRes_";
        String factionChecker = p1.factionButtonChecker();
        buttonID = buttonID.replace(prefix, "");

        String firstPart = buttonID.substring(0, buttonID.indexOf('_'));
        buttonID = buttonID.replace(firstPart + "_", "");
        TurnActionLog.recordComponent(game, firstPart);

        switch (firstPart) {
            case "tech" -> {
                // DEPRECATED: uses the "exhaustTech_" stack of ButtonListener: `else if
                // (buttonID.startsWith("exhaustTech_"))`
            }
            case "vaettirSacrifice" -> VaettirTechHandler.offerYggdrasilsSacrifice(event, game, p1);
            case "leader" -> {
                if (!Mapper.isValidLeader(buttonID)) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("turn.actionMenu.missingLeader").build(game));
                    return;
                }
                if (buttonID.contains("agent")) {
                    List<String> leadersThatNeedSpecialSelection = List.of(
                            "arborecagent",
                            "naaluagent",
                            "muaatagent",
                            "xxchaagent",
                            "onyxxaagent",
                            "axisagent",
                            "bentoragent",
                            "kolumeagent",
                            "crimsonagent",
                            "redcreussagent",
                            "kryxosagent",
                            "ardentiaagent",
                            "aeternaagent",
                            "veyloragent",
                            "vanguardagent",
                            "sarcosaagent",
                            "stonebornagentdormant",
                            "stonebornagentunleashed",
                            "ironagent",
                            "bloomagent",
                            "migoagent",
                            "deepagent");
                    if (leadersThatNeedSpecialSelection.contains(buttonID)) {
                        List<Button> buttons = ButtonHelper.getButtonsForAgentSelection(game, buttonID);
                        String message = Msg.of("turn.actionMenu.agent")
                                .withPlayer(p1, PlayerForm.UNFOGGED)
                                .build(game);
                        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                    } else {
                        AgentLifecycle.press(buttonID, event, game, p1);
                    }
                } else if (buttonID.contains("hero")) {
                    PlayHeroService.playHero(
                            event, game, p1, p1.getLeader(buttonID).orElse(null));
                } else {
                    LeaderModel leaderModel = Mapper.getLeader(buttonID);
                    if (leaderModel != null) {
                        SpringContext.getBean(CombatReplayService.class)
                                .mirrorLeaderPlayed(
                                        game,
                                        p1,
                                        leaderModel.getAlias(),
                                        event.getChannel().getName());
                    }
                }
            }
            case "relic" -> resolveRelicComponentAction(game, p1, event, buttonID);
            case "pn" -> PromissoryNoteHelper.resolvePNPlay(buttonID, p1, game, event);
            case "ability" -> {
                GameEventService.commit(game, GameEventType.CARD_PLAY_ABILITY, p1, Map.of("cardId", buttonID));
                game.setStoredValue(
                        "currentActionSummary" + p1.getFaction(),
                        game.getStoredValue("currentActionSummary" + p1.getFaction()) + " Used the " + buttonID
                                + " ability.");
                if ("starForge".equalsIgnoreCase(buttonID)) {

                    List<Tile> tiles =
                            CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p1, UnitType.Warsun);
                    if (game.isTwilightsFallMode()) {
                        tiles = ButtonHelper.getTilesWithShipsInTheSystem(p1, game);
                    }
                    List<Button> buttons = new ArrayList<>();
                    String message = Msg.of("turn.actionMenu.forge")
                            .withPlayer(p1, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game);
                    for (Tile tile : tiles) {
                        Button starTile = Buttons.green(
                                "starforgeTile_" + tile.getPosition(), tile.getRepresentationForButtons(game, p1));
                        buttons.add(starTile);
                    }
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                } else if ("borrowedAuthority".equalsIgnoreCase(buttonID)) {
                    ArdentiaAbilityHandler.startBorrowedAuthority(event, p1, game);
                } else if ("classifiedDevelopments".equalsIgnoreCase(buttonID)) {
                    List<Button> buttons = ButtonHelperAbilities.getSuperWeaponButtonsPart1(p1, game);
                    String message = Msg.of("turn.actionMenu.place")
                            .withPlayer(p1, PlayerForm.REPRESENTATION)
                            .build(game);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                } else if ("Contraband".equalsIgnoreCase(buttonID)) {
                    String message = Msg.of("turn.actionMenu.auction").build(game);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "beginAuction_relic",
                            Msg.of("turn.actionMenu.relic.button"),
                            Lang.of(game),
                            ExploreEmojis.Relic));
                    buttons.add(Buttons.blue(
                            "beginAuction_tech", Msg.of("turn.actionMenu.factionTech.button"), Lang.of(game)));
                    p1.addExhaustedAbility("contraband_auction");
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                } else if ("orbitalDrop".equalsIgnoreCase(buttonID)) {
                    String successMessage = Msg.of("turn.componentAction.orbitalDrop.spent")
                            .with("emoji", p1.getFactionEmoji())
                            .with("sol", Arg.emoji(FactionEmojis.Sol))
                            .with("before", String.valueOf(p1.getStrategicCC()))
                            .with("after", String.valueOf(p1.getStrategicCC() - 1))
                            .build(game);
                    if (!p1.hasRelicReady("emelpar")) {
                        p1.setStrategicCC(p1.getStrategicCC() - 1);
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(
                                p1,
                                game,
                                event,
                                Msg.of("turn.muaat.reason.orbitalDrop")
                                        .with("faction", Arg.emoji(FactionEmojis.Sol))
                                        .with("ability", Arg.model(ModelType.ABILITY, "orbital_drop")));
                    } else {
                        p1.addExhaustedRelic("emelpar");
                        successMessage = Msg.of("turn.componentAction.orbitalDrop.scepter")
                                .with("emoji", p1.getFactionEmoji())
                                .with("relic", RelicHelper.sillySpelling())
                                .build(game);
                    }
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), successMessage);
                    String message = Msg.of("turn.actionMenu.infantry").build(game);
                    List<Button> buttons = new ArrayList<>(
                            Helper.getPlanetPlaceUnitButtons(p1, game, "2gf", "placeOneNDone_skipbuildorbital"));
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                } else if ("tyrisCommanderMech".equalsIgnoreCase(buttonID)) {
                    TyrisLeaderHandler.resolveMechAction(p1, game, event);
                } else if ("mutineers".equalsIgnoreCase(buttonID)) {
                    String factionEmoji = p1.getFactionEmoji();
                    String successMessage = factionEmoji + " spent 1 strategy token using "
                            + FactionEmojis.sarcosa + "**Mutineers** (" + (p1.getStrategicCC()) + "->"
                            + (p1.getStrategicCC() - 1) + ")";
                    if (!p1.hasRelicReady("emelpar")) {

                        p1.setStrategicCC(p1.getStrategicCC() - 1);
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(
                                p1, game, event, FactionEmojis.Sol + " **Mutineers**");
                    } else {
                        p1.addExhaustedRelic("emelpar");
                        successMessage =
                                factionEmoji + " used the _" + RelicHelper.sillySpelling() + "_ to **Mutineers**.";
                    }
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), successMessage);
                    String message = Msg.of("turn.actionMenu.replace").build(game);
                    List<Button> buttons = ButtonHelperAbilities.getTilesToMutineers(game, p1);
                    BlindSelectionService.filterForBlindPositionSelection(
                            game, p1, buttons, p1.factionButtonChecker() + "mutineersStep2");
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                } else if ("muaatFS".equalsIgnoreCase(buttonID)) {
                    String successMessage = infernoSpent(game, p1);
                    p1.setStrategicCC(p1.getStrategicCC() - 1);
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(
                            p1,
                            game,
                            event,
                            Msg.of("turn.muaat.reason.inferno")
                                    .with("faction", Arg.emoji(FactionEmojis.Muaat))
                                    .with("unitEmoji", Arg.emoji(UnitEmojis.flagship))
                                    .with("unit", Arg.model(ModelType.UNIT, "muaat_flagship")));
                    List<Tile> tiles =
                            CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p1, UnitType.Flagship);
                    Tile tile = tiles.getFirst();
                    List<Button> buttons = StartTurnService.getStartOfTurnButtons(p1, game, true, event);
                    AddUnitService.addUnits(event, tile, game, p1.getColor(), "cruiser");
                    successMessage += Msg.of("turn.componentAction.inferno.produced")
                            .with("cruiser", Arg.emoji(UnitEmojis.cruiser))
                            .with("system", tile.getRepresentationForButtons(game, p1))
                            .build(game);
                    MessageHelper.sendMessageToChannel(event.getChannel(), successMessage);
                    TurnMessages.sendEndTurnPrompt(
                            event.getChannel(), p1, TurnMessages.endTurnPromptAnotherAction(), buttons);
                    ButtonHelper.deleteMessage(event);
                } else if ("muaatFSsigma".equalsIgnoreCase(buttonID)) {
                    String successMessage = infernoSpent(game, p1);
                    p1.setStrategicCC(p1.getStrategicCC() - 1);
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(
                            p1,
                            game,
                            event,
                            "built with " + FactionEmojis.Muaat + " " + UnitEmojis.flagship + "The Inferno");
                    List<Button> buttons = StartTurnService.getStartOfTurnButtons(p1, game, true, event);
                    successMessage += Msg.of("turn.actionMenu.units").build(game);
                    MessageHelper.sendMessageToChannel(event.getChannel(), successMessage);
                    TurnMessages.sendEndTurnPrompt(
                            event.getChannel(), p1, TurnMessages.endTurnPromptAnotherAction(), buttons);
                    ButtonHelper.deleteMessage(event);
                } else if ("lanefirMech".equalsIgnoreCase(buttonID)) {
                    String message3 = Msg.of("turn.actionMenu.mech").build(game);
                    List<Button> buttons = new ArrayList<>(
                            Helper.getPlanetPlaceUnitButtons(p1, game, "mech", "placeOneNDone_skipbuild"));
                    MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message3, buttons);
                    String message2 = Msg.of("turn.actionMenu.fragment").build(game) + " ";
                    List<Button> purgeFragButtons = new ArrayList<>();
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.CULTURAL) > 0) {
                        Button transact = Buttons.blue(
                                factionChecker + "purge_Frags_CRF_1",
                                Msg.of("status.secret.cultural.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.INDUSTRIAL) > 0) {
                        Button transact = Buttons.green(
                                factionChecker + "purge_Frags_IRF_1",
                                Msg.of("status.secret.industrial.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.HAZARDOUS) > 0) {
                        Button transact = Buttons.red(
                                factionChecker + "purge_Frags_HRF_1",
                                Msg.of("status.secret.hazardous.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.FRONTIER) > 0) {
                        Button transact = Buttons.gray(
                                factionChecker + "purge_Frags_URF_1",
                                Msg.of("status.secret.frontier.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    purgeFragButtons.addAll(
                            ButtonHelperExplore.getSupermassiveFragmentPurgeButtons(p1, factionChecker));
                    purgeFragButtons.addAll(
                            TheodisiMonumentsHandler.getAsterithPurgeButtons(game, p1, purgeFragButtons));
                    Button transact3 = Buttons.red(
                            factionChecker + "deleteButtons", Msg.of("status.secret.finish.button"), Lang.of(game));
                    purgeFragButtons.add(transact3);
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(), message2, purgeFragButtons);
                    List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(p1, game, true, event);
                    TurnMessages.sendEndTurnPrompt(
                            event.getChannel(), p1, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
                } else if ("fabrication".equalsIgnoreCase(buttonID)) {
                    String message = Msg.of("turn.actionMenu.fragment").build(game) + " ";
                    List<Button> purgeFragButtons = new ArrayList<>();
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.CULTURAL) > 0) {
                        Button transact = Buttons.blue(
                                factionChecker + "purge_Frags_CRF_1",
                                Msg.of("status.secret.cultural.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.INDUSTRIAL) > 0) {
                        Button transact = Buttons.green(
                                factionChecker + "purge_Frags_IRF_1",
                                Msg.of("status.secret.industrial.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.HAZARDOUS) > 0) {
                        Button transact = Buttons.red(
                                factionChecker + "purge_Frags_HRF_1",
                                Msg.of("status.secret.hazardous.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(p1, Constants.FRONTIER) > 0) {
                        Button transact = Buttons.gray(
                                factionChecker + "purge_Frags_URF_1",
                                Msg.of("status.secret.frontier.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    purgeFragButtons.addAll(
                            ButtonHelperExplore.getSupermassiveFragmentPurgeButtons(p1, factionChecker));
                    purgeFragButtons.addAll(
                            TheodisiMonumentsHandler.getAsterithPurgeButtons(game, p1, purgeFragButtons));
                    Button transact2 = Buttons.green(
                            factionChecker + "gain_CC", Msg.of("common.gain1CommandToken.button"), Lang.of(game));
                    purgeFragButtons.add(transact2);
                    Button transact3 = Buttons.red(
                            factionChecker + "finishComponentAction",
                            Msg.of("turn.actionMenu.finish.button"),
                            Lang.of(game));
                    purgeFragButtons.add(transact3);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, purgeFragButtons);
                    DSHelperBreakthroughs.doLanefirBtCheck(game, p1);
                } else if ("stallTactics".equalsIgnoreCase(buttonID)) {
                    List<Button> acButtons = ActionCardHelper.getDiscardActionCardButtons(p1, true);
                    DeepgloomService.spendOneDebt(game, p1, "stall_tactics");
                    if (!acButtons.isEmpty()) {
                        MessageHelper.sendMessageToChannel(
                                p1.getCorrectChannel(),
                                Msg.of("turn.actionMenu.stall")
                                        .withPlayer(p1, PlayerForm.REPRESENTATION)
                                        .build(game));
                        MessageHelper.sendMessageToChannelWithButtons(
                                p1.getCardsInfoThread(),
                                Msg.of("turn.actionMenu.discard")
                                        .withPlayer(p1, PlayerForm.UNFOGGED)
                                        .build(game),
                                acButtons);
                    } else {
                        MessageHelper.sendMessageToChannel(
                                p1.getCardsInfoThread(),
                                Msg.of("turn.actionMenu.noCard")
                                        .withPlayer(p1, PlayerForm.REPRESENTATION)
                                        .build(game));
                    }
                } else if ("mantlecracking".equalsIgnoreCase(buttonID)) {
                    List<Button> buttons = ButtonHelperAbilities.getMantleCrackingButtons(p1, game);
                    String message = Msg.of("turn.actionMenu.mantle").build(game);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                } else if ("meditation".equalsIgnoreCase(buttonID)) {
                    if (p1.getStrategicCC() > 0) {
                        String successMessage =
                                p1.getRepresentationUnfogged() + " spent 1 command token from their strategy pool ("
                                        + (p1.getStrategicCC()) + "->" + (p1.getStrategicCC() - 1) + ")";
                        p1.setStrategicCC(p1.getStrategicCC() - 1);
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(
                                p1, game, event, "used " + FactionEmojis.kolume + " **Meditation**");
                        MessageHelper.sendMessageToChannel(event.getMessageChannel(), successMessage);
                    } else {
                        String successMessage = p1.getRepresentationUnfogged() + " exhausted the _"
                                + RelicHelper.sillySpelling() + "_.";
                        p1.addExhaustedRelic("emelpar");
                        MessageHelper.sendMessageToChannel(event.getMessageChannel(), successMessage);
                    }
                    String message = Msg.of("turn.actionMenu.ready").build(game);
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(), message, ButtonHelper.getAllTechsToReady(p1));
                    List<Button> buttons = StartTurnService.getStartOfTurnButtons(p1, game, true, event);
                    TurnMessages.sendEndTurnPrompt(
                            event.getChannel(), p1, TurnMessages.endTurnPromptAnotherAction(), buttons);
                }
            }
            case "getRelic" -> {
                String message = Msg.of("turn.actionMenu.fragments").build(game) + " ";
                List<Button> purgeFragButtons = new ArrayList<>();
                int culturalFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.CULTURAL);
                int industrialFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.INDUSTRIAL);
                int hazardousFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.HAZARDOUS);
                int frontierFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.FRONTIER);
                int supermassiveCultural = ButtonHelperExplore.getSupermassiveFragmentCount(p1, Constants.CULTURAL);
                int supermassiveIndustrial = ButtonHelperExplore.getSupermassiveFragmentCount(p1, Constants.INDUSTRIAL);
                int supermassiveHazardous = ButtonHelperExplore.getSupermassiveFragmentCount(p1, Constants.HAZARDOUS);
                int supermassiveFrontier = ButtonHelperExplore.getSupermassiveFragmentCount(p1, Constants.FRONTIER);
                int numToBeat = 2 - frontierFragments - supermassiveFrontier;
                if (game.isAgeOfExplorationMode()) {
                    numToBeat -= 1;
                }
                if ((p1.hasAbility("fabrication") || p1.getPromissoryNotes().containsKey("bmf"))) {
                    numToBeat -= 1;
                    if (p1.getPromissoryNotes().containsKey("bmf") && game.getPNOwner("bmf") != p1) {
                        Button transact = Buttons.blue(
                                factionChecker + "resolvePNPlay_bmfNotHand",
                                Msg.of("turn.actionMenu.forgery.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                }
                if (culturalFragments + supermassiveCultural > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveCultural + 1);
                            (x < culturalFragments + 1 && x < 4);
                            x++) {
                        Button transact = Buttons.blue(
                                factionChecker + "purge_Frags_CRF_" + x,
                                Msg.of("common.actionMenu.cultural.button").with("count", x),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                }
                if (industrialFragments + supermassiveIndustrial > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveIndustrial + 1);
                            (x < industrialFragments + 1 && x < 4);
                            x++) {
                        Button transact = Buttons.green(
                                factionChecker + "purge_Frags_IRF_" + x,
                                Msg.of("common.actionMenu.industrial.button").with("count", x),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                }
                if (hazardousFragments + supermassiveHazardous > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveHazardous + 1);
                            (x < hazardousFragments + 1 && x < 4);
                            x++) {
                        Button transact = Buttons.red(
                                factionChecker + "purge_Frags_HRF_" + x,
                                Msg.of("common.actionMenu.hazardous.button").with("count", x),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                }

                if (frontierFragments > 0) {
                    for (int x = 1; x < frontierFragments + 1; x++) {
                        Button transact = Buttons.gray(
                                factionChecker + "purge_Frags_URF_" + x,
                                Msg.of("common.actionMenu.frontier.button").with("count", x),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                }
                purgeFragButtons.addAll(ButtonHelperExplore.getSupermassiveFragmentPurgeButtons(p1, factionChecker));
                TheodisiMonumentsHandler.addAsterithRelicPurgeButtons(game, p1, purgeFragButtons);
                Button transact2 = Buttons.red(
                        factionChecker + "drawRelicFromFrag",
                        Msg.of("common.finishPurgingDrawRelic.button"),
                        Lang.of(game));
                if (p1.hasAbility("a_new_edifice")) {
                    transact2 = Buttons.red(
                            factionChecker + "drawRelicFromFrag",
                            Msg.of("turn.actionMenu.finishExplore.button"),
                            Lang.of(game));
                }
                purgeFragButtons.add(transact2);
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, purgeFragButtons);
            }
            case "generic" -> {
                GameEventService.commit(game, GameEventType.CARD_PLAY_ABILITY, p1, Map.of("cardId", "generic"));
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("turn.actionMenu.generic").build(game));
            }
            case "absolMOW" -> {
                String factionEmoji = p1.getFactionEmoji();
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        factionEmoji
                                + " is exhausting the _Minister of War_ agenda and spending a command token from their strategy pool to remove 1 command token from the game board.");
                if (p1.getStrategicCC() > 0) {
                    p1.setStrategicCC(p1.getStrategicCC() - 1);
                    int previousCC = p1.getStrategicCC() + 1;
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            factionEmoji
                                    + ", you previously had " + StringHelper.pluralize(previousCC, "command token")
                                    + " in your strategy pool and now you have " + p1.getStrategicCC() + ".");
                    ButtonHelperCommanders.resolveMuaatCommanderCheck(p1, game, event);
                }
                List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(p1, game, event, "absol");
                MessageChannel channel = p1.getCorrectChannel();
                MessageHelper.sendMessageToChannelWithButtons(
                        channel, Msg.of("common.actionMenu.remove").build(game), buttons);
                game.setStoredValue("absolMOW", p1.getFaction());
            }
            case "actionCards" -> {
                String secretScoreMsg =
                        Msg.of("common.clickBelowPlayActionCard").build(game);
                List<Button> acButtons = ActionCardHelper.getActionPlayActionCardButtons(p1);
                acButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));
                List<MessageCreateData> messageList =
                        MessageHelper.getMessageCreateDataObjects(secretScoreMsg, acButtons);
                for (MessageCreateData message : messageList) {
                    event.getHook()
                            .setEphemeral(true)
                            .sendMessage(message)
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                }
            }
            case "doStarCharts" -> {
                ButtonHelper.purge2StarCharters(p1, game);
                DiscordantStarsHelper.drawBlueBackTiles(event, game, p1, 1);
            }
            case "doMutagens" -> MutagenService.resolveMutagenPurge(event, game, p1, false);
            case "doVolatileMutagenics" -> MutagenService.resolveMutagenPurge(event, game, p1, true);
            case "stellarAtomicsAction" -> {
                game.unscorePublicObjective(p1.getUserID(), game.revealedIndex(CustomObjective.STELLAR_ATOMICS));
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("turn.componentAction.atomics.removed")
                                .with("emoji", p1.getFactionEmoji())
                                .build(game));
                List<Button> buttons = new ArrayList<>();
                if (game.isFowMode()) {
                    // The player step was already fog-aware, but step 2 then listed that player's whole
                    // holding list. Skip it and offer the planets this player knows about instead.
                    buttons = PlanetTargetService.targetButtons(game, p1, atomicsSpec(game), buttons);
                } else {
                    for (Player p2 : game.getRealPlayersNDummies()) {
                        if (p2 == p1) {
                            continue;
                        }
                        Button button = Buttons.gray(
                                "atomicsStep2_" + p2.getFaction(),
                                p2.getFactionModel().getShortName());
                        String factionEmojiString = p2.getFactionEmoji();
                        button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                        buttons.add(button);
                    }
                }
                ButtonHelper.deleteMessage(event);
                MessageHelper.sendMessageToChannelWithButtons(
                        p1.getCorrectChannel(),
                        Msg.of("turn.componentAction.atomics.choosePlayer")
                                .withPlayer(p1, PlayerForm.UNFOGGED)
                                .build(game),
                        buttons);
            }
            case "mercenariesForHireAction" -> {
                if (p1.getTg() < 3) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("turn.componentAction.donTThreeTradeGoods").build(game));
                    return;
                }
                String leaderID = game.getStoredValue("mercCommander");
                if (!leaderID.isEmpty()) {
                    p1.setTg(p1.getTg() - 3);
                    MessageHelper.sendMessageToChannel(
                            p1.getCorrectChannel(),
                            Msg.of("turn.mercenaries.paid")
                                    .withPlayer(p1, PlayerForm.UNFOGGED)
                                    .build(game));
                    p1.addLeader(leaderID);
                    game.addFakeCommander(leaderID);
                    MessageHelper.sendMessageToChannel(
                            p1.getCorrectChannel(),
                            Msg.of("turn.mercenaries.hired")
                                    .withPlayer(p1, PlayerForm.REPRESENTATION)
                                    .with("name", Mapper.getLeader(leaderID).localizedName(Lang.of(game)))
                                    .build(game));
                    UnlockLeaderService.unlockLeader(leaderID, game, p1);
                    game.setStoredValue("mercCommander", UnusedCommanderHelper.getUnusedCommander(game));
                    if (!game.getStoredValue("mercCommander").isEmpty()) {
                        LeaderModel led = Mapper.getLeader(game.getStoredValue("mercCommander"));
                        if (led != null) {
                            MessageHelper.sendMessageToChannelWithEmbed(
                                    game.getActionsChannel(),
                                    Msg.of("turn.mercenaries.next")
                                            .with("ping", game.getPing())
                                            .build(game),
                                    led.getRepresentationEmbed(false, true, false, false, false, Lang.of(game)));
                        }
                    } else {
                        MessageHelper.sendMessageToChannel(
                                p1.getCorrectChannel(),
                                Msg.of("turn.actionMenu.mercenaries").build(game));
                    }
                } else {
                    MessageHelper.sendMessageToChannel(
                            p1.getCorrectChannel(),
                            Msg.of("common.yinAscendant.none")
                                    .withPlayer(p1, PlayerForm.REPRESENTATION)
                                    .build(game));
                }
            }
            case "exhaustBT" -> {
                String btID = buttonID;
                if (shouldExhaustBreakthroughOnPress(btID)) {
                    if (!game.isTwilightsFallMode()) {
                        BreakthroughModel btModel = Mapper.getBreakthrough(btID);
                        p1.getBreakthroughExhausted().put(btID, true);
                        String message = p1.getRepresentation() + " exhausted _" + btModel.getName() + "_.";
                        MessageHelper.sendMessageToChannelWithEmbed(
                                event.getMessageChannel(), message, btModel.getRepresentationEmbed());
                    } else {
                        p1.exhaustTech("tf-" + btID);
                    }
                }
                boolean implemented = TeHelperBreakthroughs.handleBreakthroughExhaust(event, game, p1, buttonID);

                if (!implemented) {
                    String unimplemented = Msg.of("turn.actionMenu.manual").build(game);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), unimplemented);
                }
            }
            case "doTotalWarPoint" -> {
                ButtonHelperActionCards.decrease10CommsinHS(p1, game);
                int remaining = ButtonHelperActionCards.getAllCommsInHS(p1, game);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        p1.getFactionEmoji()
                                + " has used to the _Total War_ ability to spend 10 commodities from their home planets to score 1 victory point."
                                + " They have " + remaining + " commodit" + (remaining == 1 ? "y" : "ies")
                                + " remaining.");
                String customPOName = game.customPONameFor(p1, "Total War VPs");
                int vp = 1;
                if (game.getCustomPublicVP().containsKey(customPOName)) {
                    vp = game.getCustomPublicVP().get(customPOName) + 1;
                    game.removeCustomPO(customPOName);
                }
                Integer poIndex = game.addCustomPO(customPOName, vp);
                game.scorePublicObjective(p1.getUserID(), poIndex);
                Helper.checkEndGame(game, p1);
            }
            case "turnInBounty" -> {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("turn.actionMenu.claim")
                                .with("player", p1.getFactionEmoji())
                                .build(game));
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.blue(
                        "redeemBounty_6tg", Msg.of("turn.actionMenu.trade.button"), Lang.of(game), MiscEmojis.tg));
                buttons.add(Buttons.green("redeemBounty_vp", Msg.of("turn.actionMenu.point.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannel(
                        p1.getCorrectChannel(),
                        Msg.of("common.actionMenu.reward")
                                .withPlayer(p1, PlayerForm.REPRESENTATION)
                                .build(game),
                        buttons);
                Tile tile = getTilePlayerCanTurnInBounty(game, p1);
                tile.getSpaceUnitHolder().removeAllGalvanize();
            }
        }

        if (!firstPart.contains("ability") && !firstPart.contains("getRelic") && !firstPart.contains("pn")) {
            serveNextComponentActionButtons(event, game, p1);
        }
        ButtonHelper.deleteMessage(event);
    }

    /** Shared by the fog list and by resolution, so a blind-typed target obeys the same rules. */
    public static PlanetTargetSpec atomicsSpec(Game game) {
        return PlanetTargetSpec.of("atomicsStep3_" + BlindSelectionService.TBD_FACTION)
                .excludingSelf()
                .where(p -> !p.isSpaceStation(game)
                        && game.getTileFromPlanet(p.getName()) != null
                        && !game.getTileFromPlanet(p.getName()).isHomeSystem(game));
    }

    // Non-fog only - the fog path goes straight from the component action to Step 3.
    public static Tile getTilePlayerCanTurnInBounty(Game game, Player player) {
        Tile tile = null;
        for (Tile tile2 : game.getTileMap().values()) {
            if (tile2.getSpaceUnitHolder().getGalvanizedUnitCount(player.getColorID()) > 0) {
                if (tile2.isMecatol(game)
                        || player.getHomeSystemTile() == tile2
                        || ("sol".equalsIgnoreCase(player.getFaction())
                                && ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)
                                        .contains(tile2))) {
                    return tile;
                }
            }
        }

        return tile;
    }

    @ButtonHandler("redeemBounty_")
    public static void redeemBounty(Player p1, Game game, ButtonInteractionEvent event, String buttonID) {
        String reward = buttonID.split("_")[1];
        switch (reward) {
            case "vp" -> {
                String customPOName = game.customPONameFor(p1, "Bounty VPs");
                int vp = 1;
                if (game.getCustomPublicVP().containsKey(customPOName)) {
                    vp = game.getCustomPublicVP().get(customPOName) + 1;
                    game.removeCustomPO(customPOName);
                }
                Integer poIndex = game.addCustomPO(customPOName, vp);
                game.scorePublicObjective(p1.getUserID(), poIndex);
                Helper.checkEndGame(game, p1);
                MessageHelper.sendMessageToChannel(
                        p1.getCorrectChannel(), p1.getRepresentationNoPing() + " gained a VP.");
            }
            default -> {
                p1.gainTG(6, true);
                MessageHelper.sendMessageToChannel(
                        p1.getCorrectChannel(), p1.getRepresentationNoPing() + " gained 6 tg.");
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("atomicsStep2_")
    public static void resolveAtomicsStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getPlanets()) {
            Tile tile = game.getTileFromPlanet(planet);
            Planet uH = game.getUnitHolderFromPlanet(planet);
            if (tile != null && uH != null && !tile.isHomeSystem(game) && !uH.isSpaceStation()) {
                buttons.add(Buttons.gray(
                        "atomicsStep3_" + p2.getFaction() + "_" + planet,
                        Helper.getPlanetRepresentation(planet, game)));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("turn.componentAction.atomics.choosePlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("atomicsStep3_")
    public static void resolveAtomicsStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, atomicsSpec(game))) return;
        // Spec passed so "not a home system, not a space station" is enforced for blind-typed targets too.
        var target = PlanetTargetService.resolve(game, player, buttonID, atomicsSpec(game), null);
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Player p2 = target.owner();
        String planet = target.planetId();
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        String englishPlanetRep = Helper.getPlanetRepresentation(planet, game, SupportedLanguage.EN);
        ButtonHelper.deleteMessage(event);

        if (p2.hasAbility("data_recovery")) {
            ButtonHelperAbilities.dataRecovery(p2, game, event, "dataRecovery_" + player.getColor());
        }
        if (!game.isFowMode() && game.isStellarAtomicsMode()) {
            DisasterWatchHelper.postTileInDisasterWatch(
                    game,
                    event,
                    game.getTileFromPlanet(planet),
                    1,
                    player.getRepresentationUnfogged() + " is about to unleash the power of the atom upon "
                            + englishPlanetRep + " in " + game.getName() + ".");
        }
        DestroyUnitService.destroyAllUnits(
                event, game.getTileFromPlanet(planet), game, game.getUnitHolderFromPlanet(planet), false);
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("turn.componentAction.atomics.destroyedFog")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("planet", planetRep)
                            .build(game));
            MessageHelper.sendMessageToChannel(
                    p2.getCorrectChannel(),
                    Msg.of("turn.componentAction.atomics.nukedFog")
                            .withPlayer(p2, PlayerForm.UNFOGGED)
                            .with("planet", planetRep)
                            .build(game));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("turn.componentAction.atomics.nuked")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("planet", planetRep)
                            .with("owner", Arg.player(p2, PlayerForm.UNFOGGED))
                            .build(game));
            if (game.isStellarAtomicsMode()) {
                DisasterWatchHelper.postTileInDisasterWatch(
                        game, event, game.getTileFromPlanet(planet), 0, englishPlanetRep + ", post war crimes.");
            }
        }
    }

    private static void resolveRelicComponentAction(
            Game game, Player player, ButtonInteractionEvent event, String relicID) {
        GameEventService.commit(game, GameEventType.CARD_PLAY_RELIC, player, Map.of("cardId", relicID));
        if (!Mapper.isValidRelic(relicID) || !player.hasRelic(relicID)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("turn.componentAction.invalidRelicOrPlayerDoes")
                            .with("relicID", String.valueOf(relicID))
                            .build(game));
            return;
        }
        if (MutagenService.isMutagen(relicID)) {
            MutagenService.resolveMutagenPurge(event, game, player, false);
            return;
        }
        if ("volatile_mutagenics".equals(relicID)) {
            MutagenService.resolveMutagenPurge(event, game, player, true);
            return;
        }
        if (ThirtyKRelics.handlesComponentAction(relicID)) {
            ThirtyKRelics.resolveComponentAction(game, player, event, relicID);
            return;
        }
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " Used the "
                        + Mapper.getRelic(relicID).getName() + " relic.");
        String purgeOrExhaust = "purged";
        boolean discardedArtifact = false;
        List<String> juniorRelics = List.of("titanprototype", "absol_jr");
        if (juniorRelics.contains(relicID)) { // EXHAUST THE RELIC
            List<Button> buttons2 = AgendaRiderHelper.getPlayerOutcomeButtons(game, null, "jrResolution", null);
            player.addExhaustedRelic(relicID);
            purgeOrExhaust = "exhausted";
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), Msg.of("turn.actionMenu.target").build(game), buttons2);

            // OFFER TCS
            for (Player p2 : game.getRealPlayers()) {
                if (p2.hasTech("tcs") && !p2.getExhaustedTechs().contains("tcs")) {
                    List<Button> buttons3 = new ArrayList<>();
                    buttons3.add(Buttons.green(
                            "exhaustTCS_" + relicID + "_" + player.getFaction(),
                            Msg.of("turn.componentAction.tcs.button").with("relic", relicID),
                            Lang.of(game)));
                    buttons3.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    String msg = Msg.of("turn.componentAction.tcs.prompt")
                            .withPlayer(p2, PlayerForm.UNFOGGED)
                            .with("relic", relicID)
                            .build(game);
                    MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), msg, buttons3);
                }
            }
        } else if ("circletofthevoid".equalsIgnoreCase(relicID)) {
            player.addExhaustedRelic(relicID);
            purgeOrExhaust = "exhausted";
            List<Button> buttons2 = ButtonHelperActionCards.getCircletButtons(game, player);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Msg.of("turn.actionMenu.frontier").build(game),
                    buttons2);
        } else if ("endurance_steroids".equalsIgnoreCase(relicID)) {
            player.addExhaustedRelic(relicID);
            purgeOrExhaust = "exhausted";
            List<Button> buttons2 = ButtonHelper.getGainCCButtons(player);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Msg.of("turn.actionMenu.endurance").build(game),
                    buttons2);
        } else if ("the_incursion_gate".equalsIgnoreCase(relicID)) {
            player.addExhaustedRelic(relicID);
            purgeOrExhaust = "exhausted";
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
            Button DoneExhausting = Buttons.doneExhaustingPlanetsFinishComponentAction(Lang.of(game));
            buttons.add(DoneExhausting);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("turn.actionMenu.exhaustManual").build(game),
                    buttons);
        } else if ("ancient_radar".equalsIgnoreCase(relicID)) {
            List<Button> buttons = LostLegaciesRelicHandler.getAncientRadarPlanets(event, game, player);
            if (buttons.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationNoPing() + " has no eligible planets for _Ancient Radar_.");
                return;
            }
            player.addExhaustedRelic(relicID);
            purgeOrExhaust = "exhausted";
            String message = player.getRepresentationNoPing()
                    + ", please choose a non-home planet for _Ancient Radar_ to explore once as each planet trait.";
            String buttonPrefix = player.factionButtonChecker() + "exploreAncientRadar_";
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), message, NewStuffHelper.buttonPagination(buttons, buttonPrefix, 0));

        } else if ("horn_of_the_abyss".equalsIgnoreCase(relicID)) {
            List<Button> buttons = LostLegaciesRelicHandler.getHornOfTheAbyssSystemButtons(game, player);
            if (buttons.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationNoPing() + " has no eligible system for _Horn of the Abyss_.");
                return;
            }
            player.addExhaustedRelic(relicID);
            purgeOrExhaust = "exhausted";
            String message = player.getRepresentationNoPing()
                    + ", please choose the system in which to place neutral ships with _Horn of the Abyss_.\n"
                    + "-# You may place neutral ships with a combined cost of 4 or less.";
            String buttonPrefix = player.factionButtonChecker() + "chooseHornOfTheAbyssSystem_";
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), message, NewStuffHelper.buttonPagination(buttons, buttonPrefix, 0));

        } else { // PURGE THE RELIC
            discardedArtifact = BlueReverieArtifactService.discardArtifact(game, player, relicID);
            if (!discardedArtifact) {
                player.removeRelic(relicID);
                player.removeExhaustedRelic(relicID);
            } else {
                purgeOrExhaust = "discarded";
            }
            if (!discardedArtifact && !"nanoforge".equals(relicID)) {
                DSHelperBreakthroughs.doLanefirBtCheck(game, player);
                OblivionUnitHandler.doOblivionMechCheck(game, player);
                StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
            }
        }

        RelicModel relicModel = Mapper.getRelic(relicID);
        String message = Msg.of("turn.componentAction.relic.used")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("action", purgeOrExhaust)
                .with("relic", relicModel.getName())
                .build(game);
        MessageHelper.sendMessageToChannelWithEmbed(
                event.getMessageChannel(), message, relicModel.getRepresentationEmbed(false, true));

        // SPECIFIC HANDLING //TODO: Move this shite to RelicPurge
        switch (relicID) {
            case "enigmaticdevice" -> {
                if (game.isTwilightsFallMode()) {
                    List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
                    Button DoneExhausting = Buttons.doneExhaustingPlanetsFinishComponentAction(Lang.of(game));
                    buttons.add(DoneExhausting);
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("turn.actionMenu.resources").build(game),
                            buttons);
                    List<String> factionTechs = new ArrayList<>();
                    factionTechs.add("antimatter");
                    factionTechs.add("wavelength");
                    player.getTechs().forEach(factionTechs::remove);
                    buttons = new ArrayList<>(factionTechs.stream()
                            .map(tech -> {
                                TechnologyModel model = Mapper.getTech(tech);
                                return Buttons.green(
                                        player.factionButtonChecker() + "getTech_" + tech + "__noPay",
                                        model.localizedName(Lang.of(game)),
                                        model.getCondensedReqsEmojis(true));
                            })
                            .toList());

                    if (buttons.isEmpty()) {
                        buttons = ButtonHelper.getGainCCButtons(player);
                        String message2 = Msg.of("turn.componentAction.enigmatic.bothTechs")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .with("tokens", player.getCCRepresentation())
                                .build(game);
                        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons);
                        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
                    } else {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Msg.of("turn.actionMenu.factionTech").build(game),
                                buttons);
                    }
                } else {
                    ButtonHelperActionCards.resolveResearch(game, player, event);
                    DeepAbilityHandler.offerEnergySiphon(player);
                }
            }
            case "codex", "absol_codex" -> ButtonHelper.offerCodexButtons(event, player, game);
            case "nanoforge", "absol_nanoforge", "baldrick_nanoforge" ->
                ButtonHelperRelics.offerNanoforgeButtons(player, game, event);
            case "decrypted_cartoglyph" -> DiscordantStarsHelper.drawBlueBackTiles(event, game, player, 3);
            case "throne_of_the_false_emperor" -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green("drawRelic", Msg.of("turn.actionMenu.draw.button"), Lang.of(game)));
                buttons.add(Buttons.blue("thronePoint", Msg.of("turn.actionMenu.scoreOther.button"), Lang.of(game)));
                buttons.add(Buttons.red("deleteButtons", Msg.of("turn.actionMenu.scoreOwn.button"), Lang.of(game)));
                message = Msg.of("turn.actionMenu.throne")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);
            }
            case "hamitstreasure" -> BeansRelicHandler.resolveHamitsTreasure(game, player, event);
            case "ouroboros" -> BeansRelicHandler.resolveOuroboros(game, player, event);
            case "dynamiscore", "absol_dynamiscore" -> {
                int oldTg = player.getTg();
                if ("absol_dynamiscore".equals(relicID)) {
                    player.setTg(oldTg + Math.min(player.getCommoditiesBase() * 2, 10));
                } else {
                    player.setTg(oldTg + player.getCommoditiesTotal() + 2);
                }
                message = Msg.of("turn.componentAction.dynamisCore")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("before", String.valueOf(oldTg))
                        .with("after", String.valueOf(player.getTg()))
                        .build(game);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
                ButtonHelperAbilities.pillageCheck(player, game);
                ButtonHelperAgents.resolveArtunoCheck(player, player.getTg() - oldTg);
            }
            case "stellarconverter" -> {
                message = Msg.of("common.actionMenu.annihilate")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(), message, ButtonHelper.getButtonsForStellar(player, game));
            }
            case "passturn" ->
                MessageHelper.sendMessageToChannelWithButton(
                        event.getChannel(),
                        null,
                        Buttons.REDISTRIBUTE_CCs.withLabel(Msg.of("common.redistributeCommandTokens.button")
                                .build(game)));
            case "titanprototype",
                    "absol_jr",
                    "circletofthevoid",
                    "endurance_steroids",
                    "the_incursion_gate",
                    "ancient_radar",
                    "horn_of_the_abyss" -> {
                // handled above
            }
            case "theantipode" -> BlueReverieRelicHandler.resolveTheAntipode(event, game, player);
            case "matjeksdragoncage" -> BlueReverieRelicHandler.resolveMatjeksDragonCage(event, game, player);
            case "bookoflatvinia" -> BookOfLatviniaService.purgeBookOfLatvinia(event, game, player);
            case "thesilverflame" -> SilverFlameService.rollSilverFlame(game, player);
            case "quantum_entangler" -> QuantumEntanglerService.offerQuantumEntanglerTargets(event, game, player);
            default ->
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Msg.of("turn.actionMenu.relicManual").build(game));
        }
    }

    public static void serveNextComponentActionButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
        TurnMessages.sendEndTurnPrompt(
                player.getCorrectChannel(), player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
    }

    private static String infernoSpent(Game game, Player player) {
        return Msg.of("turn.componentAction.inferno.spent")
                .with("emoji", player.getFactionEmoji())
                .with("muaat", Arg.emoji(FactionEmojis.Muaat))
                .with("flagship", Arg.emoji(UnitEmojis.flagship))
                .with("before", String.valueOf(player.getStrategicCC()))
                .with("after", String.valueOf(player.getStrategicCC() - 1))
                .build(game);
    }
}
