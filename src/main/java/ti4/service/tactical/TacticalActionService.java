package ti4.service.tactical;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.PirateHordeBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.CombatInitiativeLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.TransitRiderLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaHeroHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.*;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisLeadersHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.WftvMonumentsHandler;
import ti4.discord.interactions.buttons.ids.DifferentDestinationIds;
import ti4.discord.interactions.buttons.ids.DoneLandingIds;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Constants;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RelicHelper;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thundersedge.TeHelperGeneral;
import ti4.helpers.twilight_kart.TkHelperStarflare;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.LoreService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.MercerAgent;
import ti4.service.leader.agent.modules.homebrew.beans.CrystellumAgent;
import ti4.service.planet.FlipTileService;
import ti4.service.tactical.movement.BelkoseaAgentService;
import ti4.service.tactical.movement.MoveAbilityButtons;
import ti4.service.tactical.planet.NatauDeployButton;
import ti4.service.tactical.postmovement.AtokeraHeroButton;

@UtilityClass
public class TacticalActionService {

    public void reverseAllUnitMovement(ButtonInteractionEvent event, Game game, Player player) {
        boolean unkEncountered = TacticalActionDisplacementService.hasUnknownDisplacement(game);
        TacticalActionDisplacementService.reverseAllUnitMovement(game, player);

        // Handle output
        MessageHelper.sendMessageToEventChannel(
                event, TacticalMessages.render(TacticalMessages.reversedAll(player.fogSafeEmoji()), player, game));
        if (unkEncountered)
            MessageHelper.sendMessageToEventChannel(
                    event,
                    TacticalMessages.render(TacticalMessages.reverseIncomplete(player.fogSafeEmoji()), player, game));
        TacticalActionOutputService.refreshButtonsAndMessageForChoosingTile(event, game, player);
    }

    public void reverseTileUnitMovement(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, String moveOrRemove) {
        reverseTileUnitMovement(event, game, player, tile, moveOrRemove, false);
    }

    private void reverseTileUnitMovement(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            Tile tile,
            String moveOrRemove,
            boolean skipOutput) {
        TacticalActionDisplacementService.reverseTileUnitMovement(game, player, tile);
        if (skipOutput) return;
        refreshTileUI(event, game, player, tile, moveOrRemove);
    }

    public void moveAllFromTile(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, String moveOrRemove) {
        TacticalActionDisplacementService.moveAllFromTile(game, player, tile);
        refreshTileUI(event, game, player, tile, moveOrRemove);
    }

    public void moveAllShipsFromTile(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, String moveOrRemove) {
        TacticalActionDisplacementService.moveAllShipsFromTile(game, player, tile);
        refreshTileUI(event, game, player, tile, moveOrRemove);
    }

    public void moveSingleUnit(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            Tile tile,
            String planetName,
            UnitType type,
            int amt,
            UnitState state,
            String moveOrRemove,
            String color) {
        TacticalActionDisplacementService.moveSingleUnit(game, player, tile, planetName, type, amt, state, color);

        // refresh buttons
        refreshTileUI(event, game, player, tile, moveOrRemove);
    }

    public void reverseSingleUnit(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            Tile tile,
            String planetName,
            UnitType type,
            int amt,
            UnitState state,
            String moveOrRemove,
            String color) {
        TacticalActionDisplacementService.reverseSingleUnit(game, player, tile, planetName, type, amt, state, color);

        // refresh buttons
        refreshTileUI(event, game, player, tile, moveOrRemove);
    }

