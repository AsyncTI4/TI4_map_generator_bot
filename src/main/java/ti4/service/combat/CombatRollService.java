package ti4.service.combat;

import static org.apache.commons.lang3.StringUtils.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.collections4.IterableUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import ti4.contest.replay.core.CombatRollPayload;
import ti4.contest.replay.core.CombatRollPayload.CombatRollNotePlacement;
import ti4.contest.replay.core.CombatRollPayload.CombatRollNoteType;
import ti4.contest.replay.core.CombatRollPayload.DieRollSource;
import ti4.contest.replay.core.CombatRollPayload.RollSegmentType;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.MassHypnosisLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RiggedExplosivesLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.combat.CancelGroundHitsButtonId;
import ti4.discord.interactions.buttons.handlers.combat.SpaceCannonDefenceHitButtons;
import ti4.discord.interactions.buttons.handlers.explore.beans.BeansExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.axis.AxisUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghemina.GheminaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.mykomentori.MykomentoriTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoHarvestHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaHeroHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.ToldarTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinCommanderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirRootCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.AsymmetricStrikesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.SomnusCoreHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.HydromorphicCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.vyserix.VyserixBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.vyserix.VyserixUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.planet.TheodisiLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.commands.planet.PlanetExhaust;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.BombardmentAssignment;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.CombatMessageHelper;
import ti4.helpers.CombatModHelper;
import ti4.helpers.CombatTempModHelper;
import ti4.helpers.Constants;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.StringHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.json.JsonMapperManager;
import ti4.message.MessageHelper;
import ti4.model.CombatModifierModel;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.PlanetModel;
import ti4.model.RelicModel;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.UnitModel;
import ti4.service.actioncard.DisableService;
import ti4.service.breakthrough.GheminaBreakthroughService;
import ti4.service.breakthrough.KhraskBreakthroughService;
import ti4.service.breakthrough.ValefarZService;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.map.RefractureRulesService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.HacanFlagshipService;
import ti4.service.unit.UnitModelValueInjectionService;
import ti4.spring.context.SpringContext;
import tools.jackson.core.type.TypeReference;

@UtilityClass
public class CombatRollService {

