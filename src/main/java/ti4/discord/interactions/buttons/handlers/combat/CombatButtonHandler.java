package ti4.discord.interactions.buttons.handlers.combat;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.MirrorShieldingLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardUnitHandler;
import ti4.discord.interactions.buttons.handlers.planet.TheodisiLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.CombatTempModHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.TemporaryCombatModifierModel;
import ti4.service.combat.CombatDiceLuckService;
import ti4.service.combat.CombatHitButtons;
import ti4.service.combat.SpaceCannonOffenceWindow;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.spring.context.SpringContext;

@UtilityClass
public class CombatButtonHandler {

    @ButtonHandler(value = CombatDiceLuckService.BUTTON_PREFIX, save = false)
    public static void showDiceLuck(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        MessageHelper.sendMessageToEventChannel(event, CombatDiceLuckService.summarize(game, player, buttonID));
    }

    @ButtonHandler("automateGroundCombat_")
    public static void automateGroundCombat(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String faction1 = buttonID.split("_")[1];
        String faction2 = buttonID.split("_")[2];
        Player p1 = game.getPlayerFromColorOrFaction(faction1);
        Player p2 = game.getPlayerFromColorOrFaction(faction2);
        String planet = buttonID.split("_")[3];
        String confirmed = buttonID.split("_")[4];
        if (player != p1 && player != p2) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.automate.onlyParticipants").build(player));
            return;
        }
        Player opponent;
        if (player == p2) {
            opponent = p1;
        } else {
            opponent = p2;
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        if (opponent == null || opponent.isDummy() || "confirmed".equalsIgnoreCase(confirmed)) {
            ButtonHelperModifyUnits.automateGroundCombat(p1, p2, planet, game, event);
        } else if (p1 != null && p2 != null) {
            Button automate = Buttons.green(
                    opponent.factionButtonChecker() + "automateGroundCombat_" + p1.getFaction() + "_" + p2.getFaction()
                            + "_" + planet + "_confirmed",
                    Msg.of("combat.automate.confirm.button"),
                    Lang.of(opponent));
            MessageHelper.sendMessageToChannelWithButton(
                    event.getMessageChannel(),
                    Msg.of("combat.automate.opponentVoted")
                            .withPlayer(opponent, PlayerForm.REPRESENTATION)
                            .build(opponent),
                    automate);
        }
    }

    @ButtonHandler("declinePDS_")
    public static void declinePDS(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTile(buttonID.split("_")[1]);
        if (tile != null) SpaceCannonOffenceWindow.resolve(game, player, tile.getPosition());
        if (game.isFowMode()) {
            String targetFaction = buttonID.split("_")[2];
            Player target = game.getPlayerFromColorOrFaction(targetFaction);
            if (target != null && target.getPrivateChannel() != null) {
                Msg notice = declinedSpaceCannon(
                                tile == null
                                        ? Msg.of("combat.spaceCannon.declinedToTarget")
                                        : Msg.of("combat.spaceCannon.declinedAtToTarget"),
                                player,
                                tile)
                        .with("target", Arg.player(target, PlayerForm.UNFOGGED));
                MessageHelper.sendMessageToChannel(target.getPrivateChannel(), notice.build(target));
            }
        }
        Msg declined = declinedSpaceCannon(
                tile == null ? Msg.of("combat.spaceCannon.declined") : Msg.of("combat.spaceCannon.declinedAt"),
                player,
                tile);
        MessageHelper.sendMessageToChannel(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(), declined.build(player));
    }

    private static Msg declinedSpaceCannon(Msg key, Player player, Tile tile) {
        Msg msg = key.withPlayer(player, PlayerForm.REPRESENTATION_NO_PING);
        return tile == null ? msg : msg.with("system", Arg.raw(tile.getRepresentation(Lang.of(player))));
    }