    public boolean spendAndPlaceTokenIfNecessary(ButtonInteractionEvent event, Game game, Player player, Tile tile) {
        String combatInitiativeKey = CombatInitiativeLLButtonHandler.STATE + player.getFaction();
        if (!game.getStoredValue(combatInitiativeKey).isEmpty()) {
            if (!CommandCounterHelper.hasCC(event, player.getColor(), tile)) {
                CommandCounterHelper.addCC(event, player, tile);
            }
            game.removeStoredValue(combatInitiativeKey);
            return true;
        }
        String transitRiderKey = TransitRiderLLButtonHandler.STATE + player.getFaction();
        if (!game.getStoredValue(transitRiderKey).isEmpty()) {
            if (!CommandCounterHelper.hasCC(event, player.getColor(), tile)) {
                CommandCounterHelper.addCC(event, player, tile);
            }
            game.removeStoredValue(transitRiderKey);
            return true;
        }
        String borrowedAuthorityColor = game.getStoredValue("borrowedAuthorityColor");
        if (!borrowedAuthorityColor.isEmpty()) {
            String ccId = Mapper.getCCID(borrowedAuthorityColor);
            if (ccId != null
                    && player.getDebtTokenCount(borrowedAuthorityColor, "Seize Command") > 0
                    && !tile.hasCC(ccId)) {
                player.removeDebtTokens(borrowedAuthorityColor, 1, "Seize Command");
                tile.addCC(ccId);
                Player borrowedFrom = game.getPlayerFromColorOrFaction(borrowedAuthorityColor);
                String borrowedFromName =
                        borrowedFrom == null ? borrowedAuthorityColor : borrowedFrom.getFactionNameOrColor();
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.authority.returned")
                                                .with("player", player.getRepresentation())
                                                .with("owner", borrowedFromName),
                                        Lang.of(game),
                                        game));
                if (borrowedFrom != null) {
                    MessageHelper.sendMessageToChannel(
                            borrowedFrom.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.authority.placed")
                                                    .with("player", borrowedFrom.getRepresentationUnfogged())
                                                    .with(
                                                            "system",
                                                            tile.getRepresentationForButtons(game, borrowedFrom)),
                                            Lang.of(game),
                                            game));
                }
                if (game.isFowMode()) {
                    FoWHelper.pingSystem(
                            game,
                            tile.getPosition(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.authority.fog")
                                                    .with("player", player.getFactionEmojiOrColor()),
                                            Lang.of(game),
                                            game));
                }
                ArdentiaTechHandler.offerOverlordMatrixButton(game, tile);
            }
            game.removeStoredValue("borrowedAuthorityColor");
            return true;
        }

        boolean skipPlacingAbilities = shouldSkipPlacingAbilities(game, player);
        if (!skipPlacingAbilities && FOWPlusService.isVoid(game, tile.getPosition())) {
            spendTacticTokenIntoTheVoid(game, player);
            return true;
        }
        if (!skipPlacingAbilities) {
            CommandCounterHelper.addCC(
                    event, player, tile, true, game.getStoredValue("absolLux").isEmpty());
            ArdentiaTechHandler.offerOverlordMatrixButton(game, tile);
            return true;
        }
        return false;
    }

    private void spendTacticTokenIntoTheVoid(Game game, Player player) {
        if (game.getStoredValue("absolLux").isEmpty()) {
            player.setTacticalCC(player.getTacticalCC() - 1);
        }
    }

    private boolean moveUnitsIntoActiveSystem(ButtonInteractionEvent event, Game game, Tile tile) {
        // Flip mallice
        if (TacticalActionDisplacementService.hasPendingDisplacement(game)) {
            tile = FlipTileService.flipTileIfNeeded(event, tile, game);
            if (tile == null) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("tactical.move.nexusFlipFailed"), game);
                return false;
            }
        }

        TkHelperStarflare.onTacticalMove(game, tile);
        BeansMonumentHandler.moveEtherAnchorWithTheDeep(event, game, game.getActivePlayer(), tile);

        return TacticalActionDisplacementService.applyDisplacementToActiveSystem(game, tile);
    }

    public void finishMovement(ButtonInteractionEvent event, Game game, Player player, Tile tile) {
        BelkoseaAgentService.clear(game, player);
        // Pre-check: The Void
        if (FOWPlusService.isVoid(game, tile.getPosition())) {
            FOWPlusService.resolveVoidActivation(player, game);
            Button conclude = concludeButton(player);
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    TacticalMessages.render(Msg.of("tactical.move.lostToTheVoid"), player, game),
                    conclude);
            ButtonHelper.deleteAllButtons(event);
            return;
        }

        // Core logic block: movement, token placement, after-move effects, and state flags
        FinishMovementContext ctx = executeCoreFinishMovement(event, game, player, tile);
        TeHelperGeneral.checkCoexistTransfer(game);
        // UI/message block: build message and buttons
        LoreService.showSystemLore(player, game, tile.getPosition(), LoreService.TRIGGER.MOVED);
        FinishMovementButtons systemButtons = buildFinishMovementButtons(event, game, player, ctx);
        String message = buildFinishMovementMessage(game, player, ctx);
        if (systemButtons.offersLanding()) {
            message += LandingPlanetNotes.forTile(game, player, ctx.tile);
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons.buttons());
        if (ctx.unitsWereMoved) {
            CrystellumAgent.offerAfterMovement(game, player);
            BrynfolkBreakthroughHandler.offerBerserkerDropPods(event, game, player, ctx.tile);
        }

        // Post-core triggers
        CommanderUnlockCheckService.checkPlayer(player, "naaz", "empyrean", "ghost", "dream", "natau");
        CommanderUnlockCheckService.checkPlayer(
                player,
                "nivyn",
                "ghoti",
                "zelian",
                "gledge",
                "mortheus",
                "hacan",
                "tyris",
                "lunarium",
                "zephyrion",
                "vyserix",
                "deep");
        CommanderUnlockCheckService.checkAllPlayersInGame(game, "empyrean");

        if (tile.isFracture()) {
            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
        }
        if (!game.isL1Hero() && !ctx.playersWithPds2.isEmpty()) {
            ButtonHelperTacticalAction.tacticalActionSpaceCannonOffenceStep(
                    game, player, ctx.playersWithPds2, ctx.tile);
        }
        StartCombatService.combatCheck(game, event, ctx.tile);
        ButtonHelper.deleteAllButtons(event);
    }

    private record FinishMovementContext(
            Tile tile, boolean unitsWereMoved, boolean hasGfsInRange, List<Player> playersWithPds2) {}

    private FinishMovementContext executeCoreFinishMovement(
            ButtonInteractionEvent event, Game game, Player player, Tile tile) {
        List<Player> playersWithPds2 = ButtonHelper.getPlayersWithPds2Cover(player, game, tile.getPosition());

        ArcanumBreakthroughHandler.movePowerWordWishUnitsToActiveSystem(game, player, tile);
        XytherisLeadersHandler.moveMyrixAgentShipToActiveSystem(game, player, tile);
        boolean unitsWereMoved = moveUnitsIntoActiveSystem(event, game, tile);
        Tile updatedTile = game.getTileByPosition(tile.getPosition());

        boolean hasGfsInRange = game.playerHasLeaderUnlockedOrAlliance(player, "sardakkcommander")
                || updatedTile.getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player) > 0
                || updatedTile.getSpaceUnitHolder().getUnitCount(UnitType.Mech, player) > 0
                || ValhavnUnitHandler.hasBilrostPds(player)
                || NatauDeployButton.canDeploy(game, player, updatedTile.getPosition())
                || (player.hasUnit("crimson_mech")
                        && tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_BREACH_ACTIVE));

        if (unitsWereMoved) {
            ButtonHelperTacticalAction.resolveAfterMovementEffects(event, game, player, updatedTile, true);
            game.setStoredValue(
                    "currentActionSummary" + player.getFaction(),
                    game.getStoredValue("currentActionSummary" + player.getFaction()) + " "
                            + Texts.getBean().render(Msg.of("tactical.travel.moved"), Lang.of(game), game));
        } else if (!hasGfsInRange) {
            game.setStoredValue(
                    "currentActionSummary" + player.getFaction(),
                    game.getStoredValue("currentActionSummary" + player.getFaction()) + " "
                            + Texts.getBean().render(Msg.of("tactical.travel.stayed"), Lang.of(game), game));
        }
        if (game.isErwansGambitMode()) {
            if (tile == player.getHomeSystemTile()
                    && game.getStoredValue("unclaimedRelicLocations").contains(player.getFaction())) {
                Die d1 = new Die(10);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.travel.defense")
                                                .with("player", player.getRepresentation())
                                                .with("result", d1.getResult()),
                                        Lang.of(game),
                                        game));
                if (d1.isSuccess()) {
                    game.setStoredValue(
                            "unclaimedRelicLocations",
                            game.getStoredValue("unclaimedRelicLocations").replace(player.getFaction(), ""));
                    RelicHelper.drawRelicAndNotify(player, event, game);
                }
            }
        }

        return new FinishMovementContext(updatedTile, unitsWereMoved, hasGfsInRange, playersWithPds2);
    }

    private String buildFinishMovementMessage(Game game, Player player, FinishMovementContext ctx) {
        return TacticalMessages.render(finishMovementMessage(movedAllUnits(ctx)), player, game);
    }

    static Msg finishMovementMessage(boolean movedAllUnits) {
        return TacticalMessages.movementFinished(movedAllUnits);
    }

    private Button concludeButton(Player player) {
        return Buttons.red(
                player.factionButtonChecker() + "doneWithTacticalAction",
                Msg.of("tactical.move.conclude.button"),
                TacticalMessages.lang(player));
    }

    private static boolean movedAllUnits(FinishMovementContext ctx) {
        return ctx.unitsWereMoved || ctx.hasGfsInRange;
    }

    private record FinishMovementButtons(List<Button> buttons, boolean offersLanding) {}

    private FinishMovementButtons buildFinishMovementButtons(
            ButtonInteractionEvent event, Game game, Player player, FinishMovementContext ctx) {
        if (!ctx.unitsWereMoved
                && !ctx.hasGfsInRange
                && !ButtonHelper.getTilesOfUnitsWithBombard(player, game).contains(ctx.tile)) {
            return new FinishMovementButtons(getBuildButtons(event, game, player, ctx.tile), false);
        }
        List<Button> landingButtons = getLandingTroopsButtons(game, player, ctx.tile, movedAllUnits(ctx));

        int buttonsWithoutAnyLanding = 1;
        if (!game.getStoredValue("possiblyUsedRift").isEmpty()) buttonsWithoutAnyLanding = 2;
        if (landingButtons.size() == buttonsWithoutAnyLanding || game.isL1Hero()) {
            return new FinishMovementButtons(getBuildButtons(event, game, player, ctx.tile), false);
        }
        return new FinishMovementButtons(landingButtons, true);
    }

    public List<Button> getLandingTroopsButtons(Game game, Player player, Tile tile) {
        return getLandingTroopsButtons(game, player, tile, false);
    }

    public List<Button> getLandingTroopsButtons(Game game, Player player, Tile tile, boolean onMovedAllUnitsPrompt) {
        List<Button> buttons = getLandingUnitsButtons(game, player, tile);
        if ((game.isNaaluAgent() || player == game.getActivePlayer())
                && tile.getPosition().equalsIgnoreCase(game.getActiveSystem())) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + DoneLandingIds.of(tile.getPosition(), onMovedAllUnitsPrompt),
                    Msg.of("tactical.landing.doneLanding.button"),
                    TacticalMessages.lang(player)));
        } else {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "deleteButtons",
                    Msg.of("common.done.button"),
                    TacticalMessages.lang(player)));
        }
        return buttons;
    }

    public List<Button> getBuildButtons(ButtonInteractionEvent event, Game game, Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();

        int productionVal = Helper.getProductionValue(player, game, tile, false);
        if (productionVal > 0
                || (("18".equalsIgnoreCase(tile.getTileID()) || "112".equalsIgnoreCase(tile.getTileID()))
                        && player.hasIIHQ())
                || (player.hasUnit("tf-morphwing") && player.hasUnit("tf-lataniwarrior"))) {
            buttons.add(createBuildButton(player, tile, productionVal));
        }
        if (!game.getStoredValue("possiblyUsedRift").isEmpty()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "getRiftButtons_" + tile.getPosition(),
                    Msg.of("tactical.move.gravityRift.button"),
                    TacticalMessages.lang(player),
                    MiscEmojis.GravityRift));
        }
        if (game.isWeirdWormholesMode()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "getWeirdWormholeButtons_" + tile.getPosition(),
                    Msg.of("tactical.travel.weird.button"),
                    Lang.of(game),
                    MiscEmojis.WHalpha));
        }

        if (player.hasUnexhaustedLeader("nomadagentmercer")) {
            buttons.addAll(MercerAgent.buttons(game, player));
        }
        if (player.hasAbility("shroud_of_lith")
                && ButtonHelperFactionSpecific.getKolleccReleaseButtons(player, game)
                                .size()
                        > 1) {
            buttons.add(Buttons.blue(
                    "shroudOfLithStart", Msg.of("tactical.travel.lith.button"), Lang.of(game), FactionEmojis.kollecc));
        }
        buttons.add(concludeButton(player));
        return buttons;
    }

    public static List<Button> getTilesToMoveFrom(Player player, Game game, GenericInteractionCreateEvent event) {

        // Tile selection buttons
        List<Button> buttons = new ArrayList<>(buildMoveFromTileSelectionButtons(player, game, event));

        // Ability contributions
        MoveContext pubCtx = new MoveContext(player, game, event);
        for (MoveAbilityButton ability : MoveAbilityButtons.ABILITIES) {
            if (ability.enabled(pubCtx)) buttons.addAll(ability.build(pubCtx));
        }
        // Finish movement controls
        SupportedLanguage lang = TacticalMessages.lang(player);
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "concludeMove_" + game.getActiveSystem(),
                Msg.of("tactical.move.doneMoving.button"),
                lang));
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + DifferentDestinationIds.FROM_ACTIVATED_SYSTEM,
                Msg.of("tactical.move.differentSystem.button"),
                lang));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "resetTacticalMovement",
                Msg.of("tactical.move.resetAll.button"),
                lang));

        // Open desktop web UI at the active system (BETA)
        if (!game.isFowMode()) {
            String baseUrl = "https://asyncti4.com/game/" + game.getName();
            String url = baseUrl + "/newui";
            String target = game.getActiveSystem();
            if (target != null && !target.isEmpty()) {
                url += "?targetPositionId=" + target;
            }
            buttons.add(Button.link(url, TacticalMessages.render(Msg.of("tactical.move.openMap.button"), lang, game)));
        }

        return buttons;
    }

    private static List<Button> buildMoveFromTileSelectionButtons(
            Player player, Game game, GenericInteractionCreateEvent event) {
        List<Button> out = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            Tile tile = tileEntry.getValue();
            boolean movedFrom = TacticalActionDisplacementService.hasDisplacementFromPosition(game, tile.getPosition());
            boolean hasUnits = hasUnitsOrAlliedUnitsWithoutCC(player, game, event, tile);
            if (PirateHordeBrActionCardHandler.isActive(game, player)
                    && !movedFrom
                    && !PirateHordeBrActionCardHandler.hasNeutralShips(game, tile)) {
                continue;
            }
            boolean canSelect = (movedFrom || hasUnits)
                    && (!CommandCounterHelper.hasCC(event, player.getColor(), tile)
                            || ButtonHelper.canMoveOutOfLockedSystems(player, game, tile)
                            || MonumentsDSButtonHandler.canMoveOutOfFreeholdSystem(game, player, tile)
                            || tile.getPosition().equalsIgnoreCase(game.getActiveSystem()));
            if (canSelect) {
                out.add(Buttons.green(
                        player.factionButtonChecker() + "tacticalMoveFrom_" + tileEntry.getKey(),
                        tile.getRepresentationForButtons(game, player),
                        tile.getTileEmoji(player)));
            } else if (hasUnits && WftvMonumentsHandler.canTransportFromAnachronSallyport(game, player, tile)) {
                out.add(WftvMonumentsHandler.getAnachronSallyportMoveFromButton(game, player, tile));
            }
        }
        return out;
    }

    public List<Button> getLandingUnitsButtons(Game game, Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        List<Button> unlandUnitButtons = new ArrayList<>();

        UnitHolder space = tile.getSpaceUnitHolder();
        Player unitController = SarcosaHeroHandler.isControllingNeutralUnits(game, player)
                ? game.getPlayerFromColorOrFaction("neutral")
                : player;
        if (unitController == null) {
            return buttons;
        }
        List<UnitType> committable = getCommittableGroundUnitTypes(game, unitController, tile, space);

        String landPrefix = player.factionButtonChecker() + "landUnits_" + tile.getPosition() + "_";
        String unlandPrefix = player.factionButtonChecker() + "spaceUnits_" + tile.getPosition() + "_";
        for (Planet planet : tile.getPlanetUnitHolders()) {
            if (shouldSkipLandingOnPlanet(planet)) continue;

            LandingContext ctx =
                    LandingContext.of(game, unitController, tile, space, planet, landPrefix, unlandPrefix, committable);

            addLandingAndUnlandingButtonsForPlanet(ctx, buttons, unlandUnitButtons);
            for (PlanetAbilityButton ability : PlanetAbilityButtons.ABILITIES) {
                if (ability.enabled(ctx)) buttons.addAll(ability.build(ctx));
            }

            buttons.addAll(unlandUnitButtons);
            unlandUnitButtons.clear();
        }

        if (unitController == player) {
            PostMovementButtonContext ctx = new PostMovementButtonContext(game, player, tile);
            for (PostMovementAbilityButton ability : PostMovementAbilityButtons.ABILITIES) {
                if (ability.enabled(ctx)) buttons.addAll(ability.build(ctx));
            }
            ArdentiaUnitHandler.addIronClawDeployButton(buttons, game, player, tile);
            if (game.isMonumentsMode()) {
                if (MonumentsService.isMonumentOnBoard(game, player, "celdauri_monument")) {
                    buttons.addAll(MonumentsDSButtonHandler.getCeldauriMonumentCommitButtons(game, player, tile));
                }
            }
        }

        return buttons;
    }

    private void refreshTileUI(ButtonInteractionEvent event, Game game, Player player, Tile tile, String moveOrRemove) {
        TacticalActionOutputService.refreshButtonsAndMessageForTile(event, game, player, tile, moveOrRemove);
    }

    public boolean shouldSkipPlacingAbilities(Game game, Player player) {
        return game.isNaaluAgent()
                || game.isWarfareAction()
                || game.isL1Hero()
                || ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player)
                || (!game.getStoredValue("hiredGunsInPlay").isEmpty() && player != game.getActivePlayer());
    }

    private Button createBuildButton(Player player, Tile tile, int productionVal) {
        String id = player.factionButtonChecker() + "tacticalActionBuild_" + tile.getPosition();
        return Buttons.green(id, TacticalMessages.buildButton(productionVal), TacticalMessages.lang(player));
    }

    private boolean hasUnitsOrAlliedUnitsWithoutCC(
            Player player, Game game, GenericInteractionCreateEvent event, Tile tile) {
        boolean hasUnits = FoWHelper.playerHasUnitsInSystem(player, tile);
        for (Player p2 : game.getRealPlayers()) {
            if (player.getAllianceMembers().contains(p2.getFaction()) && !game.isFowMode()) {
                if (FoWHelper.playerHasUnitsInSystem(p2, tile)
                        && (!CommandCounterHelper.hasCC(event, p2.getColor(), tile))) {
                    hasUnits = true;
                }
            }
        }
        return hasUnits;
    }

    private List<UnitType> getCommittableGroundUnitTypes(Game game, Player player, Tile tile, UnitHolder space) {
        List<UnitType> committable = new ArrayList<>(List.of(UnitType.Mech, UnitType.Infantry));
        boolean naaluFS = (player.hasUnit("naalu_flagship") || player.hasUnit("sigma_naalu_flagship_2"))
                && space.getUnitCount(UnitType.Flagship, player) > 0;
        boolean belkoFF = player.hasUnit("belkosea_fighter")
                || player.hasUnit("belkosea_fighter2")
                || player.hasUnit("tf-morphwing");
        boolean hierarch = player.hasUnit("tk-hierarch") && space.getUnitCount(UnitType.Cruiser, player) > 0;
        if (naaluFS || belkoFF || hierarch) committable.add(UnitType.Fighter);
        if (ScrapyardAbilitiesHandler.isRigActive(player, "cruiser_customrig")) committable.add(UnitType.Cruiser);
        if (player.hasUnlockedBreakthrough("xytherisbt") && player.hasUpgradedUnit("pds2")) {
            committable.add(UnitType.Pds);
        }
        committable.addAll(AtokeraHeroButton.getCommittableShipTypes(game, player, tile, space));
        return committable;
    }

    private boolean shouldSkipLandingOnPlanet(Planet planet) {
        return planet.getTokenList().stream().anyMatch(token -> token.contains(Constants.DMZ_LARGE));
    }

    private void addLandingAndUnlandingButtonsForPlanet(
            LandingContext ctx, List<Button> buttons, List<Button> unlandUnitButtons) {
        for (UnitType unitType : ctx.committable) {
            for (UnitState state : UnitState.values()) {
                for (int count = 1; count <= 2; count++) {
                    // Owner (main player)
                    maybeAddLandButton(ctx, ctx.mainPlayer, unitType, state, count, buttons);
                    maybeAddUnlandButton(ctx, ctx.mainPlayer, unitType, state, count, unlandUnitButtons);

                    // Allies
                    for (Player ally : ctx.alliedPlayers) {
                        maybeAddLandButton(ctx, ally, unitType, state, count, buttons);
                        maybeAddUnlandButton(ctx, ally, unitType, state, count, unlandUnitButtons);
                    }
                }
            }
        }
    }

    private void maybeAddLandButton(
            LandingContext ctx, Player unitOwner, UnitType unitType, UnitState state, int count, List<Button> buttons) {
        if (!ctx.hasSpaceUnits(unitOwner, unitType, state, count)) return;
        String id = ctx.buildLandButtonId(count, unitType, unitOwner);
        Msg label = ctx.buildLandLabel(count, unitOwner, state, unitType);
        buttons.add(Buttons.red(id, label, TacticalMessages.lang(ctx.mainPlayer), unitType.getUnitTypeEmoji()));
    }

    private void maybeAddUnlandButton(
            LandingContext ctx, Player unitOwner, UnitType unitType, UnitState state, int count, List<Button> unland) {
        if (!ctx.hasPlanetUnits(unitOwner, unitType, state, count)) return;
        String id = ctx.buildUnlandButtonId(count, unitType, unitOwner);
        Msg label = ctx.buildUnlandLabel(count, unitOwner, state, unitType);
        unland.add(Buttons.gray(id, label, TacticalMessages.lang(ctx.mainPlayer), unitType.getUnitTypeEmoji()));
    }
}