    public void sendSpaceCannonOffenceHitAssignment(
            Game game,
            Player player,
            Player opponent,
            Tile tile,
            int hits,
            MessageChannel channel,
            GenericInteractionCreateEvent event) {
        SupportedLanguage lang = Lang.of(opponent);
        String message = "\n"
                + Msg.of("combat.hits.sufferedSpaceCannon")
                        .with("player", opponent.getRepresentation(true, true, true, true))
                        .with("count", hits)
                        .build(lang);
        MessageHelper.sendMessageToChannel(channel, message);
        List<Button> buttons = new ArrayList<>();
        String factionChecker = "FFCC_" + opponent.getFaction() + "_";
        if (opponent.isDummy() || opponent.isNpc()) {
            buttons.add(autoAssignForDummyButton(
                    opponent.dummyPlayerSpoof() + "autoAssignSpaceCannonOffenceHits_" + tile.getPosition() + "_" + hits,
                    hits,
                    lang));
        } else {
            buttons.add(autoAssignButton(
                    factionChecker + "autoAssignSpaceCannonOffenceHits_" + tile.getPosition() + "_" + hits,
                    hits,
                    lang));
        }
        buttons.add(manualAssignButton("getDamageButtons_" + tile.getPosition() + "deleteThis_pds", hits, lang));
        buttons.add(cancelHitButton(factionChecker + "cancelPdsOffenseHits_" + tile.getPosition() + "_" + hits, lang));
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                buttons, game, opponent, tile, "pds", hits);
        List<Button> stingOfTheHiveButtons = XytherisAbilityHandler.getStingOfTheHiveHitReplacementButtons(
                game, player, tile, CombatRollType.SpaceCannonOffence, opponent, hits);
        buttons.addAll(stingOfTheHiveButtons);
        String assignmentMessage = mayAutomaticallyAssign(opponent, hits, lang)
                + ButtonHelperModifyUnits.autoAssignSpaceCombatHits(opponent, game, tile, hits, event, true, true)
                + BlueReverieTechHelper.getStasisFieldGeneratorsHitAssignmentReminder(
                        game, player, CombatRollType.SpaceCannonOffence);
        if (!stingOfTheHiveButtons.isEmpty()) {
            assignmentMessage += Msg.of("combat.rollNote.mines")
                    .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                    .build(game);
        }
        MessageHelper.sendMessageToChannelWithButtons(channel, assignmentMessage, buttons);
    }

    public void sendSpaceCannonDefenceHitAssignment(
            Game game, Player player, Player opponent, Tile tile, Planet planet, int hits, MessageChannel channel) {
        String message = Msg.of("combat.hits.assignSpaceCannonDefence")
                        .withPlayer(opponent, PlayerForm.REPRESENTATION_NO_PING)
                        .with("count", hits)
                        .build(Lang.of(opponent))
                + BlueReverieTechHelper.getStasisFieldGeneratorsHitAssignmentReminder(
                        game, player, CombatRollType.SpaceCannonDefence);
        MessageHelper.sendMessageToChannelWithButtons(
                channel, message, SpaceCannonDefenceHitButtons.beforeACancel(opponent, tile, planet.getName(), hits));
    }

    public void sendGroundCombatHitAssignment(
            Game game,
            Player player,
            Player opponent,
            Tile tile,
            Planet combatPlanet,
            int hits,
            GenericInteractionCreateEvent event) {
        sendGroundCombatHitAssignment(
                game, player, opponent, tile, combatPlanet, hits, event, "_Self-Assembly Routines_");
    }

    public void sendGroundCombatHitAssignment(
            Game game,
            Player player,
            Player opponent,
            Tile tile,
            Planet combatPlanet,
            int hits,
            GenericInteractionCreateEvent event,
            String source) {
        sendGroundCombatHitAssignment(
                game,
                player,
                opponent,
                tile,
                combatPlanet,
                hits,
                event,
                source,
                game.isFowMode() ? opponent.getCorrectChannel() : event.getMessageChannel());
    }

    public void sendGroundCombatHitAssignment(
            Game game,
            Player player,
            Player opponent,
            Tile tile,
            Planet combatPlanet,
            int hits,
            GenericInteractionCreateEvent event,
            String source,
            MessageChannel channel) {
        SupportedLanguage lang = Lang.of(opponent);
        List<Button> buttons = new ArrayList<>();
        buttons.add(autoAssignButton(
                opponent.factionButtonChecker() + AutoAssignGroundHitsButtonIds.format(combatPlanet.getName(), hits),
                hits,
                lang));
        buttons.add(
                manualAssignButton("getDamageButtons_" + tile.getPosition() + "deleteThis_groundcombat", hits, lang));
        MonumentsBRButtonHandler.addSacredPoolsGroundCombatButton(
                buttons, game, opponent, tile, combatPlanet.getName());
        buttons.add(cancelHitButton(
                opponent.factionButtonChecker()
                        + CancelGroundHitsButtonId.of(tile.getPosition(), hits, combatPlanet.getName()),
                lang));
        SomnusCoreHandler.addCancelButtons(buttons, game, opponent, tile, combatPlanet.getName(), hits);
        if (opponent.hasTechReady("aojotunnwl")
                && JotunnAbilityHandler.hasJotunnStructure(opponent, game, tile)
                && JotunnTechHandler.getAdjacentStructureCount(game, opponent, tile) > 0) {
            buttons.add(JotunnTechHandler.getWardstoneLatticeButton(
                    opponent, tile.getPosition(), combatPlanet.getName(), hits));
        }
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                buttons, game, opponent, tile, "ground", hits);
        AshenPromissoryHandler.addFromTheAshesButton(buttons, game, opponent, player, tile, combatPlanet, hits);
        StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
        if (combat != null && combat.round() == 1 && opponent.hasTech("threvenantr")) {
            RevenantTechHandler.addEternalAegisButton(buttons, game, opponent, player, tile, combatPlanet, hits);
        }
        ToldarTechHandler.addExhaustVirTrainingButton(buttons, opponent, player, tile, combatPlanet, hits);
        MessageHelper.sendMessageToChannelWithButtons(
                channel,
                Msg.of("combat.hits.assignProducedBy")
                        .withPlayer(opponent, PlayerForm.UNFOGGED)
                        .with("count", hits)
                        .with("source", source)
                        .build(lang),
                buttons);
    }

    public boolean checkIfUnitsOfType(
            Player player,
            Game game,
            GenericInteractionCreateEvent event,
            Tile tile,
            String unitHolderName,
            CombatRollType rollType) {
        UnitHolder combatOnHolder = tile.getUnitHolders().get(unitHolderName);
        Map<UnitModel, Integer> playerUnitsByQuantity =
                getUnitsInCombat(tile, combatOnHolder, player, event, rollType, game);
        return !playerUnitsByQuantity.isEmpty();
    }

    public static int secondHalfOfCombatRoll(
            Player player,
            Game game,
            GenericInteractionCreateEvent event,
            Tile tile,
            String unitHolderName,
            CombatRollType rollType) {
        if (rollType == CombatRollType.bombardment) {
            if (game.getStoredValue("assignedBombardment" + player.getFaction()).isEmpty()) {
                BombardmentService.autoAssignAllBombardmentToAPlanet(player, game, tile);
            }
            List<BombardmentAssignment> assignedUnits = JsonMapperManager.basic()
                    .readValue(
                            game.getStoredValue("assignedBombardment" + player.getFaction()), new TypeReference<>() {});

            boolean hasValidBombardment = false;
            List<String> bombardedPlanets = new ArrayList<>();
            for (String planet : BombardmentService.getBombardablePlanets(player, game, tile)) {
                if (assignedUnits.stream().anyMatch(a -> a.planet().equals(planet))) {
                    game.setStoredValue("bombardmentTarget" + player.getFaction(), planet);
                    XinCommanderHandler.warnAboutCoexistingUnitsBombardment(game, player, tile, planet, event);
                    secondHalfOfCombatRoll(
                            player, game, event, tile, unitHolderName, CombatRollType.bombardment, false);
                    hasValidBombardment = true;
                    bombardedPlanets.add(planet);
                }
            }
            if (!hasValidBombardment) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), notice(Msg.of("combat.notes.noBombardmentTarget"), player));
            } else if (ButtonHelper.doesPlayerHaveFSHere("kalora_flagship", player, tile)) {
                KaloraUnitHandler.flagshipBombardmentReroll(
                        player, event.getMessageChannel(), tile.getPosition(), bombardedPlanets);
            }
            return 0;
        }
        return secondHalfOfCombatRoll(player, game, event, tile, unitHolderName, rollType, false);
    }

    public static int secondHalfOfSelectedSpaceCannonRoll(
            Player player,
            Game game,
            GenericInteractionCreateEvent event,
            Tile targetTile,
            UnitModel selectedUnit,
            UnitHolder sourceUnitHolder,
            Player targetPlayer) {
        if (selectedUnit == null || sourceUnitHolder == null || targetPlayer == null) {
            return 0;
        }
        Map<Pair<UnitModel, UnitHolder>, Integer> selectedUnits = new LinkedHashMap<>();
        selectedUnits.put(new ImmutablePair<>(selectedUnit, sourceUnitHolder), 1);
        return secondHalfOfCombatRoll(
                player,
                game,
                event,
                targetTile,
                Constants.SPACE,
                CombatRollType.SpaceCannonOffence,
                false,
                selectedUnits,
                targetPlayer);
    }

    public static int rollSelectedGroundSpaceCannon(
            Player player,
            Player target,
            Game game,
            GenericInteractionCreateEvent event,
            Tile tile,
            Planet planet,
            UnitModel unit,
            int count) {
        Map<Pair<UnitModel, UnitHolder>, Integer> selectedUnits = new LinkedHashMap<>();
        selectedUnits.put(new ImmutablePair<>(unit, planet), count);
        return secondHalfOfCombatRoll(
                player,
                game,
                event,
                tile,
                planet.getName(),
                CombatRollType.SpaceCannonDefence,
                false,
                selectedUnits,
                target);
    }

    public static UnitModel getGlatisonAfbUnit(Player player) {
        UnitModel unit = new UnitModel();
        unit.setAfbDieCount(2);
        unit.setAfbHitsOn(4);
        unit.setName("Glatison");
        unit.setAsyncId("glatison_afb");
        unit.setId("glatison_afb");
        unit.setBaseType("pds");
        unit.setFaction(player.getFaction());
        return unit;
    }

    public static UnitModel getMetaliAFBUnit(Player player) {
        UnitModel metaliFakeUnit = new UnitModel();
        metaliFakeUnit.setAfbDieCount(3);
        metaliFakeUnit.setAfbHitsOn(6);
        metaliFakeUnit.setName("Metali Void Armaments");
        metaliFakeUnit.setAsyncId("MetaliAFB");
        metaliFakeUnit.setId("MetaliAFB");
        metaliFakeUnit.setBaseType("dd");
        metaliFakeUnit.setFaction(player.getFaction());
        return metaliFakeUnit;
    }

    public static UnitModel getProjectionUnit(Player player, boolean tf) {
        UnitModel metaliFakeUnit = new UnitModel();
        int proj = 2;
        if (!tf) {
            proj = 1;
        }
        metaliFakeUnit.setAfbDieCount(proj);
        metaliFakeUnit.setAfbHitsOn(6);
        metaliFakeUnit.setName("Projection of Power");
        metaliFakeUnit.setAsyncId("projectionafb");
        metaliFakeUnit.setId("projectionafb");
        metaliFakeUnit.setBaseType("dd");
        metaliFakeUnit.setFaction(player.getFaction());
        return metaliFakeUnit;
    }

    public static UnitModel getZelianPlanetUnit(Player player, String planetName, int planetCombat) {
        UnitModel zelianFakeUnit = new UnitModel();
        zelianFakeUnit.setCombatDieCount(1);
        zelianFakeUnit.setCombatHitsOn(planetCombat);
        zelianFakeUnit.setName("Zelian Planet " + planetName);
        zelianFakeUnit.setAsyncId("zelianplanet");
        zelianFakeUnit.setId("zelianplanet");
        zelianFakeUnit.setBaseType("dd");
        zelianFakeUnit.setFaction(player.getFaction());
        return zelianFakeUnit;
    }

    public static UnitModel getVaettirPlanetUnit(Player player, String planetName) {
        UnitModel vaettirFakeUnit = new UnitModel();
        vaettirFakeUnit.setCombatDieCount(1);
        vaettirFakeUnit.setCombatHitsOn(8);
        vaettirFakeUnit.setName("Vaettir Planet " + planetName);
        vaettirFakeUnit.setAsyncId("vaettirplanet");
        vaettirFakeUnit.setId("vaettirplanet");
        vaettirFakeUnit.setBaseType("dd");
        vaettirFakeUnit.setFaction(player.getFaction());
        return vaettirFakeUnit;
    }

    public static UnitModel getCharonCombatUnit(Player player) {
        UnitModel charonUnit = new UnitModel();
        charonUnit.setCombatDieCount(4);
        charonUnit.setCombatHitsOn(6);
        charonUnit.setName("Charon");
        charonUnit.setAsyncId("charoncombat");
        charonUnit.setId("charoncombat");
        charonUnit.setBaseType("fs");
        charonUnit.setFaction(player.getFaction());
        return charonUnit;
    }

    public static int secondHalfOfCombatRoll(
            Player player,
            Game game,
            GenericInteractionCreateEvent event,
            Tile tile,
            String unitHolderName,
            CombatRollType rollType,
            boolean automated) {
        return secondHalfOfCombatRoll(player, game, event, tile, unitHolderName, rollType, automated, null, null);
    }

    public static int resolveRedHarvestRoll(
            Player player,
            Game game,
            GenericInteractionCreateEvent event,
            Tile tile,
            String unitHolderName,
            Map<Pair<UnitModel, UnitHolder>, Integer> selectedUnits) {
        if (!player.hasAbility("harvest_red")) {
            return 0;
        }
        return secondHalfOfCombatRoll(
                player,
                game,
                event,
                tile,
                unitHolderName,
                CombatRollType.combatround,
                false,
                selectedUnits,
                null,
                true);
    }

    private static int secondHalfOfCombatRoll(
            Player player,
            Game game,
            GenericInteractionCreateEvent event,
            Tile tile,
            String unitHolderName,
            CombatRollType rollType,
            boolean automated,
            Map<Pair<UnitModel, UnitHolder>, Integer> selectedUnits,
            Player targetPlayer) {
        return secondHalfOfCombatRoll(
                player, game, event, tile, unitHolderName, rollType, automated, selectedUnits, targetPlayer, false);
    }

    private static int secondHalfOfCombatRoll(
            Player player,
            Game game,
            GenericInteractionCreateEvent event,
            Tile tile,
            String unitHolderName,
            CombatRollType rollType,
            boolean automated,
            Map<Pair<UnitModel, UnitHolder>, Integer> selectedUnits,
            Player targetPlayer,
            boolean supplementalCombatRoll) {
        String sb = "";
        UnitHolder combatOnHolder = tile.getUnitHolders().get(unitHolderName);
        if (combatOnHolder == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    notice(
                            Msg.of("common.cannotFindPlanetTile")
                                    .with("planet", unitHolderName)
                                    .with("tile", tile.getPosition()),
                            player));
            return 0;
        }

        if (rollType == CombatRollType.SpaceCannonDefence && !(combatOnHolder instanceof Planet)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    notice(Msg.of("combat.notes.spaceCannonNeedsPlanet").with("tile", tile.getPosition()), player));
            return 0;
        }
        // TODO: normal games still let smothered (or Quietus-affected) players roll AFB; drop the fog check to fix.
        if (game.isFowMode() && rollType == CombatRollType.AFB && ButtonHelper.isTileSmothered(game, tile, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    notice(Msg.of("combat.notes.afbSmothered").withPlayer(player), player));
            return 0;
        }
        if (XytherisLeadersHandler.offerHeroUnitAbilityRoll(event, game, player, tile, combatOnHolder, rollType)) {
            return 0;
        }
        Player opponent = targetPlayer;

        Map<Pair<UnitModel, UnitHolder>, Integer> playerUnitsByQuantity =
                getUnitsInCombatByHolder(tile, combatOnHolder, player, event, rollType, game);
        if (rollType != CombatRollType.combatround) {
            playerUnitsByQuantity
                    .entrySet()
                    .removeIf(entry -> ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(
                            player, entry.getKey().getRight(), entry.getKey().getLeft()));
        }
        if (selectedUnits != null) {
            playerUnitsByQuantity = new LinkedHashMap<>(selectedUnits);
            if (rollType != CombatRollType.combatround) {
                playerUnitsByQuantity
                        .entrySet()
                        .removeIf(entry -> ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(
                                player,
                                entry.getKey().getRight(),
                                entry.getKey().getLeft()));
            }
        }
        if (rollType == CombatRollType.AFB && player.hasRelic("metalivoidarmaments")) {
            playerUnitsByQuantity.put(new ImmutablePair<>(getMetaliAFBUnit(player), combatOnHolder), 1);
        }
        if (rollType == CombatRollType.AFB
                && player.hasRelic("superweaponglatison")
                && tile == ButtonHelperAbilities.getLocationOfSuperweapon(game, "glatison")) {
            playerUnitsByQuantity.put(new ImmutablePair<>(getGlatisonAfbUnit(player), combatOnHolder), 1);
        }
        if (rollType == CombatRollType.AFB && player.hasTech("tf-projectionofpow")) {
            playerUnitsByQuantity.put(new ImmutablePair<>(getProjectionUnit(player, true), combatOnHolder), 1);
        }
        if (player.hasAbility("projection_of_power")) {
            boolean adj = false;
            for (Tile tile2 : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)) {
                if (FoWHelper.getAdjacentTiles(game, tile2.getPosition(), player, false, true)
                        .contains(tile.getPosition())) {
                    adj = true;
                    break;
                }
            }
            if (adj) {
                playerUnitsByQuantity.put(new ImmutablePair<>(getProjectionUnit(player, false), combatOnHolder), 1);
            }
        }
        if (rollType == CombatRollType.combatround && player.hasActiveBreakthrough("zelianbt")) {
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (player.getPlanetsAllianceMode().contains(uH.getName())
                        && ("space".equalsIgnoreCase(unitHolderName)
                                || uH.getName().equalsIgnoreCase(unitHolderName))) {
                    int resource = Helper.getPlanetResources(uH.getName(), game);
                    playerUnitsByQuantity.put(
                            new ImmutablePair<>(
                                    getZelianPlanetUnit(player, Helper.getPlanetName(uH.getName()), 10 - resource),
                                    combatOnHolder),
                            1);
                }
            }
        }
        if (rollType == CombatRollType.combatround && player.hasUnlockedBreakthrough("vaettirbt")) {
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (player.getPlanets().contains(uH.getName())
                        && VaettirAbilityHandler.hasRootToken((Planet) uH)
                        && uH.getName().equalsIgnoreCase(unitHolderName)) {
                    playerUnitsByQuantity.put(
                            new ImmutablePair<>(getVaettirPlanetUnit(player, uH.getName()), combatOnHolder), 1);
                }
            }
        }
        if (rollType == CombatRollType.combatround
                && player.hasTech("tf-hostileplanetoids")
                && "space".equalsIgnoreCase(unitHolderName)) {
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (player.getPlanetsAllianceMode().contains(uH.getName())) {
                    int resource = Helper.getPlanetResources(uH.getName(), game);
                    playerUnitsByQuantity.put(
                            new ImmutablePair<>(
                                    getZelianPlanetUnit(player, Helper.getPlanetName(uH.getName()), 10 - resource),
                                    combatOnHolder),
                            1);
                }
            }
        }
        if (rollType == CombatRollType.combatround
                && "space".equalsIgnoreCase(unitHolderName)
                && RefractureRulesService.charonCanParticipateInCombat(game, player, tile)) {
            playerUnitsByQuantity.put(new ImmutablePair<>(getCharonCombatUnit(player), combatOnHolder), 1);
        }
        playerUnitsByQuantity = MassHypnosisLLButtonHandler.splitHypnotizedShipForRoll(
                game, player, tile, combatOnHolder, rollType, playerUnitsByQuantity);
        String bombardPlanet = "";
        if (rollType == CombatRollType.bombardment
                && !game.getStoredValue("bombardmentTarget" + player.getFaction())
                        .isEmpty()) {
            bombardPlanet = game.getStoredValue("bombardmentTarget" + player.getFaction());
            List<BombardmentAssignment> assignedUnits = JsonMapperManager.basic()
                    .readValue(
                            game.getStoredValue("assignedBombardment" + player.getFaction()), new TypeReference<>() {});
            Map<String, Integer> remainingAssignedByAsyncId = new LinkedHashMap<>();
            for (BombardmentAssignment assignedUnit : assignedUnits) {
                if (assignedUnit.planet().equals(bombardPlanet) && assignedUnit.sourceId() != null) {
                    String asyncId = assignedUnit.sourceId();
                    remainingAssignedByAsyncId.merge(asyncId, 1, Integer::sum);
                }
            }
            List<Pair<UnitModel, UnitHolder>> unitMods = new ArrayList<>(playerUnitsByQuantity.keySet());
            for (Pair<UnitModel, UnitHolder> mod : unitMods) {
                // The same asyncId can span multiple holders here, so split the assigned total across them
                // instead of giving every holder the full matched count.
                String asyncId = mod.getLeft().getAsyncId();
                int available = remainingAssignedByAsyncId.getOrDefault(asyncId, 0);
                int count = Math.min(available, playerUnitsByQuantity.get(mod));
                if (count > 0) {
                    remainingAssignedByAsyncId.put(asyncId, available - count);
                    playerUnitsByQuantity.put(mod, count);
                } else {
                    playerUnitsByQuantity.remove(mod);
                }
            }
            for (Player p2 : game.getRealPlayersNNeutral()) {
                if (p2.getPlanets().contains(bombardPlanet)) {
                    opponent = p2;
                    break;
                }
            }
        }

        if (ButtonHelper.isLawInPlay(game, "articles_war")) {
            if (playerUnitsByQuantity.keySet().stream()
                    .anyMatch(pair -> "naaz_mech_space".equals(pair.getLeft().getAlias()))) {
                playerUnitsByQuantity = new LinkedHashMap<>(playerUnitsByQuantity.entrySet().stream()
                        .filter(e ->
                                !"naaz_mech_space".equals(e.getKey().getLeft().getAlias()))
                        .collect(orderedToMap(Map.Entry::getKey, Map.Entry::getValue)));
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), notice(Msg.of("combat.notes.articlesOfWar.naazMech"), player));
            }
            if (rollType == CombatRollType.SpaceCannonDefence || rollType == CombatRollType.SpaceCannonOffence) {
                if (playerUnitsByQuantity.keySet().stream()
                        .anyMatch(pair -> "xxcha_mech".equals(pair.getLeft().getAlias()))) {
                    playerUnitsByQuantity = new LinkedHashMap<>(playerUnitsByQuantity.entrySet().stream()
                            .filter(e ->
                                    !"xxcha_mech".equals(e.getKey().getLeft().getAlias()))
                            .collect(orderedToMap(Map.Entry::getKey, Map.Entry::getValue)));
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(), notice(Msg.of("combat.notes.articlesOfWar.xxchaMech"), player));
                }
            }
            if (rollType == CombatRollType.bombardment) {
                if (playerUnitsByQuantity.keySet().stream()
                        .anyMatch(pair -> "l1z1x_mech".equals(pair.getLeft().getAlias()))) {
                    playerUnitsByQuantity = new LinkedHashMap<>(playerUnitsByQuantity.entrySet().stream()
                            .filter(e ->
                                    !"l1z1x_mech".equals(e.getKey().getLeft().getAlias()))
                            .collect(orderedToMap(Map.Entry::getKey, Map.Entry::getValue)));
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(), notice(Msg.of("combat.notes.articlesOfWar.l1z1xMech"), player));
                }
            }
        }

        StringBuilder powerWordWishCombatNote = new StringBuilder();
        if (rollType == CombatRollType.combatround) {
            Map<Pair<UnitModel, UnitHolder>, Integer> adjustedUnits = new LinkedHashMap<>();
            for (Map.Entry<Pair<UnitModel, UnitHolder>, Integer> entry : playerUnitsByQuantity.entrySet()) {
                UnitModel unit = entry.getKey().getLeft();
                UnitHolder holder = entry.getKey().getRight();
                int boostedCount = ArcanumBreakthroughHandler.getPowerWordWishCombatBonus(
                        game, player, tile, holder, unit, entry.getValue());
                if (boostedCount > 0) {
                    powerWordWishCombatNote
                            .append("> _Power Word: Wish_: ")
                            .append(Msg.of("combat.rollNote.wish")
                                    .with("count", boostedCount)
                                    .with("unit", unit.localizedName(Lang.of(game)))
                                    .build(game));
                    if (entry.getValue() > boostedCount) {
                        adjustedUnits.put(entry.getKey(), entry.getValue() - boostedCount);
                    }
                    UnitModel boostedUnit = UnitModelValueInjectionService.injectValues(
                            unit,
                            UnitModelValueInjectionService.IntegerValueInjection.create()
                                    .combatHitsOn(-2));
                    adjustedUnits.merge(new ImmutablePair<>(boostedUnit, holder), boostedCount, Integer::sum);
                } else {
                    adjustedUnits.merge(entry.getKey(), entry.getValue(), Integer::sum);
                }
            }
            playerUnitsByQuantity = adjustedUnits;
        }

        StringBuilder unitUpgradeRollNote = new StringBuilder();
        if (game.playerHasLeaderUnlockedOrAlliance(player, "kryxoscommander")) {
            Map<Pair<UnitModel, UnitHolder>, Integer> adjustedUnits = new LinkedHashMap<>();

            for (Map.Entry<Pair<UnitModel, UnitHolder>, Integer> entry : playerUnitsByQuantity.entrySet()) {
                UnitModel unit = entry.getKey().getLeft();
                UnitHolder holder = entry.getKey().getRight();

                // Only the actual upgraded unit model receives the bonus.
                if (unit.getUpgradesFromUnitId().isEmpty()) {
                    adjustedUnits.merge(entry.getKey(), entry.getValue(), Integer::sum);
                    continue;
                }

                UnitModelValueInjectionService.IntegerValueInjection bonus =
                        UnitModelValueInjectionService.IntegerValueInjection.create();

                switch (rollType) {
                    case combatround -> bonus.combatHitsOn(-1);
                    case AFB -> bonus.afbHitsOn(-1);
                    case bombardment -> bonus.bombardHitsOn(-1);
                    case SpaceCannonOffence, SpaceCannonDefence -> bonus.spaceCannonHitsOn(-1);
                }

                UnitModel upgradedUnit = UnitModelValueInjectionService.injectValues(unit, bonus);

                adjustedUnits.merge(new ImmutablePair<>(upgradedUnit, holder), entry.getValue(), Integer::sum);
            }

            playerUnitsByQuantity = adjustedUnits;
            unitUpgradeRollNote.append(Msg.of("combat.rollNote.seraxis").build(game));
        }

        KryxosBreakthroughHandler.refreshPrototypeInnovators(game, player, tile, playerUnitsByQuantity, rollType);
        if (rollType == CombatRollType.combatround) {
            playerUnitsByQuantity = splitChoirLamentDreadnoughts(player, playerUnitsByQuantity);
        }

        if (playerUnitsByQuantity.isEmpty()) {
            boolean inSpace = Constants.SPACE.equalsIgnoreCase(unitHolderName);
            String planetName = inSpace ? "" : Helper.getPlanetRepresentation(unitHolderName, game);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    notice(
                            Msg.of("combat.notes.noUnits")
                                    .with("place", Arg.spaceOrPlanet(inSpace))
                                    .with("planet", planetName)
                                    .with("tile", tile.getPosition())
                                    .with("color", Arg.color(player.getColor()))
                                    .withPlayer(player, PlayerForm.FACTION_EMOJI)
                                    .with("type", CombatMessageHelper.rollTypeName(rollType)),
                            player));
            return 0;
        }

        List<UnitHolder> combatHoldersForOpponent = new ArrayList<>(List.of(combatOnHolder));
        if (rollType == CombatRollType.SpaceCannonDefence || rollType == CombatRollType.SpaceCannonOffence) {
            combatHoldersForOpponent.add(tile.getUnitHolders().get(Constants.SPACE));
        }
        if (opponent == null) {
            opponent = getOpponent(player, combatHoldersForOpponent, game);
            if (opponent == null) {
                opponent = player;
            }
        }
        Map<UnitModel, Integer> opponentUnitsByQuantity =
                getUnitsInCombat(tile, combatOnHolder, opponent, event, rollType, game);

        TileModel tileModel = TileHelper.getTileById(tile.getTileID());
        Map<UnitModel, Integer> playerUnitsFlat = new LinkedHashMap<>();
        playerUnitsByQuantity.forEach((k, v) -> playerUnitsFlat.merge(k.getLeft(), v, Integer::sum));
        List<NamedCombatModifierModel> modifiers = CombatModHelper.getModifiers(
                player,
                opponent,
                playerUnitsFlat,
                opponentUnitsByQuantity,
                tileModel,
                game,
                rollType,
                combatOnHolder,
                Constants.COMBAT_MODIFIERS);
        HydromorphicCardHandler.addRisingTideCombatModifier(modifiers, game, player, tile, rollType);
        TheodisiLegendaryButtonHandler.addAvarinCombatModifier(modifiers, game, player, tile, rollType);

        List<NamedCombatModifierModel> extraRolls = CombatModHelper.getModifiers(
                player,
                opponent,
                playerUnitsFlat,
                opponentUnitsByQuantity,
                tileModel,
                game,
                rollType,
                combatOnHolder,
                Constants.COMBAT_EXTRA_ROLLS);

        List<NamedCombatModifierModel> extraRollsDup = new ArrayList<>(extraRolls);

        String gameAssignedBombardment = game.getStoredValue("assignedBombardment" + player.getFaction());
        if (!gameAssignedBombardment.isEmpty() && rollType == CombatRollType.bombardment) {
            List<BombardmentAssignment> assignedBombardment =
                    JsonMapperManager.basic().readValue(gameAssignedBombardment, new TypeReference<>() {});
            String tempBombardPlanet = bombardPlanet;
            for (NamedCombatModifierModel mod : extraRollsDup) {
                if ("plus1_roll_plasmascoring"
                        .equalsIgnoreCase(mod.getModifier().getAlias())) {
                    if (assignedBombardment.stream()
                            .filter(a -> a.planet().equals(tempBombardPlanet))
                            .noneMatch(a -> "plasmascoring".equals(a.sourceId()))) {
                        extraRolls.remove(mod);
                    }
                }
                if ("plus1_roll_argent_commander_bombard"
                        .equalsIgnoreCase(mod.getModifier().getAlias())) {
                    if (assignedBombardment.stream()
                            .filter(a -> a.planet().equals(tempBombardPlanet))
                            .noneMatch(a -> "argentcommander".equals(a.sourceId()))) {
                        extraRolls.remove(mod);
                    }
                }
                if ("roll_1_for_galvanize_bombard"
                        .equalsIgnoreCase(mod.getModifier().getAlias())) {
                    if (assignedBombardment.stream()
                            .filter(a -> a.planet().equals(tempBombardPlanet))
                            .noneMatch(BombardmentAssignment::galvanized)) {
                        extraRolls.remove(mod);
                    }
                }
            }
        }

        // TODO Bunker's -4 waits in the defender's new temp mods until the defender rolls, so it probably never
        // reaches the attacker's bombardment.
        // Check for temp mods
        CombatTempModHelper.ensureValidTempMods(player, tileModel, combatOnHolder);
        CombatTempModHelper.initializeNewTempMods(player, tileModel, combatOnHolder);
        if (opponent != player) {
            CombatTempModHelper.activateQueuedOpponentMods(opponent, tileModel, combatOnHolder);
        }
        List<NamedCombatModifierModel> tempMods =
                new ArrayList<>(CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                        player, tileModel, combatOnHolder, false, rollType));
        List<NamedCombatModifierModel> tempOpponentMods = CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                opponent, tileModel, combatOnHolder, true, rollType);
        tempMods.addAll(tempOpponentMods);
        RevenantLeadersHandler.addRevXytherisCommanderModifier(tempMods, game, player, rollType);
        ScrapyardLeaderHandler.addCommanderModifier(tempMods, game, player, tile, combatOnHolder, rollType);
        XytherisPromissoryHandler.addSwarmSpawnModifier(tempMods, game, player, rollType);
        TwilightsFallMonumentsButtonHandler.addOrangeTfMonumentModifier(tempMods, game, player, tile, rollType);
        if (player.ownsUnit("arcanum_flagship")) {
            extraRolls.addAll(
                    ArcanumUnitHandler.getAstralCodexExtraRollModifier(player, tile, combatOnHolder, rollType));
        }
        extraRolls.addAll(ThirtyKActionCardHooks.finalStandExtraRolls(game, player, combatOnHolder, rollType));

        if (JotunnAbilityHandler.isRimeShieldActive(game, player, tile, rollType)
                || JotunnPromissoryHandler.isRimeBoundActive(game, player, tile, rollType)) {
            modifiers.clear();
            extraRolls.clear();
            tempMods.clear();
        }

        CombatRollResult rollResult = rollForUnitsWithResult(
                playerUnitsByQuantity,
                extraRolls,
                modifiers,
                tempMods,
                player,
                opponent,
                game,
                rollType,
                event,
                tile,
                combatOnHolder);
        CombatMessageHelper.RollHeading heading =
                CombatMessageHelper.rollHeading(player, tile, combatOnHolder, rollType);
        String combatSummary = heading.line();
        String rollNotes = powerWordWishCombatNote.toString() + unitUpgradeRollNote;
        String totalLine = rollResult.totalLine();
        SupportedLanguage rollLang = Lang.of(player);
        StringBuilder afterTotal = new StringBuilder(rollResult.afterTotal());
        CombatRollPayload.RollHeader rollHeader =
                buildRollHeader(game, player, opponent, tile, combatOnHolder, rollType, heading.name());
        CombatRollPayload payload = rollResult.payload().withHeader(rollHeader);
        RiggedExplosivesLLButtonHandler.destroyFailedRiggedExplosives(event, game, player, tile, rollType, payload);
        FOWCombatThreadMirroring.mirrorCombatMessage(event, player, game, heading.subject(), rollResult.totalHits());
        int h = rollResult.totalHits();
        if (rollType == CombatRollType.SpaceCannonOffence) {
            JotunnLeadersHandler.resolveCommander(event, game, player, opponent, tile, h, playerUnitsByQuantity);
        }
        if (rollType == CombatRollType.combatround) {
            TheodisiLegendaryButtonHandler.offerPelorHit(
                    game, player, opponent, tile, combatOnHolder, rollType, h, event);
        }
        int massHypnosisHits =
                MassHypnosisLLButtonHandler.getRedirectedHits(game, player, tile, combatOnHolder, rollType, payload);

        if (massHypnosisHits > 0) {
            h = Math.max(0, h - massHypnosisHits);
            totalLine = CombatMessageHelper.displayHitResults(h, rollLang);
            if (payload.total() != null) {
                CombatRollPayload.RollTotal total = payload.total();
                payload = new CombatRollPayload(
                        payload.header(),
                        payload.notes(),
                        payload.modifiers(),
                        payload.unitRolls(),
                        new CombatRollPayload.RollTotal(total.diceRolled(), h, total.misses(), total.maximumHits()));
            }
            afterTotal.append(Msg.of("combat.rollNote.mass")
                    .with("count", massHypnosisHits)
                    .build(game));
        }
        if (rollType == CombatRollType.combatround && SarcosaHeroHandler.isLeviathanCombatant(game, opponent)) {
            int cancelledHits =
                    SarcosaHeroHandler.consumeLeviathanCancellations(game, opponent, tile, combatOnHolder, h);
            if (cancelledHits > 0) {
                h -= cancelledHits;
                totalLine = CombatMessageHelper.displayHitResults(h, rollLang);
                if (payload.total() != null) {
                    CombatRollPayload.RollTotal total = payload.total();
                    payload = new CombatRollPayload(
                            payload.header(),
                            payload.notes(),
                            payload.modifiers(),
                            payload.unitRolls(),
                            new CombatRollPayload.RollTotal(
                                    total.diceRolled(), h, total.misses(), total.maximumHits()));
                }
                afterTotal.append(Msg.of("combat.rollNote.leviathan")
                        .with("count", cancelledHits)
                        .build(game));
            }
        }
        int shownHits = h;
        String message = combatSummary + rollResult.message(rollNotes, totalLine, afterTotal.toString());
        XytherisAbilityHandler.beginStingOfTheHiveRoll(game, player, tile, rollType, h);
        int round;
        String combatName =
                "combatRoundTracker" + opponent.getFaction() + tile.getPosition() + combatOnHolder.getName();
        if (game.getStoredValue(combatName).isEmpty()) {
            round = 0;
        } else {
            round = Integer.parseInt(game.getStoredValue(combatName));
        }
        int round2;
        String combatName2 = "combatRoundTracker" + player.getFaction() + tile.getPosition() + combatOnHolder.getName();
        if (game.getStoredValue(combatName2).isEmpty()) {
            round2 = 1;
        } else {
            round2 = Integer.parseInt(game.getStoredValue(combatName2));
        }

        if (round2 > round && rollType == CombatRollType.combatround && !supplementalCombatRoll) {
            VaettirRootCardHandler.clearHazardousRootCardModifiers(game);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("combat.rollNote.round").with("round", round2), game);
        }

        MessageHelper.sendMessageToChannel(event.getMessageChannel(), sb);
        if (rollType == CombatRollType.bombardment && opponent != player && opponent.hasTech("proxima") && h > 0) {
            if (opponent.hasTech("tf-proxima")) {
                message += Msg.of("combat.rollNote.proxima").with("count", 1).build(game);
                h--;
            } else {
                if (!bombardPlanet.isEmpty()) {
                    UnitHolder planet = game.getUnitHolderFromPlanet(bombardPlanet);
                    if (planet != null && planet.getGalvanizedUnitCount(player.getColorID()) > 0) {
                        int oldH = h;
                        h = Math.max(0, h - planet.getGalvanizedUnitCount(player.getColorID()));
                        message += Msg.of("combat.rollNote.proxima")
                                .with("count", oldH - h)
                                .build(game);
                    }
                }
            }
        }
        if (message.endsWith(";\n")) {
            message = message.substring(0, message.length() - 2);
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        MykomentoriTechHandler.offer(event, game, opponent);
        AxisUnitHandler.offerFlagshipRepair(event, game, player, tile, combatOnHolder, rollType, payload);
        if (rollType == CombatRollType.combatround && !supplementalCombatRoll) {
            MigoHarvestHandler.offerRedHarvest(game, player, payload, event.getMessageChannel());
        }
        XytherisPromissoryHandler.resolveSwarmSpawnAfterRoll(event, game, player, rollType);
        int colossusHits = rollType == CombatRollType.combatround
                        && combatOnHolder instanceof Planet
                        && player.hasUnit("sarcosa_mech")
                ? payload.unitRolls().stream()
                        .filter(unitRoll -> "sarcosa_mech".equals(unitRoll.unitId()))
                        .mapToInt(CombatRollPayload.UnitRoll::hits)
                        .sum()
                : 0;
        SarcosaUnitHandler.offerColossusInfantryDestruction(event, game, player, tile, combatOnHolder, colossusHits);
        int celestialDragonHits = Math.min(h, XinUnitHandler.getCelestialDragonHits(player, rollType, payload));
        if (celestialDragonHits > 0
                && XinUnitHandler.offerCelestialDragonHitAssignment(
                        event, game, player, opponent, tile, celestialDragonHits)) {
            h -= celestialDragonHits;
        }
        if (rollType == CombatRollType.combatround && opponent != player && !supplementalCombatRoll) {
            ToldarTechHandler.recordCombatRoundHits(game, player, tile, combatOnHolder, round2, h);
        }
        if (rollType != CombatRollType.bombardment) {
            BlueReverieTechHelper.registerStasisFieldGeneratorsUnitAbilityHits(
                    game, player, opponent, tile, rollType, h);
        }
        BlueReverieTechHelper.offerStasisFieldGeneratorsReleasePrompt(
                event, game, player, opponent, tile, combatOnHolder, rollType, bombardPlanet, payload);
        if (massHypnosisHits > 0 && !game.isFowMode()) {
            sendSpaceAssignHitsButtons(event, game, player, tile, massHypnosisHits);
        }
        ThronesUnitHandler.offerGholaAfterRoll(event, game, player, opponent, tile, combatOnHolder, rollType, payload);
        if (rollType == CombatRollType.combatround
                && Constants.SPACE.equalsIgnoreCase(unitHolderName)
                && opponent != player
                && !supplementalCombatRoll) {
            ArdentiaUnitHandler.offerSovereignsGavelButton(event, game, player, opponent, tile);
        }
        CombatReplayService combatReplayService = SpringContext.getBean(CombatReplayService.class);
        boolean trackedCandidateRoll =
                combatReplayService.isTrackedCandidateRoll(game, player, opponent, tile, rollType);
        combatReplayService.mirrorCombatRoll(
                game, player, opponent, tile, message, rollType, rollResult.whiff(), rollResult.slam(), payload);
        if (rollResult.thalnosRerollOffered()) {
            Button thalnosButton = Buttons.green(
                    "startThalnos_" + tile.getPosition() + "_" + unitHolderName,
                    Msg.of("combat.hits.thalnos.button"),
                    rollLang,
                    ExploreEmojis.Relic);
            Button decline = Buttons.declineDeleteButtonsGray(Lang.of(game));
            String thalnosMessage = Msg.of("combat.hits.thalnos").build(rollLang);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), thalnosMessage, List.of(thalnosButton, decline));
        }

        if (!game.isFowMode()) {
            if (!trackedCandidateRoll && !"none".equals(game.getStoredValue("surprisingDiceRoll"))) {
                StringBuilder disaster;
                if ("hits".equals(game.getStoredValue("surprisingDiceRoll"))) {
                    disaster = new StringBuilder(player.getRepresentation() + " has rolled grievously against "
                            + opponent.getRepresentation() + " in " + game.getName() + ".");
                } else {
                    disaster = new StringBuilder(player.getRepresentation() + " has rolled dismally against "
                            + opponent.getRepresentation() + " in " + game.getName() + ".");
                }
                for (String line : message.split("\n")) {
                    if (line.startsWith("> `") || line.strip().equals(totalLine.strip())) {
                        disaster.append('\n').append(line);
                    }
                }
                DisasterWatchHelper.sendMessageInDisasterWatch(game, disaster.toString());
            }
            List<Button> buttons = new ArrayList<>();
            if (rollType == CombatRollType.combatround && opponent != player) {
                if (combatOnHolder instanceof Planet) {
                    String msg2 = "\n" + sufferedHits(opponent, h, round2, false, rollLang);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg2);
                    if (!automated) {
                        if (h > 0) {
                            String msg = mayAutoassign(opponent, h, rollLang);
                            if (opponent.isDummy() || opponent.isNpc()) {
                                if (round2 > round && !supplementalCombatRoll) {
                                    buttons.add(rollNextRoundForDummyButton(
                                            opponent.dummyPlayerSpoof() + "combatRoll_" + tile.getPosition() + "_"
                                                    + combatOnHolder.getName(),
                                            round + 1,
                                            rollLang));
                                }
                                buttons.add(autoAssignForDummyButton(
                                        opponent.dummyPlayerSpoof()
                                                + AutoAssignGroundHitsButtonIds.format(combatOnHolder.getName(), h),
                                        h,
                                        rollLang));
                            } else {
                                if (round2 > round && !supplementalCombatRoll) {
                                    buttons.add(rollNextRoundButton(
                                            "combatRoll_" + tile.getPosition() + "_" + combatOnHolder.getName(),
                                            round + 1,
                                            rollLang));
                                }
                                buttons.add(autoAssignButton(
                                        opponent.factionButtonChecker()
                                                + AutoAssignGroundHitsButtonIds.format(combatOnHolder.getName(), h),
                                        h,
                                        rollLang));
                                buttons.add(manualAssignButton(
                                        "getDamageButtons_" + tile.getPosition() + "deleteThis_groundcombat",
                                        h,
                                        rollLang));
                                MonumentsBRButtonHandler.addSacredPoolsGroundCombatButton(
                                        buttons, game, opponent, tile, combatOnHolder.getName());

                                buttons.add(cancelHitButton(
                                        opponent.factionButtonChecker()
                                                + CancelGroundHitsButtonId.of(
                                                        tile.getPosition(), h, combatOnHolder.getName()),
                                        rollLang));
                                SomnusCoreHandler.addCancelButtons(
                                        buttons, game, opponent, tile, combatOnHolder.getName(), h);
                                if (opponent.hasTechReady("aojotunnwl")
                                        && JotunnAbilityHandler.hasJotunnStructure(opponent, game, tile)
                                        && JotunnTechHandler.getAdjacentStructureCount(game, opponent, tile) > 0) {
                                    buttons.add(JotunnTechHandler.getWardstoneLatticeButton(
                                            opponent, tile.getPosition(), combatOnHolder.getName(), h));
                                }
                                TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                                        buttons, game, opponent, tile, "ground", h);
                                AshenPromissoryHandler.addFromTheAshesButton(
                                        buttons, game, opponent, player, tile, combatOnHolder, h);
                                if (!supplementalCombatRoll && round2 == 1 && opponent.hasTech("threvenantr")) {
                                    RevenantTechHandler.addEternalAegisButton(
                                            buttons, game, opponent, player, tile, combatOnHolder, h);
                                }
                                ToldarTechHandler.addExhaustVirTrainingButton(
                                        buttons, opponent, player, tile, combatOnHolder, h);
                            }
                            int hitsToAssign = h;
                            Player hitAssignPlayer = opponent;
                            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                                    event.getMessageChannel(),
                                    msg,
                                    null,
                                    buttons,
                                    assignmentMessage -> ToldarTechHandler.recordAssignmentMessage(
                                            game,
                                            hitAssignPlayer,
                                            player,
                                            tile,
                                            combatOnHolder,
                                            round2,
                                            hitsToAssign,
                                            assignmentMessage));
                            if (opponent.hasTech("vpw")) {
                                msg = Msg.of("combat.hits.valkyrieParticleWeave")
                                        .withPlayer(player, PlayerForm.UNFOGGED)
                                        .build(rollLang);
                                buttons = new ArrayList<>();
                                buttons.add(autoAssignButton(
                                        player.factionButtonChecker()
                                                + AutoAssignGroundHitsButtonIds.format(combatOnHolder.getName(), 1),
                                        1,
                                        rollLang));
                                buttons.add(manualAssignButton(
                                        "getDamageButtons_" + tile.getPosition() + "deleteThis_groundcombat",
                                        1,
                                        rollLang));
                                MonumentsBRButtonHandler.addSacredPoolsGroundCombatButton(
                                        buttons, game, player, tile, combatOnHolder.getName());
                                buttons.add(cancelHitButton(
                                        player.factionButtonChecker()
                                                + CancelGroundHitsButtonId.of(
                                                        tile.getPosition(), 1, combatOnHolder.getName()),
                                        rollLang));
                                TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                                        buttons, game, player, tile, "ground", 1);
                                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
                            }
                        } else {
                            String msg = mayRollNextRound(opponent, round + 1, rollLang);
                            if (opponent.isDummy() || opponent.isNpc()) {
                                if (round2 > round && !supplementalCombatRoll) {
                                    buttons.add(rollNextRoundForDummyButton(
                                            opponent.dummyPlayerSpoof() + "combatRoll_" + tile.getPosition() + "_"
                                                    + combatOnHolder.getName(),
                                            round + 1,
                                            rollLang));
                                    MessageHelper.sendMessageToChannelWithButtons(
                                            event.getMessageChannel(), msg, buttons);
                                }

                            } else {
                                if (round2 > round && !supplementalCombatRoll) {
                                    buttons.add(rollNextRoundButton(
                                            "combatRoll_" + tile.getPosition() + "_" + combatOnHolder.getName(),
                                            round + 1,
                                            rollLang));
                                    MessageHelper.sendMessageToChannelWithButtons(
                                            event.getMessageChannel(), msg, buttons);
                                }
                            }
                            offerDuraniumRepairWithoutHits(event, opponent, tile, combatOnHolder, rollLang);
                        }
                    } else if (opponent.hasTech("vpw") && h > 0) {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Msg.of("combat.hits.sufferedValkyrieParticleWeave")
                                        .withPlayer(player)
                                        .build(rollLang));
                    }
                } else {
                    if (round2 > round && !supplementalCombatRoll) {
                        if (opponent.isDummy() || opponent.isNpc()) {
                            buttons.add(rollNextRoundForDummyButton(
                                    opponent.dummyPlayerSpoof() + "combatRoll_" + tile.getPosition() + "_"
                                            + combatOnHolder.getName(),
                                    round + 1,
                                    rollLang));
                        } else {
                            buttons.add(rollNextRoundButton(
                                    "combatRoll_" + tile.getPosition() + "_" + combatOnHolder.getName(),
                                    round + 1,
                                    rollLang));
                        }
                    }
                    String msg = "\n" + sufferedHits(opponent, h, round2, supplementalCombatRoll, rollLang);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
                    if (h > 0) {
                        String factionChecker = "FFCC_" + opponent.getFaction() + "_";
                        if (opponent.isDummy() || opponent.isNpc()) {
                            buttons.add(autoAssignForDummyButton(
                                    opponent.dummyPlayerSpoof() + "autoAssignSpaceHits_" + tile.getPosition() + "_" + h,
                                    h,
                                    rollLang));

                        } else {
                            buttons.add(autoAssignButton(
                                    factionChecker + "autoAssignSpaceHits_" + tile.getPosition() + "_" + h,
                                    h,
                                    rollLang));
                            buttons.add(manualAssignButton(
                                    "getDamageButtons_" + tile.getPosition() + "deleteThis_spacecombat", h, rollLang));
                            buttons.add(cancelHitButton(
                                    factionChecker + "cancelSpaceHits_" + tile.getPosition() + "_" + h, rollLang));
                            SomnusCoreHandler.addCancelButtons(buttons, game, opponent, tile, null, h);
                            if (opponent.hasTechReady("aojotunnwl")
                                    && JotunnAbilityHandler.hasJotunnStructure(opponent, game, tile)
                                    && JotunnTechHandler.getAdjacentStructureCount(game, opponent, tile) > 0) {
                                buttons.add(JotunnTechHandler.getWardstoneLatticeButton(
                                        opponent, tile.getPosition(), Constants.SPACE, h));
                            }
                            TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                                    buttons, game, opponent, tile, "space", h);
                            VanguardUnitHandler.addSpaceCombatHitButtons(buttons, game, opponent, tile, h);
                        }

                        if (!supplementalCombatRoll && round2 == 1 && opponent.hasTech("threvenantr")) {
                            RevenantTechHandler.addEternalAegisButton(
                                    buttons, game, opponent, player, tile, combatOnHolder, h);
                        }
                        ToldarTechHandler.addExhaustVirTrainingButton(
                                buttons, opponent, player, tile, combatOnHolder, h);

                        String msg2 = mayAutomaticallyAssign(opponent, h, rollLang) + " "
                                + ButtonHelperModifyUnits.autoAssignSpaceCombatHits(
                                        opponent, game, tile, h, event, true);
                        if (opponent.hasRelic("metalivoidshielding")) {
                            RelicModel relicModel = Mapper.getRelic("metalivoidshielding");
                            msg2 += Msg.of("combat.rollNote.relic")
                                    .with("name", relicModel.localizedName(Lang.of(game)))
                                    .build(game);
                        }
                        int hitsToAssign = h;
                        Player hitAssignPlayer = opponent;
                        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                                event.getMessageChannel(),
                                msg2,
                                null,
                                buttons,
                                assignmentMessage -> ToldarTechHandler.recordAssignmentMessage(
                                        game,
                                        hitAssignPlayer,
                                        player,
                                        tile,
                                        combatOnHolder,
                                        round2,
                                        hitsToAssign,
                                        assignmentMessage));
                    } else {
                        String msg2 = mayRollNextRound(opponent, round + 1, rollLang);
                        if (round2 > round) {
                            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg2, buttons);
                        }
                        offerDuraniumRepairWithoutHits(event, opponent, tile, combatOnHolder, rollLang);
                    }
                }
            }
            if (rollType == CombatRollType.AFB && h > 0) {
                String msg2 = Msg.of("combat.hits.mayAutomaticallyAssignAfb")
                                .withPlayer(opponent)
                                .with("count", h)
                                .build(rollLang)
                        + BlueReverieTechHelper.getStasisFieldGeneratorsHitAssignmentReminder(game, player, rollType);
                if (opponent.isNpc() || opponent.isDummy()) {
                    buttons.add(autoAssignForDummyButton(
                            opponent.dummyPlayerSpoof() + "autoAssignAFBHits_" + tile.getPosition() + "_" + h,
                            h,
                            rollLang));
                } else {
                    buttons.add(autoAssignButton(
                            opponent.factionButtonChecker() + "autoAssignAFBHits_" + tile.getPosition() + "_" + h,
                            h,
                            rollLang));
                    buttons.add(manualAssignButton(
                            opponent.factionButtonChecker() + "getDamageButtons_" + tile.getPosition() + "_afb",
                            h,
                            rollLang));
                    buttons.add(cancelHitButton(
                            opponent.factionButtonChecker() + "cancelAFBHits_" + tile.getPosition() + "_" + h,
                            rollLang));
                    TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                            buttons, game, opponent, tile, "afb", h);
                }
                List<Button> stingOfTheHiveButtons = XytherisAbilityHandler.getStingOfTheHiveHitReplacementButtons(
                        game, player, tile, CombatRollType.AFB, opponent, h);
                if (!stingOfTheHiveButtons.isEmpty()) {
                    buttons.addAll(stingOfTheHiveButtons);
                    msg2 += Msg.of("combat.rollNote.mines")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game);
                }
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg2, buttons);
            }
        } else {
            if (isFoWPrivateChannelRoll(player, event)) {
                if (rollType == CombatRollType.SpaceCannonOffence) {
                    // If roll was from pds button in private channel, send the result to the target
                    MessageHelper.sendMessageToChannel(
                            opponent.getCorrectChannel(),
                            opponent.getRepresentationUnfogged() + " "
                                    + FOWCombatThreadMirroring.combatRollResult(
                                            player, heading.subject(), shownHits, Lang.of(opponent)));
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("combat.hits.fowRollResultSent")
                                    .withPlayer(opponent, PlayerForm.REPRESENTATION_NO_PING)
                                    .build(rollLang));
                } else if (rollType == CombatRollType.bombardment) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("combat.hits.fowBombardmentNotRelayed")
                                    .withPlayer(player, PlayerForm.UNFOGGED)
                                    .build(rollLang));
                }
            }
            if ((opponent.isDummy() || opponent.isNpc()) && h > 0) {
                List<Button> buttons = new ArrayList<>();
                if (combatOnHolder instanceof Planet) {
                    if (round2 > round) {
                        buttons.add(rollNextRoundForDummyButton(
                                opponent.dummyPlayerSpoof() + "combatRoll_" + tile.getPosition() + "_"
                                        + combatOnHolder.getName(),
                                round + 1,
                                rollLang));
                    }
                    buttons.add(autoAssignForDummyButton(
                            opponent.dummyPlayerSpoof()
                                    + AutoAssignGroundHitsButtonIds.format(combatOnHolder.getName(), h),
                            h,
                            rollLang));
                    String msg = mayAutoassign(opponent, h, rollLang);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
                } else {
                    String msg2 = mayAutomaticallyAssign(opponent, h, rollLang);
                    if (rollType == CombatRollType.AFB) {
                        buttons.add(autoAssignForDummyButton(
                                opponent.dummyPlayerSpoof() + "autoAssignAFBHits_" + tile.getPosition() + "_" + h,
                                h,
                                rollLang));
                    } else {
                        buttons.add(autoAssignForDummyButton(
                                opponent.dummyPlayerSpoof() + "autoAssignSpaceHits_" + tile.getPosition() + "_" + h,
                                h,
                                rollLang));
                        msg2 += ButtonHelperModifyUnits.autoAssignSpaceCombatHits(opponent, game, tile, h, event, true);
                    }
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg2, buttons);
                }
            }
        }

        boolean assignInOpponentChannel = isFoWPrivateChannelRoll(player, event) || isFoWDummyRoll(game, player);
        if ((!game.isFowMode() || assignInOpponentChannel)
                && rollType == CombatRollType.SpaceCannonOffence
                && h > 0
                && (opponent != player || targetPlayer != null)) {
            MessageChannel channel = assignInOpponentChannel ? opponent.getCorrectChannel() : event.getMessageChannel();
            if (!BlueReverieTechHelper.offerGravitonLaserSystemAfterSpaceCannon(
                    game, player, opponent, tile, h, event)) {
                sendSpaceCannonOffenceHitAssignment(game, player, opponent, tile, h, channel, event);
            }
        }

        if (rollType == CombatRollType.SpaceCannonDefence && h > 0 && opponent != player) {
            if (combatOnHolder instanceof Planet planet) {
                MessageChannel channel = game.isFowMode() ? opponent.getCorrectChannel() : event.getMessageChannel();
                sendSpaceCannonDefenceHitAssignment(game, player, opponent, tile, planet, h, channel);
            }
            List<Button> stingOfTheHiveButtons = XytherisAbilityHandler.getStingOfTheHiveHitReplacementButtons(
                    game, player, tile, CombatRollType.SpaceCannonDefence, opponent, h);
            if (!stingOfTheHiveButtons.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Msg.of("combat.rollNote.hive")
                                .withPlayer(player)
                                .with("opponent", Arg.player(opponent, PlayerForm.REPRESENTATION_NO_PING))
                                .build(game),
                        stingOfTheHiveButtons);
            }
        }

        if (rollType == CombatRollType.AFB && player.hasUnlockedBreakthrough("vyserixbt")) {
            VyserixBreakthroughHandler.offerMoraySystemButtons(event, game, player, tile, h);
        }

        if (rollType != CombatRollType.combatround
                && h >= 3
                && player.hasLeader("xytheriscommander")
                && !player.hasLeaderUnlocked("xytheriscommander")) {
            UnlockLeaderService.unlockLeader("xytheriscommander", game, player);
        }
        if (rollType != CombatRollType.combatround && h >= 1 && player.hasTech("thxytherisr")) {
            MessageHelper.sendMessageToChannelWithButton(
                    event.getMessageChannel(),
                    Msg.of("combat.rollNote.nutrients").withPlayer(player).build(game),
                    XytherisTechHandler.getBiomechanicalButton(event, game, player, h));
        }

        if (rollType == CombatRollType.bombardment) {
            if (player == game.getActivePlayer() && player.hasUnit("ashen_flagship")) {
                var flagshipRolls = payload.unitRolls().stream()
                        .filter(unitRoll -> "ashen_flagship".equals(unitRoll.unitId()))
                        .toList();
                if (!flagshipRolls.isEmpty()) {
                    int flagshipHits = flagshipRolls.stream()
                            .mapToInt(CombatRollPayload.UnitRoll::hits)
                            .sum();
                    AshenUnitHandler.offerFlagshipCapture(event, game, player, flagshipHits);
                }
            }
            AshenLeadersHandler.offerCommanderBombardmentButtons(event, game, player, h);
            if (h >= 2) {
                CommanderUnlockCheckService.checkPlayer(player, "ashen");
            }
            if (AshenBreakthroughHandler.offerHitReplacement(event, game, player, tile, bombardPlanet, h)) {
                return h;
            }
            if (BrynfolkBreakthroughHandler.offerHitReplacement(event, game, player, tile, bombardPlanet, h)) {
                return h;
            }
            if (VaettirTechHandler.resolveYggdrasilsWrath(event, game, player, opponent, tile, bombardPlanet, h)) {
                return h;
            }
            if (h > 0) {
                int warSunHits = payload.unitRolls().stream()
                        .filter(unitRoll -> "ws".equalsIgnoreCase(unitRoll.baseType())
                                || "warsun".equalsIgnoreCase(unitRoll.baseType()))
                        .mapToInt(CombatRollPayload.UnitRoll::hits)
                        .sum();
                if (player.hasTech("x89c4") && !AshenLeadersHandler.isHeroBombardmentResolving(game, player)) {
                    warSunHits *= 2;
                }
                if (game.isConventionsOfWarAbandonedMode()) {
                    warSunHits *= 3;
                }
                if (player.hasStoredValue("RazeFaction")) {
                    warSunHits *= 2;
                }
                if (!game.isFowMode()) {
                    List<Button> buttons = new ArrayList<>();

                    buttons.add(Buttons.red(
                            "getDamageButtons_" + tile.getPosition() + "_bombardment",
                            Msg.of("combat.hits.assign.button").with("count", h),
                            rollLang));
                    for (Player p2 : game.getRealPlayersNNeutral()) {
                        if (p2 == player) {
                            continue;
                        }
                        if (!bombardPlanet.isEmpty()
                                && FoWHelper.playerHasUnitsOnPlanet(p2, game.getUnitHolderFromPlanet(bombardPlanet))) {
                            if (p2.isRealPlayer()) {
                                List<Button> targetButtons = new ArrayList<>();
                                targetButtons.add(autoAssignButton(
                                        p2.factionButtonChecker()
                                                + AutoAssignGroundHitsButtonIds.format(bombardPlanet, h),
                                        h,
                                        rollLang));
                                targetButtons.addAll(buttons);
                                BlueReverieTechHelper.registerStasisFieldGeneratorsUnitAbilityHits(
                                        game, player, p2, tile, rollType, h);
                                List<Button> stingOfTheHiveButtons =
                                        XytherisAbilityHandler.getStingOfTheHiveHitReplacementButtons(
                                                game, player, tile, CombatRollType.bombardment, p2, h);
                                if (!stingOfTheHiveButtons.isEmpty()) {
                                    targetButtons.addAll(stingOfTheHiveButtons);
                                }
                                String assignmentMessage = Msg.of("combat.hits.assignBombardment")
                                                .withPlayer(p2)
                                                .with("count", h)
                                                .build(rollLang)
                                        + BlueReverieTechHelper.getStasisFieldGeneratorsHitAssignmentReminder(
                                                game, player, rollType);
                                if (!stingOfTheHiveButtons.isEmpty()) {
                                    assignmentMessage += Msg.of("combat.rollNote.mines")
                                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                            .build(game);
                                }
                                MessageHelper.sendMessageToChannelWithButtons(
                                        game.isFowMode() ? p2.getCorrectChannel() : event.getMessageChannel(),
                                        assignmentMessage,
                                        targetButtons);
                            } else {
                                List<Button> buttons2 = new ArrayList<>();
                                buttons2.add(autoAssignForDummyButton(
                                        p2.dummyPlayerSpoof()
                                                + AutoAssignGroundHitsButtonIds.format(
                                                        game.getUnitHolderFromPlanet(bombardPlanet)
                                                                .getName(),
                                                        h),
                                        h,
                                        rollLang));
                                BlueReverieTechHelper.registerStasisFieldGeneratorsUnitAbilityHits(
                                        game, player, p2, tile, rollType, h);
                                List<Button> stingOfTheHiveButtons =
                                        XytherisAbilityHandler.getStingOfTheHiveHitReplacementButtons(
                                                game, player, tile, CombatRollType.bombardment, p2, h);
                                if (!stingOfTheHiveButtons.isEmpty()) {
                                    buttons2.addAll(stingOfTheHiveButtons);
                                }
                                String assignmentMessage = Msg.of("combat.hits.assignBombardmentForDummy")
                                                .withPlayer(player)
                                                .with("count", h)
                                                .build(rollLang)
                                        + BlueReverieTechHelper.getStasisFieldGeneratorsHitAssignmentReminder(
                                                game, player, rollType);
                                if (!stingOfTheHiveButtons.isEmpty()) {
                                    assignmentMessage += Msg.of("combat.rollNote.mines")
                                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                            .build(game);
                                }
                                MessageHelper.sendMessageToChannelWithButtons(
                                        game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                                        assignmentMessage,
                                        buttons2);
                            }
                        }
                    }
                }
                if (player.hasAbility("meteor_slings")
                        || player.getPromissoryNotes().containsKey("dspnkhra")) {
                    List<Button> buttons = new ArrayList<>();
                    String planet = game.getStoredValue("bombardmentTarget" + player.getFaction());
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "meteorSlings_" + planet,
                            Msg.of("combat.rollNote.infantry.button")
                                    .with("planet", Helper.getPlanetRepresentation(planet, game)),
                            Lang.of(game)));

                    KhraskBreakthroughService.addMendedGroveButton(buttons, game, player, planet, h);
                    buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
                    String msg2 = Msg.of("combat.rollNote.bombard")
                            .withPlayer(player)
                            .with("count", h)
                            .build(game);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg2, buttons);
                }
                if (player.hasUnlockedBreakthrough("kalorabt")) {
                    KaloraBreakthroughHandler.offerCommitInfantryButton(event, game, player, tile, bombardPlanet);
                }
            }
            if (player.hasTech("x89c4") && !AshenLeadersHandler.isHeroBombardmentResolving(game, player)) {
                for (Player p2 : game.getRealPlayers()) {
                    if (p2.hasPlanetReady(bombardPlanet)) {
                        Planet planet = game.getPlanetsInfo().get(bombardPlanet);
                        if (p2.hasUnlockedBreakthrough("migobt")
                                && planet != null
                                && !planet.getTechSpecialities().isEmpty()) {
                            MessageHelper.sendMessageToChannel(
                                    p2.getCorrectChannel(),
                                    Msg.of("combat.combatRoll.yourPlanetWouldHaveBeenExhausted")
                                            .withPlayer(p2)
                                            .with("planet", Helper.getPlanetRepresentation(bombardPlanet, game))
                                            .with(
                                                    "player2",
                                                    (game.isFowMode()
                                                            ? Msg.of("fow.anotherPlayer")
                                                            : Arg.player(
                                                                    player, Arg.PlayerForm.REPRESENTATION_NO_PING)))
                                            .build(game));
                            continue;
                        }
                        PlanetExhaust.doAction(p2, bombardPlanet, game);
                        MessageHelper.sendMessageToChannel(
                                p2.getCorrectChannel(),
                                Msg.of("combat.combatRoll.yourPlanetWasExhaustedWhenBombarded")
                                        .withPlayer(p2)
                                        .with("planet", Helper.getPlanetRepresentation(bombardPlanet, game))
                                        .with(
                                                "player2",
                                                (game.isFowMode()
                                                        ? Msg.of("fow.anotherPlayer")
                                                        : Arg.player(player, Arg.PlayerForm.REPRESENTATION_NO_PING)))
                                        .build(game));
                        break;
                    }
                }
            }
        }

        return h;
    }

    public static void sendSpaceAssignHitsButtons(
            GenericInteractionCreateEvent event, Game game, Player opponent, Tile tile, int hits) {
        sendSpaceAssignHitsButtons(
                event,
                game,
                opponent,
                tile,
                hits,
                game.isFowMode() ? opponent.getCorrectChannel() : event.getMessageChannel());
    }

    public static void sendSpaceAssignHitsButtons(
            GenericInteractionCreateEvent event,
            Game game,
            Player opponent,
            Tile tile,
            int hits,
            MessageChannel channel) {
        SupportedLanguage lang = Lang.of(opponent);
        List<Button> buttons = new ArrayList<>();

        if (opponent.isDummy() || opponent.isNpc()) {
            String id = opponent.dummyPlayerSpoof() + "autoAssignSpaceHits_" + tile.getPosition() + "_" + hits;
            buttons.add(autoAssignForDummyButton(id, hits, lang));

        } else {
            String assignID =
                    opponent.factionButtonChecker() + "autoAssignSpaceHits_" + tile.getPosition() + "_" + hits;
            buttons.add(autoAssignButton(assignID, hits, lang));

            String manualID = "getDamageButtons_" + tile.getPosition() + "deleteThis_spacecombat";
            buttons.add(manualAssignButton(manualID, hits, lang));

            String cancelID = opponent.factionButtonChecker() + "cancelSpaceHits_" + tile.getPosition() + "_" + hits;
            buttons.add(cancelHitButton(cancelID, lang));
            TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                    buttons, game, opponent, tile, "space", hits);
            VanguardUnitHandler.addSpaceCombatHitButtons(buttons, game, opponent, tile, hits);
        }

        String msg2 = mayAutomaticallyAssign(opponent, hits, lang) + " ";
        msg2 += ButtonHelperModifyUnits.autoAssignSpaceCombatHits(opponent, game, tile, hits, event, true);
        if (opponent.hasRelic("metalivoidshielding")) {
            RelicModel relicModel = Mapper.getRelic("metalivoidshielding");
            msg2 += Msg.of("combat.rollNote.relic")
                    .with("name", relicModel.localizedName(lang))
                    .build(lang);
        }
        MessageHelper.sendMessageToChannelWithButtons(channel, msg2, buttons);
    }

    private static void offerDuraniumRepairWithoutHits(
            GenericInteractionCreateEvent event,
            Player opponent,
            Tile tile,
            UnitHolder combatOnHolder,
            SupportedLanguage lang) {
        if (!opponent.hasTech("da") || !hasDamagedUnit(opponent, combatOnHolder)) return;
        String buttonPrefix =
                opponent.isDummy() || opponent.isNpc() ? opponent.dummyPlayerSpoof() : opponent.factionButtonChecker();
        String repairId = combatOnHolder instanceof Planet
                ? AutoAssignGroundHitsButtonIds.format(combatOnHolder.getName(), 0)
                : "autoAssignSpaceHits_" + tile.getPosition() + "_0";
        List<Button> buttons = List.of(
                Buttons.green(buttonPrefix + repairId, Msg.of("combat.hits.duraniumRepair.button"), lang),
                Buttons.declineDeleteButtonsGray(Lang.of(opponent)));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("combat.hits.duraniumRepair")
                        .withPlayer(opponent, PlayerForm.UNFOGGED)
                        .build(lang),
                buttons);
    }

    private static String sufferedHits(
            Player opponent, int hits, int round, boolean supplemental, SupportedLanguage lang) {
        String key = supplemental ? "combat.hits.suffered" : "combat.hits.sufferedInRound";
        return Msg.of(key)
                .with("player", opponent.getRepresentation(true, true, true, true))
                .with("count", hits)
                .with("round", round)
                .build(lang);
    }

    private static String mayAutomaticallyAssign(Player opponent, int hits, SupportedLanguage lang) {
        return Msg.of("combat.hits.mayAutomaticallyAssign")
                .withPlayer(opponent, PlayerForm.REPRESENTATION_NO_PING)
                .with("count", hits)
                .build(lang);
    }

    private static String mayAutoassign(Player opponent, int hits, SupportedLanguage lang) {
        return Msg.of("combat.hits.mayAutoassign")
                .withPlayer(opponent, PlayerForm.UNFOGGED)
                .with("count", hits)
                .build(lang);
    }

    private static String mayRollNextRound(Player opponent, int nextRound, SupportedLanguage lang) {
        return Msg.of("combat.hits.mayRollNextRound")
                .withPlayer(opponent, PlayerForm.UNFOGGED)
                .with("round", nextRound)
                .build(lang);
    }

    private static Button autoAssignButton(String id, int hits, SupportedLanguage lang) {
        return CombatHitButtons.autoAssign(id, hits, lang);
    }

    private static Button autoAssignForDummyButton(String id, int hits, SupportedLanguage lang) {
        return Buttons.green(id, Msg.of("combat.hits.autoAssignForDummy.button").with("count", hits), lang);
    }

    private static Button manualAssignButton(String id, int hits, SupportedLanguage lang) {
        return CombatHitButtons.manualAssign(id, hits, lang);
    }

    private static Button cancelHitButton(String id, SupportedLanguage lang) {
        return CombatHitButtons.cancelHit(id, lang);
    }

    private static Button rollNextRoundButton(String id, int nextRound, SupportedLanguage lang) {
        return Buttons.blue(id, Msg.of("combat.hits.rollNextRound.button").with("round", nextRound), lang);
    }

    private static Button rollNextRoundForDummyButton(String id, int nextRound, SupportedLanguage lang) {
        return Buttons.blue(
                id, Msg.of("combat.hits.rollNextRoundForDummy.button").with("round", nextRound), lang);
    }

    private static String notice(Msg msg, Player player) {
        return msg.build(Lang.of(player));
    }

    private static String dragonBombardment(
            String key, Player player, int hits, String planet, SupportedLanguage lang) {
        Msg msg = Msg.of(key).withPlayer(player).with("count", hits).with("planet", planet);
        return msg.build(lang);
    }

    private static boolean hasDamagedUnit(Player player, UnitHolder unitHolder) {
        return unitHolder.getUnitKeys().stream()
                .anyMatch(
                        unitKey -> player.unitBelongsToPlayer(unitKey) && unitHolder.getDamagedUnitCount(unitKey) > 0);
    }

    // This roll was made from fow private channel and not from a combat thread
    private static boolean isFoWDummyRoll(Game game, Player player) {
        return game.isFowMode() && (player.isDummy() || player.isNpc());
    }

    private static boolean isFoWPrivateChannelRoll(Player player, GenericInteractionCreateEvent event) {
        return event.getMessageChannel().equals(player.getPrivateChannel());
    }

    public static String rollForUnits(
            Map<UnitModel, Integer> playerUnitsFlat,
            List<NamedCombatModifierModel> extraRolls,
            List<NamedCombatModifierModel> autoMods,
            List<NamedCombatModifierModel> tempMods,
            Player player,
            Player opponent,
            Game game,
            CombatRollType rollType,
            GenericInteractionCreateEvent event,
            Tile activeSystem,
            UnitHolder unitHolder) {
        return rollForUnitsResult(
                        playerUnitsFlat,
                        extraRolls,
                        autoMods,
                        tempMods,
                        player,
                        opponent,
                        game,
                        rollType,
                        event,
                        activeSystem,
                        unitHolder)
                .message();
    }

    public static CombatRollResult rollForUnitsResult(
            Map<UnitModel, Integer> playerUnitsFlat,
            List<NamedCombatModifierModel> extraRolls,
            List<NamedCombatModifierModel> autoMods,
            List<NamedCombatModifierModel> tempMods,
            Player player,
            Player opponent,
            Game game,
            CombatRollType rollType,
            GenericInteractionCreateEvent event,
            Tile activeSystem,
            UnitHolder unitHolder) {
        Map<Pair<UnitModel, UnitHolder>, Integer> playerUnits = new LinkedHashMap<>();
        playerUnitsFlat.forEach((model, count) -> playerUnits.put(new ImmutablePair<>(model, unitHolder), count));
        return rollForUnitsWithResult(
                playerUnits,
                extraRolls,
                autoMods,
                tempMods,
                player,
                opponent,
                game,
                rollType,
                event,
                activeSystem,
                unitHolder);
    }

    static CombatRollResult rollForUnitsWithResult(
            Map<Pair<UnitModel, UnitHolder>, Integer> playerUnits,
            List<NamedCombatModifierModel> extraRolls,
            List<NamedCombatModifierModel> autoMods,
            List<NamedCombatModifierModel> tempMods,
            Player player,
            Player opponent,
            Game game,
            CombatRollType rollType,
            GenericInteractionCreateEvent event,
            Tile activeSystem,
            UnitHolder unitHolder) {
        String result = "";
        int expectedHitsBeforeRoll = player.getExpectedHitsTimes10();
        RollPayloadBuilder payloadBuilder = new RollPayloadBuilder();
        List<CombatRollPayload.CombatRollNote> delayedAfterTotalNotes = new ArrayList<>();

        List<NamedCombatModifierModel> mods = new ArrayList<>(autoMods);
        mods.addAll(tempMods);
        Set<NamedCombatModifierModel> set2 = new HashSet<>(mods);
        mods = new ArrayList<>(set2);

        List<NamedCombatModifierModel> modAndExtraRolls = new ArrayList<>(mods);
        modAndExtraRolls.addAll(extraRolls);
        Set<NamedCombatModifierModel> set = new HashSet<>(modAndExtraRolls);
        List<NamedCombatModifierModel> uniqueList = new ArrayList<>(set);
        Map<UnitModel, Integer> playerUnitsFlat = new LinkedHashMap<>();
        playerUnits.forEach((k, v) -> playerUnitsFlat.merge(k.getLeft(), v, Integer::sum));
        SupportedLanguage lang = Lang.of(player);
        String modifierLines = CombatMessageHelper.displayModifiers("", playerUnitsFlat, uniqueList, lang);
        payloadBuilder.addModifierDisplays(
                uniqueList, playerUnitsFlat, player, opponent, game, rollType, activeSystem, unitHolder);

        List<NamedCombatModifierModel> cappedDiceModifiers = mods.stream()
                .filter(modifier -> modifier.getModifier().getMaxDice() != null)
                .toList();
        List<NamedCombatModifierModel> appliedMods = mods.stream()
                .filter(modifier -> modifier.getModifier().getMaxDice() == null)
                .toList();
        Map<NamedCombatModifierModel, Integer> cappedDiceRemaining = new IdentityHashMap<>();
        for (NamedCombatModifierModel modifier : cappedDiceModifiers) {
            cappedDiceRemaining.put(modifier, CombatModHelper.getMaxDice(modifier.getModifier(), player, opponent));
        }

        // Actually roll for each unit
        int totalHits = 0;
        int letnevBTBoost = 0;
        double chanceOfAllHits = Math.nextDown(100.0);
        double chanceOfAllMiss = Math.nextDown(100.0);
        int maximumHits = 0;

        List<UnitModel> playerUnitsList =
                playerUnits.keySet().stream().map(Pair::getLeft).collect(Collectors.toList());
        boolean toldarCommanderCanReroll = rollType == CombatRollType.combatround
                && game.playerHasLeaderUnlockedOrAlliance(player, "toldarcommander")
                && playerUnits.values().stream().mapToInt(Integer::intValue).sum()
                        > getUnitsInCombat(activeSystem, unitHolder, opponent, event, rollType, game).values().stream()
                                .mapToInt(Integer::intValue)
                                .sum();
        List<UnitType> playerUnitTypes =
                playerUnitsList.stream().map(UnitModel::getUnitType).toList();
        boolean hacanFlagship = player.hasUnit("hacan_flagship") && playerUnitTypes.contains(UnitType.Flagship);
        boolean tkHacanWarsun = player.hasUnit("tk-fallofkenara") && playerUnitTypes.contains(UnitType.Warsun);
        List<Button> hacanFsButtons = new ArrayList<>();
        List<UnitType> hacanFsThalnosDestroyTypes = new ArrayList<>();
        int nearMisses = 0;
        boolean isThalnosReroll = "true".equalsIgnoreCase(game.getStoredValue("thalnosPlusOne"));
        boolean trackPsychoactive = event != null
                && rollType == CombatRollType.combatround
                && !isThalnosReroll
                && opponent != null
                && opponent != player
                && opponent.hasTechReady("dsmykog");
        List<MykomentoriTechHandler.RolledUnit> psychoactiveUnits = new ArrayList<>();
        int combatTransportRerolls = isThalnosReroll
                ? 0
                : GheminaUnitHandler.combatTransportRerolls(game, player, activeSystem, unitHolder, rollType);
        List<GheminaUnitHandler.RerollCandidate> combatTransportCandidates = new ArrayList<>();
        boolean asymmetricStrikes = !isThalnosReroll
                && player.hasTech("resmenr")
                && player == game.getActivePlayer()
                && rollType == CombatRollType.combatround
                && Constants.SPACE.equalsIgnoreCase(unitHolder.getName());
        List<GheminaUnitHandler.RerollCandidate> asymmetricCandidates = new ArrayList<>();
        String raidingUnit = rollType == CombatRollType.combatround && !isThalnosReroll
                ? GheminaBreakthroughService.consumeSelection(game, player, activeSystem, unitHolder)
                : "";

        int totalMisses = 0;
        UnitHolder space = activeSystem.getUnitHolders().get("space");
        StringBuilder extra = new StringBuilder();
        boolean usesX89c4 = player.hasTech("x89c4")
                && !AshenLeadersHandler.isHeroBombardmentResolving(game, player)
                && (rollType == CombatRollType.combatround || rollType == CombatRollType.bombardment)
                && (!"space".equalsIgnoreCase(unitHolder.getName()) || rollType == CombatRollType.bombardment);
        if (rollType == CombatRollType.combatround
                && ButtonHelper.doesPlayerHaveFSHere("letnev_flagship", player, activeSystem)
                && "space".equalsIgnoreCase(unitHolder.getName())
                && unitHolder.getDamagedUnitCount(UnitType.Flagship, player.getColorID()) > 0) {
            result = Msg.of("combat.notes.arcSecundusRepaired").build(lang) + "\n" + result;
            payloadBuilder.addNote(new CombatRollPayload.CombatRollNote(
                    CombatRollNoteType.UNIT_REPAIRED,
                    CombatRollNotePlacement.BEFORE_MODIFIERS,
                    "letnev_flagship",
                    "letnev_flagship",
                    1,
                    Map.of("timing", "START_OF_COMBAT_ROUND")));
            activeSystem.removeUnitDamage(
                    unitHolder.getName(), Mapper.getUnitKey(AliasHandler.resolveUnit("fs"), player.getColorID()), 1);
        }
        if (rollType == CombatRollType.combatround
                && player.ownsUnit("naaz_voltron")
                && "space".equalsIgnoreCase(unitHolder.getName())
                && unitHolder.getDamagedUnitCount(UnitType.Mech, player.getColorID()) > 0) {
            result = Msg.of("combat.notes.eidolonMaximumRepaired").build(lang) + "\n" + result;
            payloadBuilder.addNote(new CombatRollPayload.CombatRollNote(
                    CombatRollNoteType.UNIT_REPAIRED,
                    CombatRollNotePlacement.BEFORE_MODIFIERS,
                    "naaz_voltron",
                    "naaz_voltron",
                    1,
                    Map.of("timing", "START_OF_COMBAT_ROUND")));
            activeSystem.removeUnitDamage(
                    unitHolder.getName(), Mapper.getUnitKey(AliasHandler.resolveUnit("mf"), player.getColorID()), 1);
        }
        StringBuilder resultBuilder = new StringBuilder(result);
        if (player.hasTech("resjolr") && rollType != CombatRollType.combatround) {
            resultBuilder.append("_Hylar Mastery_: each unmodified 10 produces 1 additional hit.\n");
        }
        boolean xytherisHeroBonus =
                XytherisLeadersHandler.hasHeroUnitAbilityRollBonus(game, player, activeSystem, unitHolder, rollType);
        if (xytherisHeroBonus) {
            resultBuilder.append("Applied +4 to all dice with _Call of the Queen - The Endless Swarm_.\n");
        }
        boolean metaliVoidCounted = false;
        String highestValueSingleUnitKey = "highestValueSingleUnit" + player.getFaction();
        String storedHighestValueUnit = game.getStoredValue(highestValueSingleUnitKey);
        boolean unitUndecided = storedHighestValueUnit.isEmpty()
                || playerUnits.keySet().stream()
                        .noneMatch(k -> k.getLeft().getAsyncId().equalsIgnoreCase(storedHighestValueUnit));
        if (!storedHighestValueUnit.isEmpty() && unitUndecided) {
            // A manual Gravleash/Supercharge choice (chooseGravleash_) that isn't part of this combat
            // round - wrong tile, or the chosen unit has since died/retreated - would otherwise block
            // auto-pick forever, since this flag never becomes true again once set.
            game.removeStoredValue(highestValueSingleUnitKey);
        }
        if (rollType == CombatRollType.combatround
                && (player.hasTech("tf-supercharge")
                        || (player.hasUnlockedBreakthrough("letnevbt")
                                && "space".equalsIgnoreCase(unitHolder.getName())))) {
            int max = 0;
            for (Map.Entry<Pair<UnitModel, UnitHolder>, Integer> entry : playerUnits.entrySet()) {
                UnitModel unitModel = entry.getKey().getLeft();
                UnitHolder perUnitHolder = entry.getKey().getRight();
                int numOfUnit = entry.getValue();
                int extraRollsForUnit = CombatModHelper.getCombinedModifierForUnit(
                        unitModel,
                        numOfUnit,
                        extraRolls,
                        player,
                        opponent,
                        game,
                        playerUnitsList,
                        CombatRollType.combatround,
                        activeSystem,
                        perUnitHolder);
                unitModel.getCombatDieCountForAbility(CombatRollType.combatround, player);
                int numRollsPerUnit;
                CombatStatsService.CombatRoundProfile combatRoundProfile = CombatStatsService.getCombatRoundProfile(
                        true, unitModel, player, activeSystem, opponent, false);
                numRollsPerUnit = combatRoundProfile.diceCount();
                if (numRollsPerUnit + Math.min(1, extraRollsForUnit) > max && unitUndecided) {
                    max = numRollsPerUnit + Math.min(1, extraRollsForUnit);
                    game.setStoredValue("highestValueSingleUnit" + player.getFaction(), unitModel.getAsyncId());
                }
                if (player.hasUnlockedBreakthrough("letnevbt") && unitModel.getIsShip()) {
                    letnevBTBoost++;
                }
            }
            if (player.hasTech("tf-supercharge")) {
                resultBuilder
                        .append(Msg.of("combat.notes.supercharge").build(lang))
                        .append('\n');
                payloadBuilder.addNote(new CombatRollPayload.CombatRollNote(
                        CombatRollNoteType.SINGLE_UNIT_ROLL_MOD_APPLIED,
                        CombatRollNotePlacement.BEFORE_UNIT_ROLLS,
                        "tf-supercharge",
                        game.getStoredValue("highestValueSingleUnit" + player.getFaction()),
                        1,
                        Map.of("modifier", "2")));
                letnevBTBoost = 2;
            } else {
                resultBuilder
                        .append(Msg.of("combat.notes.gravleash")
                                .with("modifier", letnevBTBoost)
                                .build(lang))
                        .append('\n');
                payloadBuilder.addNote(new CombatRollPayload.CombatRollNote(
                        CombatRollNoteType.SINGLE_UNIT_ROLL_MOD_APPLIED,
                        CombatRollNotePlacement.BEFORE_UNIT_ROLLS,
                        "letnevbt",
                        game.getStoredValue("highestValueSingleUnit" + player.getFaction()),
                        1,
                        Map.of("modifier", Integer.toString(letnevBTBoost))));
            }
        }
        MergeResult mergeResult = mergeAndDetectDivergence(
                playerUnits, appliedMods, rollType, player, opponent, game, playerUnitsList, activeSystem);
        playerUnits = mergeResult.units();
        Set<String> divergingModels = mergeResult.divergingModels();
        Set<String> consumedBestMods = new HashSet<>();
        UnitModel toldarRerollUnit = null;
        int toldarRerollToHit = 0;
        int toldarRerollModifier = 0;
        int toldarRerollUnitCount = 0;
        int toldarRerollDiceCount = 0;
        game.removeStoredValue("warFundingRolls" + player.getFaction());
        List<Map.Entry<Pair<UnitModel, UnitHolder>, Integer>> rollingUnits = new ArrayList<>(playerUnits.entrySet());
        if (!cappedDiceModifiers.isEmpty()) {
            rollingUnits.sort(Comparator.comparingInt(entry -> {
                UnitModel unit = entry.getKey().getLeft();
                int hitsOn = unit.getCombatDieHitsOnForAbility(rollType, player);
                if (rollType == CombatRollType.combatround) {
                    hitsOn = CombatStatsService.getCombatRoundProfile(true, unit, player, activeSystem, opponent, false)
                            .hitsOn();
                }
                int modifier = CombatModHelper.getCombinedModifierForUnit(
                        unit,
                        entry.getValue(),
                        appliedMods,
                        player,
                        opponent,
                        game,
                        playerUnitsList,
                        rollType,
                        activeSystem,
                        entry.getKey().getRight());
                if (xytherisHeroBonus) {
                    modifier += 4;
                }
                modifier += BeansExploreHandler.fortificationsUnitAbilityBonus(
                        game, player, unit, entry.getKey().getRight(), rollType);
                return hitsOn - modifier;
            }));
        }
        for (Map.Entry<Pair<UnitModel, UnitHolder>, Integer> entry : rollingUnits) {
            UnitModel unitModel = entry.getKey().getLeft();
            UnitHolder perUnitHolder = entry.getKey().getRight();
            int numOfUnit = entry.getValue();
            UnitType unitType = unitModel.getUnitType();

            int toHit = unitModel.getCombatDieHitsOnForAbility(rollType, player);
            int modifierToHit = CombatModHelper.getCombinedModifierForUnit(
                    unitModel,
                    numOfUnit,
                    appliedMods,
                    player,
                    opponent,
                    game,
                    playerUnitsList,
                    rollType,
                    activeSystem,
                    perUnitHolder);
            if (xytherisHeroBonus) {
                modifierToHit += 4;
            }
            int thirtyKBonus = ThirtyKExploreHooks.spaceCannonRollBonus(game, rollType, unitModel, perUnitHolder);
            modifierToHit += thirtyKBonus;
            resultBuilder.append(ThirtyKExploreHooks.spaceCannonBonusNote(unitModel, thirtyKBonus));
            int fortificationsBonus = BeansExploreHandler.fortificationsUnitAbilityBonus(
                    game, player, unitModel, perUnitHolder, rollType);
            modifierToHit += fortificationsBonus;
            if (fortificationsBonus > 0) {
                resultBuilder
                        .append("_Fortifications_ adds +")
                        .append(fortificationsBonus)
                        .append(" to ")
                        .append(unitModel.getName())
                        .append(" rolls.\n");
            }
            List<NamedCombatModifierModel> availableExtraRolls = extraRolls.stream()
                    .filter(m -> !consumedBestMods.contains(m.getModifier().getAlias()))
                    .collect(Collectors.toList());
            int extraRollsForUnit = CombatModHelper.getCombinedModifierForUnit(
                    unitModel,
                    numOfUnit,
                    availableExtraRolls,
                    player,
                    opponent,
                    game,
                    playerUnitsList,
                    rollType,
                    activeSystem,
                    perUnitHolder);
            if (extraRollsForUnit > 0) {
                for (NamedCombatModifierModel m : availableExtraRolls) {
                    String sc = m.getModifier().getScope();
                    if (("_best_".equals(sc) || "_bestCap_".equals(sc) || (sc != null && sc.contains("_mostdice_")))
                            && Boolean.TRUE.equals(m.getModifier()
                                    .isInScopeForUnit(unitModel, playerUnitsList, rollType, game, player))) {
                        consumedBestMods.add(m.getModifier().getAlias());
                    }
                }
            }

            int numRollsPerUnit = unitModel.getCombatDieCountForAbility(rollType, player);
            if (rollType == CombatRollType.combatround) {
                CombatStatsService.CombatRoundProfile combatRoundProfile = CombatStatsService.getCombatRoundProfile(
                        true, unitModel, player, activeSystem, opponent, false);
                toHit = combatRoundProfile.hitsOn();
                numRollsPerUnit = combatRoundProfile.diceCount();
            }

            boolean extraRollsCount = false;
            if ((numRollsPerUnit > 1 || extraRollsForUnit > 0) && isThalnosReroll) {
                extraRollsCount = true;
                numRollsPerUnit = 1;
                extraRollsForUnit = 0;
            }
            if (rollType == CombatRollType.SpaceCannonOffence
                    && numRollsPerUnit == 3
                    && "spacedock".equalsIgnoreCase(unitModel.getBaseType())) {
                numOfUnit = 1;
                game.setStoredValue("EBSFaction", "");
            }
            if (rollType == CombatRollType.bombardment
                    && numRollsPerUnit > 1
                    && "destroyer".equalsIgnoreCase(unitModel.getBaseType())) {
                numOfUnit = 1;
                game.setStoredValue("TnelisAgentFaction", "");
            }
            boolean usingMetali = unitModel.getAfbDieCount() == 0 && unitModel.getAfbDieCount(player) == 3;
            if (rollType == CombatRollType.AFB && usingMetali) {
                numOfUnit = 1;
                if (!metaliVoidCounted) {
                    metaliVoidCounted = true;
                } else {
                    continue;
                }
            }
            List<String> singleUnitUse = new ArrayList<>(List.of("no"));
            if (rollType == CombatRollType.combatround
                    && !isThalnosReroll
                    && (player.hasTech("tf-supercharge")
                            || (player.hasUnlockedBreakthrough("letnevbt")
                                    && "space".equalsIgnoreCase(unitHolder.getName())))) {
                if (game.getStoredValue("highestValueSingleUnit" + player.getFaction())
                        .equalsIgnoreCase(unitModel.getAsyncId())) {
                    singleUnitUse = new ArrayList<>(List.of("singleUnit", "RestOfUnits"));
                    game.removeStoredValue("highestValueSingleUnit" + player.getFaction());
                }
            }
            int ogNumOfUnit = numOfUnit;
            int classifiedWeaponsRolls = CombatModHelper.getCombinedModifierForUnit(
                    unitModel,
                    ogNumOfUnit,
                    availableExtraRolls.stream()
                            .filter(m ->
                                    "classifiedWeapons".equals(m.getModifier().getScope()))
                            .toList(),
                    player,
                    opponent,
                    game,
                    playerUnitsList,
                    rollType,
                    activeSystem,
                    perUnitHolder);
            int selectedUnitExtraRolls = selectedUnitExtraRolls(ogNumOfUnit, extraRollsForUnit, classifiedWeaponsRolls);
            for (String singleUnit : singleUnitUse) {
                int numRolls = (ogNumOfUnit * numRollsPerUnit) + extraRollsForUnit;
                int segmentExtraRolls = extraRollsForUnit;
                if ("singleUnit".equals(singleUnit)) {
                    numRolls = numRollsPerUnit + selectedUnitExtraRolls;
                    segmentExtraRolls = selectedUnitExtraRolls;
                    modifierToHit += letnevBTBoost;
                    numOfUnit = 1;
                }
                if ("RestOfUnits".equals(singleUnit)) {
                    modifierToHit -= letnevBTBoost;
                    numOfUnit = ogNumOfUnit - 1;
                    numRolls -= numRollsPerUnit + selectedUnitExtraRolls;
                    segmentExtraRolls = extraRollsForUnit - selectedUnitExtraRolls;
                }
                if (numRolls < 1) {
                    continue;
                }
                RollSegmentType segmentType = switch (singleUnit) {
                    case "singleUnit" ->
                        player.hasTech("tf-supercharge")
                                ? RollSegmentType.SUPERCHARGE_SELECTED_UNIT
                                : RollSegmentType.GRAVLEASH_SELECTED_UNIT;
                    case "RestOfUnits" ->
                        player.hasTech("tf-supercharge")
                                ? RollSegmentType.SUPERCHARGE_REST
                                : RollSegmentType.GRAVLEASH_REST;
                    default -> RollSegmentType.PRIMARY;
                };
                List<Die> resultRolls;
                int[] cappedModifiersByDie = new int[numRolls];
                if (cappedDiceModifiers.isEmpty()) {
                    resultRolls = DiceHelper.rollDice(toHit - modifierToHit, numRolls);
                } else {
                    for (NamedCombatModifierModel cappedModifier : cappedDiceModifiers) {
                        int remainingDice = cappedDiceRemaining.getOrDefault(cappedModifier, 0);
                        if (remainingDice < 1
                                || !cappedModifier
                                        .getModifier()
                                        .isInScopeForUnit(unitModel, playerUnitsList, rollType, game, player)) {
                            continue;
                        }
                        int diceToModify = Math.min(remainingDice, numRolls);
                        int cappedModifierValue = CombatModHelper.getCombinedModifierForUnit(
                                unitModel,
                                numOfUnit,
                                List.of(cappedModifier),
                                player,
                                opponent,
                                game,
                                playerUnitsList,
                                rollType,
                                activeSystem,
                                perUnitHolder);
                        for (int dieIndex = 0; dieIndex < diceToModify; dieIndex++) {
                            cappedModifiersByDie[dieIndex] += cappedModifierValue;
                        }
                        cappedDiceRemaining.put(cappedModifier, remainingDice - diceToModify);
                    }
                    resultRolls = new ArrayList<>();
                    for (int cappedModifier : cappedModifiersByDie) {
                        resultRolls.addAll(DiceHelper.rollDice(Math.max(1, toHit - modifierToHit - cappedModifier), 1));
                    }
                }
                int raidingSigmaHits = 0;
                if (!raidingUnit.isEmpty()
                        && raidingUnit.equalsIgnoreCase(unitModel.getAsyncId())
                        && !"RestOfUnits".equals(singleUnit)) {
                    int extraForSelectedUnit = CombatModHelper.getCombinedModifierForUnit(
                            unitModel,
                            1,
                            availableExtraRolls,
                            player,
                            opponent,
                            game,
                            playerUnitsList,
                            rollType,
                            activeSystem,
                            perUnitHolder);
                    extraForSelectedUnit = Math.min(segmentExtraRolls, Math.max(0, extraForSelectedUnit));
                    GheminaBreakthroughService.DoubleRoll doubleRoll = GheminaBreakthroughService.rollSelectedUnit(
                            game,
                            player,
                            activeSystem,
                            unitHolder,
                            unitModel,
                            resultRolls,
                            numOfUnit,
                            numRollsPerUnit,
                            extraForSelectedUnit,
                            toHit - modifierToHit);
                    resultBuilder.append(doubleRoll.message());
                    raidingSigmaHits = doubleRoll.selectedSigmaHits();
                    raidingUnit = "";
                }
                int mult = 1;

                if (cappedDiceModifiers.isEmpty()) {
                    player.setExpectedHitsTimes10(
                            player.getExpectedHitsTimes10() + (numRolls * mult * (11 - toHit + modifierToHit)));
                    chanceOfAllHits *= Math.pow((11 - toHit + modifierToHit) / 10.0, numRolls * mult);
                    chanceOfAllMiss *= Math.pow((toHit - modifierToHit - 1) / 10.0, numRolls * mult);
                } else {
                    for (Die die : resultRolls) {
                        player.setExpectedHitsTimes10(
                                player.getExpectedHitsTimes10() + (mult * (11 - die.getThreshold())));
                        chanceOfAllHits *= (11 - die.getThreshold()) / 10.0;
                        chanceOfAllMiss *= (die.getThreshold() - 1) / 10.0;
                    }
                }
                maximumHits += numRolls * mult;
                if (usesX89c4) {
                    mult = 2;
                }
                int hitRolls = DiceHelper.countSuccesses(resultRolls);
                int hitsBeforeLeviathan = hitRolls;
                hitRolls = SarcosaHeroHandler.doubleFirstRoundLeviathanHits(
                        game, player, activeSystem, unitHolder, unitModel, rollType, hitRolls);
                SarcosaHeroHandler.recordLeviathanCancellation(
                        game, player, activeSystem, unitHolder, unitModel, rollType, hitsBeforeLeviathan);
                if (hitRolls > hitsBeforeLeviathan) {
                    maximumHits += numRolls;
                    resultBuilder
                            .append(player.fogSafeEmoji())
                            .append(" doubled ")
                            .append(hitsBeforeLeviathan)
                            .append(" hit")
                            .append(hitsBeforeLeviathan == 1 ? "" : "s")
                            .append(" with **Leviathan**.\n");
                }
                if ("kryxos_mech3".equals(unitModel.getId()) && numOfUnit > 0) {
                    int[] hitsPerMech = new int[numOfUnit];
                    int nativeRollCount = numOfUnit * numRollsPerUnit;
                    for (int dieIndex = 0; dieIndex < resultRolls.size(); dieIndex++) {
                        int mechIndex = dieIndex < nativeRollCount
                                ? dieIndex / numRollsPerUnit
                                : (dieIndex - nativeRollCount) % numOfUnit;
                        if (mechIndex < numOfUnit && resultRolls.get(dieIndex).isSuccess()) {
                            hitsPerMech[mechIndex]++;
                        }
                    }
                    List<Integer> hitsByMech = new ArrayList<>();
                    for (int hits : hitsPerMech) {
                        if (hits > 0) {
                            hitsByMech.add(hits);
                        }
                    }
                    KryxosUnitHandler.offerWarspawnJuggernautHitButtons(
                            event, game, player, activeSystem, perUnitHolder, hitsByMech);
                }
                if (rollType == CombatRollType.combatround && numRolls != hitRolls) {
                    String key = "warFundingRolls" + player.getFaction();
                    game.setStoredValue(
                            key,
                            game.getStoredValue(key) + ";" + (numRolls - hitRolls) + "_" + (toHit - modifierToHit) + "_"
                                    + unitModel.getBaseType());
                }
                if (unitModel.getUnitType() == UnitType.Flagship
                        && ValefarZService.hasFlagshipAbility(game, player, "jolnar_flagship")) {
                    chanceOfAllHits *= Math.pow(2.0 / (11 - toHit + modifierToHit), numRolls * mult);
                    for (Die die : resultRolls) {
                        if (die.getResult() >= 9) {
                            hitRolls += 2;
                        }
                        maximumHits += 2;
                    }
                }
                if (unitModel.getUnitType() == UnitType.Infantry && player.hasUnit("tk-tekklarelite")) {
                    chanceOfAllHits *= Math.pow(2.0 / (11 - toHit + modifierToHit), numRolls * mult);
                    for (Die die : resultRolls) {
                        if (die.isSuccess()) {
                            hitRolls += 1;
                        }
                        maximumHits += 1;
                    }
                }

                if ((rollType == CombatRollType.SpaceCannonDefence || rollType == CombatRollType.SpaceCannonOffence)
                        && game.playerHasLeaderUnlockedOrAlliance(player, "zephyrioncommander")) {
                    for (Die die : resultRolls) {
                        if (die.getResult() == 10) hitRolls += 1;
                        maximumHits += 1;
                    }
                }
                if (rollType == CombatRollType.bombardment && "tf-dragonfreed".equalsIgnoreCase(unitModel.getId())) {
                    if (!game.isFowMode() && hitRolls > 0) {

                        String bombardPlanet2 = game.getStoredValue("bombardmentTarget" + player.getFaction());
                        Tile tile = game.getTileByPosition(game.getActiveSystem());
                        if (!bombardPlanet2.isEmpty()) {
                            tile = game.getTileFromPlanet(bombardPlanet2);
                        }
                        for (String pos : FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false, true)) {
                            Tile tile2 = game.getTileByPosition(pos);
                            for (UnitHolder uh : tile2.getPlanetUnitHolders()) {
                                List<Button> buttons = new ArrayList<>();
                                if (uh.getName().equalsIgnoreCase(bombardPlanet2)) {
                                    continue;
                                }
                                buttons.add(Buttons.red(
                                        "getDamageButtons_" + tile2.getPosition() + "_bombardment",
                                        Msg.of("combat.hits.assign.button").with("count", hitRolls),
                                        lang));
                                for (Player p2 : game.getRealPlayersNNeutral()) {
                                    if (FoWHelper.playerHasUnitsOnPlanet(p2, uh)) {
                                        if (p2.isRealPlayer()) {
                                            MessageHelper.sendMessageToChannelWithButtons(
                                                    game.isFowMode()
                                                            ? p2.getCorrectChannel()
                                                            : event.getMessageChannel(),
                                                    dragonBombardment(
                                                            "combat.notes.dragonBombardment",
                                                            p2,
                                                            hitRolls,
                                                            Helper.getPlanetRepresentation(uh.getName(), game),
                                                            lang),
                                                    buttons);
                                        } else {
                                            List<Button> buttons2 = new ArrayList<>();
                                            buttons2.add(autoAssignForDummyButton(
                                                    p2.dummyPlayerSpoof()
                                                            + AutoAssignGroundHitsButtonIds.format(
                                                                    uh.getName(), hitRolls),
                                                    hitRolls,
                                                    lang));
                                            MessageHelper.sendMessageToChannelWithButtons(
                                                    game.isFowMode()
                                                            ? player.getCorrectChannel()
                                                            : event.getMessageChannel(),
                                                    dragonBombardment(
                                                            "combat.notes.dragonBombardmentForDummy",
                                                            player,
                                                            hitRolls,
                                                            Helper.getPlanetRepresentation(uh.getName(), game),
                                                            lang),
                                                    buttons2);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if ("sigma_jolnar_flagship_1".equalsIgnoreCase(unitModel.getId())
                        || "sigma_jolnar_flagship_2".equalsIgnoreCase(unitModel.getId())) {
                    int additionalDice = Math.max(0, hitRolls - raidingSigmaHits);
                    while (hitRolls < 100 && additionalDice > 0) {
                        List<Die> additionalResultRolls = DiceHelper.rollDice(toHit - modifierToHit, additionalDice);
                        additionalDice = DiceHelper.countSuccesses(additionalResultRolls);
                        hitRolls += additionalDice;
                        resultRolls.addAll(additionalResultRolls);
                    }
                }
                Player gloryHolder = Helper.getPlayerFromAbility(game, "valor");
                if (gloryHolder == null) {
                    for (Player p2 : game.getRealPlayers()) {
                        if (p2.hasTech("tf-glorioushalls")) {
                            gloryHolder = p2;
                        }
                    }
                }
                if (rollType == CombatRollType.combatround
                        && gloryHolder != null
                        && ButtonHelperAgents.getGloryTokenTiles(game).contains(activeSystem)) {
                    chanceOfAllHits *= Math.pow(1.0 / (11 - toHit + modifierToHit), numRolls * mult);
                    for (Die die : resultRolls) {
                        if (die.getResult() >= 10) {
                            hitRolls += 1;
                            String valor = "Valor";
                            if (game.isTwilightsFallMode()) {
                                valor = "Glorious Halls";
                            }
                            MessageHelper.sendMessageToChannel(
                                    event.getMessageChannel(),
                                    player.getRepresentation() + " got an extra hit due to the **" + valor
                                            + "** ability (it has been accounted for in the hit count).");
                        }
                        maximumHits += 1;
                    }
                }
                if (player.hasTech("tf-valortf")) {
                    chanceOfAllHits *= Math.pow(1.0 / (11 - toHit + modifierToHit), numRolls * mult);
                    for (Die die : resultRolls) {
                        if (die.getResult() >= 10) {
                            hitRolls += 1;
                            MessageHelper.sendMessageToChannel(
                                    event.getMessageChannel(),
                                    player.getRepresentation()
                                            + " got an extra hit due to the **Valor** ability (it has been accounted for in the hit count).");
                        }
                        maximumHits += 1;
                    }
                }
                if ("vaden_flagship".equalsIgnoreCase(unitModel.getId()) && rollType == CombatRollType.bombardment) {
                    for (Die die : resultRolls) {
                        if (die.getResult() > 4) {
                            player.setTg(player.getTg() + 1);
                            ButtonHelperAbilities.pillageCheck(player, game);
                            ButtonHelperAgents.resolveArtunoCheck(player, 1);
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(),
                                    player.getRepresentation()
                                            + " gained 1 trade good due to hitting on a BOMBARDMENT roll with the Aurum Vadra (the Vaden flagship).");
                            break;
                        }
                    }
                }
                if ("belkosea_mech".equalsIgnoreCase(unitModel.getId())) {
                    if (hitRolls > 0) {
                        ButtonHelperFactionSpecific.offerMahactInfButtons(player, game);
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                player.getRepresentation() + " please gain or convert 1 commodity a total of "
                                        + StringHelper.pluralize(hitRolls, "time")
                                        + " due to your Uzean Wardog mech ability.");
                    }
                }
                int misses = numRolls - hitRolls;
                totalMisses += misses;

                // Handle Thalnos Reroll things here
                if (isThalnosReroll) {
                    if (hacanFlagship) {
                        misses -= resultRolls.stream()
                                .filter(Die::eligibleForHeartPlus)
                                .toList()
                                .size();
                        hacanFsButtons.add(buildHacanFlagshipThalnosButton(player, unitType, resultRolls));
                        if (!extraRollsCount) {
                            // later we will build one destroy button to rule them all
                            hacanFsThalnosDestroyTypes.add(unitType);
                        }
                    } else if (tkHacanWarsun) {
                        // do not immediately destroy anything here
                        misses = 0;
                        hacanFsButtons.add(buildTkHacanWSThalnosButton(resultRolls));
                    }
                    if ((hacanFlagship || tkHacanWarsun) && !extraRollsCount) {
                        // later we will build one destroy button to rule them all
                        hacanFsThalnosDestroyTypes.add(unitType);
                    }

                    if (misses > 0 && !extraRollsCount) {
                        extra.append(Msg.of("combat.notes.thalnosDestroyed")
                                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                                .with("count", misses)
                                .with("unit", unitModel.localizedName(Lang.of(game)))
                                .build(lang));
                        delayedAfterTotalNotes.add(new CombatRollPayload.CombatRollNote(
                                CombatRollNoteType.UNIT_DESTROYED_FROM_ROLL,
                                CombatRollNotePlacement.AFTER_TOTAL,
                                "thalnos",
                                unitModel.getId(),
                                misses,
                                Map.of(
                                        "actorEmoji",
                                        player.getFactionEmoji(),
                                        "unitName",
                                        unitModel.localizedName(Lang.of(game)))));
                        thalnosUnits(event, game, player, misses, unitModel.getUnitType());
                    } else {
                        if (misses > 0) {
                            MessageHelper.sendMessageToChannel(
                                    event.getMessageChannel(),
                                    Msg.of("combat.notes.thalnosMissesKept")
                                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                                            .with("count", misses)
                                            .with("unit", unitModel.localizedName(Lang.of(game)))
                                            .build(lang));
                        }
                    }
                }

                int hylarBonus = hylarMasteryHits(player, rollType, resultRolls);
                hitRolls += hylarBonus;
                totalHits += hitRolls;

                String holderLabel = divergingModels.contains(unitModel.getId()) && perUnitHolder instanceof Planet p
                        ? Msg.of("combat.combatRoll.on")
                                .with("planet", Helper.getPlanetRepresentationNoResInf(p.getName(), game))
                                .build(game)
                        : "";
                List<Integer> modifiersByDie = List.of();
                if (!cappedDiceModifiers.isEmpty()) {
                    int displayModifierToHit = modifierToHit;
                    modifiersByDie = new ArrayList<>(java.util.Arrays.stream(cappedModifiersByDie)
                            .map(cappedModifier -> displayModifierToHit + cappedModifier)
                            .boxed()
                            .toList());
                    while (modifiersByDie.size() < resultRolls.size()) {
                        modifiersByDie.add(displayModifierToHit);
                    }
                }
                String unitRoll = CombatMessageHelper.displayUnitRoll(
                        unitModel,
                        toHit,
                        modifierToHit,
                        numOfUnit,
                        numRollsPerUnit,
                        segmentExtraRolls,
                        resultRolls,
                        hitRolls,
                        holderLabel,
                        modifiersByDie,
                        lang);
                resultBuilder.append(unitRoll);
                payloadBuilder.addUnitRoll(
                        unitModel,
                        toHit,
                        modifierToHit,
                        numOfUnit,
                        numRollsPerUnit,
                        segmentExtraRolls,
                        segmentType,
                        resultRolls,
                        hitRolls,
                        DieRollSource.PRIMARY,
                        modifiersByDie);
                List<Die> combatTransportRolls = combatTransportRerolls > 0 || trackPsychoactive || asymmetricStrikes
                        ? new ArrayList<>(resultRolls)
                        : List.of();
                List<DiceHelper.Die> resultRolls2 = new ArrayList<>();
                int numMisses = numRolls - (hitRolls - hylarBonus);
                if (player.ownsUnit("tf-justicerrail") && rollType == CombatRollType.SpaceCannonOffence) {
                    game.setStoredValue(player.getFaction() + "graviton", "yes");
                }
                if (numMisses > 0
                        && game.playerHasLeaderUnlockedOrAlliance(player, "valhavncommander")
                        && (rollType == CombatRollType.SpaceCannonOffence
                                || rollType == CombatRollType.SpaceCannonDefence)) {
                    resultRolls2 = DiceHelper.rollDice(toHit - modifierToHit, numMisses);
                    resultRolls.removeIf(Predicate.not(Die::isSuccess));
                    player.setExpectedHitsTimes10(
                            player.getExpectedHitsTimes10() + numMisses * (11 - toHit + modifierToHit));
                    chanceOfAllHits *= Math.pow((11 - toHit + modifierToHit) / 10.0, numMisses);
                    chanceOfAllMiss *= Math.pow((toHit - modifierToHit - 1) / 10.0, numMisses);
                    maximumHits += numRolls * mult;
                    int rerollHits =
                            DiceHelper.countSuccesses(resultRolls2) + hylarMasteryHits(player, rollType, resultRolls2);
                    totalHits += rerollHits;
                    payloadBuilder.addUnitRoll(
                            unitModel,
                            toHit,
                            modifierToHit,
                            numOfUnit,
                            numRollsPerUnit,
                            0,
                            RollSegmentType.VALHAVN_COMMANDER_REROLL_MISSES,
                            resultRolls2,
                            rerollHits,
                            DieRollSource.REROLL_MISS);
                    resultBuilder
                            .append("_Styrmir Ragnarsson_ rerolls ")
                            .append(numMisses)
                            .append(" missed dice.\n")
                            .append(CombatMessageHelper.displayUnitRoll(
                                    unitModel,
                                    toHit,
                                    modifierToHit,
                                    numOfUnit,
                                    numRollsPerUnit,
                                    0,
                                    resultRolls2,
                                    rerollHits,
                                    lang));
                    numMisses = 0;
                }
                if ((game.playerHasLeaderUnlockedOrAlliance(player, "jolnarcommander")
                                || player.hasTech("tf-tacticalbrilliance"))
                        && rollType != CombatRollType.combatround) {

                    if (opponent == player && rollType == CombatRollType.bombardment && player.hasTech("proxima")) {
                        if (hitRolls > 0) {
                            resultRolls2 = DiceHelper.rollDice(toHit - modifierToHit, hitRolls - hylarBonus);
                            // Very important to remove the rerolled dice from the original dice pool
                            resultRolls.removeIf(Die::isSuccess);
                            player.setExpectedHitsTimes10(player.getExpectedHitsTimes10()
                                    + ((hitRolls - hylarBonus) * (11 - toHit + modifierToHit)));
                            int hitRolls2 = DiceHelper.countSuccesses(resultRolls2)
                                    + hylarMasteryHits(player, rollType, resultRolls2);
                            totalHits += hitRolls2;
                            totalHits -= hitRolls;
                            String unitRoll2 = CombatMessageHelper.displayUnitRoll(
                                    unitModel,
                                    toHit,
                                    modifierToHit,
                                    numOfUnit,
                                    numRollsPerUnit,
                                    extraRollsForUnit,
                                    resultRolls2,
                                    hitRolls2,
                                    lang);
                            payloadBuilder.addUnitRoll(
                                    unitModel,
                                    toHit,
                                    modifierToHit,
                                    numOfUnit,
                                    numRollsPerUnit,
                                    extraRollsForUnit,
                                    RollSegmentType.JOL_NAR_COMMANDER_REROLL_HITS,
                                    resultRolls2,
                                    hitRolls2,
                                    DieRollSource.REROLL_HIT);
                            resultBuilder
                                    .append(Msg.of("combat.notes.taZernRerollHits")
                                            .with("count", hitRolls - hylarBonus)
                                            .build(lang))
                                    .append('\n')
                                    .append(unitRoll2);
                        }
                    } else {
                        if (numMisses > 0) {
                            resultRolls2 = DiceHelper.rollDice(toHit - modifierToHit, numMisses);
                            // Very important to remove the rerolled dice from the original dice pool
                            resultRolls.removeIf(Predicate.not(Die::isSuccess));
                            player.setExpectedHitsTimes10(
                                    player.getExpectedHitsTimes10() + (numMisses * (11 - toHit + modifierToHit)));
                            chanceOfAllHits *= Math.pow((11 - toHit + modifierToHit) / 10.0, numMisses);
                            chanceOfAllMiss *= Math.pow((toHit - modifierToHit - 1) / 10.0, numMisses);
                            maximumHits += numRolls * mult;
                            int hitRolls2 = DiceHelper.countSuccesses(resultRolls2)
                                    + hylarMasteryHits(player, rollType, resultRolls2);
                            totalHits += hitRolls2;
                            String unitRoll2 = CombatMessageHelper.displayUnitRoll(
                                    unitModel,
                                    toHit,
                                    modifierToHit,
                                    numOfUnit,
                                    numRollsPerUnit,
                                    0,
                                    resultRolls2,
                                    hitRolls2,
                                    lang);
                            payloadBuilder.addUnitRoll(
                                    unitModel,
                                    toHit,
                                    modifierToHit,
                                    numOfUnit,
                                    numRollsPerUnit,
                                    0,
                                    RollSegmentType.JOL_NAR_COMMANDER_REROLL_MISSES,
                                    resultRolls2,
                                    hitRolls2,
                                    DieRollSource.REROLL_MISS);
                            resultBuilder
                                    .append(Msg.of("combat.notes.taZernRerollMisses")
                                            .with("count", numMisses)
                                            .build(lang))
                                    .append('\n')
                                    .append(unitRoll2);
                        }
                    }
                }
                if (rollType == CombatRollType.SpaceCannonOffence || rollType == CombatRollType.SpaceCannonDefence) {
                    if (player.ownsUnit("gledge_pds2") && totalHits > 0) {
                        String msg = player.getRepresentation()
                                + ", use the buttons to explore a planet with the PDS that got the hit. It should be "
                                + "noted that the bot has no idea which PDS rolled which dice, but default practice would be to go from lowest tile position to highest"
                                + ", with _Plasma Scoring_ applying to the last die. You can specify any order before rolling though.";
                        for (int x = 0; x < totalHits; x++) {
                            List<Button> buttons = new ArrayList<>();
                            for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                    game, player, UnitType.Pds)) {
                                for (String planet : ButtonHelper.getPlanetsWithSpecificUnit(player, tile, "pds")) {
                                    Planet planetUnit = game.getUnitHolderFromPlanet(planet);
                                    if (planetUnit == null) {
                                        continue;
                                    }
                                    planet = planetUnit.getName();
                                    if (isNotBlank(planetUnit.getOriginalPlanetType())
                                            && player.getPlanetsAllianceMode().contains(planet)
                                            && FoWHelper.playerHasUnitsOnPlanet(player, tile, planet)) {
                                        List<Button> planetButtons =
                                                ButtonHelper.getPlanetExplorationButtons(game, planetUnit, player);
                                        buttons.addAll(planetButtons);
                                    }
                                }
                            }
                            buttons.add(Buttons.red(
                                    "deleteButtons", Msg.of("combat.noValidExploration.button"), Lang.of(game)));
                            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                        }
                    }
                    if (player.ownsUnit("gledge_pds")) {
                        String msg = player.getRepresentation()
                                + " use the buttons to explore a planet with the PDS that got the hit.";
                        for (DiceHelper.Die die : resultRolls) {
                            if (die.getResult() < 9) {
                                continue;
                            }
                            List<Button> buttons = new ArrayList<>();
                            for (String planet : ButtonHelper.getPlanetsWithSpecificUnit(player, activeSystem, "pds")) {
                                Planet planetUnit = game.getUnitHolderFromPlanet(planet);
                                if (planetUnit == null) {
                                    continue;
                                }
                                planet = planetUnit.getName();
                                if (isNotBlank(planetUnit.getOriginalPlanetType())
                                        && player.getPlanetsAllianceMode().contains(planet)
                                        && FoWHelper.playerHasUnitsOnPlanet(player, activeSystem, planet)) {
                                    List<Button> planetButtons =
                                            ButtonHelper.getPlanetExplorationButtons(game, planetUnit, player);
                                    buttons.addAll(planetButtons);
                                }
                            }
                            buttons.add(Buttons.red(
                                    "deleteButtons", Msg.of("combat.noValidExploration.button"), Lang.of(game)));
                            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                        }
                    }
                }
                KaloraUnitHandler.offerDreadnoughtTradeGoods(player, unitModel, rollType, resultRolls, numOfUnit);
                if (game.playerHasLeaderUnlockedOrAlliance(player, "kaltrimcommander")) {
                    int num1s = 0;
                    for (DiceHelper.Die die : resultRolls) {
                        if (die.getResult() == 1) {
                            num1s++;
                        }
                    }
                    if (num1s > 0) {
                        resultRolls2 = DiceHelper.rollDice(toHit - modifierToHit, num1s);
                        if (trackPsychoactive) {
                            MykomentoriTechHandler.recordAdditionalHits(
                                    combatTransportRolls, resultRolls, resultRolls2);
                        }
                        player.setExpectedHitsTimes10(
                                player.getExpectedHitsTimes10() + (num1s * (11 - toHit + modifierToHit)));
                        int hitRolls2 = DiceHelper.countSuccesses(resultRolls2)
                                + hylarMasteryHits(player, rollType, resultRolls2);
                        totalHits += hitRolls2;
                        String unitRoll2 = CombatMessageHelper.displayUnitRoll(
                                unitModel,
                                toHit,
                                modifierToHit,
                                numOfUnit,
                                numRollsPerUnit,
                                0,
                                resultRolls2,
                                hitRolls2,
                                lang);
                        payloadBuilder.addUnitRoll(
                                unitModel,
                                toHit,
                                modifierToHit,
                                numOfUnit,
                                numRollsPerUnit,
                                0,
                                RollSegmentType.KALTRIM_COMMANDER_REROLL_ONES,
                                resultRolls2,
                                hitRolls2,
                                DieRollSource.REROLL_ONE);
                        resultBuilder
                                .append("Rerolling ")
                                .append(num1s)
                                .append(" roll")
                                .append(num1s == 1 ? "" : "s")
                                .append(" of 1 due to the Kaltrim Commander:\n ")
                                .append(unitRoll2);
                    }
                }

                if (game.getStoredValue("munitionsReserves").equalsIgnoreCase(player.getFaction())
                        && rollType == CombatRollType.combatround
                        && numMisses > 0
                        && !isThalnosReroll) { // do not munitions after thalnos
                    resultRolls2 = DiceHelper.rollDice(toHit - modifierToHit, numMisses);
                    if (combatTransportRerolls > 0 || trackPsychoactive || asymmetricStrikes) {
                        GheminaUnitHandler.updateTrackedRolls(
                                combatTransportRolls, resultRolls, resultRolls2, Predicate.not(Die::isSuccess));
                    }
                    // Very important to remove the rerolled dice from the original dice pool
                    resultRolls.removeIf(Predicate.not(Die::isSuccess));

                    player.setExpectedHitsTimes10(
                            player.getExpectedHitsTimes10() + (numMisses * (11 - toHit + modifierToHit)));
                    chanceOfAllHits *= Math.pow((11 - toHit + modifierToHit) / 10.0, numMisses);
                    chanceOfAllMiss *= Math.pow((toHit - modifierToHit - 1) / 10.0, numMisses);
                    maximumHits += numRolls * mult;
                    int hitRolls2 = DiceHelper.countSuccesses(resultRolls2);
                    if (gloryHolder != null
                            && ButtonHelperAgents.getGloryTokenTiles(game).contains(activeSystem)) {
                        for (DiceHelper.Die die : resultRolls2) {
                            if (die.getResult() > 9) {
                                hitRolls2 += 1;
                                MessageHelper.sendMessageToChannel(
                                        event.getMessageChannel(),
                                        player.getRepresentation()
                                                + " got an extra hit due to the **Valor** ability (it has been accounted for in the hit count).");
                            }
                        }
                    }
                    totalHits += hitRolls2;
                    String unitRoll2 = CombatMessageHelper.displayUnitRoll(
                            unitModel,
                            toHit,
                            modifierToHit,
                            numOfUnit,
                            numRollsPerUnit,
                            0,
                            resultRolls2,
                            hitRolls2,
                            lang);
                    payloadBuilder.addUnitRoll(
                            unitModel,
                            toHit,
                            modifierToHit,
                            numOfUnit,
                            numRollsPerUnit,
                            0,
                            RollSegmentType.MUNITIONS_RESERVES_REROLL,
                            resultRolls2,
                            hitRolls2,
                            DieRollSource.MUNITIONS_RESERVES);
                    resultBuilder
                            .append(Msg.of("combat.notes.munitionsReserve")
                                    .with("count", numMisses)
                                    .build(lang))
                            .append(' ')
                            .append(unitRoll2);
                    // these dice are eligible for further rerolls
                    resultRolls.addAll(resultRolls2);
                    resultRolls2.clear();
                }

                if (game.playerHasLeaderUnlockedOrAlliance(player, "kaltrimcommander")) {
                    int num1s = 0;
                    for (DiceHelper.Die die : resultRolls) {
                        if (die.getResult() == 1) {
                            num1s++;
                        }
                    }
                    // Very important to remove the rerolled dice from the original dice pool
                    if (num1s > 0) {
                        resultRolls2 = DiceHelper.rollDice(toHit - modifierToHit, num1s);
                        if (combatTransportRerolls > 0 || trackPsychoactive || asymmetricStrikes) {
                            GheminaUnitHandler.updateTrackedRolls(
                                    combatTransportRolls, resultRolls, resultRolls2, die -> die.getResult() == 1);
                        }
                        resultRolls.removeIf(d -> d.getResult() == 1);
                        player.setExpectedHitsTimes10(
                                player.getExpectedHitsTimes10() + (num1s * (11 - toHit + modifierToHit)));
                        int hitRolls2 = DiceHelper.countSuccesses(resultRolls2);
                        totalHits += hitRolls2;
                        String unitRoll2 = CombatMessageHelper.displayUnitRoll(
                                unitModel,
                                toHit,
                                modifierToHit,
                                numOfUnit,
                                numRollsPerUnit,
                                0,
                                resultRolls2,
                                hitRolls2,
                                lang);
                        resultBuilder
                                .append("Rerolling ")
                                .append(num1s)
                                .append(" roll")
                                .append(num1s == 1 ? "" : "s")
                                .append(" of 1 due to the Kaltrim Commander:\n ")
                                .append(unitRoll2);
                    }
                }

                boolean hasMiss = resultRolls.stream().anyMatch(Predicate.not(Die::isSuccess));
                if (toldarCommanderCanReroll
                        && !isThalnosReroll
                        && hasMiss
                        && (toldarRerollUnit == null
                                || toHit < toldarRerollToHit
                                || (toHit == toldarRerollToHit && numRollsPerUnit > toldarRerollDiceCount))) {
                    toldarRerollUnit = unitModel;
                    toldarRerollToHit = toHit;
                    toldarRerollModifier = modifierToHit;
                    toldarRerollUnitCount = numOfUnit;
                    toldarRerollDiceCount = numRollsPerUnit;
                }

                int argentInfKills = 0;
                if (player != opponent
                        && ("argent_destroyer2".equalsIgnoreCase(unitModel.getId())
                                || "tf-swa".equalsIgnoreCase(unitModel.getId()))
                        && rollType == CombatRollType.AFB
                        && space.getUnitCount(Units.UnitType.Infantry, opponent.getColor()) > 0) {
                    for (DiceHelper.Die die : resultRolls) {
                        if (die.getResult() > 8) {
                            argentInfKills++;
                        }
                    }
                    for (DiceHelper.Die die : resultRolls2) {
                        if (die.getResult() > 8) {
                            argentInfKills++;
                        }
                    }
                    argentInfKills =
                            Math.min(argentInfKills, space.getUnitCount(Units.UnitType.Infantry, opponent.getColor()));
                }
                if (totalHits > 0
                        && "neutral".equalsIgnoreCase(player.getFaction())
                        && game.getStoredValue("mercenarycaptaintrigged").isEmpty()) {
                    for (Player p : game.getRealPlayers()) {
                        if (p.hasTech("tf-mercenarycaptains")) {
                            p.setCommodities(p.getCommodities() + 1);
                            MessageHelper.sendMessageToChannel(
                                    p.getCorrectChannel(),
                                    p.getRepresentation()
                                            + " you gained 1 commodity due to the mercenary captains ability.");
                            game.setStoredValue("mercenarycaptaintrigged", "yes");
                        }
                    }
                }
                if (argentInfKills > 0) {
                    String kills = "\n"
                            + Msg.of("combat.notes.strikeWingAlpha")
                                    .with("count", argentInfKills)
                                    .with("opponent", Arg.player(opponent, PlayerForm.REPRESENTATION))
                                    .build(lang)
                            + "\n";
                    resultBuilder.append(kills);
                    payloadBuilder.addNote(new CombatRollPayload.CombatRollNote(
                            CombatRollNoteType.OPPONENT_UNIT_DESTROYED_FROM_ROLL,
                            CombatRollNotePlacement.AFTER_UNIT_ROLLS,
                            unitModel.getId(),
                            "infantry",
                            argentInfKills,
                            Map.of("opponent", opponent.getRepresentation(false, true))));
                    UnitKey inf = Units.getUnitKey(UnitType.Infantry, opponent.getColorID());
                    DestroyUnitService.destroyUnit(event, activeSystem, game, inf, argentInfKills, space, true);
                }

                // Accumulate all the near misses so we can send a hacan flagship button at the very end of rolling
                nearMisses += (int) IterableUtils.countMatches(resultRolls, Die::eligibleForHeartPlus);
                nearMisses += (int) IterableUtils.countMatches(resultRolls2, Die::eligibleForHeartPlus);
                if (combatTransportRerolls > 0) {
                    GheminaUnitHandler.collectRerollCandidates(
                            combatTransportCandidates,
                            unitModel,
                            toHit,
                            toHit - modifierToHit,
                            numOfUnit,
                            numRollsPerUnit,
                            combatTransportRolls);
                }
                if (asymmetricStrikes) {
                    GheminaUnitHandler.collectRerollCandidates(
                            asymmetricCandidates,
                            unitModel,
                            toHit,
                            toHit - modifierToHit,
                            numOfUnit,
                            numRollsPerUnit,
                            combatTransportRolls);
                }
                if (trackPsychoactive) {
                    MykomentoriTechHandler.collect(
                            psychoactiveUnits, unitModel, numOfUnit, numRollsPerUnit, combatTransportRolls);
                }
            }
        }
        if (toldarRerollUnit != null) {
            List<DiceHelper.Die> reroll = DiceHelper.rollDice(toldarRerollToHit - toldarRerollModifier, 1);
            if (trackPsychoactive) {
                MykomentoriTechHandler.replaceFirstMiss(psychoactiveUnits, toldarRerollUnit, reroll.getFirst());
            }
            if (combatTransportRerolls > 0) {
                GheminaUnitHandler.updateToldarReroll(combatTransportCandidates, toldarRerollUnit, reroll.getFirst());
            }
            if (asymmetricStrikes) {
                GheminaUnitHandler.updateToldarReroll(asymmetricCandidates, toldarRerollUnit, reroll.getFirst());
            }
            int rerollHits = DiceHelper.countSuccesses(reroll);
            totalHits += rerollHits;
            player.setExpectedHitsTimes10(
                    player.getExpectedHitsTimes10() + (11 - toldarRerollToHit + toldarRerollModifier));
            String rerollText = CombatMessageHelper.displayUnitRoll(
                    toldarRerollUnit,
                    toldarRerollToHit,
                    toldarRerollModifier,
                    toldarRerollUnitCount,
                    toldarRerollDiceCount,
                    0,
                    reroll,
                    rerollHits,
                    lang);
            payloadBuilder.addUnitRoll(
                    toldarRerollUnit,
                    toldarRerollToHit,
                    toldarRerollModifier,
                    toldarRerollUnitCount,
                    toldarRerollDiceCount,
                    0,
                    RollSegmentType.TOLDAR_COMMANDER_REROLL_MISS,
                    reroll,
                    rerollHits,
                    DieRollSource.REROLL_MISS);
            resultBuilder
                    .append("Rerolling 1 miss from ")
                    .append(toldarRerollUnit.getName())
                    .append(" due to Baird Feraux, the Toldar Commander:\n")
                    .append(rerollText);
        }
        for (GheminaUnitHandler.RerollCandidate candidate :
                GheminaUnitHandler.bestRerolls(combatTransportCandidates, combatTransportRerolls)) {
            if (asymmetricStrikes) AsymmetricStrikesHandler.removeDie(asymmetricCandidates, candidate.die());
            int threshold = candidate.die().getThreshold();
            List<Die> reroll = DiceHelper.rollDice(threshold, 1);
            if (trackPsychoactive) {
                MykomentoriTechHandler.replaceDie(psychoactiveUnits, candidate.die(), reroll.getFirst());
            }
            int hits = DiceHelper.countSuccesses(reroll);
            if (hits > 0) {
                totalMisses = Math.max(0, totalMisses - 1);
                GheminaUnitHandler.removeWarFundingMiss(game, player, candidate);
                if (candidate.unit().getUnitType() == UnitType.Infantry && player.hasUnit("tk-tekklarelite")) {
                    hits++;
                }
                if (reroll.getFirst().getResult() == 10) {
                    Player gloryHolder = Helper.getPlayerFromAbility(game, "valor");
                    boolean valorActive = gloryHolder != null
                            || game.getRealPlayers().stream().anyMatch(p -> p.hasTech("tf-glorioushalls"));
                    if (valorActive
                            && ButtonHelperAgents.getGloryTokenTiles(game).contains(activeSystem)) {
                        hits++;
                    }
                    if (player.hasTech("tf-valortf")) {
                        hits++;
                    }
                }
            }
            totalHits += hits;
            player.setExpectedHitsTimes10(player.getExpectedHitsTimes10() + 11 - threshold);
            String rerollText =
                    CombatMessageHelper.displayUnitRoll(candidate.unit(), threshold, 0, 1, 1, 0, reroll, hits, lang);
            payloadBuilder.addUnitRoll(
                    candidate.unit(),
                    threshold,
                    0,
                    1,
                    1,
                    0,
                    RollSegmentType.COMBAT_TRANSPORT_REROLL,
                    reroll,
                    hits,
                    DieRollSource.REROLL_MISS);
            resultBuilder.append("Rerolling 1 miss with Combat Transport II:\n").append(rerollText);
        }
        for (GheminaUnitHandler.RerollCandidate candidate : AsymmetricStrikesHandler.bestDice(asymmetricCandidates)) {
            Die original = candidate.die();
            int threshold = original.getThreshold();
            List<Die> reroll = DiceHelper.rollDice(threshold, 1);
            if (trackPsychoactive) MykomentoriTechHandler.replaceDie(psychoactiveUnits, original, reroll.getFirst());
            if (original.eligibleForHeartPlus()) nearMisses = Math.max(0, nearMisses - 1);
            if (reroll.getFirst().eligibleForHeartPlus()) nearMisses++;
            int hits = DiceHelper.countSuccesses(reroll);
            if (hits > 0) {
                totalMisses = Math.max(0, totalMisses - 1);
                GheminaUnitHandler.removeWarFundingMiss(game, player, candidate);
                if (reroll.getFirst().getResult() == 10) {
                    Player gloryHolder = Helper.getPlayerFromAbility(game, "valor");
                    boolean valorActive = gloryHolder != null
                            || game.getRealPlayers().stream().anyMatch(p -> p.hasTech("tf-glorioushalls"));
                    if (valorActive
                            && ButtonHelperAgents.getGloryTokenTiles(game).contains(activeSystem)) hits++;
                    if (player.hasTech("tf-valortf")) hits++;
                }
            }
            totalHits += hits;
            player.setExpectedHitsTimes10(player.getExpectedHitsTimes10() + 11 - threshold);
            String rerollText =
                    CombatMessageHelper.displayUnitRoll(candidate.unit(), threshold, 0, 1, 1, 0, reroll, hits, lang);
            payloadBuilder.addUnitRoll(
                    candidate.unit(),
                    threshold,
                    0,
                    1,
                    1,
                    0,
                    RollSegmentType.ASYMMETRIC_STRIKES_REROLL,
                    reroll,
                    hits,
                    DieRollSource.REROLL_MISS);
            resultBuilder
                    .append("Rerolling 1 miss with _Asymmetric Strikes_:\n")
                    .append(rerollText);
        }
        if (trackPsychoactive) {
            MykomentoriTechHandler.prepare(event, game, player, opponent, activeSystem, unitHolder, psychoactiveUnits);
        }
        result = resultBuilder.toString();
        player.setActualHits(player.getActualHits() + totalHits);
        CombatEventRecorder.recordRoll(
                game,
                player,
                opponent,
                rollType,
                activeSystem,
                unitHolder,
                playerUnitsFlat,
                totalHits,
                player.getExpectedHitsTimes10() - expectedHitsBeforeRoll);
        if ((chanceOfAllHits <= 2.0) && (totalHits == maximumHits)) {
            game.setStoredValue("surprisingDiceRoll", "hits");
        } else if ((chanceOfAllMiss <= 2.0) && (totalHits == 0)) {
            game.setStoredValue("surprisingDiceRoll", "miss");
        } else {
            game.setStoredValue("surprisingDiceRoll", "none");
        }

        boolean whiff = maximumHits > 0 && totalHits == 0;
        boolean slam = maximumHits > 0 && totalHits == maximumHits;
        if (usesX89c4) {
            totalHits *= 2;
        }
        if (game.isConventionsOfWarAbandonedMode() && rollType == CombatRollType.bombardment) {
            totalHits *= 3;
        }
        boolean useDoubleBoomEmoji = usesX89c4;
        if (player.hasStoredValue("RazeFaction") && rollType == CombatRollType.bombardment) {
            useDoubleBoomEmoji = true;
            totalHits *= 2;
        }
        if (totalHits < 1) {
            useDoubleBoomEmoji = false;
        }
        if (totalHits > 0 && rollType == CombatRollType.bombardment && player.hasTech("dszelir")) {
            totalHits++;
        }
        if (totalHits > 0 && rollType != CombatRollType.combatround && player.hasTech("tf-shardsaturation")) {
            totalHits++;
        }
        if (totalHits > 0
                && rollType != CombatRollType.combatround
                && game.playerHasLeaderUnlockedOrAlliance(player, "xytheriscommander")) {
            totalHits++;
            result +=
                    "\n" + player.fogSafeEmoji() + " produced 1 additional hit from _Zythrix_ the Xytheris Commander.";
        }
        String totalLine = CombatMessageHelper.displayHitResults(totalHits, useDoubleBoomEmoji, lang);
        String afterTotal = "";
        boolean thalnosRerollOffered = false;

        if (totalHits > 0 && usesX89c4) {
            afterTotal += "\n"
                    + Msg.of("combat.notes.x89Hits")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                            .with("count", totalHits / 2)
                            .with("tech", Mapper.getTech("x89c4").getNameRepresentation(lang))
                            .build(lang);
        }

        if ((hacanFlagship || tkHacanWarsun) && nearMisses > 0 && !isThalnosReroll) {
            HacanFlagshipService.startHacanFlagshipNormal(event, game, player, activeSystem, nearMisses);
        }
        if (player.hasRelic("thalnos")
                && rollType == CombatRollType.combatround
                && totalMisses > 0
                && !isThalnosReroll) {
            thalnosRerollOffered = true;
            afterTotal += "\n"
                    + Msg.of("combat.notes.crownOfThalnos")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                            .with("count", totalMisses)
                            .build(lang);
            payloadBuilder.addNote(new CombatRollPayload.CombatRollNote(
                    CombatRollNoteType.REROLL_AVAILABLE,
                    CombatRollNotePlacement.AFTER_TOTAL,
                    "thalnos",
                    null,
                    totalMisses,
                    Map.of("actorEmoji", player.getFactionEmoji())));
        }
        if (totalHits > 0 && rollType == CombatRollType.bombardment && player.hasTech("dszelir")) {
            afterTotal += "\n" + player.fogSafeEmoji()
                    + " You have _Shard Volley_ and thus produced an additional hit to the ones rolled above.";
        }
        if (totalHits > 0 && rollType != CombatRollType.combatround && player.hasTech("tf-shardsaturation")) {
            afterTotal += "\n" + player.fogSafeEmoji()
                    + " You have _Shard Saturation_ and thus produced an additional hit to the ones rolled above.";
        }
        delayedAfterTotalNotes.forEach(payloadBuilder::addNote);
        if (!extra.isEmpty()) {
            afterTotal += "\n\n" + extra;
        }
        if (game.getStoredValue("munitionsReserves").equalsIgnoreCase(player.getFaction())
                && rollType == CombatRollType.combatround) {
            game.setStoredValue("munitionsReserves", "");
        }
        CombatRollPayload payload = payloadBuilder.build(totalHits, totalMisses, maximumHits);
        return new CombatRollResult(
                CombatMessageHelper.modifiersHeader(lang),
                modifierLines,
                result,
                totalLine,
                afterTotal,
                totalHits,
                whiff,
                slam,
                thalnosRerollOffered,
                payload);
    }

    private int hylarMasteryHits(Player player, CombatRollType rollType, List<Die> dice) {
        if (!player.hasTech("resjolr") || rollType == CombatRollType.combatround) return 0;
        return (int) dice.stream().filter(die -> die.getResult() == 10).count();
    }

    /** Builds a button with ID {@code FFCC_hacanFlagshipThalnos_<unittype>_X} where {@code X} is the number of units that can score a hit given a +1 */
    private Button buildHacanFlagshipThalnosButton(Player player, UnitType type, List<Die> results) {
        int amt = results.stream().filter(Die::eligibleForHeartPlus).toList().size();

        String id = player.factionButtonChecker() + "hacanFlagship_" + type.getValue() + "_" + amt;
        String label = " (" + amt + ")";
        return Buttons.green(id, label, type.getUnitTypeEmoji());
    }

    /** Builds a button with ID {@code FFCC_tkHacanWsThalnos_<unittype>_X,X,X,X,X,X,X,X,X,X} where _Xᵢ_ is the number of units that can rolled a result of _i_*/
    private Button buildTkHacanWSThalnosButton(List<Die> results) {
        return null;
    }

    private void thalnosUnits(
            GenericInteractionCreateEvent event, Game game, Player player, int misses, UnitType type) {
        for (String thalnosUnit : game.getThalnosUnits().keySet()) {
            String pos = thalnosUnit.split("_")[0];
            String unitHolderName = thalnosUnit.split("_")[1];
            Tile tile = game.getTileByPosition(pos);
            String unitName = type.plainName();
            thalnosUnit = thalnosUnit.split("_")[2].replace("damaged", "");
            if (thalnosUnit.equals(unitName)) {
                DestroyUnitService.destroyUnits(
                        event, tile, game, player.getColor(), misses + " " + unitName + " " + unitHolderName, true);
                break;
            }
        }
    }

    private CombatRollPayload.RollHeader buildRollHeader(
            Game game,
            Player player,
            Player opponent,
            Tile tile,
            UnitHolder combatOnHolder,
            CombatRollType rollType,
            String combatDisplayName) {
        Integer combatRound = null;
        if (rollType == CombatRollType.combatround) {
            String combatName =
                    "combatRoundTracker" + player.getFaction() + tile.getPosition() + combatOnHolder.getName();
            if (!game.getStoredValue(combatName).isBlank()) {
                combatRound = Integer.parseInt(game.getStoredValue(combatName));
            }
        }
        boolean thalnosReroll = "true".equalsIgnoreCase(game.getStoredValue("thalnosPlusOne"));
        return new CombatRollPayload.RollHeader(
                player.getFaction(),
                player.getColor(),
                player.getFactionEmoji(),
                opponent == null ? null : opponent.getFaction(),
                opponent == null ? null : opponent.getColor(),
                tile.getPosition(),
                tile.getTileID(),
                combatOnHolder.getName(),
                combatDisplayName,
                rollType,
                combatRound,
                thalnosReroll,
                game.isFowMode());
    }

    private static class RollPayloadBuilder {
        private final List<CombatRollPayload.CombatRollNote> notes = new ArrayList<>();
        private final List<CombatRollPayload.ModifierDisplay> modifiers = new ArrayList<>();
        private final List<CombatRollPayload.UnitRoll> unitRolls = new ArrayList<>();
        private int diceRolled;

        void addNote(CombatRollPayload.CombatRollNote note) {
            if (note != null) {
                notes.add(note);
            }
        }

        void addModifierDisplays(
                List<NamedCombatModifierModel> namedModifiers,
                Map<UnitModel, Integer> units,
                Player player,
                Player opponent,
                Game game,
                CombatRollType rollType,
                Tile activeSystem,
                UnitHolder unitHolder) {
            if (namedModifiers.isEmpty()) return;

            List<UnitModel> playerUnits = new ArrayList<>(units.keySet());
            for (NamedCombatModifierModel namedModifier : namedModifiers) {
                CombatModifierModel modifier = namedModifier.getModifier();
                Map<String, Integer> effectiveValues = new LinkedHashMap<>();
                for (Map.Entry<UnitModel, Integer> unitEntry : units.entrySet()) {
                    UnitModel unit = unitEntry.getKey();
                    int effectiveValue = CombatModHelper.getCombinedModifierForUnit(
                            unit,
                            unitEntry.getValue(),
                            List.of(namedModifier),
                            player,
                            opponent,
                            game,
                            playerUnits,
                            rollType,
                            activeSystem,
                            unitHolder);
                    if (effectiveValue != 0) {
                        effectiveValues.put(unit.getAsyncId(), effectiveValue);
                    }
                }
                modifiers.add(new CombatRollPayload.ModifierDisplay(
                        modifier.getAlias(),
                        namedModifier.getName(),
                        modifier.getValue(),
                        modifier.getMaxDice(),
                        modifier.getType(),
                        modifier.getValueScalingType(),
                        modifier.getScope(),
                        resolveScopeDisplay(modifier, units),
                        effectiveValues));
            }
        }

        void addUnitRoll(
                UnitModel unitModel,
                int toHit,
                int modifier,
                int unitQuantity,
                int numRollsPerUnit,
                int extraRolls,
                RollSegmentType segmentType,
                List<DiceHelper.Die> resultRolls,
                int hits,
                DieRollSource source) {
            addUnitRoll(
                    unitModel,
                    toHit,
                    modifier,
                    unitQuantity,
                    numRollsPerUnit,
                    extraRolls,
                    segmentType,
                    resultRolls,
                    hits,
                    source,
                    List.of());
        }

        void addUnitRoll(
                UnitModel unitModel,
                int toHit,
                int modifier,
                int unitQuantity,
                int numRollsPerUnit,
                int extraRolls,
                RollSegmentType segmentType,
                List<DiceHelper.Die> resultRolls,
                int hits,
                DieRollSource source,
                List<Integer> modifiersByDie) {
            diceRolled += resultRolls.size();
            unitRolls.add(new CombatRollPayload.UnitRoll(
                    unitModel.getId(),
                    unitModel.getAsyncId(),
                    unitModel.getBaseType(),
                    unitModel.getName(),
                    getDisplayedUnitName(unitModel),
                    unitModel.getUnitEmoji().toString(),
                    unitQuantity,
                    numRollsPerUnit,
                    extraRolls,
                    toHit,
                    modifier,
                    toHit - modifier,
                    modifiersByDie,
                    segmentType,
                    toDieRolls(resultRolls, source),
                    hits));
        }

        CombatRollPayload build(int displayedTotalHits, int misses, int maximumHits) {
            return new CombatRollPayload(
                    null,
                    notes,
                    modifiers,
                    unitRolls,
                    new CombatRollPayload.RollTotal(diceRolled, displayedTotalHits, misses, maximumHits));
        }

        private static List<CombatRollPayload.DieRoll> toDieRolls(
                List<DiceHelper.Die> resultRolls, DieRollSource source) {
            if (resultRolls.isEmpty()) return List.of();
            return resultRolls.stream()
                    .map(die ->
                            new CombatRollPayload.DieRoll(die.getResult(), die.getThreshold(), die.isSuccess(), source))
                    .toList();
        }

        private static String getDisplayedUnitName(UnitModel unitModel) {
            if (unitModel.getUpgradesFromUnitId().isPresent()
                    || unitModel.getFaction().isPresent()) {
                return unitModel.getName();
            }
            return "";
        }

        private static String resolveScopeDisplay(CombatModifierModel modifier, Map<UnitModel, Integer> units) {
            String unitScope = modifier.getScope();
            if (isBlank(unitScope)) return "all";
            return units.keySet().stream()
                    .filter(unit -> unit.getAsyncId().equals(unitScope))
                    .findFirst()
                    .map(unit -> unit.getUnitEmoji().toString())
                    .orElse(unitScope);
        }
    }

    public record CombatRollResult(
            String modifiersHeader,
            String modifierLines,
            String body,
            String totalLine,
            String afterTotal,
            int totalHits,
            boolean whiff,
            boolean slam,
            boolean thalnosRerollOffered,
            CombatRollPayload payload) {

        public String message() {
            return message("", totalLine, afterTotal);
        }

        String message(String notes, String shownTotalLine, String shownAfterTotal) {
            String modifiers = notes + modifierLines;
            String modifierBlock = modifiers.isEmpty() ? "" : modifiersHeader + modifiers;
            return modifierBlock + body + shownTotalLine + shownAfterTotal;
        }
    }

    public static Player getOpponent(Player player, List<UnitHolder> unitHolders, Game game) {
        Player opponent = null;
        String playerColorID = Mapper.getColorID(player.getColor());
        List<Player> opponents = unitHolders.stream()
                .flatMap(holder -> holder.getUnitColorsOnHolder().stream())
                .filter(color -> !color.equals(playerColorID))
                .map(game::getPlayerByColorID)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .sorted(Comparator.comparing(candidate -> !hasShipsToFight(candidate, unitHolders.getFirst())))
                .toList();

        if (!opponents.isEmpty()) {
            opponent = opponents.getFirst();
        }
        if (opponents.size() > 1) {
            Optional<Player> activeOpponent = opponents.stream()
                    .filter(opp -> opp.getUserID().equals(game.getActivePlayerID()))
                    .findAny();
            if (activeOpponent.isPresent()) {
                opponent = activeOpponent.get();
            } else {
                if (unitHolders != null
                        && unitHolders.getFirst() != null
                        && unitHolders.getFirst() instanceof Planet planet) {
                    String planetName = planet.getName();
                    Player planetOwner = game.getPlanetOwner(planetName);
                    if (opponents.contains(planetOwner)) {
                        opponent = planetOwner;
                    }
                }
            }
            if (!game.getStoredValue("hiredGunsInPlay").isEmpty()) {
                Player nokar = game.getPlayerFromColorOrFaction(
                        game.getStoredValue("hiredGunsInPlay").split("_")[0]);
                Player activePlay = game.getPlayerFromColorOrFaction(
                        game.getStoredValue("hiredGunsInPlay").split("_")[1]);
                if (player == nokar || player == activePlay) {
                    for (Player p2 : opponents) {
                        if (p2 != nokar && p2 != activePlay) {
                            opponent = p2;
                        }
                    }
                }
            }
            if (!player.getAllianceMembers().isEmpty()
                    && opponent != null
                    && player.getAllianceMembers().contains(opponent.getFaction())) {
                for (Player p2 : opponents) {
                    if (p2 != player && !player.getAllianceMembers().contains(p2.getFaction())) {
                        opponent = p2;
                        break;
                    }
                }
            }
        }
        return opponent;
    }

    private static boolean hasShipsToFight(Player candidate, UnitHolder holder) {
        if (holder instanceof Planet) return true;
        return holder.getUnitKeysForPlayer(candidate).stream()
                .map(key -> candidate.getUnitFromAsyncID(key.asyncID()))
                .anyMatch(unit -> unit != null && unit.getIsShip());
    }

    public static Map<Pair<UnitModel, UnitHolder>, Integer> getUnitsInCombatByHolder(
            Tile tile,
            UnitHolder unitHolder,
            Player player,
            GenericInteractionCreateEvent event,
            CombatRollType roleType,
            Game game) {
        Map<Pair<UnitModel, UnitHolder>, Integer> units =
                unitsBeforeDisable(tile, unitHolder, player, event, roleType, game);
        if (roleType == CombatRollType.SpaceCannonOffence || roleType == CombatRollType.SpaceCannonDefence) {
            units = new LinkedHashMap<>(units);
            units.keySet().removeIf(entry -> DisableService.losesPdsAbilities(game, tile, player, entry.getLeft()));
        }
        return units;
    }

    private static Map<Pair<UnitModel, UnitHolder>, Integer> unitsBeforeDisable(
            Tile tile,
            UnitHolder unitHolder,
            Player player,
            GenericInteractionCreateEvent event,
            CombatRollType roleType,
            Game game) {
        Planet unitHolderPlanet = unitHolder instanceof Planet p ? p : null;
        return switch (roleType) {
            case combatround -> {
                Map<Pair<UnitModel, UnitHolder>, Integer> result = new LinkedHashMap<>();
                getCombatRoundUnits(tile, unitHolder, player, event)
                        .forEach((model, count) -> result.put(new ImmutablePair<>(model, unitHolder), count));
                yield result;
            }
            case SpaceCannonDefence -> {
                Map<Pair<UnitModel, UnitHolder>, Integer> result = new LinkedHashMap<>();
                getUnitsInSpaceCannonDefence(unitHolderPlanet, player, event)
                        .forEach((model, count) -> result.put(new ImmutablePair<>(model, unitHolder), count));
                yield result;
            }
            case AFB -> getUnitsInAFB(tile, player, event, game);
            case bombardment -> getUnitsInBombardment(tile, player, event);
            case SpaceCannonOffence -> getUnitsInSpaceCannonOffense(tile, player, event, game);
        };
    }

    public static Map<UnitModel, Integer> getUnitsInCombat(
            Tile tile,
            UnitHolder unitHolder,
            Player player,
            GenericInteractionCreateEvent event,
            CombatRollType roleType,
            Game game) {
        Map<UnitModel, Integer> result = new LinkedHashMap<>();
        getUnitsInCombatByHolder(tile, unitHolder, player, event, roleType, game)
                .forEach((key, value) -> result.merge(key.getLeft(), value, Integer::sum));
        return result;
    }

    private static Map<UnitModel, Integer> getCombatRoundUnits(
            Tile tile, UnitHolder unitHolder, Player player, GenericInteractionCreateEvent event) {
        String colorID = Mapper.getColorID(player.getColor());
        Map<String, Integer> unitsByAsyncId = unitHolder.getUnitAsyncIdsOnHolder(colorID);
        Map<UnitModel, Integer> output = CombatUnitSelectionHelper.collectCombatRoundUnits(tile, unitHolder, player);
        output.entrySet()
                .removeIf(entry -> BeansRelicHandler.isAshenHourglassUnitDisabled(
                        player.getGame(), player, tile, entry.getKey().getBaseType()));
        checkBadUnits(player, event, unitsByAsyncId, output);
        return output;
    }

    static Map<Pair<UnitModel, UnitHolder>, Integer> getUnitsInAFB(
            Tile tile, Player player, GenericInteractionCreateEvent event, Game game) {
        String colorID = Mapper.getColorID(player.getColor());
        UnitHolder spaceHolder = tile.getUnitHolders().get("space");

        Map<String, Integer> unitsByAsyncId = new LinkedHashMap<>();
        Map<Pair<UnitModel, UnitHolder>, Integer> output = new LinkedHashMap<>();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            Map<String, Integer> holderUnits = new LinkedHashMap<>();
            getUnitsOnHolderByAsyncId(colorID, holderUnits, unitHolder);
            holderUnits.forEach((k, v) -> unitsByAsyncId.merge(k, v, Integer::sum));
            for (var entry : holderUnits.entrySet()) {
                UnitModel model = player.getPriorityUnitByAsyncID(entry.getKey(), null);
                if (model != null && model.getAfbDieCount(player) > 0) {
                    output.merge(new ImmutablePair<>(model, unitHolder), entry.getValue(), Integer::sum);
                }
            }
        }
        XytherisAbilityHandler.getBestHiveEchoUnit(tile, player, CombatRollType.AFB)
                .ifPresent(unit -> output.putIfAbsent(unit, 1));
        if (player.hasUnit("vyserix_flagship")) {
            VyserixUnitHandler.getVyserixFlagshipAfbUnits(player, tile)
                    .forEach((model, count) -> output.put(new ImmutablePair<>(model, spaceHolder), count));
        }
        addBestAdjacentSalvageDestroyerAfb(game, tile, player, output);
        Map<UnitModel, Integer> flatOutput = new LinkedHashMap<>();
        output.forEach((k, v) -> flatOutput.merge(k.getLeft(), v, Integer::sum));
        checkBadUnits(player, event, unitsByAsyncId, flatOutput);

        return output;
    }

    private static void addBestAdjacentSalvageDestroyerAfb(
            Game game, Tile combatTile, Player player, Map<Pair<UnitModel, UnitHolder>, Integer> output) {
        if (!player.hasRelic("salvage_destroyer")) {
            return;
        }
        List<Pair<UnitModel, UnitHolder>> candidates =
                Adjacency.of(game, player).into(combatTile.getPosition()).stream()
                        .map(game::getTileByPosition)
                        .filter(Objects::nonNull)
                        .map(Tile::getSpaceUnitHolder)
                        .flatMap(holder -> holder.getUnitKeysForPlayer(player).stream()
                                .filter(unit -> unit.unitType() == UnitType.Destroyer)
                                .<Pair<UnitModel, UnitHolder>>map(
                                        unit -> new ImmutablePair<>(player.getUnitFromUnitKey(unit), holder)))
                        .filter(candidate -> candidate.getLeft() != null
                                && candidate.getLeft().getAfbDieCount(player) > 0)
                        .toList();
        if (candidates.isEmpty()) {
            return;
        }
        int bestAfbScore = candidates.stream()
                .mapToInt(candidate -> candidate.getLeft().getAfbDieCount(player)
                        * (11 - candidate.getLeft().getAfbHitsOn(player)))
                .max()
                .orElseThrow();
        List<Pair<UnitModel, UnitHolder>> bestCandidates = candidates.stream()
                .filter(candidate -> candidate.getLeft().getAfbDieCount(player)
                                * (11 - candidate.getLeft().getAfbHitsOn(player))
                        == bestAfbScore)
                .toList();
        Pair<UnitModel, UnitHolder> selected =
                bestCandidates.get(RandomHelper.current().nextInt(bestCandidates.size()));
        output.merge(selected, 1, Integer::sum);
    }

    private static Map<UnitModel, Integer> getUnitsInCombat(Player player, Map<String, Integer> unitsByAsyncId) {
        return unitsByAsyncId.entrySet().stream()
                .map(entry ->
                        new ImmutablePair<>(player.getPriorityUnitByAsyncID(entry.getKey(), null), entry.getValue()))
                .collect(orderedToMap(Pair::getLeft, Pair::getRight));
    }

    private static void getUnitsOnHolderByAsyncId(
            String colorID, Map<String, Integer> unitsByAsyncId, UnitHolder unitHolder) {
        Map<String, Integer> unitsOnHolderByAsyncId = unitHolder.getUnitAsyncIdsOnHolder(colorID);
        for (Map.Entry<String, Integer> unitEntry : unitsOnHolderByAsyncId.entrySet()) {
            Integer existingCount = 0;
            if (unitsByAsyncId.containsKey(unitEntry.getKey())) {
                existingCount = unitsByAsyncId.get(unitEntry.getKey());
            }
            unitsByAsyncId.put(unitEntry.getKey(), existingCount + unitEntry.getValue());
        }
    }

    private static void getUnitsOnHolderByAsyncIdForSpaceCannon(
            String colorID, Map<String, Integer> unitsByAsyncId, UnitHolder unitHolder, Player player) {
        Map<String, Integer> unitsOnHolderByAsyncId = unitHolder.getUnitAsyncIdsOnHolder(colorID);
        for (Map.Entry<String, Integer> unitEntry : unitsOnHolderByAsyncId.entrySet()) {

            if (player.hasUnit("ralnel_destroyer2") && "space".equalsIgnoreCase(unitHolder.getName())) {
                if ("pd".equalsIgnoreCase(unitEntry.getKey()) || "sd".equalsIgnoreCase(unitEntry.getKey())) {
                    continue;
                }
                if ("dd".equalsIgnoreCase(unitEntry.getKey()) && (unitHolder.getUnitCount(UnitType.Pds, player) < 1)) {
                    continue;
                }
            }
            Integer existingCount = 0;
            if (unitsByAsyncId.containsKey(unitEntry.getKey())) {
                existingCount = unitsByAsyncId.get(unitEntry.getKey());
            }
            unitsByAsyncId.put(unitEntry.getKey(), existingCount + unitEntry.getValue());
        }
    }

    public static Map<UnitModel, Integer> getProximaBombardUnit(Player player) {
        UnitModel proximaFakeUnit = new UnitModel();
        proximaFakeUnit.setBombardDieCount(3);
        if (player.hasTech("tf-proxima")) {
            proximaFakeUnit.setBombardHitsOn(7);
        } else {
            proximaFakeUnit.setBombardHitsOn(8);
        }
        proximaFakeUnit.setName(Mapper.getTech("proxima").localizedName(Lang.of(player)));
        proximaFakeUnit.setAsyncId("ProximaBombard");
        proximaFakeUnit.setId("ProximaBombard");
        proximaFakeUnit.setBaseType("dn");
        proximaFakeUnit.setFaction(player.getFaction());
        return Map.of(proximaFakeUnit, 1);
    }

    public static Map<Pair<UnitModel, UnitHolder>, Integer> getUnitsInBombardment(
            Tile tile, Player player, GenericInteractionCreateEvent event) {
        String colorID = Mapper.getColorID(player.getColor());
        UnitHolder spaceHolder = tile.getUnitHolders().get("space");
        Map<String, Integer> unitsByAsyncId = new LinkedHashMap<>();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            getUnitsOnHolderByAsyncId(colorID, unitsByAsyncId, unitHolder);
        }
        Map<UnitModel, Integer> unitsInCombat = getUnitsInCombat(player, unitsByAsyncId);

        Map<Pair<UnitModel, UnitHolder>, Integer> output = new LinkedHashMap<>(unitsInCombat.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getKey().getBombardDieCount(player) > 0)
                .collect(orderedToMap(entry -> new ImmutablePair<>(entry.getKey(), spaceHolder), Map.Entry::getValue)));
        XytherisAbilityHandler.getBestHiveEchoUnit(tile, player, CombatRollType.bombardment)
                .ifPresent(unit -> output.putIfAbsent(unit, 1));
        Map<UnitModel, Integer> flatOutput = new LinkedHashMap<>();
        output.forEach((k, v) -> flatOutput.merge(k.getLeft(), v, Integer::sum));
        checkBadUnits(player, event, unitsByAsyncId, flatOutput);
        if (player.getGame() != null && player.getGame().playerHasLeaderUnlockedOrAlliance(player, "kaloracommander")) {
            KaloraLeaderHandler.addCommanderBombardmentUnits(player, tile, output);
        }
        return output;
    }

    static String planetSpaceCannonName(String planetId, Player player) {
        SupportedLanguage language = Lang.of(player);
        return Msg.of("combat.unit.planetSpaceCannon")
                .with("planet", Helper.getPlanetRepresentationPlusEmoji(planetId, language))
                .build(language);
    }

    private static Map<UnitModel, Integer> getUnitsInSpaceCannonDefence(
            Planet planet, Player player, GenericInteractionCreateEvent event) {
        Game game = player.getGame();
        String colorID = Mapper.getColorID(player.getColor());

        Map<String, Integer> unitsByAsyncId = new LinkedHashMap<>();
        if (planet == null) {
            return new LinkedHashMap<>();
        }

        Map<String, Integer> unitsOnHolderByAsyncId = planet.getUnitAsyncIdsOnHolder(colorID);
        for (Map.Entry<String, Integer> unitEntry : unitsOnHolderByAsyncId.entrySet()) {
            Integer existingCount = 0;
            if (unitsByAsyncId.containsKey(unitEntry.getKey())) {
                existingCount = unitsByAsyncId.get(unitEntry.getKey());
            }
            unitsByAsyncId.put(unitEntry.getKey(), existingCount + unitEntry.getValue());
        }

        Map<UnitModel, Integer> unitsOnPlanet = unitsByAsyncId.entrySet().stream()
                .map(entry ->
                        new ImmutablePair<>(player.getPriorityUnitByAsyncID(entry.getKey(), null), entry.getValue()))
                .collect(orderedToMap(Pair::getLeft, Pair::getRight));

        for (Map.Entry<UnitKey, Integer> unitEntry : planet.getUnits().entrySet()) {
            Player structureOwner =
                    game.getPlayerByColorID(unitEntry.getKey().colorID()).orElse(null);
            boolean graveholdControlled =
                    SarcosaBreakthroughHandler.canControlNeutralStructure(game, player, planet, unitEntry.getKey());
            UnitModel structure = graveholdControlled
                    ? SarcosaBreakthroughHandler.getControlledNeutralStructureModel(
                            game, player, planet, unitEntry.getKey())
                    : structureOwner == null ? null : structureOwner.getUnitFromUnitKey(unitEntry.getKey());
            if ((ThurvialiTechHandler.canUseStructureOnPlanetContainingUnits(game, player, planet, unitEntry.getKey())
                            || graveholdControlled)
                    && structure != null) {
                unitsOnPlanet.merge(structure, unitEntry.getValue(), Integer::sum);
            }
        }

        // Check for space cannon die on planet
        PlanetModel planetModel = Mapper.getPlanet(planet.getName());
        String ccID = Mapper.getControlID(player.getColor());
        if (player.controlsMecatol(true) && game.mecatols().contains(planet.getName()) && player.hasIIHQ()) {
            PlanetModel custodiaVigilia = Mapper.getPlanet("custodiavigilia");
            planet.setSpaceCannonDieCount(custodiaVigilia.getSpaceCannonDieCount());
            planet.setSpaceCannonHitsOn(custodiaVigilia.getSpaceCannonHitsOn());
        }
        if (planet.getControlList().contains(ccID) && planet.getSpaceCannonDieCount() > 0) {
            UnitModel planetFakeUnit = new UnitModel();
            planetFakeUnit.setSpaceCannonHitsOn(planet.getSpaceCannonHitsOn());
            planetFakeUnit.setSpaceCannonDieCount(planet.getSpaceCannonDieCount());
            planetFakeUnit.setName(planetSpaceCannonName(planetModel.getId(), player));
            planetFakeUnit.setAsyncId(planet.getName() + "pds");
            planetFakeUnit.setId(planet.getName() + "pds");
            planetFakeUnit.setBaseType("pds");
            planetFakeUnit.setFaction(player.getFaction());
            unitsOnPlanet.put(planetFakeUnit, 1);
        }
        if (player.hasUnlockedBreakthrough("aeternabt")) {
            UnitModel twilightCannon = AeternaBreakthroughHandler.getTwilightDefenseCannon(player, planet, true);
            if (twilightCannon != null) {
                unitsOnPlanet.put(twilightCannon, 1);
            }
        }

        Map<UnitModel, Integer> output = new LinkedHashMap<>(unitsOnPlanet.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getKey().getSpaceCannonDieCount(player) > 0)
                .collect(orderedToMap(Map.Entry::getKey, Map.Entry::getValue)));

        checkBadUnits(player, event, unitsByAsyncId, output);

        return output;
    }

    static Map<Pair<UnitModel, UnitHolder>, Integer> getUnitsInSpaceCannonOffense(
            Tile tile, Player player, GenericInteractionCreateEvent event, Game game) {
        String colorID = Mapper.getColorID(player.getColor());
        UnitHolder spaceHolder = tile.getUnitHolders().get("space");

        Map<String, Integer> unitsByAsyncId = new LinkedHashMap<>();
        Map<Pair<UnitModel, UnitHolder>, Integer> unitsOnTile = new LinkedHashMap<>();

        Collection<UnitHolder> unitHolders = tile.getUnitHolders().values();
        for (UnitHolder unitHolder : unitHolders) {
            Map<String, Integer> holderUnits = new LinkedHashMap<>();
            getUnitsOnHolderByAsyncIdForSpaceCannon(colorID, holderUnits, unitHolder, player);
            holderUnits.forEach((k, v) -> unitsByAsyncId.merge(k, v, Integer::sum));
            for (var entry : holderUnits.entrySet()) {
                UnitModel model = player.getPriorityUnitByAsyncID(entry.getKey(), null);
                if (model != null)
                    unitsOnTile.merge(new ImmutablePair<>(model, unitHolder), entry.getValue(), Integer::sum);
            }
            for (Map.Entry<UnitKey, Integer> unitEntry : unitHolder.getUnits().entrySet()) {
                Player structureOwner =
                        game.getPlayerByColorID(unitEntry.getKey().colorID()).orElse(null);
                boolean graveholdControlled = SarcosaBreakthroughHandler.canControlNeutralStructure(
                        game, player, unitHolder, unitEntry.getKey());
                UnitModel structure = graveholdControlled
                        ? SarcosaBreakthroughHandler.getControlledNeutralStructureModel(
                                game, player, unitHolder, unitEntry.getKey())
                        : structureOwner == null ? null : structureOwner.getUnitFromUnitKey(unitEntry.getKey());
                if ((ThurvialiTechHandler.canUseStructureOnPlanetContainingUnits(
                                        game, player, unitHolder, unitEntry.getKey())
                                || graveholdControlled)
                        && structure != null) {
                    unitsOnTile.merge(new ImmutablePair<>(structure, unitHolder), unitEntry.getValue(), Integer::sum);
                }
            }
        }

        Map<String, Integer> adjacentUnitsByAsyncId = new LinkedHashMap<>();
        Map<Pair<UnitModel, UnitHolder>, Integer> unitsOnAdjacentTiles = new LinkedHashMap<>();
        Set<String> sleipnirCoverage = ValhavnUnitHandler.getSleipnirPdsCoverageSystems(game, player, tile);
        Set<String> adjTiles = new LinkedHashSet<>(Adjacency.of(game, player).into(tile.getPosition()));
        adjTiles.addAll(sleipnirCoverage);
        for (String adjacentTilePosition : adjTiles) {
            if (adjacentTilePosition.equals(tile.getPosition())) {
                continue;
            }
            Tile adjTile = game.getTileByPosition(adjacentTilePosition);
            if (TeHelperUnits.affectedByQuietus(game, player, adjTile)
                    || (adjTile.isScar(game) && !player.hasTech("dsxinystar"))
                    || ButtonHelper.isTileSmothered(game, adjTile, player)) {
                continue;
            }
            Map<Pair<UnitModel, UnitHolder>, Integer> unitsFromTile =
                    sleipnirCoverage.contains(adjacentTilePosition) ? unitsOnTile : unitsOnAdjacentTiles;
            for (UnitHolder unitHolder : adjTile.getUnitHolders().values()) {
                Map<String, Integer> holderUnits = new LinkedHashMap<>();
                getUnitsOnHolderByAsyncIdForSpaceCannon(colorID, holderUnits, unitHolder, player);
                holderUnits.forEach((k, v) -> adjacentUnitsByAsyncId.merge(k, v, Integer::sum));
                for (var entry : holderUnits.entrySet()) {
                    UnitModel model = player.getPriorityUnitByAsyncID(entry.getKey(), null);
                    if (model != null)
                        unitsFromTile.merge(new ImmutablePair<>(model, unitHolder), entry.getValue(), Integer::sum);
                }
                for (Map.Entry<UnitKey, Integer> unitEntry :
                        unitHolder.getUnits().entrySet()) {
                    Player structureOwner = game.getPlayerByColorID(
                                    unitEntry.getKey().colorID())
                            .orElse(null);
                    boolean graveholdControlled = SarcosaBreakthroughHandler.canControlNeutralStructure(
                            game, player, unitHolder, unitEntry.getKey());
                    UnitModel structure = graveholdControlled
                            ? SarcosaBreakthroughHandler.getControlledNeutralStructureModel(
                                    game, player, unitHolder, unitEntry.getKey())
                            : structureOwner == null ? null : structureOwner.getUnitFromUnitKey(unitEntry.getKey());
                    if ((ThurvialiTechHandler.canUseStructureOnPlanetContainingUnits(
                                            game, player, unitHolder, unitEntry.getKey())
                                    || graveholdControlled)
                            && structure != null) {
                        unitsFromTile.merge(
                                new ImmutablePair<>(structure, unitHolder), unitEntry.getValue(), Integer::sum);
                    }
                }
                if (unitHolder instanceof Planet planet) {
                    if (player.hasUnlockedBreakthrough("aeternabt")) {
                        UnitModel twilightCannon =
                                AeternaBreakthroughHandler.getTwilightDefenseCannon(player, planet, true);
                        if (twilightCannon != null) {
                            unitsFromTile.put(new ImmutablePair<>(twilightCannon, unitHolder), 1);
                        }
                    }
                }
            }
        }
        // Check for space cannon die on planets

        for (UnitHolder unitHolder : unitHolders) {
            if (unitHolder instanceof Planet planet) {
                if (player.controlsMecatol(true) && game.mecatols().contains(planet.getName()) && player.hasIIHQ()) {
                    PlanetModel custodiaVigilia = Mapper.getPlanet("custodiavigilia");
                    planet.setSpaceCannonDieCount(custodiaVigilia.getSpaceCannonDieCount());
                    planet.setSpaceCannonHitsOn(custodiaVigilia.getSpaceCannonHitsOn());
                }
                PlanetModel planetModel = Mapper.getPlanet(planet.getName());
                String ccID = Mapper.getControlID(player.getColor());
                if (planet.getControlList().contains(ccID) && planet.getSpaceCannonDieCount() > 0) {
                    UnitModel planetFakeUnit = new UnitModel();
                    planetFakeUnit.setSpaceCannonHitsOn(planet.getSpaceCannonHitsOn());
                    planetFakeUnit.setSpaceCannonDieCount(planet.getSpaceCannonDieCount());
                    planetFakeUnit.setName(planetSpaceCannonName(planetModel.getId(), player));
                    planetFakeUnit.setAsyncId(planet.getName() + "pds");
                    planetFakeUnit.setId(planet.getName() + "pds");
                    planetFakeUnit.setBaseType("pds");
                    planetFakeUnit.setFaction(player.getFaction());
                    unitsOnTile.put(new ImmutablePair<>(planetFakeUnit, unitHolder), 1);
                }
                if (player.hasUnlockedBreakthrough("aeternabt")) {
                    UnitModel twilightCannon =
                            AeternaBreakthroughHandler.getTwilightDefenseCannon(player, planet, true);
                    if (twilightCannon != null) {
                        unitsOnTile.put(new ImmutablePair<>(twilightCannon, unitHolder), 1);
                    }
                }
                boolean spaceStation = (player.hasTech("tf-mantlecracking"))
                        && planet.getTokenList().contains(Constants.GLEDGE_CORE_PNG);
                if ((planet.isSpaceStation(game) || spaceStation)
                        && player.getPlanets().contains(planet.getName())) {
                    if (player.hasTech("tf-deepinstallations")) {
                        UnitModel planetFakeUnit = new UnitModel();
                        planetFakeUnit.setSpaceCannonHitsOn(5);
                        planetFakeUnit.setSpaceCannonDieCount(2);
                        planetFakeUnit.setName(planetSpaceCannonName(planetModel.getId(), player));
                        planetFakeUnit.setAsyncId(planet.getName() + "pds");
                        planetFakeUnit.setId(planet.getName() + "pds");
                        planetFakeUnit.setBaseType("pds");
                        planetFakeUnit.setFaction(player.getFaction());
                        unitsOnTile.put(new ImmutablePair<>(planetFakeUnit, unitHolder), 1);
                    }
                }
            }
        }
        if (player.hasAbility("starfall_gunnery")) {
            if (player == game.getActivePlayer()) {
                int count = Math.min(3, ButtonHelper.checkNumberNonFighterShipsWithoutSpaceCannon(player, tile));
                if (count > 0) {
                    UnitModel starfallFakeUnit = new UnitModel();
                    starfallFakeUnit.setSpaceCannonHitsOn(8);
                    starfallFakeUnit.setSpaceCannonDieCount(1);
                    starfallFakeUnit.setName("Starfall Gunnery space cannon");
                    starfallFakeUnit.setAsyncId("starfallpds");
                    starfallFakeUnit.setId("starfallpds");
                    starfallFakeUnit.setBaseType("pds");
                    starfallFakeUnit.setFaction(player.getFaction());
                    unitsOnTile.put(new ImmutablePair<>(starfallFakeUnit, spaceHolder), count);
                }
            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.fogSafeEmoji()
                                + ", a reminder that due to the **Starfall Gunnery** ability, the SPACE CANNON of only 1 unit should be counted at this point."
                                + " Hopefully you declared beforehand what that unit was, but by default it's probably the best one. Only look at/count the rolls of that one unit.");
            }
        }

        if (player.hasTech("tf-kinematicstarfall")) {
            if (player == game.getActivePlayer()) {
                int count = Math.min(2, ButtonHelper.checkNumberNonFighterShipsWithoutSpaceCannon(player, tile));
                if (count > 0) {
                    UnitModel starfallFakeUnit = new UnitModel();
                    starfallFakeUnit.setSpaceCannonHitsOn(9);
                    starfallFakeUnit.setSpaceCannonDieCount(1);
                    starfallFakeUnit.setName("Starfall Gunnery space cannon");
                    starfallFakeUnit.setAsyncId("starfallpds");
                    starfallFakeUnit.setId("starfallpds");
                    starfallFakeUnit.setBaseType("pds");
                    starfallFakeUnit.setFaction(player.getFaction());
                    unitsOnTile.put(new ImmutablePair<>(starfallFakeUnit, spaceHolder), count);
                }
            }
        }
        ZephyrionAbilityHandler.addMercenaryDefenseContractCannons(game, player, tile, unitsOnTile);

        Map<Pair<UnitModel, UnitHolder>, Integer> output = new LinkedHashMap<>(unitsOnTile.entrySet().stream()
                .filter(entry -> entry.getKey().getLeft() != null
                        && entry.getKey().getLeft().getSpaceCannonDieCount(player) > 0)
                .collect(orderedToMap(Map.Entry::getKey, Map.Entry::getValue)));

        Map<Pair<UnitModel, UnitHolder>, Integer> adjacentOutput =
                new LinkedHashMap<>(unitsOnAdjacentTiles.entrySet().stream()
                        .filter(entry -> entry.getKey().getLeft() != null
                                && entry.getKey().getLeft().getSpaceCannonDieCount(player) > 0
                                && (entry.getKey().getLeft().getDeepSpaceCannon(player)
                                        || game.playerHasLeaderUnlockedOrAlliance(player, "mirvedacommander")
                                        || "spacedock"
                                                .equalsIgnoreCase(
                                                        entry.getKey().getLeft().getBaseType())))
                        .collect(orderedToMap(Map.Entry::getKey, Map.Entry::getValue)));
        int limit = 0;
        for (var entry : adjacentOutput.entrySet()) {
            if (entry.getKey().getLeft().getDeepSpaceCannon(player)) {
                output.merge(entry.getKey(), entry.getValue(), Integer::sum);
            } else {
                if (limit < 1) {
                    limit = 1;
                    output.merge(entry.getKey(), 1, Integer::sum);
                }
            }
        }
        XytherisAbilityHandler.getBestHiveEchoUnit(tile, player, CombatRollType.SpaceCannonOffence)
                .ifPresent(unit -> output.putIfAbsent(unit, 1));
        UnitModel sigilCannon = ArcanumTechHandler.getSigilOfTransmutationSpaceCannon(game, player, tile);
        if (sigilCannon != null) {
            output.put(new ImmutablePair<>(sigilCannon, spaceHolder), 1);
        }
        JotunnAbilityHandler.getWardstoneDoctrinePds(game, player, tile)
                .ifPresent(pds -> output.merge(pds, 1, Integer::sum));
        JotunnLeadersHandler.addDeepFrostCannons(game, player, output);

        Map<UnitModel, Integer> flatOutput = new LinkedHashMap<>();
        output.forEach((k, v) -> flatOutput.merge(k.getLeft(), v, Integer::sum));
        checkBadUnits(player, event, unitsByAsyncId, flatOutput);

        for (UnitModel riggedExplosivesCannon :
                RiggedExplosivesLLButtonHandler.getRiggedExplosivesCannons(game, player, tile)) {
            unitsOnTile.put(new ImmutablePair<>(riggedExplosivesCannon, spaceHolder), 1);
        }

        return output;
    }

    public static Map<UnitModel, Integer> flattenUnitMap(Map<Pair<UnitModel, UnitHolder>, Integer> map) {
        Map<UnitModel, Integer> result = new LinkedHashMap<>();
        map.forEach((k, v) -> result.merge(k.getLeft(), v, Integer::sum));
        return result;
    }

    private static Map<Pair<UnitModel, UnitHolder>, Integer> splitChoirLamentDreadnoughts(
            Player player, Map<Pair<UnitModel, UnitHolder>, Integer> units) {
        if (!player.hasUnit("choir_dreadnought2lament")) {
            return units;
        }
        Map<Pair<UnitModel, UnitHolder>, Integer> splitUnits = new LinkedHashMap<>();
        for (Map.Entry<Pair<UnitModel, UnitHolder>, Integer> entry : units.entrySet()) {
            UnitModel unit = entry.getKey().getLeft();
            UnitHolder holder = entry.getKey().getRight();
            UnitKey unitKey = Units.getUnitKey(unit.getUnitType(), player.getColorID());
            int damagedCount = "choir_dreadnought2lament".equals(unit.getId())
                    ? Math.min(entry.getValue(), holder.getDamagedUnitCount(unitKey))
                    : 0;
            if (damagedCount == 0) {
                splitUnits.merge(entry.getKey(), entry.getValue(), Integer::sum);
                continue;
            }
            int undamagedCount = entry.getValue() - damagedCount;
            if (undamagedCount > 0) {
                splitUnits.merge(entry.getKey(), undamagedCount, Integer::sum);
            }
            UnitModel damagedUnit = UnitModelValueInjectionService.injectValues(
                    unit,
                    UnitModelValueInjectionService.IntegerValueInjection.create()
                            .combatHitsOn(-1));
            splitUnits.merge(new ImmutablePair<>(damagedUnit, holder), damagedCount, Integer::sum);
        }
        return splitUnits;
    }

    static int selectedUnitExtraRolls(int unitCount, int extraRolls, int classifiedWeaponsRolls) {
        if (unitCount <= 1) {
            return extraRolls;
        }
        int otherExtraRolls = extraRolls - classifiedWeaponsRolls;
        return classifiedWeaponsRolls + Math.min(1, Math.max(0, otherExtraRolls));
    }

    record MergeResult(Map<Pair<UnitModel, UnitHolder>, Integer> units, Set<String> divergingModels) {}

    static MergeResult mergeAndDetectDivergence(
            Map<Pair<UnitModel, UnitHolder>, Integer> playerUnits,
            List<NamedCombatModifierModel> mods,
            CombatRollType rollType,
            Player player,
            Player opponent,
            Game game,
            List<UnitModel> playerUnitsList,
            Tile activeSystem) {

        IdentityHashMap<Pair<UnitModel, UnitHolder>, Integer> countByIdentity = new IdentityHashMap<>();
        countByIdentity.putAll(playerUnits);
        Map<String, List<Pair<UnitModel, UnitHolder>>> modelKeys = new LinkedHashMap<>();
        for (Pair<UnitModel, UnitHolder> key : playerUnits.keySet()) {
            modelKeys
                    .computeIfAbsent(key.getLeft().getId(), k -> new ArrayList<>())
                    .add(key);
        }
        Set<String> divergingModels = new HashSet<>();
        Map<Pair<UnitModel, UnitHolder>, Integer> merged = new LinkedHashMap<>();
        for (Map.Entry<String, List<Pair<UnitModel, UnitHolder>>> modelEntry : modelKeys.entrySet()) {
            List<Pair<UnitModel, UnitHolder>> keys = modelEntry.getValue();
            if (keys.stream().anyMatch(key -> MassHypnosisLLButtonHandler.isHypnotizedRollModel(key.getLeft()))) {
                divergingModels.add(modelEntry.getKey());
                for (Pair<UnitModel, UnitHolder> key : keys) {
                    merged.put(key, countByIdentity.get(key));
                }
                continue;
            }
            if (keys.size() == 1) {
                Pair<UnitModel, UnitHolder> k = keys.getFirst();
                merged.put(k, countByIdentity.get(k));
                continue;
            }
            IdentityHashMap<Pair<UnitModel, UnitHolder>, Integer> perKeyToHit = new IdentityHashMap<>();
            for (Pair<UnitModel, UnitHolder> key : keys) {
                UnitModel m = key.getLeft();
                UnitHolder h = key.getRight();
                int toHit = m.getCombatDieHitsOnForAbility(rollType, player);
                if (rollType == CombatRollType.combatround) {
                    toHit = CombatStatsService.getCombatRoundProfile(true, m, player, activeSystem, opponent, false)
                            .hitsOn();
                }
                int mod = CombatModHelper.getCombinedModifierForUnit(
                        m,
                        countByIdentity.get(key),
                        mods,
                        player,
                        opponent,
                        game,
                        playerUnitsList,
                        rollType,
                        activeSystem,
                        h);
                mod += BeansExploreHandler.fortificationsUnitAbilityBonus(game, player, m, h, rollType);
                perKeyToHit.put(key, toHit - mod);
            }
            Set<Integer> distinctToHits = new HashSet<>(perKeyToHit.values());
            if (distinctToHits.size() > 1) {
                divergingModels.add(modelEntry.getKey());
                keys.sort(Comparator.comparingInt(perKeyToHit::get));
                for (Pair<UnitModel, UnitHolder> k : keys) merged.put(k, countByIdentity.get(k));
            } else {
                int totalCount = keys.stream().mapToInt(countByIdentity::get).sum();
                merged.put(keys.getFirst(), totalCount);
            }
        }
        return new MergeResult(merged, divergingModels);
    }

    private static void checkBadUnits(
            Player player,
            GenericInteractionCreateEvent event,
            Map<String, Integer> unitsByAsyncId,
            Map<UnitModel, Integer> output) {
        Set<String> duplicates = new HashSet<>();
        List<String> dupes = output.keySet().stream()
                .filter(unit -> !duplicates.add(unit.getAsyncId()))
                .map(UnitModel::getBaseType)
                .toList();
        List<String> missing = unitsByAsyncId.keySet().stream()
                .filter(unit -> player.getUnitsByAsyncID(unit.toLowerCase()).isEmpty())
                .collect(Collectors.toList());

        SupportedLanguage lang = Lang.of(player);
        if (!dupes.isEmpty()) {
            CombatMessageHelper.displayDuplicateUnits(event, dupes, lang);
        }
        if (!missing.isEmpty()) {
            CombatMessageHelper.displayMissingUnits(event, missing, lang);
        }
    }

    private static <T, K, V> Collector<T, ?, Map<K, V>> orderedToMap(
            Function<? super T, ? extends K> key, Function<? super T, ? extends V> value) {
        return Collectors.toMap(
                key,
                value,
                (first, second) -> {
                    throw new IllegalStateException("Duplicate key");
                },
                LinkedHashMap::new);
    }
}