    @ButtonHandler("applytempcombatmod__" + Constants.AC + "__")
    static void applyTemporaryCombatMod(ButtonInteractionEvent event, Player player, String buttonID) {
        String acAlias = buttonID.substring(buttonID.lastIndexOf("__") + 2);
        TemporaryCombatModifierModel combatModAC =
                CombatTempModHelper.getPossibleTempModifier(Constants.AC, acAlias, player.getNumberOfTurns());
        if (combatModAC != null) {
            player.addNewTempCombatMod(combatModAC);
            Msg confirmation = "classified_weapons".equals(acAlias)
                    ? Msg.of("combat.tempMod.classifiedWeapons")
                    : Msg.of("common.combatModifierAppliedNextTime");
            MessageHelper.sendMessageToChannel(event.getChannel(), confirmation.build(player));
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("applytempcombatmod__tech__")
    public static void applyTempCombatModTech(ButtonInteractionEvent event, Player player) {
        String acAlias = "sc";
        TemporaryCombatModifierModel combatModAC =
                CombatTempModHelper.getPossibleTempModifier("tech", acAlias, player.getNumberOfTurns());
        if (combatModAC != null) {
            player.addNewTempCombatMod(combatModAC);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("combat.tempMod.supercharge")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                            .build(player));
        }
        player.exhaustTech("sc");
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("pay1tgToAnnounceARetreat")
    public static void pay1tgToAnnounceARetreat(ButtonInteractionEvent event, Player player) {
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("combat.retreat.paidToAnnounce")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("tradeGoods", Arg.raw(player.gainTG(-1)))
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("announceReadyForDice_")
    public static void announceReadyForDice(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        String p1Color = buttonID.split("_")[1];
        Player p1 = game.getPlayerFromColorOrFaction(p1Color);
        if (p1 == null) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), unknownPlayer(p1Color, player, game));
            return;
        }
        String p2Color = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(p2Color);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), unknownPlayer(p2Color, player, game));
            return;
        }
        if (player != p1 && player != p2) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.readyForDice.notYourButton")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(player));
            return;
        }
        Player waiting = player == p1 || player.getAllianceMembers().contains(p1.getFaction()) ? p2 : p1;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("combat.readyForDice.opponentReady")
                        .withPlayer(waiting, PlayerForm.REPRESENTATION)
                        .build(waiting));
    }

    private static String unknownPlayer(String color, Player player, Game game) {
        return Msg.of("combat.readyForDice.unknownPlayer")
                .with("color", Arg.raw(color))
                .build(player);
    }

    @ButtonHandler("announceARetreat")
    public static void announceARetreat(ButtonInteractionEvent event, Player player, Game game) {
        String nokarNote = game.playerHasLeaderUnlockedOrAlliance(player, "nokarcommander")
                ? Msg.of("combat.retreat.nokar").build(game)
                : "";
        String msg = Msg.of("combat.retreat.announced")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(player)
                + nokarNote;
        Player activePlayer = game.getActivePlayer();
        if (activePlayer != null
                && activePlayer != player
                && activePlayer.hasAbility("cargo_raiders")
                && game.getStoredValue(
                                "combatRoundTracker" + activePlayer.getFaction() + game.getActiveSystem() + "space")
                        .isEmpty()) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(
                    Buttons.green("pay1tgToAnnounceARetreat", Msg.of("common.pay1TradeGood.button"), Lang.of(game)));
            buttons.add(Buttons.red("deleteButtons", Msg.of("combat.retreat.exempt.button"), Lang.of(game)));
            String raiders = "\n"
                    + Msg.of("combat.retreat.raiders")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(game);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg + raiders, buttons);
        } else {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        }
        Msg mirrored = Msg.of("combat.mirror.retreatAnnounced").withPlayer(player, PlayerForm.REPRESENTATION_NO_PING);
        FOWCombatThreadMirroring.mirrorMessage(event, game, recipient -> mirrored.build(recipient) + nokarNote);
        SpringContext.getBean(CombatReplayService.class)
                .mirrorRetreatDeclared(game, player, event.getChannel().getName());

        if (Helper.getCCCount(game, player.getColor()) > 15) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.retreat.atCommandTokenLimit")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(player));
        }
        if (ButtonHelperModifyUnits.getRetreatSystemButtons(player, game, game.getActiveSystem(), false, false)
                .isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("combat.retreat.noValidSystemsAfterAnnouncing").build(player));
        }
    }

    @ButtonHandler("autoAssignAFBHits_")
    public static void autoAssignAFBHits(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        ButtonHelperModifyUnits.autoAssignAntiFighterBarrageHits(
                player, game, buttonID.split("_")[1], Integer.parseInt(buttonID.split("_")[2]), event);
    }

    @ButtonHandler("cancelAFBHits_")
    public static void cancelAFBHits(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        boolean interlocking = buttonID.endsWith("_interlocking");
        if (interlocking && !VanguardAbilitiesHandler.useInterlockingShields(game, player, tile)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        int h = Integer.parseInt(buttonID.split("_")[2]) - 1;
        String msg = cancellationMessage(game, player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        if (h <= 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        String factionChecker = player.factionButtonChecker();
        buttons.add(CombatHitButtons.autoAssign(
                factionChecker + "autoAssignAFBHits_" + tile.getPosition() + "_" + h, h, lang));
        buttons.add(CombatHitButtons.manualAssign("getDamageButtons_" + tile.getPosition() + "_afb", h, lang));
        buttons.add(CombatHitButtons.cancelHit("cancelAFBHits_" + tile.getPosition() + "_" + h, lang));
        TheodisiLegendaryButtonHandler.addVoskaCancelButton(
                buttons, game, player, "cancelAFBHits_" + tile.getPosition() + "_" + h);
        VanguardAbilitiesHandler.addInterlockingShieldsButton(buttons, game, player, tile, "cancelAFBHits", h);
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(buttons, game, player, tile, "afb", h);
        String msg2 = Msg.of("combat.hits.mayAutomaticallyAssignAfbCount")
                .with("count", Arg.count(h))
                .build(player);
        event.getMessage()
                .editMessage(msg2)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("cancelPdsOffenseHits_")
    public static void cancelPDSOffenseHits(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        boolean interlocking = buttonID.endsWith("_interlocking");
        if (interlocking && !VanguardAbilitiesHandler.useInterlockingShields(game, player, tile)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        int h = Integer.parseInt(buttonID.split("_")[2]) - 1;
        String msg = cancellationMessage(game, player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        if (h <= 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        String factionChecker = player.factionButtonChecker();
        buttons.add(CombatHitButtons.autoAssign(
                factionChecker + "autoAssignSpaceCannonOffenceHits_" + tile.getPosition() + "_" + h, h, lang));
        buttons.add(CombatHitButtons.manualAssign("getDamageButtons_" + tile.getPosition() + "_pds", h, lang));
        buttons.add(CombatHitButtons.cancelHit("cancelPdsOffenseHits_" + tile.getPosition() + "_" + h, lang));
        TheodisiLegendaryButtonHandler.addVoskaCancelButton(
                buttons, game, player, "cancelPdsOffenseHits_" + tile.getPosition() + "_" + h);
        VanguardAbilitiesHandler.addInterlockingShieldsButton(buttons, game, player, tile, "cancelPdsOffenseHits", h);
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(buttons, game, player, tile, "pds", h);
        String msg2 = mayAutomaticallyAssign(player, h, game) + " "
                + ButtonHelperModifyUnits.autoAssignSpaceCombatHits(player, game, tile, h, event, true, true);
        event.getMessage()
                .editMessage(msg2)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(CancelSpaceCannonDefenceHitsButtonId.PREFIX)
    public static void cancelSpaceCannonDefenceHits(
            ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        CancelSpaceCannonDefenceHitsButtonId cancelId = CancelSpaceCannonDefenceHitsButtonId.parse(buttonID);
        Tile tile = game.getTileByPosition(cancelId.tilePosition());
        int h = cancelId.hits() - 1;
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), cancellationMessage(game, player));
        if (h <= 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = SpaceCannonDefenceHitButtons.afterACancel(player, tile, cancelId.planet(), h);
        String msg2 = mayAutomaticallyAssign(player, h, game);
        event.getMessage()
                .editMessage(msg2)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("cancelGroundHits_")
    public static void cancelGroundHits(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        CancelGroundHitsButtonId cancelId = CancelGroundHitsButtonId.parse(buttonID);
        Tile tile = game.getTileByPosition(cancelId.tilePosition());
        if (cancelId.interlocking() && !VanguardAbilitiesHandler.useInterlockingShields(game, player, tile)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        int originalHits = cancelId.hits();
        int h = originalHits - 1;
        String planet = cancelId.planet();

        if (originalHits > 0) {
            MirrorShieldingLLButtonHandler.recordCancelledHits(game, player, tile, 1);
        }

        String msg = cancellationMessage(game, player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        if (h <= 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        String factionChecker = player.factionButtonChecker();
        buttons.add(
                CombatHitButtons.autoAssign(factionChecker + AutoAssignGroundHitsButtonIds.format(planet, h), h, lang));
        buttons.add(CombatHitButtons.manualAssign("getDamageButtons_" + tile.getPosition() + "_groundcombat", h, lang));
        buttons.add(CombatHitButtons.cancelHit(CancelGroundHitsButtonId.of(tile.getPosition(), h, planet), lang));
        TheodisiLegendaryButtonHandler.addVoskaCancelButton(
                buttons, game, player, CancelGroundHitsButtonId.of(tile.getPosition(), h, planet));
        VanguardAbilitiesHandler.addInterlockingShieldsButton(buttons, game, player, tile, "cancelGroundHits", h);
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(
                buttons, game, player, tile, "ground", h);
        String msg2 = Msg.of("combat.hits.mayAutoassign")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("count", Arg.count(h))
                .build(player);
        event.getMessage()
                .editMessage(msg2)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("cancelSpaceHits_")
    public static void cancelSpaceHits(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        boolean interlocking = buttonID.endsWith("_interlocking");
        if (interlocking && !VanguardAbilitiesHandler.useInterlockingShields(game, player, tile)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        int originalHits = Integer.parseInt(buttonID.split("_")[2]);
        int h = originalHits - 1;

        if (originalHits > 0) {
            MirrorShieldingLLButtonHandler.recordCancelledHits(game, player, tile, 1);
        }
        String msg = cancellationMessage(game, player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        if (h <= 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        String factionChecker = player.factionButtonChecker();
        buttons.add(CombatHitButtons.autoAssign(
                factionChecker + "autoAssignSpaceHits_" + tile.getPosition() + "_" + h, h, lang));
        buttons.add(CombatHitButtons.manualAssign("getDamageButtons_" + tile.getPosition() + "_spacecombat", h, lang));
        buttons.add(CombatHitButtons.cancelHit("cancelSpaceHits_" + tile.getPosition() + "_" + h, lang));
        TheodisiLegendaryButtonHandler.addVoskaCancelButton(
                buttons, game, player, "cancelSpaceHits_" + tile.getPosition() + "_" + h);
        VanguardAbilitiesHandler.addInterlockingShieldsButton(buttons, game, player, tile, "cancelSpaceHits", h);
        TwilightsFallMonumentsButtonHandler.addYellowTfMonumentCancelHitButton(buttons, game, player, tile, "space", h);
        VanguardUnitHandler.addSpaceCombatHitButtons(buttons, game, player, tile, h);
        String msg2 = mayAutomaticallyAssign(player, h, game) + " "
                + ButtonHelperModifyUnits.autoAssignSpaceCombatHits(player, game, tile, h, event, true);
        event.getMessage()
                .editMessage(msg2)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("autoAssignSpaceCannonOffenceHits_")
    public static void autoAssignSpaceCannonOffenceHits(
            ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                ButtonHelperModifyUnits.autoAssignSpaceCombatHits(
                        player,
                        game,
                        game.getTileByPosition(buttonID.split("_")[1]),
                        Integer.parseInt(buttonID.split("_")[2]),
                        event,
                        false,
                        true));
    }

    @ButtonHandler("autoAssignSpaceHits_")
    public static void autoAssignSpaceHits(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        if (tile == null) {
            return;
        }
        if (PonthousAbilityHandler.requiresManualLastStandAssignment(
                game, player, tile, tile.getSpaceUnitHolder(), event)) {
            MessageHelper.sendMessageToChannelWithButton(
                    event.getMessageChannel(),
                    Msg.of("combat.retreat.lastStand")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game),
                    Buttons.red(
                            player.factionButtonChecker() + "getDamageButtons_" + tile.getPosition() + "_spacecombat",
                            Msg.of("common.assignHits.button"),
                            Lang.of(game)));
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                ButtonHelperModifyUnits.autoAssignSpaceCombatHits(
                        player, game, tile, Integer.parseInt(buttonID.split("_")[2]), event, false));
    }

    @ButtonHandler(AutoAssignGroundHitsButtonIds.PREFIX)
    public static void autoAssignGroundHits(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        AutoAssignGroundHitsButtonIds.Parsed hits = AutoAssignGroundHitsButtonIds.parse(buttonID);
        if (hits.hits() <= 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Tile tile = game.getTileFromPlanet(hits.planetName());
        if (PonthousAbilityHandler.requiresManualLastStandAssignment(
                game, player, tile, tile == null ? null : tile.getUnitHolderFromPlanet(hits.planetName()), event)) {
            MessageHelper.sendMessageToChannelWithButton(
                    event.getMessageChannel(),
                    Msg.of("combat.retreat.lastStand")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game),
                    Buttons.red(
                            player.factionButtonChecker() + "getDamageButtons_" + tile.getPosition() + "_groundcombat",
                            Msg.of("common.assignHits.button"),
                            Lang.of(game)));
            return;
        }
        ButtonHelperModifyUnits.autoAssignGroundCombatHits(player, game, hits.planetName(), hits.hits(), event);
    }

    private static String cancellationMessage(Game game, Player player) {
        return "\n"
                + Msg.of("combat.hits.canceledOne")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player);
    }

    private static String mayAutomaticallyAssign(Player player, int hits, Game game) {
        return Msg.of("combat.hits.mayAutomaticallyAssign")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("count", Arg.count(hits))
                .build(player);
    }
}
