package ti4.helpers;

import static org.apache.commons.lang3.StringUtils.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.NotNull;
import ti4.ResourceHelper;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinIntrigues;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.ExploreModel;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.PromissoryNoteModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.StrategyCardModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.model.enums.CombatMod.CombatModType;
import ti4.service.VeiledHeartService;
import ti4.service.abilities.MahactTokenService;
import ti4.service.actioncard.LieInWaitService;
import ti4.service.button.ReactionService;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.explore.ExploreService;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.game.MonumentsService;
import ti4.service.game.StartPhaseService;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.HeroUnlockCheckService;
import ti4.service.leader.RefreshLeaderService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.objectives.CustomObjective;
import ti4.service.planet.AddPlanetService;
import ti4.service.tech.ListTechService;
import ti4.service.tech.PlayerTechService;
import ti4.service.transaction.SendDebtService;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.RemoveUnitService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

public final class ButtonHelperFactionSpecific {
    private static final String DEATH_BINDING = "dspnphar";
    private static final String DEATH_BINDING_INFANTRY = "deathBindingInfantry_";
    private static final String KALTRIM_AMBASSADORS_AGENDA = "kaltrimAmbassadorsAgenda_";
    private static final String KALTRIM_AMBASSADORS_PLANET = "kaltrimAmbassadorsPlanet_";
    private static final String THWART_SESSION = "thwartSession_";
    private static final String THWART_REMAINING = "thwartRemaining_";
    private static final String THWART_TARGETS = "thwartTargets_";
    private static final String DECEIVE_TARGET = "deceiveTarget_";
    private static final String DECEIVE_DECLINE = "deceiveDecline";
    private static final String DECEIVE_PENDING = "deceivePending_";
    private static final String REFLECT_TARGET = "reflectTarget_";
    private static final String REFLECT_GIVE = "reflectGive_";
    private static final String REFLECT_DECLINE = "reflectDecline";
    private static final String REFLECT_PENDING = "reflectPending_";
    private static final String REFLECT_DRAWING = "reflectDrawing_";
    private static final String PAY_RADIANCE_BR = "payRadianceBr_";
    private static final String DECLINE_RADIANCE_BR = "declineRadianceBr_";
    private static final String FINISH_RADIANCE_BR_PAYMENT = "finishRadianceBrPayment_";

    public static List<Button> getc4RedTechButtons(Player player) {
        // ACTION: Exhaust this card to place 1 PDS on a planet you control.
        // ACTION: Exhaust this card to repair all of your damaged units.
        // ACTION: Exhaust this card and discard an action card to draw 1 action card.
        String prefix = player.factionButtonChecker() + "c4redtech_";
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(prefix + "pds", Msg.of("common.faction.pds.button"), Lang.of(player), UnitEmojis.pds));
        buttons.add(Buttons.red(
                prefix + "actionCard",
                Msg.of("common.faction.redraw.button"),
                Lang.of(player),
                CardEmojis.getACEmoji(player)));
        buttons.add(Buttons.red(prefix + "repair", Msg.of("common.faction.repair.button"), Lang.of(player), "💥"));
        return buttons;
    }

    @ButtonHandler("startIntrigueCard")
    public static void startIntrigueCard(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasAbility("intrigue")) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = AgendaRiderHelper.getPlayerOutcomeButtons(game, null, "intrigueCardOn", null);
        if (player.getStrategicCC() < 1 && !player.hasRelicReady("emelpar")) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    player.getRepresentation()
                            + ", you do not have enough strategic command tokens to pay for this ability.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                player.getRepresentation()
                        + ", the bot doesnt know who was the active player when you chose to resolve the intrigue ability. Please tell it with these buttons.",
                buttons);
    }

    @ButtonHandler("viewAvailableIntrigues")
    public static void viewAvailableIntrigues(Game game, ButtonInteractionEvent event) {
        if (game.getRealPlayers().stream().noneMatch(p -> p.hasAbility("intrigue"))) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        StringBuilder message = new StringBuilder("__Available Intrigues__");
        XinIntrigues.ALL.forEach(intrigue -> appendIntrigue(message, game, intrigue));
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message.toString());
    }

    private static void appendIntrigue(StringBuilder message, Game game, XinIntrigues.Intrigue intrigue) {
        if (!game.getStoredValue("intrigue" + intrigue.name()).isEmpty()) {
            return;
        }
        message.append("\n- __")
                .append(intrigue.name())
                .append("__ — Cost: ")
                .append(intrigue.cost())
                .append(". Effect: ")
                .append(intrigue.effect());
    }

    @ButtonHandler("intrigueCardOn")
    public static void intrigueCardOn(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (!player.hasAbility("intrigue")) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String activePlayerFaction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(activePlayerFaction);
        if (p2 == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (p2 != player) {
            List<Button> buttons2 = new ArrayList<>();
            if (game.isFowMode()) {
                // "Has units on it" is hidden state and cannot narrow the fog list; non-home is a public map
                // fact and still can. A planet with nobody to coexist with comes to nothing at resolution.
                buttons2 = PlanetTargetService.targetButtons(
                        game,
                        player,
                        PlanetTargetSpec.of(player.factionButtonChecker() + "exchangeProgramPart3")
                                .where(p -> !p.isHomePlanet(game)),
                        buttons2);
            } else {
                for (String planet : p2.getPlanets()) {
                    if (game.getUnitHolderFromPlanet(planet) != null
                            && !game.getUnitHolderFromPlanet(planet).isHomePlanet(game)
                            && FoWHelper.playerHasUnitsOnPlanet(p2, game.getUnitHolderFromPlanet(planet))) {
                        buttons2.add(Buttons.gray(
                                player.factionButtonChecker() + "exchangeProgramPart3_" + planet,
                                Helper.getPlanetRepresentation(planet, game)));
                    }
                }
            }
            String msg = player.getRepresentation() + " please choose the planet of theirs that you will coexist on.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons2);
            List<Button> buttons3 = ButtonHelper.getGainCCButtons(player);
            String message2 = player.getRepresentation() + ", your current command tokens are "
                    + player.getCCRepresentation() + ". Use buttons to gain command tokens.";
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message2, buttons3);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                player.getRepresentation() + ", please choose the intrigue card you wish to pay for.",
                getIntrigueCardButtons(player, activePlayerFaction, game));
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getIntrigueCardButtons(Player player, String faction, Game game) {
        List<Button> buttons = new ArrayList<>();
        if (player.getSteelbalanceCounter() > 1
                && game.getStoredValue("intrigueLevy").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Levy",
                    Msg.of("common.faction.levy.button"),
                    Lang.of(game)));
        }
        if (player.getSteelbalanceCounter() > 2
                && game.getStoredValue("intrigueIntervention").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Intervention",
                    Msg.of("common.faction.intervention.button"),
                    Lang.of(game)));
        }
        if (player.getSteelbalanceCounter() > 3
                && game.getStoredValue("intrigueOmen").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Omen",
                    Msg.of("common.faction.omen.button"),
                    Lang.of(game)));
        }
        if (player.getSteelbalanceCounter() > 4
                && game.getStoredValue("intrigueRecruit").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Recruit",
                    Msg.of("common.faction.spies.button"),
                    Lang.of(game)));
        }
        if (player.getSteelbalanceCounter() > 3
                && player.getStarbalanceCounter() > 2
                && game.getStoredValue("intrigueGambit").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Gambit",
                    Msg.of("common.faction.gambit.button"),
                    Lang.of(game)));
        }
        if (player.getStarbalanceCounter() > 1
                && game.getStoredValue("intrigueCommission").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Commission",
                    Msg.of("common.faction.commission.button"),
                    Lang.of(game)));
        }
        if (player.getStarbalanceCounter() > 2
                && game.getStoredValue("intrigueLegislation").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Legislation",
                    Msg.of("common.faction.law.button"),
                    Lang.of(game)));
        }
        if (player.getStarbalanceCounter() > 3
                && game.getStoredValue("intrigueCosmos").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Cosmos",
                    Msg.of("common.faction.cosmos.button"),
                    Lang.of(game)));
        }
        if (player.getStarbalanceCounter() > 4
                && game.getStoredValue("intrigueSecure").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Secure",
                    Msg.of("common.faction.favor.button"),
                    Lang.of(game)));
        }
        if (player.getStarbalanceCounter() > 3
                && player.getSteelbalanceCounter() > 2
                && game.getStoredValue("intrigueMandate").isEmpty()) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "intrigueCardResolve_" + faction + "_Mandate",
                    Msg.of("common.faction.mandate.button"),
                    Lang.of(game)));
        }
        return buttons;
    }

    @ButtonHandler("intrigueCardResolve")
    public static void intrigueCardResolve(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (!player.hasAbility("intrigue")) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String activePlayerFaction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(activePlayerFaction);
        String card = buttonID.split("_")[2];
        game.setStoredValue("intrigue" + card, "used");
        if (player.hasRelicReady("emelpar")) {
            player.addExhaustedRelic("emelpar");
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    player.getRepresentation()
                            + ", you used Emelpar to pay for the intrigue card, so it is now exhausted and cannot be used again until refreshed.");
        } else {
            player.setStrategicCC(player.getStrategicCC() - 1);
            ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "paid for an intrigue card");
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    player.getRepresentation()
                            + ", you paid 1 strategic command token to resolve the intrigue card, so your remaining strategic command tokens are now "
                            + player.getStrategicCC() + ".");
        }

        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(), p2.getRepresentation() + " is resolving the " + card + " intrigue card.");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " your star or steel balance has been automatically spent in the appropriate amount");
        switch (card) {
            case "Levy" -> {
                List<Button> buildButtons = new ArrayList<>();
                for (Tile tile1 : game.getTileMap().values()) {
                    if (Helper.getProductionValue(p2, game, tile1, false) > 0) {
                        String pos1 = tile1.getPosition();
                        buildButtons.add(
                                Buttons.blue(p2.factionButtonChecker() + "anarchy7Build_" + pos1, "Build in " + pos1));
                    }
                }
                String buildMessage = p2.getRepresentationUnfogged()
                        + ", you may resolve PRODUCTION of 1 of your units in any system.";
                MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), buildMessage, buildButtons);
                player.setSteelbalanceCounter(player.getSteelbalanceCounter() - 2);
            }
            case "Intervention" -> {
                List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(p2, game, event, "intervention");
                MessageHelper.sendMessageToChannelWithButtons(
                        p2.getCorrectChannel(),
                        p2.getRepresentation()
                                + ", please choose which system you wish to remove your command token from.",
                        buttons);
                player.setSteelbalanceCounter(player.getSteelbalanceCounter() - 3);
            }
            case "Omen" -> {
                player.setSteelbalanceCounter(player.getSteelbalanceCounter() - 4);
                ActionCardHelper.drawActionCardsSilent(p2, 3);
            }
            case "Recruit" -> {
                player.setSteelbalanceCounter(player.getSteelbalanceCounter() - 5);
                MessageHelper.sendMessageToChannel(
                        p2.getCorrectChannel(),
                        p2.getRepresentation()
                                + " the Recruit Spies card is not yet automated. Use move units to move 3 ground forces to adjacent systems, and just ignore the combat threads that result.");
            }
            case "Gambit" -> {
                player.setSteelbalanceCounter(player.getSteelbalanceCounter() - 4);
                player.setStarbalanceCounter(player.getStarbalanceCounter() - 3);
                Button warfarePrimary =
                        Buttons.blue("primaryOfTeWarfare", Msg.of("common.faction.warfare.button"), Lang.of(game));
                MessageHelper.sendMessageToChannelWithButton(
                        p2.getCorrectChannel(),
                        p2.getRepresentation() + ", please use button to do a warfare tactical action.",
                        warfarePrimary);
            }
            case "Commission" -> {
                player.setStarbalanceCounter(player.getStarbalanceCounter() - 2);
                ButtonHelperStats.replenishComms(event, game, p2, false);

                String msg = p2.getRepresentation() + " gained " + 2 + MiscEmojis.getTGorNomadCoinEmoji(game) + " "
                        + p2.gainTG(2) + " and replenished commodities.";
                ButtonHelperAgents.resolveArtunoCheck(p2, 2);
                ButtonHelperAbilities.pillageCheck(p2, game);
                MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);
            }
            case "Legislation" -> {
                player.setStarbalanceCounter(player.getStarbalanceCounter() - 3);
                AgendaHelper.sendTopAgendaToCardsInfoSkipCovert(game, p2, 3);
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.buttonHelperFactionSpecific.sentInfoTop3Cards")
                                                .with("p2", String.valueOf(p2.getFactionEmojiOrColor())),
                                        Lang.of(game),
                                        game));
            }
            case "Cosmos" -> {
                player.setStarbalanceCounter(player.getStarbalanceCounter() - 4);
                MessageHelper.sendMessageToChannelWithButtons(
                        p2.getCorrectChannel(),
                        p2.getRepresentationUnfogged() + ", you may use the button to get your technology.",
                        List.of(Buttons.GET_A_TECH));
            }
            case "Secure" -> {
                player.setStarbalanceCounter(player.getStarbalanceCounter() - 5);
                MessageHelper.sendMessageToChannel(
                        p2.getCorrectChannel(),
                        p2.getRepresentation()
                                + " the Secure Favor card is not yet automated. Tell 3 of your neighbors to use transaction buttons to send you two promissory notes..");
            }
            case "Mandate" -> {
                player.setSteelbalanceCounter(player.getSteelbalanceCounter() - 3);
                player.setStarbalanceCounter(player.getStarbalanceCounter() - 4);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green("drawRelic", "Relic"));
                buttons.add(Buttons.blue("non_sc_draw_so", Msg.of("common.faction.secret.button"), Lang.of(game)));
                buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        p2.getCorrectChannel(),
                        p2.getRepresentationUnfogged()
                                + ", you may use the button to draw a relic or secret objective.",
                        buttons);
            }
        }
        BlueReverieHelper.checkXinHarmony(game);
        ButtonHelper.deleteMessage(event);
        DSHelperBreakthroughs.doLanefirBtCheck(player.getGame(), player);
    }

    @ButtonHandler("useNekroNullRef")
    public static void useNekroNullRef(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = Helper.getPlaceUnitButtons(
                event, player, game, player.getHomeSystemTile(), "sling", "placeOneNDone_dontskip");
        String message = player.getRepresentation()
                + ", please use these buttons to produce 1 ship that was just destroyed in your home system (you still need to pay, and each ship is a separate payment).\n> "
                + ButtonHelper.getListOfStuffAvailableToSpend(player, game, player.getHomeSystemTile());
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                player.getFactionEmoji()
                        + " is using _Subatomic Splicer_ to produce 1 recently destroyed ship in their home system (they can do this upon each death of a ship, but each payment is separate).");
        MessageHelper.sendSpendSummaryToChannelWithButtons(event.getChannel(), message, buttons);
    }

    @ButtonHandler("c4redtech_")
    public static void resolvec4redtech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        TechnologyModel red = Mapper.getTech("nekroc4r");
        switch (buttonID) {
            case "c4redtech_pds" -> {
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "pds", "placeOneNDone_skipbuild");
                String message = "Please choose a planet to place a PDS:";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            }
            case "c4redtech_actionCard" -> {
                List<Button> buttons = ActionCardHelper.getDiscardActionCardButtonsWithSuffix(player, "redraw");
                String message =
                        "Please choose an action card to discard (the bot will automatically draw a new one afterwards).";
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
            }
            case "c4redtech_repair" -> {
                game.getTileMap().values().stream()
                        .flatMap(t -> t.getUnitHolders().values().stream())
                        .forEach(uh -> uh.removeAllUnitDamage(player.getColorID()));
                String message = player.getRepresentation() + " used " + red.getRepresentation(false)
                        + " to repair all of their units.";
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            }
            default -> {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "error");
                return;
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("utilizeAtokeraMech_")
    public static void utilizeAtokeraMech(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        UnitHolder unitHolder = game.getUnitHolderFromPlanet(planet);
        player.exhaustPlanet(planet);
        unitHolder.removeAllUnitDamage(player.getColor());
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji() + " repaired all of their units on "
                        + Helper.getPlanetRepresentation(planet, game)
                        + " by exhausting the planet with their Obelisk mech.");
    }

    @ButtonHandler("gloryTech")
    public static void getTechFromGlory(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray(
                "getAllTechOfType_unitupgrade_noPay", Msg.of("common.faction.upgrade.button"), Lang.of(game)));
        buttons.add(Buttons.DELETE_BUTTONS);
        player.setStrategicCC(player.getStrategicCC() - 1);
        MessageChannel channel = player.getCorrectChannel();
        ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "used **Glory**");
        String message0 = player.getRepresentationUnfogged()
                + "1 command token has been subtracted from your strategy pool due to use of **Glory** to acquire the unit upgrade technology of one of the participating units.";
        String message = player.getRepresentationUnfogged() + " Use buttons to get a unit upgrade technology.";
        MessageHelper.sendMessageToChannel(channel, message0);
        MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static void resolveVadenTgForSpeed(Player player, GenericInteractionCreateEvent event) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " is paying trade goods to boost their non-fighter ships.");
        List<Button> buttons = new ArrayList<>();
        player.resetSpentThings();
        String whatIsItFor = "both";
        if (player.getTg() >= 1) {
            Button lost1TG =
                    Buttons.red("reduceTG_1_" + whatIsItFor, Msg.of("common.faction.payOne.button"), Lang.of(player));
            buttons.add(lost1TG);
        }
        if (player.getTg() >= 2) {
            Button lost2TG =
                    Buttons.red("reduceTG_2_" + whatIsItFor, Msg.of("common.faction.payTwo.button"), Lang.of(player));
            buttons.add(lost2TG);
        }
        if (player.getTg() >= 3) {
            Button lost3TG =
                    Buttons.red("reduceTG_3_" + whatIsItFor, Msg.of("common.faction.payThree.button"), Lang.of(player));
            buttons.add(lost3TG);
        }
        if (player.hasUnexhaustedLeader("keleresagent") && player.getCommodities() >= 1) {
            Button lost1C = Buttons.red(
                    "reduceComm_1_" + whatIsItFor, Msg.of("common.faction.commodity.button"), Lang.of(player));
            buttons.add(lost1C);
        }

        if (player.hasUnexhaustedLeader("keleresagent") && player.getCommodities() >= 2) {
            Button lost2C = Buttons.red(
                    "reduceComm_2_" + whatIsItFor, Msg.of("common.faction.commodities.button"), Lang.of(player));
            buttons.add(lost2C);
        }

        buttons.add(Buttons.gray("resetSpend_" + whatIsItFor, Msg.of("common.faction.reset.button"), Lang.of(player)));
        Button doneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
        buttons.add(doneExhausting);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.clickHowManyTradeGoods"),
                                Lang.of(player.getGame()),
                                player.getGame()),
                buttons);
        PlayerTechService.deleteTheOneButtonIfButtonEvent(event);
    }

    @ButtonHandler("warStoriesFrontier_")
    public static void warStoriesFrontier(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " is using their **War Stories** ability to explore the frontier deck in the active system.");
        Tile tile = game.getTileByPosition(pos);
        ExploreService.expFront(event, tile, game, player, true);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("warStoriesPlanetExplore")
    public static void warStoriesPlanetExplore(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(player, game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " is using their **War Stories** ability to explore a planet they control.");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", please use buttons to explore a planet you control.",
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("resolveVadenMech_")
    public static void resolveVadenMech(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        String opposingFaction = buttonID.split("_")[2];
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planet);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji() + " placed 1 infantry at the end of a round of ground combat on "
                        + Helper.getPlanetRepresentation(planet, game)
                        + " using the Collector (Vaden mech) ability. This forgave 1 debt from their opponent.");
        player.removeDebtTokens(
                game.getPlayerFromColorOrFaction(opposingFaction).getColor(), 1, Constants.VADEN_DEBT_POOL);
    }

    public static void resolveDeceive(Player player, Game game) {
        if (!game.getStoredValue(DECEIVE_PENDING + player.getFaction()).isBlank()) {
            return;
        }
        String msg = player.getRepresentation()
                + ", please choose which neighbor who you wish to steal a random action card from."
                + " Please ensure that everyone's action card counts are accurate before resolving this (async often floats action card draws).";
        List<Button> buttons = new ArrayList<>();
        for (Player neighbor : player.getAbilityNeighbours()) {
            String rep = neighbor.getFaction();
            if (game.isFowMode()) {
                rep = neighbor.getColor();
            }
            buttons.add(Buttons.green(player.factionButtonChecker() + DECEIVE_TARGET + neighbor.getFaction(), rep));
        }
        if (buttons.isEmpty()) {
            return;
        }
        game.setStoredValue(DECEIVE_PENDING + player.getFaction(), "true");
        buttons.add(Buttons.red(player.factionButtonChecker() + DECEIVE_DECLINE, "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler(DECEIVE_TARGET)
    public static void resolveDeceiveTarget(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String faction = buttonID.substring(DECEIVE_TARGET.length());
        Player neighbor = game.getPlayerFromColorOrFaction(faction);
        if (!player.hasAbility("deceive")
                || game.getStoredValue(DECEIVE_PENDING + player.getFaction()).isBlank()
                || neighbor == null
                || !player.getAbilityNeighbours().contains(neighbor)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        game.removeStoredValue(DECEIVE_PENDING + player.getFaction());
        ButtonHelperActionCards.resolveSpyStep2(player, game, event, "spyStep2_" + faction);
    }

    @ButtonHandler(DECEIVE_DECLINE)
    public static void declineDeceive(ButtonInteractionEvent event, Game game, Player player) {
        game.removeStoredValue(DECEIVE_PENDING + player.getFaction());
        ButtonHelper.deleteMessage(event);
    }

    public static void offerReflect(Game game, Player player) {
        if (!player.hasAbility("reflect")
                || !game.getStoredValue(REFLECT_PENDING + player.getFaction()).isBlank()
                || !game.getStoredValue(REFLECT_DRAWING + player.getFaction()).isBlank()) {
            return;
        }
        Set<Player> neighbors = player.getAbilityNeighbours();
        if (neighbors.isEmpty()) {
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Player neighbor : neighbors) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + REFLECT_TARGET + neighbor.getFaction(),
                    "Choose " + neighbor.getColor(),
                    neighbor.fogSafeEmoji()));
        }
        game.setStoredValue(REFLECT_PENDING + player.getFaction(), "true");
        buttons.add(Buttons.red(player.factionButtonChecker() + REFLECT_DECLINE, "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing()
                        + ", you drew action cards and may resolve _Reflect_. Choose a neighbor.",
                buttons);
    }

    @ButtonHandler(REFLECT_TARGET)
    public static void resolveReflectTarget(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String neighborFaction = buttonID.substring(REFLECT_TARGET.length());
        Player neighbor = game.getPlayerFromColorOrFaction(neighborFaction);
        if (!player.hasAbility("reflect")
                || game.getStoredValue(REFLECT_PENDING + player.getFaction()).isBlank()
                || neighbor == null
                || !player.getAbilityNeighbours().contains(neighbor)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        int actionCardsBefore = player.getActionCards().size();
        game.setStoredValue(REFLECT_DRAWING + player.getFaction(), "true");
        try {
            game.drawActionCard(player.getUserID());
        } finally {
            game.removeStoredValue(REFLECT_DRAWING + player.getFaction());
        }
        if (player.getActionCards().size() == actionCardsBefore) {
            game.removeStoredValue(REFLECT_PENDING + player.getFaction());
            ButtonHelper.deleteMessage(event);
            return;
        }
        ActionCardHelper.sendActionCardInfo(game, player);
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> actionCard : player.getActionCards().entrySet()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + REFLECT_GIVE + neighborFaction + "|" + actionCard.getValue(),
                    Mapper.getActionCard(actionCard.getKey()).getName(),
                    CardEmojis.getACEmoji(game)));
        }
        MessageHelper.editMessageWithButtons(
                event,
                player.getRepresentationNoPing()
                        + " drew 1 action card with _Reflect_. Choose 1 action card to give away.",
                buttons);
    }

    @ButtonHandler(REFLECT_GIVE)
    public static void resolveReflectGive(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(REFLECT_GIVE.length()).split("\\|", 2);
        if (payload.length != 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Player neighbor = game.getPlayerFromColorOrFaction(payload[0]);
        int actionCardIndex;
        try {
            actionCardIndex = Integer.parseInt(payload[1]);
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String actionCard = player.getActionCards().entrySet().stream()
                .filter(entry -> entry.getValue() == actionCardIndex)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        if (!player.hasAbility("reflect")
                || neighbor == null
                || !player.getAbilityNeighbours().contains(neighbor)
                || actionCard == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        player.removeActionCard(actionCardIndex);
        neighbor.setActionCard(actionCard);
        KnownCardsService.recordCardPassed(
                player, neighbor, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(actionCard));
        game.removeStoredValue(REFLECT_PENDING + player.getFaction());
        ButtonHelper.checkACLimit(game, neighbor);
        ActionCardHelper.sendActionCardInfo(game, player);
        ActionCardHelper.sendActionCardInfo(game, neighbor);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " gave an action card to a neighbor using _Reflect_.");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(REFLECT_DECLINE)
    public static void declineReflect(ButtonInteractionEvent event, Game game, Player player) {
        game.removeStoredValue(REFLECT_PENDING + player.getFaction());
        ButtonHelper.deleteMessage(event);
    }

    public static void correctHonorAbilities(Player player, Game game) {
        if (player.getHonorCounter() > 1) {
            if (!player.hasAbility("bestow")) {
                player.addAbility("bestow");
                CommanderUnlockCheckService.checkPlayer(player, "toldar");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " has gained the _Bestow_ Honor card.\n"
                                + Mapper.getAbility("bestow").getRepresentation());
            }
        } else {
            if (player.hasAbility("bestow")) {
                player.removeAbility("bestow");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(), player.getRepresentation() + " has lost the _Bestow_ Honor card.");
            }
        }
        if (player.getHonorCounter() > 4) {
            if (!player.hasAbility("reflect")) {
                player.addAbility("reflect");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " has gained the _Reflect_ Honor card.\n"
                                + Mapper.getAbility("reflect").getRepresentation());
            }
        } else {
            if (player.hasAbility("reflect")) {
                player.removeAbility("reflect");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(), player.getRepresentation() + "has lost the _Reflect_ Honor card.");
            }
        }
        if (player.getHonorCounter() > 7) {
            if (!player.hasAbility("ascend")) {
                player.addAbility("ascend");
                Integer poIndex = game.addCustomPO(CustomObjective.ASCEND, 1);
                game.scorePublicObjective(player.getUserID(), poIndex);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + " gained the _Ascend_ Honor card, and with it, one victory point.\n"
                                + Mapper.getAbility("ascend").getRepresentation());
            }
        } else {
            if (player.hasAbility("ascend")) {
                player.removeAbility("ascend");
                int ascendPublicObjectiveID = game.revealedIndex(CustomObjective.ASCEND);
                game.unscorePublicObjective(player.getUserID(), ascendPublicObjectiveID);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + " has lost the _Ascend_ Honor card, and with it, one victory point.");
            }
        }

        if (player.getDishonorCounter() > 1) {
            if (!player.hasAbility("thwart")) {
                player.addAbility("thwart");
                CommanderUnlockCheckService.checkPlayer(player, "toldar");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " has gained the _Thwart_ Dishonor card.\n"
                                + Mapper.getAbility("thwart").getRepresentation());
            }
        } else {
            if (player.hasAbility("thwart")) {
                player.removeAbility("thwart");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " has lost the _Thwart_ Dishonor card.");
            }
        }
        MonumentsBRButtonHandler.checkDishonorMonumentCondition(game, player);
        if (player.getDishonorCounter() > 4) {
            if (!player.hasAbility("deceive")) {
                player.addAbility("deceive");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " has gained the _Deceive_ Dishonor card.\n"
                                + Mapper.getAbility("deceive").getRepresentation());
            }
        } else {
            if (player.hasAbility("deceive")) {
                player.removeAbility("deceive");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " has lost the _Deceive_ Dishonor card.");
            }
        }
        if (player.getDishonorCounter() > 7) {
            if (!player.hasAbility("scourge")) {
                player.addAbility("scourge");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " has gained the _Scourge_ Dishonor card."
                                + " All of their promissory notes have been purged."
                                + " In order to score secret objectives as public objectives, please use `/status po_add_custom` and `/status po_score`.\n"
                                + Mapper.getAbility("scourge").getRepresentation());
                for (Player p3 : game.getRealPlayers()) {
                    Set<String> pns = new HashSet<>(p3.getPromissoryNotes().keySet());
                    Map<String, PromissoryNoteModel> promissoryNotes = Mapper.getPromissoryNotes();
                    for (String pnID : pns) {
                        PromissoryNoteModel pn = promissoryNotes.get(pnID);
                        if (pn != null
                                && (pn.getOwner().equalsIgnoreCase(player.getColor())
                                        || pn.getOwner().equalsIgnoreCase(player.getFaction()))) {
                            p3.removePromissoryNote(pnID);
                            PromissoryNoteHelper.sendPromissoryNoteInfo(game, p3, false);
                        }
                    }
                }
            }
        }
        if (!hasUnlockedToldarBreakthrough(player)) {
            return;
        }

        if (player.getDishonorCounter() > player.getHonorCounter()) {
            if (player.hasBreakthrough("toldarbt")) {
                flipToldarBreakthrough(player, "toldarbt", "toldarbtdishonor");
            }
            if (player.hasBreakthrough("toldarbthonor")) {
                flipToldarBreakthrough(player, "toldarbthonor", "toldarbtdishonor");
            }
        }

        if (player.getHonorCounter() > player.getDishonorCounter()) {
            if (player.hasBreakthrough("toldarbt")) {
                flipToldarBreakthrough(player, "toldarbt", "toldarbthonor");
            }
            if (player.hasBreakthrough("toldarbtdishonor")) {
                flipToldarBreakthrough(player, "toldarbtdishonor", "toldarbthonor");
            }
        }
    }

    public static void offerThwart(Game game, Player player) {
        if (!player.hasAbility("thwart")) {
            return;
        }
        String session = Long.toString(System.nanoTime(), Character.MAX_RADIX);
        game.setStoredValue(THWART_SESSION + player.getFaction(), session);
        game.setStoredValue(THWART_REMAINING + player.getFaction(), "2");
        game.removeStoredValue(THWART_TARGETS + player.getFaction());
        sendThwartButtons(game, player, session);
    }

    public static void offerDeathBinding(Game game, Player owner) {
        if (game.getPNOwner(DEATH_BINDING) != owner) {
            return;
        }
        for (Player holder : game.getRealPlayers()) {
            if (holder != owner && holder.hasPlayablePromissoryInHand(DEATH_BINDING)) {
                MessageHelper.sendMessageToChannelWithButtons(
                        holder.getCardsInfoThread(),
                        holder.getRepresentation()
                                + ", the Pharad'n player has passed; you may resolve _Death Binding_.",
                        List.of(
                                Buttons.green(
                                        "resolvePNPlay_" + DEATH_BINDING,
                                        Msg.of("common.faction.death.button"),
                                        Lang.of(game)),
                                Buttons.red(holder.factionButtonChecker() + "deleteButtons", "Decline")));
            }
        }
    }

    public static void resolveDeathBinding(Game game, Player player, GenericInteractionCreateEvent event) {
        Player owner = game.getPNOwner(DEATH_BINDING);
        if (!player.hasPlayablePromissoryInHand(DEATH_BINDING) || owner == null || !owner.isPassed()) {
            return;
        }
        game.setStoredValue(DEATH_BINDING_INFANTRY + player.getFaction(), "4");
        sendDeathBindingButtons(game, player);
    }

    private static void sendDeathBindingButtons(Game game, Player player) {
        int remaining = Integer.parseInt(game.getStoredValue(DEATH_BINDING_INFANTRY + player.getFaction()));
        String message = deathBindingMessage(player, remaining);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                message,
                NewStuffHelper.buttonPagination(
                        getDeathBindingInfantryButtons(game, player),
                        player.factionButtonChecker() + "deathBindingRemove_",
                        0));
    }

    private static String deathBindingMessage(Player player, int remaining) {
        return player.getRepresentation() + ", please remove " + remaining + " infantry for _Death Binding_.";
    }

    private static List<Button> getDeathBindingInfantryButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder holder : tile.getUnitHolders().values()) {
                if (holder.getUnitCount(UnitType.Infantry, player) > 0) {
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "deathBindingRemove_" + tile.getPosition() + "_"
                                    + holder.getName(),
                            "Remove 1 Infantry from " + ButtonHelper.getUnitHolderRep(holder, tile, game)));
                }
            }
        }
        return buttons;
    }

    @ButtonHandler("deathBindingRemove_")
    public static void deathBindingRemove(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player owner = game.getPNOwner(DEATH_BINDING);
        String remainingValue = game.getStoredValue(DEATH_BINDING_INFANTRY + player.getFaction());
        if (remainingValue.isBlank()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        int remaining;
        try {
            remaining = Integer.parseInt(remainingValue);
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String message = deathBindingMessage(player, remaining);
        String prefix = player.factionButtonChecker() + "deathBindingRemove_";
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event,
                event.getMessageChannel(),
                getDeathBindingInfantryButtons(game, player),
                message,
                prefix,
                buttonID)) {
            return;
        }
        String[] parts = buttonID.split("_");
        Tile tile = game.getTileByPosition(parts[1]);
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[2]);
        if (!player.hasPlayablePromissoryInHand(DEATH_BINDING)
                || owner == null
                || !owner.isPassed()
                || holder == null
                || holder.getUnitCount(UnitType.Infantry, player) < 1
                || remaining < 1) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 infantry " + holder.getName());
        ButtonHelper.resolveInfantryRemoval(player, 1, tile);
        ButtonHelper.deleteMessage(event);
        if (--remaining > 0) {
            game.setStoredValue(DEATH_BINDING_INFANTRY + player.getFaction(), Integer.toString(remaining));
            sendDeathBindingButtons(game, player);
            return;
        }
        game.removeStoredValue(DEATH_BINDING_INFANTRY + player.getFaction());
        player.removePromissoryNote(DEATH_BINDING);
        owner.setPromissoryNote(DEATH_BINDING);
        AddUnitService.addUnits(event, owner.getNomboxTile(), game, owner.getColor(), "1 infantry");
        List<TechnologyModel> techs = new ArrayList<>(Mapper.getTechs().values().stream()
                .filter(tech -> game.getTechnologyDeck().contains(tech.getAlias()))
                .filter(tech -> !player.hasTech(tech.getAlias()))
                .filter(tech -> tech.getRequirements().orElse("").isEmpty())
                .filter(tech -> ListTechService.isTechResearchable(tech, player))
                .filter(tech -> tech.getFaction().isEmpty()
                        || tech.getFaction().get().isBlank()
                        || player.getNotResearchedFactionTechs().contains(tech.getAlias()))
                .toList());
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", please choose a technology to gain with _Death Binding_.",
                ListTechService.getTechButtons(techs, player, "free"));
    }

    public static void offerKaltrimAmbassadors(Game game) {
        Player owner = game.getPNOwner("dspnkalt");
        for (Player holder : game.getRealPlayers()) {
            if (holder == owner || !holder.hasPlayablePromissoryInHand("dspnkalt")) continue;
            MessageHelper.sendMessageToChannelWithButtons(
                    holder.getCardsInfoThread(),
                    holder.getRepresentationNoPing()
                            + ", you may resolve _Kaltrim Ambassadors_ during this agenda phase.",
                    List.of(
                            Buttons.green(
                                    "resolvePNPlay_dspnkalt",
                                    Msg.of("common.faction.ambassadors.button"),
                                    Lang.of(game)),
                            Buttons.gray(holder.factionButtonChecker() + "deleteButtons", "Decline")));
        }
    }

    public static void startKaltrimAmbassadors(Game game, Player player) {
        Player owner = game.getPNOwner("dspnkalt");
        if (owner == null
                || !player.hasPlayablePromissoryInHand("dspnkalt")
                || game.getAgendas().isEmpty()) return;
        String agenda = game.getAgendas().getFirst();
        AgendaModel agendaModel = Mapper.getAgenda(agenda);
        if (agendaModel == null) return;
        game.setStoredValue(KALTRIM_AMBASSADORS_AGENDA + player.getFaction(), agenda);
        List<Button> buttons = player.getPlanets().stream()
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + "kaltrimAmbassadors_" + planet,
                        "Place Infantry on " + Helper.getPlanetRepresentation(planet, game)))
                .toList();
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing() + ", choose a planet to resolve _Kaltrim Ambassadors_.",
                List.of(agendaModel.getRepresentationEmbed()),
                buttons);
    }

    @ButtonHandler("kaltrimAmbassadors_")
    public static void resolveKaltrimAmbassadors(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player owner = game.getPNOwner("dspnkalt");
        String planet = buttonID.substring("kaltrimAmbassadors_".length());
        Tile tile = game.getTileFromPlanet(planet);
        String agenda = game.getStoredValue(KALTRIM_AMBASSADORS_AGENDA + player.getFaction());
        if (owner == null
                || !player.hasPlayablePromissoryInHand("dspnkalt")
                || !player.getPlanets().contains(planet)
                || tile == null
                || game.getAgendas().isEmpty()
                || !agenda.equals(game.getAgendas().getFirst())) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        AddUnitService.addUnits(event, tile, game, owner.getColor(), "1 infantry " + planet);
        player.removePromissoryNote("dspnkalt");
        owner.setPromissoryNote("dspnkalt");
        game.removeStoredValue(KALTRIM_AMBASSADORS_AGENDA + player.getFaction());
        game.setStoredValue(KALTRIM_AMBASSADORS_PLANET + player.getFaction(), planet);
        ButtonHelper.deleteMessage(event);
        AgendaModel agendaModel = Mapper.getAgenda(agenda);
        if (agendaModel == null) return;
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing() + ", you may discard this agenda.",
                List.of(agendaModel.getRepresentationEmbed()),
                List.of(
                        Buttons.red(
                                player.factionButtonChecker() + "discardKaltrimAgenda_" + agenda,
                                Msg.of("common.faction.discardAgenda.button"),
                                Lang.of(game)),
                        Buttons.gray(player.factionButtonChecker() + "declineKaltrimAgenda", "Decline")));
    }

    @ButtonHandler("discardKaltrimAgenda_")
    public static void discardKaltrimAgenda(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String agenda = buttonID.substring("discardKaltrimAgenda_".length());
        if (!game.getAgendas().isEmpty() && agenda.equals(game.getAgendas().getFirst())) {
            game.discardSpecificAgenda(agenda);
            announceKaltrimAmbassadorsDecision(game, player, "discarded the agenda using _Kaltrim Ambassadors_");
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("declineKaltrimAgenda")
    public static void declineKaltrimAgenda(Game game, Player player, ButtonInteractionEvent event) {
        announceKaltrimAmbassadorsDecision(game, player, "declined to discard the agenda using _Kaltrim Ambassadors_");
        ButtonHelper.deleteMessage(event);
    }

    private static void announceKaltrimAmbassadorsDecision(Game game, Player player, String decision) {
        String planet = game.getStoredValue(KALTRIM_AMBASSADORS_PLANET + player.getFaction());
        if (planet.isBlank()) return;
        game.removeStoredValue(KALTRIM_AMBASSADORS_PLANET + player.getFaction());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " placed 1 Kaltrim infantry on "
                        + Helper.getPlanetRepresentation(planet, game) + " and " + decision + ".");
    }

    private static void sendThwartButtons(Game game, Player player, String session) {
        int remaining = Integer.parseInt(game.getStoredValue(THWART_REMAINING + player.getFaction()));
        Set<String> targetedFactions = getThwartTargets(game, player);
        List<Button> buttons = new ArrayList<>();
        for (Player neighbor : player.getAbilityNeighbours()) {
            if (!targetedFactions.contains(neighbor.getFaction())
                    && (neighbor.getCommodities() > 0 || neighbor.getTg() > 0)) {
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + "thwartTake_" + session + "_" + neighbor.getFaction(),
                        "Take 1 Commodity From " + neighbor.getFactionNameOrColor(),
                        neighbor.getFactionEmojiOrColor()));
            }
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "thwartDone_" + session,
                Msg.of("common.faction.done.button"),
                Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", please choose up to " + remaining
                        + " commodities to take using _Thwart_.",
                buttons);
    }

    @ButtonHandler("thwartTake_")
    public static void thwartTake(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.split("_");
        String session = parts[1];
        Player neighbor = game.getPlayerFromColorOrFaction(parts[2]);
        if (!player.hasAbility("thwart")
                || !session.equals(game.getStoredValue(THWART_SESSION + player.getFaction()))
                || neighbor == null
                || getThwartTargets(game, player).contains(neighbor.getFaction())
                || !player.getAbilityNeighbours().contains(neighbor)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        int remaining = Integer.parseInt(game.getStoredValue(THWART_REMAINING + player.getFaction()));
        if (remaining < 1 || (neighbor.getCommodities() < 1 && neighbor.getTg() < 1)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        boolean takingCommodity = neighbor.getCommodities() > 0;
        if (takingCommodity) {
            neighbor.setCommodities(neighbor.getCommodities() - 1);
        } else {
            neighbor.setTg(neighbor.getTg() - 1);
        }
        player.setCommodities(player.getCommodities() + 1);
        ButtonHelperAgents.toldarAgentInitiation(game, player, 1);
        Set<String> targetedFactions = getThwartTargets(game, player);
        targetedFactions.add(neighbor.getFaction());
        game.setStoredValue(THWART_TARGETS + player.getFaction(), String.join("|", targetedFactions));
        game.setStoredValue(THWART_REMAINING + player.getFaction(), Integer.toString(remaining - 1));
        MessageHelper.sendMessageToChannel(
                neighbor.getCorrectChannel(),
                neighbor.getRepresentation() + " lost 1 commodity to " + player.getRepresentationNoPing()
                        + "'s _Thwart_.");
        ButtonHelper.deleteTheOneButton(event);
        if (remaining == 1) {
            game.removeStoredValue(THWART_SESSION + player.getFaction());
            game.removeStoredValue(THWART_REMAINING + player.getFaction());
            game.removeStoredValue(THWART_TARGETS + player.getFaction());
        }
    }

    @ButtonHandler("thwartDone_")
    public static void thwartDone(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String session = buttonID.substring("thwartDone_".length());
        if (session.equals(game.getStoredValue(THWART_SESSION + player.getFaction()))) {
            game.removeStoredValue(THWART_SESSION + player.getFaction());
            game.removeStoredValue(THWART_REMAINING + player.getFaction());
            game.removeStoredValue(THWART_TARGETS + player.getFaction());
        }
        ButtonHelper.deleteMessage(event);
    }

    private static Set<String> getThwartTargets(Game game, Player player) {
        String targets = game.getStoredValue(THWART_TARGETS + player.getFaction());
        return targets.isBlank() ? new HashSet<>() : new HashSet<>(List.of(targets.split("\\|")));
    }

    private static boolean hasUnlockedToldarBreakthrough(Player player) {
        return player.isBreakthroughUnlocked("toldarbt")
                || player.isBreakthroughUnlocked("toldarbthonor")
                || player.isBreakthroughUnlocked("toldarbtdishonor");
    }

    private static void flipToldarBreakthrough(Player player, String currentBreakthrough, String nextBreakthrough) {
        if (!player.changeBreakthrough(currentBreakthrough, nextBreakthrough)) {
            return;
        }
        String side = "toldarbthonor".equals(nextBreakthrough) ? "Honor" : "Dishonor";
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCorrectChannel(),
                player.getRepresentation() + " flipped _Shameix's Bane_ to its " + side + " side.",
                Mapper.getBreakthrough(nextBreakthrough).getRepresentationEmbed());
    }

    public static void offerToldarBtSideChoice(Player player) {
        if (!player.hasBreakthrough("toldarbt")
                || !player.isBreakthroughUnlocked("toldarbt")
                || player.getHonorCounter() != player.getDishonorCounter()) {
            return;
        }

        List<Button> buttons = List.of(
                Buttons.green(
                        player.factionButtonChecker() + "chooseToldarBtSide_honor",
                        Msg.of("common.faction.honor.button"),
                        Lang.of(player)),
                Buttons.red(
                        player.factionButtonChecker() + "chooseToldarBtSide_dishonor",
                        Msg.of("common.faction.dishonor.button"),
                        Lang.of(player)));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose the starting side of _Shameix's Bane_.",
                buttons);
    }

    @ButtonHandler("chooseToldarBtSide_")
    public static void chooseToldarBtSide(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        if (!player.hasBreakthrough("toldarbt")
                || !player.isBreakthroughUnlocked("toldarbt")
                || player.getHonorCounter() != player.getDishonorCounter()) {
            ButtonHelper.deleteMessage(event);
            correctHonorAbilities(player, game);
            return;
        }

        String side = buttonID.substring("chooseToldarBtSide_".length());
        String selectedBreakthrough = "honor".equalsIgnoreCase(side) ? "toldarbthonor" : "toldarbtdishonor";

        if (player.changeBreakthrough("toldarbt", selectedBreakthrough)) {
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " chose the " + side + " side of _Shameix's Bane_.",
                    Mapper.getBreakthrough(selectedBreakthrough).getRepresentationEmbed());
        }

        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> norrSupremacyButtons() {
        return norrSupremacyButtons(null);
    }

    private static List<Button> norrSupremacyButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "gain_CC_deleteThisMessage",
                Msg.of("common.buttonHelperFactionSpecific.gain1CommandToken.button"),
                Lang.of(game)));
        buttons.add(Buttons.blue(
                "acquireAUnitUpgrade_deleteThisMessage",
                Msg.of("common.buttonHelperFactionSpecific.researchUnitUpgrade.button"),
                Lang.of(game)));
        buttons.add(Buttons.red("deleteButtons", "Neither"));
        return buttons;
    }

    @ButtonHandler("sardakkbtRes")
    public static void sardakkbtRes(Player player, Game game, String buttonID, ButtonInteractionEvent event) {

        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        List<Button> buttons = norrSupremacyButtons(game);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " is resolving _N'orr Supremacy_ to either research 1 unit upgrade or gain 1 command token.");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", please choose whether you wish to __research__ a unit upgrade or gain a command token.",
                buttons);
    }

    @ButtonHandler("scoreOtherPlayersSecrets")
    public static void scoreOtherPlayersSecrets(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            for (String so : p2.getSecretsScored().keySet()) {
                SecretObjectiveModel soM = Mapper.getSecretObjective(so);
                if (soM != null && game.getRevealedPublicObjectives().get("(Plotted) " + soM.getName()) == null) {
                    buttons.add(Buttons.green("scoreOtherPsSO_" + so, soM.getName()));
                }
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", please choose the secret you wish to score. The bot has not verified that you can score these, so double check.\n\n## Reminder that you cannot double up on one Plot using this ability, so you can do this a maximum of 5 times, once for each Plot (probably a maximum of 3 times if you're using Sharsiss and _Black Ops_ as well).",
                buttons);
    }

    @ButtonHandler("scoreOtherPsSO")
    public static void scoreOtherPsSO(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String so = buttonID.replace("scoreOtherPsSO_", "");
        SecretObjectiveModel soM = Mapper.getSecretObjective(so);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " used their **Plots Within Plots** ability to score the _"
                        + soM.getName()
                        + "_ secret objective for 0 VP (but they get to put a Plot card into play).");
        int poIndex = game.addCustomPO("(Plotted) " + soM.getName(), 0);
        game.scorePublicObjective(player.getUserID(), poIndex);
        if (player.hasUnlockedBreakthrough("revenantbt")) {
            RevenantBreakthroughHandler.gainAttachedAgent(game, player);
        }
        HeroUnlockCheckService.checkIfHeroUnlocked(game, player);
        ActionCardHelper.sendPlotCardInfo(game, player);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", please use these buttons to put a Plot card into play with a control token from the faction whose secret you just scored.");
    }

    // TODO: getPlaceUnitButtons resets produced units, so pressing this mid-build drops the unfinished main build's
    // tally: those units stay on the board unpaid, and finishing the build places them again. Keep or restore the
    // tally.
    @ButtonHandler("solBtBuild_")
    public static void resolveSolBtBuild(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        player.addSpentThing(buttonID);
        String pos = buttonID.split("_")[1];
        List<Button> buttons =
                Helper.getPlaceUnitButtons(event, player, game, game.getTileByPosition(pos), "solBtBuild", "place");
        String message = player.getRepresentation() + ", use these buttons to produce units. ";
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " is resolving _Bellum Gloriosum_ in "
                        + game.getTileByPosition(pos).getRepresentationForButtons() + ".");
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveEvenPride_")
    public static void resolveEvenPride(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String honor = buttonID.split("_")[1];
        ButtonHelper.deleteMessage(event);

        if ("honor".equalsIgnoreCase(honor)) {
            player.setHonorCounter(Math.min(8, player.getHonorCounter() + 1));
            player.setDishonorCounter(Math.min(8 - player.getHonorCounter(), player.getDishonorCounter()));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " has gained an Honor by beating someone with equal victory points than them in combat. They can do this max once per turn."
                            + " You now have " + player.getHonorCounter() + " Honor and " + player.getDishonorCounter()
                            + " Dishonor.");
        }
        if ("dishonor".equalsIgnoreCase(honor)) {
            player.setDishonorCounter(Math.min(8, player.getDishonorCounter() + 1));
            player.setHonorCounter(Math.min(8 - player.getDishonorCounter(), player.getHonorCounter()));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " has gained 1 Dishonor by beating someone with equal victory points than them in combat. They can do this max once per turn."
                            + " You now have " + player.getHonorCounter() + " Honor and " + player.getDishonorCounter()
                            + " Dishonor.");
        }
        correctHonorAbilities(player, game);
    }

    @ButtonHandler("resolvePride_")
    public static void resolvePride(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String faction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        if (p2.getTotalVictoryPoints() == player.getTotalVictoryPoints()) {

            List<Button> buttons = new ArrayList<>();
            buttons.add(
                    Buttons.green("resolveEvenPride_honor", Msg.of("common.faction.gainHonor.button"), Lang.of(game)));
            buttons.add(Buttons.red(
                    "resolveEvenPride_dishonor", Msg.of("common.faction.gainDishonor.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", you can gain 1 Honor or 1 Dishonor once per turn by winning a combat against a player with equal victory points. Use buttons to choose.",
                    buttons);
        }
        if (p2.getTotalVictoryPoints() > player.getTotalVictoryPoints() && !player.hasAbility("scourge")) {
            player.setHonorCounter(Math.min(8, player.getHonorCounter() + 1));
            player.setDishonorCounter(Math.min(8 - player.getHonorCounter(), player.getDishonorCounter()));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " has gained an Honor by beating someone with more victory points than them in combat."
                            + " You now have " + player.getHonorCounter() + " Honor and " + player.getDishonorCounter()
                            + " Dishonor.");
        }
        if (p2.getTotalVictoryPoints() < player.getTotalVictoryPoints()) {
            player.setDishonorCounter(Math.min(8, player.getDishonorCounter() + 1));
            player.setHonorCounter(Math.min(8 - player.getDishonorCounter(), player.getHonorCounter()));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " has gained 1 Dishonor by beating someone with fewer victory points than them in combat."
                            + " You now have " + player.getHonorCounter() + " Honor and " + player.getDishonorCounter()
                            + " Dishonor.");
        }
        correctHonorAbilities(player, game);
    }

    @ButtonHandler("collateralizedLoans_")
    public static void collateralizedLoans(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        Tile tile = game.getTileByPosition(pos);
        player.clearDebt(p2, 1, Constants.VADEN_DEBT_POOL);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                player.getRepresentation()
                        + " used their **Collateralized Loans** ability to forgive 1 debt from their opponent to place 1 ship of a type that their opponent just lost.");
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                p2.getRepresentation()
                        + ", one Vaden debt of yours was forgiven via the **Collateralized Loans** ability.");
        List<Button> buttons =
                Helper.getPlaceUnitButtons(event, player, game, tile, "sling", "placeOneNDone_skipbuild");
        String message = player.getRepresentation() + ", use the buttons to place 1 unit that was destroyed. ";

        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);
    }

    @ButtonHandler("gheminaMechStart_")
    public static void gheminaMechStart(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];

        List<Button> buttons = ButtonHelper.getPlanetExplorationButtons(
                game, ButtonHelper.getUnitHolderFromPlanetName(planet, game), player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " due to your mech ability, you may explore "
                        + Helper.getPlanetRepresentation(planet, game) + " twice now.");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), player.getRepresentation() + ", exploration #1", buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), player.getRepresentation() + ", exploration #2", buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void resolveEdynAgendaStuffStep1(Player player, Game game, List<Tile> tiles) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : tiles) {
            buttons.add(Buttons.gray(
                    "edynAgendaStuffStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose which Sigil system you wish to place another player's command token in.",
                buttons);
    }

    public static void offerTargetInfluencePayment(Game game, Player player, Player target, Tile tile) {
        String payload = player.getFaction() + "|" + tile.getPosition();
        List<Button> buttons = List.of(
                Buttons.green(
                        target.factionButtonChecker() + PAY_RADIANCE_BR + payload,
                        Msg.of("common.faction.influence.button"),
                        Lang.of(game),
                        FactionEmojis.edyn),
                Buttons.red(
                        target.factionButtonChecker() + DECLINE_RADIANCE_BR + payload,
                        Msg.of("common.faction.decline.button"),
                        Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                target.getRepresentationNoPing() + ", spend 2 influence to prevent "
                        + player.getRepresentationNoPing() + " from placing one of your command tokens in "
                        + tile.getRepresentationForButtons(game, target) + " using **Radiance**.",
                buttons);
    }

    @ButtonHandler(PAY_RADIANCE_BR)
    public static void payRadianceBr(ButtonInteractionEvent event, Game game, Player target, String buttonID) {
        String[] values = buttonID.substring(PAY_RADIANCE_BR.length()).split("\\|", 2);
        Player player = values.length == 2 ? game.getPlayerFromColorOrFaction(values[0]) : null;
        Tile tile = values.length == 2 ? game.getTileByPosition(values[1]) : null;
        if (player == null || tile == null || player == target || !player.hasAbility("radiance_br")) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = new ArrayList<>(ButtonHelper.getExhaustButtonsWithTG(game, target, "inf"));
        buttons.add(Buttons.green(
                target.factionButtonChecker() + FINISH_RADIANCE_BR_PAYMENT + player.getFaction() + "|"
                        + tile.getPosition(),
                "Done Paying Influence",
                FactionEmojis.edyn));
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                target.getRepresentationNoPing() + ", spend 2 influence to prevent "
                        + player.getRepresentationNoPing() + " from placing one of your command tokens in "
                        + tile.getRepresentationForButtons(game, target) + " using **Radiance**.\n"
                        + Helper.buildSpentThingsMessage(target, game, "inf"),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(FINISH_RADIANCE_BR_PAYMENT)
    public static void finishRadianceBrPayment(
            ButtonInteractionEvent event, Game game, Player target, String buttonID) {
        String[] values =
                buttonID.substring(FINISH_RADIANCE_BR_PAYMENT.length()).split("\\|", 2);
        Player player = values.length == 2 ? game.getPlayerFromColorOrFaction(values[0]) : null;
        Tile tile = values.length == 2 ? game.getTileByPosition(values[1]) : null;
        if (player == null || tile == null || player == target || !player.hasAbility("radiance_br")) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                target.getRepresentationNoPing()
                        + " spent 2 influence to prevent their command token from being placed in "
                        + tile.getRepresentationForButtons(game, player) + " by **Radiance**.");
        target.resetSpentThings();
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DECLINE_RADIANCE_BR)
    public static void declineRadianceBr(ButtonInteractionEvent event, Game game, Player target, String buttonID) {
        String[] values = buttonID.substring(DECLINE_RADIANCE_BR.length()).split("\\|", 2);
        Player player = values.length == 2 ? game.getPlayerFromColorOrFaction(values[0]) : null;
        Tile tile = values.length == 2 ? game.getTileByPosition(values[1]) : null;
        if (player != null && tile != null && player != target && player.hasAbility("radiance_br")) {
            placeRadianceCommandToken(event, game, player, target, tile);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("edynAgendaStuffStep2_")
    public static void resolveEdynAgendaStuffStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String pos = buttonID.split("_")[1];
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(
                    FoWHelper.fogSafeTargetButton("edynAgendaStuffStep3_" + p2.getFaction() + "_" + pos, "gray", p2));
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose which player's command token you wish to place down.",
                buttons);
    }

    @ButtonHandler("edynAgendaStuffStep3_")
    public static void resolveEdynAgendaStuffStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String pos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (p2 == null || tile == null || p2 == player) {
            return;
        }
        if (player.hasAbility("radiance_br")) {
            offerTargetInfluencePayment(game, player, p2, tile);
            return;
        }
        placeRadianceCommandToken(event, game, player, p2, tile);
    }

    private static void placeRadianceCommandToken(
            ButtonInteractionEvent event, Game game, Player player, Player target, Tile tile) {
        CommandCounterHelper.addCC(event, target, tile);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + " you placed " + target.getFactionEmojiOrColor()
                        + " command token in tile " + tile.getRepresentationForButtons(game, player) + ".");
        MessageHelper.sendMessageToChannel(
                target.getCorrectChannel(),
                target.getRepresentationUnfogged() + " you were jammed in "
                        + tile.getRepresentationForButtons(game, target) + " via the **Radiance** ability.");
    }

    public static void resolveCavStep1(Game game, Player player) {
        String msg =
                player.getRepresentation() + ", please choose the non-fighter ship you wish to use _The Cavalry_ on.";
        List<Button> buttons = new ArrayList<>();
        Tile tile = game.getTileByPosition(game.getActiveSystem());

        UnitHolder unitHolder = tile.getUnitHolders().get("space");
        Map<UnitKey, Integer> units = unitHolder.getUnits();
        for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
            if (!(player.unitBelongsToPlayer(unitEntry.getKey()))) continue;

            UnitKey unitKey = unitEntry.getKey();
            String unitName = unitKey.unitName();
            int totalUnits = unitEntry.getValue();
            int damagedUnits = 0;
            if ("fighter".equalsIgnoreCase(unitName) || "spacedock".equalsIgnoreCase(unitName)) {
                continue;
            }

            if (unitHolder.getUnitDamage() != null && unitHolder.getUnitDamage().get(unitKey) != null) {
                damagedUnits = unitHolder.getUnitDamage().get(unitKey);
            }
            if (damagedUnits > 0) {
                String buttonID = "cavStep2_" + unitName + "damaged";
                String buttonText = "Damaged " + unitKey.unitName();
                Button validTile2 = Buttons.red(buttonID, buttonText, unitKey.unitEmoji());
                buttons.add(validTile2);
            }

            totalUnits -= damagedUnits;
            if (totalUnits > 0) {
                String buttonID = "cavStep2_" + unitName;
                String buttonText = unitKey.unitName();
                Button validTile2 = Buttons.red(buttonID, buttonText, unitKey.unitEmoji());
                buttons.add(validTile2);
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("empyreanFlagshipAbilityStep1_")
    public static void empyreanFlagshipAbilityStep1(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation()
                        + " is going to pay 2 influence to repair a unit that just used its SUSTAIN DAMAGE ability.");

        List<Button> buttons = new ArrayList<>();
        List<UnitType> units = new ArrayList<>(List.of(
                UnitType.Cavalry,
                UnitType.Warsun,
                UnitType.Dreadnought,
                UnitType.Carrier,
                UnitType.Flagship,
                UnitType.Mech,
                UnitType.Cruiser));
        for (Player p2 : ButtonHelper.getPlayersWithUnitsInTheSystem(game, tile)) {
            for (UnitType unit : units) {
                for (UnitHolder uh : tile.getUnitHolders().values()) {
                    if (uh.getDamagedUnitCount(unit, p2.getColorID()) > 0) {
                        buttons.add(Buttons.gray(
                                "empyreanFlagshipAbilityStep2_" + pos + "_" + p2.getFaction() + "_" + unit.getValue()
                                        + "_" + uh.getName(),
                                capitalize(p2.getColor()) + " " + Mapper.getUnitBaseTypeFromAsyncID(unit.getValue()),
                                p2.getFactionEmoji()));
                    }
                }
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation()
                        + " please select the unit you wish to repair (the bot did not check how recently they have been damaged).",
                buttons);
    }

    @ButtonHandler("empyreanFlagshipAbilityStep2_")
    public static void empyreanFlagshipAbilityStep2(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        String unit = buttonID.split("_")[3];
        String unitHolderName = buttonID.split("_")[4];
        Tile tile = game.getTileByPosition(pos);
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        String name = "themselves.";
        if (p2 != player) {
            name = p2.getRepresentation() + ".";
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + " repaired a " + Mapper.getUnitBaseTypeFromAsyncID(unit) + " owned by "
                        + name + ". The influence spent will be posted in the main channel when finished.");
        UnitHolder space = tile.getUnitHolders().get(unitHolderName);
        space.removeDamagedUnit(Mapper.getUnitKey(AliasHandler.resolveUnit(unit), p2.getColorID()), 1);
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
        buttons.add(DoneExhausting);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + ", please pay the 2 influence (each repair is a separate spend).",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("cavStep2_")
    public static void resolveCavStep2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String unit = buttonID.split("_")[1];
        boolean damaged = false;
        if (unit.contains("damaged")) {
            damaged = true;
            unit = unit.replace("damaged", "");
        }
        String msg = player.getFactionEmoji() + " chose a " + unit
                + " to use _The Cavalry_ on. It has been temporarily replaced with a Cavalry unit. It will be automatically put back at the end of the tactical action.";
        game.setStoredValue("nomadPNShip", unit);
        String cav = "cavalry1";
        if (game.getPNOwner("cavalry").hasTech("m2")) {
            cav = "cavalry2";
        } else if (game.getPNOwner("cavalry").hasUnit("sigma_nomad_flagship_1")) {
            cav = "sigma_cavalry_1";
        } else if (game.getPNOwner("cavalry").hasUnit("sigma_nomad_flagship_2")) {
            cav = "sigma_cavalry_2";
        } else if (game.getPNOwner("cavalry").hasUnit("sigma_nomad_flagship_3")) {
            cav = "sigma_cavalry_3";
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        Tile tile = game.getTileByPosition(game.getActiveSystem());

        UnitHolder unitHolder = tile.getUnitHolders().get("space");
        player.addOwnedUnitByID(cav);
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), unit);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "cavalry");
        if (damaged) {
            unitHolder.removeDamagedUnit(Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID()), 1);
            unitHolder.addDamagedUnit(Mapper.getUnitKey("cavalry", player.getColorID()), 1);
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        int randomJokeChance = RandomHelper.current().nextInt(1, 6);
        if (randomJokeChance == 5) {
            File audioFile = ResourceHelper.getFile("voices/nomad/", "Cavalry.mp3");
            if (audioFile.exists()) {
                MessageHelper.sendFileToChannel(player.getCorrectChannel(), audioFile);
            }
        }
    }

    public static void cleanCavUp(Game game, GenericInteractionCreateEvent event) {
        for (Player player : game.getRealPlayers()) {
            ButtonHelper.checkFleetInEveryTile(player, game);
            if (player.hasUnit("cavalry1") || player.hasUnit("cavalry2")) {
                String cav = "cavalry1";
                String unit = game.getStoredValue("nomadPNShip");
                if (player.hasUnit("cavalry2")) {
                    cav = "cavalry2";
                } else if (player.hasUnit("sigma_cavalry_1")) {
                    cav = "sigma_cavalry_1";
                } else if (player.hasUnit("sigma_cavalry_2")) {
                    cav = "sigma_cavalry_2";
                } else if (player.hasUnit("sigma_cavalry_3")) {
                    cav = "sigma_cavalry_3";
                }

                for (Tile tile : game.getTileMap().values()) {
                    UnitHolder unitHolder = tile.getUnitHolders().get("space");
                    if (unitHolder.getUnitCount(UnitType.Cavalry, player.getColor()) > 0) {
                        if (unitHolder.getDamagedUnitCount(UnitType.Cavalry, player.getColorID()) > 0) {
                            unitHolder.addDamagedUnit(
                                    Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID()), 1);
                            unitHolder.removeDamagedUnit(Mapper.getUnitKey("cavalry", player.getColorID()), 1);
                        }
                        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "cavalry");
                        AddUnitService.addUnits(event, tile, game, player.getColor(), unit);
                    }
                }
                player.removeOwnedUnitByID(cav);
                game.setStoredValue("nomadPNShip", "");
            }
        }
    }

    public static boolean doesAnyoneElseHaveJr(Game game, Player player) {
        for (Player p1 : game.getRealPlayers()) {
            if (p1 == player) {
                continue;
            }
            if (p1.hasRelic("titanprototype") || p1.hasRelic("absol_jr")) {
                return true;
            }
        }
        return false;
    }

    @ButtonHandler("yssarilAgentAsJr")
    public static void yssarilAgentAsJr(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons2 = AgendaRiderHelper.getPlayerOutcomeButtons(game, null, "jrResolution", null);
        Leader yssarilAgent = player.getLeader("yssarilagent").get();
        yssarilAgent.setExhausted(true);
        String jrMessage = player.getFactionEmoji() + " is using Clever Clever JR-XS455-O, the Relic/Yssaril agent.";
        if (RevenantBreakthroughHandler.isReadyRevenantRisingAttachedAgent(game, player, yssarilAgent)) {
            jrMessage +=
                    "\n-# Please manually exhaust _Revenant Rising_ for this attached agent's use using /breakthrough exhaust.";
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), jrMessage);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.useButtonsDecideWhomUse"),
                                Lang.of(game),
                                game),
                buttons2);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
        TurnMessages.sendEndTurnPrompt(
                event.getMessageChannel(), player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
    }

    @ButtonHandler("titansConstructionMechDeployStep1")
    public static void handleTitansConstructionMechDeployStep1(Game game, Player player, ButtonInteractionEvent event) {
        String messageID = event.getMessageId();
        boolean used = ButtonHelperSCs.addUsedSCPlayer(messageID, game, player);
        StrategyCardModel scModel =
                game.getStrategyCardModelByName("construction").orElse(null);
        int scNum = scModel.getInitiative();
        boolean construction = scModel.usesAutomationForSCID("pok4construction")
                || scModel.usesAutomationForSCID("te4construction")
                || (game.isMonumentsMode()
                        && (scModel.usesAutomationForSCID("monuments4construction")
                                || scModel.usesAutomationForSCID("monumentstf4")));
        if (!used
                && construction
                && !player.getFollowedSCs().contains(scNum)
                && game.getPlayedSCs().contains(scNum)) {
            player.addFollowedSC(scNum, event);
            resolveVadenSCDebt(player, scNum, game, event);
            if (player.getStrategicCC() > 0) {
                ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "followed **Construction**");
            }
            String message = ButtonHelperSCs.deductCC(game, player, scNum);
            if (game.isFowMode()) {
                ButtonHelperSCs.reactToStrategyCardMessage(game, player, scNum, message);
            } else {
                ReactionService.addReaction(event, game, player, message);
            }
        }
        List<Button> buttons = new ArrayList<>();
        if (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech") > 3) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged() + " you have all your mechs out and can't DEPLOY more.");
            return;
        }
        for (String planet : player.getPlanetsAllianceMode()) {
            buttons.add(Buttons.green(
                    "titansConstructionMechDeployStep2_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        String msg = player.getRepresentationUnfogged()
                + ", please choose the planet that you wish to drop 1 mech and 1 infantry on.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("mahactStealCC_")
    public static void mahactStealCC(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String color = buttonID.replace("mahactStealCC_", "");
        String ident = player.getRepresentation(true, false);

        String location = player.hasAbility("primacy") ? "Primacy ability" : "fleet pool";
        if (!player.getMahactCC().contains(color)) {
            MahactTokenService.addMahactToken(game, player, color);
            Helper.isCCCountCorrect(game, color);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    ident + " added a " + color + " command token to their " + location + ".");
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    ident + " already had a " + color + " command token in their " + location + ".");
        }
        CommanderUnlockCheckService.checkPlayer(player, "mahact");

        if (ButtonHelper.isLawInPlay(game, "regulations") && player.getEffectiveFleetCC() > 4) {
            var buttons = ButtonHelper.getLoseFleetCCButtons(player);
            String msg = player.getRepresentation() + ", reminder that _Fleet Regulations_ is a";
            msg += " law in play, which is limiting fleet pool to 4 command tokens.";
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("nekroStealTech_")
    public static void nekroStealTech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String trueIdentity = player.getRepresentation();
        String faction = buttonID.replace("nekroStealTech_", "");
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) {
            return;
        }
        List<String> potentialTech = new ArrayList<>();
        game.setComponentAction(true);
        potentialTech = ButtonHelperAbilities.getPossibleTechForNekroToGainFromPlayer(player, p2, potentialTech, game);
        List<Button> buttons = ButtonHelperAbilities.getButtonsForPossibleTechForNekro(player, potentialTech, game);
        if (player.hasUnlockedBreakthrough("nekrobt")
                && !game.playerHasLeaderUnlockedOrAlliance(p2, "bastioncommander")) {
            if (!game.getStoredValue("valefarZ").contains(p2.getFaction())) {
                String vfzID = player.factionButtonChecker() + "valefarZ_" + p2.getFaction();
                buttons.add(Buttons.blue(
                        vfzID, Msg.of("common.faction.flagship.button"), Lang.of(game), p2.getFactionEmoji()));
            }
        }

        if (p2.getPromissoryNotesInPlayArea().contains("antivirus")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    trueIdentity
                            + ", the other player has _Antivirus_, so you cannot gain a technology from this combat.");
        } else if (!buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    trueIdentity + ", please choose which of your opponent's technologies you wish to copy.",
                    buttons);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    trueIdentity + ", there are no technologies left for you to copy <sad Nekro noises>.");
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("titansConstructionMechDeployStep2_")
    public static void handleTitansConstructionMechDeployStep2(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 mech " + planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planet);
        String msg = player.getRepresentationUnfogged() + " deployed 1 mech and 1 infantry on "
                + Helper.getPlanetRepresentation(planet, game);
        ButtonHelper.sendMessageToRightStratThread(player, game, msg, "construction");
        if (!player.getSCs().contains(Integer.parseInt("4"))
                && !game.playerHasLeaderUnlockedOrAlliance(player, "rohdhnacommander")
                && !"te".equalsIgnoreCase(game.getStrategyCardSet().getAlias())) {
            CommandCounterHelper.addCC(event, player, tile);
            ButtonHelper.sendMessageToRightStratThread(
                    player,
                    game,
                    player.getFactionEmoji() + " placed 1 command token from reinforcements in the "
                            + Helper.getPlanetRepresentation(planet, game) + " system.",
                    "construction");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void checkForStymie(Game game, Player activePlayer, Tile tile) {
        for (Player p2 : ButtonHelper.getOtherPlayersWithUnitsInTheSystem(activePlayer, game, tile)) {
            if ((p2.getPromissoryNotes().containsKey("stymie") && game.getPNOwner("stymie") != p2)
                    || p2.hasTech("tf-stymie")) {
                String msg = p2.getRepresentationUnfogged() + ", you have the opportunity to _Stymie_ "
                        + activePlayer.getFactionEmojiOrColor() + ".";
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "stymiePlayerStep1_" + activePlayer.getFaction(),
                        Msg.of("common.faction.stymie.button"),
                        Lang.of(game)));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
            }
        }
    }

    @ButtonHandler("stymiePlayerStep1_")
    public static void resolveStymiePlayerStep1(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player activePlayer = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String msg = player.getRepresentationUnfogged() + ", please choose the system in which you wish to _Stymie_.";
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (!tile.getPosition().equalsIgnoreCase(game.getActiveSystem())
                    && !tile.isHomeSystem(game)
                    && !CommandCounterHelper.hasCC(event, activePlayer.getColor(), tile)) {
                buttons.add(Buttons.green(
                        "stymiePlayerStep2_" + activePlayer.getFaction() + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (!game.isTwilightsFallMode()) {
            PromissoryNoteHelper.resolvePNPlay("stymie", player, game, event);
        }
    }

    @ButtonHandler("stymiePlayerStep2_")
    public static void resolveStymiePlayerStep2(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String pos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        CommandCounterHelper.addCC(event, p2, tile);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                player.getRepresentationUnfogged() + ", you _Stymie_'d the system: "
                        + tile.getRepresentationForButtons(game, player) + ".",
                p2,
                p2.getRepresentationUnfogged() + ", you were _Stymie_'d in system: "
                        + tile.getRepresentationForButtons(game, p2) + ".",
                player.getRepresentationUnfogged() + " has _Stymie_'d " + p2.getRepresentationUnfogged()
                        + " in the system: " + tile.getRepresentationForButtons(game, player) + ".");
    }

    public static void offerASNButtonsStep1(Game game, Player player, String warfareOrTactical) {
        String msg = player.getRepresentationUnfogged()
                + ", you may have the ability to use _Agency Supply Network_. Please choose the system you wish to build out of, or decline."
                + " _Agency Supply Network_ cannot trigger off of itself, which isn't tracked by the bot; if this is the case, please decline.";
        List<Button> buttons = new ArrayList<>();
        Set<Tile> tiles = ButtonHelper.getTilesOfUnitsWithProduction(player, game);
        for (Tile tile : tiles) {
            buttons.add(Buttons.green(
                    "asnStep2_" + tile.getPosition() + "_" + warfareOrTactical, tile.getRepresentation()));
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("asnStep2_")
    public static void resolveASNStep2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        String msg = player.getFactionEmoji() + " is resolving _Agency Supply Network_ in tile "
                + tile.getRepresentation() + ".";
        game.setStoredValue("ASN" + player.getFaction(), "used");
        String warfareOrTactical = buttonID.split("_")[2];
        ButtonHelper.sendMessageToRightStratThread(player, game, msg, warfareOrTactical);
        List<Button> buttons;
        buttons = Helper.getPlaceUnitButtons(event, player, game, tile, warfareOrTactical + "asn", "place");
        String message = player.getRepresentation()
                + ", please use the buttons to produce."
                + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile, true);
        if (!game.isFowMode()) {
            MessageHelper.sendSpendSummaryToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
        } else {
            MessageHelper.sendSpendSummaryToChannelWithButtons(player.getPrivateChannel(), message, buttons);
        }
        if (player.hasUnit("tf-productionbiomes")
                && ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)
                        .contains(tile)
                && player.getStrategicCC() > 0) {
            String msg2 = player.getRepresentation()
                    + ", you have the Production Biomes spacedock unit upgrade, and so may spend a command counter to gain 4 trade goods that you can spend on this build."
                    + " If you do, you will also choose another player, who will gain 2 trade goods.";
            List<Button> buttons2 = new ArrayList<>();
            buttons2.add(Buttons.USE_PRODUCTION_BIOMES);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg2, buttons2);
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static boolean somebodyHasThisRelic(Game game, String relic) {
        for (Player player : game.getRealPlayers()) {
            if (player.hasRelic(relic)) {
                return true;
            }
        }
        return false;
    }

    private static Player findPNOwner(String pn, Game game) {
        for (Player player : game.getRealPlayers()) {
            if (player.ownsPromissoryNote(pn)) {
                return player;
            }
        }
        return null;
    }

    private static void delete(ButtonInteractionEvent event) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("saarMechRes_")
    public static void placeSaarMech(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String msg = player.getFactionEmoji() + " paid 1 trade good " + player.gainTG(-1) + " to place 1 mech on "
                + Helper.getPlanetRepresentation(planet, game) + ".";
        delete(event);
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "mech " + planet);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    @ButtonHandler("getKeleresTechOptions")
    public static void offerKeleresStartingTech(Player player, Game game, ButtonInteractionEvent event) {
        List<String> techToGain = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            techToGain = ButtonHelperAbilities.getPossibleTechForNekroToGainFromPlayer(player, p2, techToGain, game);
        }
        List<Button> techs = new ArrayList<>();
        for (String tech : techToGain) {
            if (Mapper.getTech(AliasHandler.resolveTech(tech))
                    .getFaction()
                    .orElse("")
                    .isEmpty()) {
                techs.add(Buttons.green(
                        player.factionButtonChecker() + "getTech_"
                                + Mapper.getTech(tech).getAlias() + "__noPay",
                        Mapper.getTech(tech).getName()));
            }
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<Button> techs2 = new ArrayList<>(techs);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please use the buttons to gain a technology the other players have.",
                techs);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please use the buttons to gain another technology the other players have.",
                techs2);
    }

    public static void offerArgentStartingTech(Player player) {
        List<String> techToGain = new ArrayList<>();
        techToGain.add("st");
        techToGain.add("nm");
        techToGain.add("ps");
        List<Button> techs = new ArrayList<>();
        for (String tech : techToGain) {
            if (Mapper.getTech(AliasHandler.resolveTech(tech))
                    .getFaction()
                    .orElse("")
                    .isEmpty()) {
                techs.add(Buttons.green(
                        player.factionButtonChecker() + "getTech_"
                                + Mapper.getTech(tech).getAlias() + "__noPay",
                        Mapper.getTech(tech).getName()));
            }
        }
        List<Button> techs2 = new ArrayList<>(techs);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please use the buttons to choose one of the 3 starting Argent technologies.",
                techs);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please use the buttons to choose another of the 3 starting Argent technologies.",
                techs2);
    }

    public static void offerWinnuStartingTech(Player player) {
        List<String> techToGain = new ArrayList<>();
        techToGain.add("st");
        techToGain.add("nm");
        techToGain.add("ps");
        techToGain.add("amd");
        techToGain.add("det");
        techToGain.add("aida");
        techToGain.add("pa");
        techToGain.add("sdn");
        List<Button> techs = new ArrayList<>();
        for (String tech : techToGain) {
            if (!player.getTechs().contains(tech)) {
                techs.add(Buttons.green(
                        player.factionButtonChecker() + "getTech_"
                                + Mapper.getTech(tech).getAlias() + "__noPay",
                        Mapper.getTech(tech).getName()));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please use the buttons to get a technology.",
                techs);
    }

    public static void offerSpyNetOptions(Player player) {
        String msg = player.getRepresentation()
                + ", you have a choice now as to how you wish to resolve _Spy Net_. You may either look at all of the action cards in the Yssaril player's hand, or"
                + " (usually by prearrangement with the Yssaril player), you may allow the Yssaril player to choose an action card to give you.";
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("spyNetPlayerChooses", Msg.of("common.faction.choose.button"), Lang.of(player)));
        buttons.add(Buttons.green("spyNetYssarilChooses", Msg.of("common.faction.delegate.button"), Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("spyNetYssarilChooses")
    public static void resolveSpyNetYssarilChooses(Player player, Game game, ButtonInteractionEvent event) {
        Player yssaril = findPNOwner("spynet", game);
        String buttonID = "transact_ACs_" + player.getFaction();
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.sentYssarilButtonsSoThey"),
                                Lang.of(game),
                                game));
        TransactionHelper.resolveSpecificTransButtonsOld(game, yssaril, buttonID, event);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("spyNetPlayerChooses")
    public static void resolveSpyNetPlayerChooses(Player player, Game game, ButtonInteractionEvent event) {
        Player yssaril = findPNOwner("spynet", game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Texts.getBean().render(Msg.of("common.game.takeAction"), Lang.of(game), game),
                ActionCardHelper.getToBeStolenActionCardButtons(yssaril));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("returnFFToSpace_")
    public static void returnFightersToSpace(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder instanceof Planet) {
                if (unitHolder.getUnitCount(UnitType.Fighter, player.getColor()) > 0) {
                    int numff = unitHolder.getUnitCount(UnitType.Fighter, player.getColor());
                    AddUnitService.addUnits(event, tile, game, player.getColor(), numff + " ff");
                    RemoveUnitService.removeUnits(
                            event, tile, game, player.getColor(), numff + " ff " + unitHolder.getName());
                }
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji() + " put all fighters in tile " + pos + " back into space");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static List<Button> getTradePlanetsWithHacanMechButtons(Player hacan, Player receiver, Game game) {
        List<Button> buttons = new ArrayList<>();
        if (!hacan.hasUnit("hacan_mech")) {
            return buttons;
        }
        for (String planet : hacan.getPlanetsAllianceMode()) {
            if (planet.contains("custodia")
                    || planet.contains("ghoti")
                    || ButtonHelper.getUnitHolderFromPlanetName(planet, game) == null) {
                continue;
            }
            if (ButtonHelper.getUnitHolderFromPlanetName(planet, game).getUnitCount(UnitType.Mech, hacan.getColor())
                    > 0) {
                buttons.add(Buttons.gray(
                        "hacanMechTradeStepOne_" + planet + "_" + FoWHelper.factionOrColorForButtonId(receiver),
                        Helper.getPlanetRepresentation(planet, game)));
            }
        }
        return buttons;
    }

    public static List<Button> getRaghsCallButtons(Player player, Game game, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        Player saar = game.getPNOwner("ragh");
        saar = saar == null ? game.getPNOwner("sigma_raghs_call") : saar;
        if (saar == player || tile == null) {
            return buttons;
        }
        for (UnitHolder uH : tile.getUnitHolders().values()) {
            if (uH instanceof Planet && FoWHelper.playerHasUnitsOnPlanet(saar, tile, uH.getName())) {
                buttons.add(Buttons.gray(
                        "raghsCallStepOne_" + uH.getName(),
                        "Ragh's Call on " + Helper.getPlanetRepresentation(uH.getName(), game)));
            }
        }
        return buttons;
    }

    @ButtonHandler("rollForAmbush_")
    public static void rollAmbush(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        UnitHolder space = tile.getUnitHolders().get("space");
        int numCruisers = Math.min(2, space.getUnitCount(UnitType.Cruiser, player.getColor()));
        int remaining = 2 - numCruisers;
        int numDestroyers = Math.min(remaining, space.getUnitCount(UnitType.Destroyer, player.getColor()));

        String result = player.getFactionEmojiOrColor() + " rolling for **Ambush**:\n";

        // Actually roll for each unit
        int totalHits = 0;
        StringBuilder resultBuilder = new StringBuilder(result);
        Map<UnitModel, Integer> playerUnits =
                CombatRollService.getUnitsInCombat(tile, space, player, event, CombatRollType.combatround, game);
        for (Map.Entry<UnitModel, Integer> entry : playerUnits.entrySet()) {
            UnitModel unit = entry.getKey();
            int numOfUnit;
            if ("cruiser".equalsIgnoreCase(unit.getBaseType()) || "destroyer".equalsIgnoreCase(unit.getBaseType())) {
                if ("cruiser".equalsIgnoreCase(unit.getBaseType())) {
                    numOfUnit = numCruisers;
                } else {
                    numOfUnit = numDestroyers;
                }
                if (numOfUnit < 1) {
                    continue;
                }
                int toHit = unit.getCombatDieHitsOnForAbility(CombatRollType.combatround, player);
                int modifierToHit = 0;
                int extraRollsForUnit = 0;
                int numRollsPerUnit = 1;
                int numRolls = (numOfUnit * numRollsPerUnit) + extraRollsForUnit;
                List<Die> resultRolls = DiceHelper.rollDice(toHit - modifierToHit, numRolls);
                player.setExpectedHitsTimes10(
                        player.getExpectedHitsTimes10() + (numRolls * (11 - toHit + modifierToHit)));
                int hitRolls = DiceHelper.countSuccesses(resultRolls);
                totalHits += hitRolls;
                String unitRoll = CombatMessageHelper.displayUnitRoll(
                        unit,
                        toHit,
                        modifierToHit,
                        numOfUnit,
                        numRollsPerUnit,
                        extraRollsForUnit,
                        resultRolls,
                        hitRolls);
                resultBuilder.append(unitRoll);
            }
        }
        result = resultBuilder.toString();
        result += CombatMessageHelper.displayHitResults(totalHits);
        player.setActualHits(player.getActualHits() + totalHits);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), result);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        if (totalHits > 0 && !game.isFowMode()) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player || player.getAllianceMembers().contains(p2.getFaction())) {
                    continue;
                }
                if (FoWHelper.playerHasShipsInSystem(p2, game.getTileFromPositionOrAlias(game.getActiveSystem()))) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.red(
                            "getDamageButtons_" + game.getActiveSystem() + "_spacecombat",
                            Msg.of("common.faction.hits.button"),
                            Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            p2.getRepresentation() + ", please use the buttons to assign the hit"
                                    + (totalHits == 1 ? "" : "s") + ".",
                            buttons);
                }
            }
        }
    }

    public static void rollForBelkoseaPN(Player player) {
        String result = player.getFactionEmojiOrColor() + " rolling for _Mercenary Sortie_:\n";
        // Actually roll for each unit
        int totalHits = 0;
        StringBuilder resultBuilder = new StringBuilder(result);

        int toHit = 8;
        int modifierToHit = 0;
        int extraRollsForUnit = 0;
        int numRollsPerUnit = 1;
        int numRolls = 3;
        List<Die> resultRolls = DiceHelper.rollDice(toHit - modifierToHit, numRolls);
        player.setExpectedHitsTimes10(player.getExpectedHitsTimes10() + (numRolls * (11 - toHit + modifierToHit)));
        int hitRolls = DiceHelper.countSuccesses(resultRolls);
        totalHits += hitRolls;
        String unitRoll = CombatMessageHelper.displayUnitRoll(
                Player.getUnitByID("belkosea_flagship"),
                toHit,
                modifierToHit,
                1,
                numRollsPerUnit,
                extraRollsForUnit,
                resultRolls,
                hitRolls);
        resultBuilder.append(unitRoll);

        result = resultBuilder.toString();
        result += CombatMessageHelper.displayHitResults(totalHits);
        player.setActualHits(player.getActualHits() + totalHits);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                result
                        + "\nPlease assign any hits using the \"Assign Hits\" button in the combat thread. Remember these hits only apply against infantry or fighters.");
    }

    public static void checkForNaaluPN(Game game) {
        game.setStoredValue("Play Naalu PN", "");
        for (Player player : game.getRealPlayers()) {
            boolean naalu = false;
            for (String pn : player.getPromissoryNotes().keySet()) {
                if ("gift".equalsIgnoreCase(pn) && !player.ownsPromissoryNote("gift")) {
                    naalu = true;
                }
            }
            if (naalu) {
                String msg = player.getRepresentation()
                        + ", you have the option to pre-play _Gift of Prescience_."
                        + " _Gift of Prescience_ is an awkward timing window for async, so if you intend to play it, it's best to pre-play it now."
                        + "Feel free to ignore this message if you don't intend to play it any time soon.";
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "resolvePreassignment_Play Naalu PN",
                        Msg.of("common.faction.prescience.button"),
                        Lang.of(game)));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
            }
        }
    }

    @ButtonHandler("tnelisDeploy_")
    public static void tnelisDeploy(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "1 mech " + planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " deployed 1 Daedalon (Tnelis mech) on "
                        + Helper.getPlanetRepresentation(planet, game) + ".");
        List<Player> players = ButtonHelper.getPlayersWithUnitsOnAPlanet(game, game.getTileFromPlanet(planet), planet);
        if (players.size() > 1) {
            StartCombatService.startGroundCombat(
                    players.get(0),
                    players.get(1),
                    game,
                    event,
                    ButtonHelper.getUnitHolderFromPlanetName(planet, game),
                    game.getTileFromPlanet(planet));
        }
        List<Button> options = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        options.add(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + ", please pay 3 resources for the mech.",
                options);
    }

    @ButtonHandler("rohdhnaDeploy_")
    public static void rohdhnaDeploy(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];

        if (!"space".equalsIgnoreCase(planet)) {
            AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "1 mech " + planet);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getFactionEmoji() + " deployed 1 mech on " + Helper.getPlanetRepresentation(planet, game)
                            + ".");
        } else {
            Tile tile = game.getTileByPosition(buttonID.split("_")[2]);
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 mech ");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getFactionEmoji() + " deployed 1 mech in the space area of " + tile.getRepresentation()
                            + ".");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    /** {@code origPlanet} is embedded in the prefix itself, so each origin needs its own spec instance. */
    private static PlanetTargetSpec raghsCallSpec(Game game, String origPlanet) {
        return PlanetTargetSpec.of("raghsCallStepTwo_" + origPlanet)
                .where(p -> !"triad".equalsIgnoreCase(p.getName())
                        && !p.isSpaceStation(game)
                        && !p.getName().equalsIgnoreCase(origPlanet));
    }

    @ButtonHandler("raghsCallStepOne_")
    public static void resolveRaghsCallStepOne(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String origPlanet = buttonID.split("_")[1];
        List<Button> buttons = new ArrayList<>();
        // Resolve the note's owner BEFORE playing it. resolvePNPlay dereferences that owner, so with the
        // note not in play this threw an NPE instead of coming to nothing.
        Player saar = game.getPNOwner("ragh");
        saar = saar == null ? game.getPNOwner("sigma_raghs_call") : saar;
        if (saar == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Stream.of("ragh", "sigma_raghs_call")
                .filter(player::hasPlayablePromissoryInHand)
                .findFirst()
                .ifPresent(pnID -> PromissoryNoteHelper.resolvePNPlay(pnID, player, game, event));
        if (game.isFowMode()) {
            // The note was traded consensually, but playing it is unilateral - listing every planet its
            // owner holds is not part of the bargain. Offer the planets this player already knows about.
            buttons = PlanetTargetService.targetButtons(game, player, raghsCallSpec(game, origPlanet), buttons);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    player.getRepresentationUnfogged()
                            + ", please choose which planet to relocate the Saar ground forces to.",
                    buttons);
            return;
        }
        for (String planet : saar.getPlanetsAllianceMode()) {
            if ("triad".equalsIgnoreCase(planet)
                    || game.getUnitHolderFromPlanet(planet) == null
                    || (game.getUnitHolderFromPlanet(planet) != null
                            && game.getUnitHolderFromPlanet(planet).isSpaceStation())) {
                continue;
            }
            if (!planet.equalsIgnoreCase(origPlanet)) {
                buttons.add(Buttons.gray(
                        "raghsCallStepTwo_" + origPlanet + "_" + planet,
                        "Relocate to " + Helper.getPlanetRepresentation(planet, game)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose which planet to relocate the Saar ground forces to.",
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("hacanMechTradeStepOne_")
    public static void resolveHacanMechTradeStepOne(
            Player hacan, Game game, ButtonInteractionEvent event, String buttonID) {
        String origPlanet = buttonID.split("_")[1];
        String receiverFaction = buttonID.split("_")[2];
        List<Button> buttons = new ArrayList<>();
        for (String planet : hacan.getPlanetsAllianceMode()) {
            if (game.getUnitHolderFromPlanet(planet) == null
                    || game.getUnitHolderFromPlanet(planet).isSpaceStation()) {
                continue;
            }
            if (!planet.equalsIgnoreCase(origPlanet)) {
                buttons.add(Buttons.gray(
                        "hacanMechTradeStepTwo_" + origPlanet + "_" + receiverFaction + "_" + planet,
                        "Relocate to " + Helper.getPlanetRepresentation(planet, game)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                hacan.getCorrectChannel(),
                hacan.getRepresentationUnfogged() + "Please choose which planet to relocate your units to.",
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("productionBiomes_")
    public static void resolveProductionBiomesStep2(
            Player hacan, Game game, ButtonInteractionEvent event, String buttonID) {
        Player player = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (player == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.buttonHelperFactionSpecific.couldNotResolveTargetPlayer"),
                                    Lang.of(game),
                                    game));
            return;
        }
        int oldTg = player.getTg();
        player.setTg(oldTg + 2);
        String message = player.getRepresentation() + " gained 2 trade goods due to " + FactionEmojis.Hacan
                + "_Production Biomes_ (" + oldTg + "->" + player.getTg() + ").";
        FoWHelper.notifyPlayerAndAffectedInFog(game, player, hacan, message);
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 2);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void resolveProductionBiomesStep1(Player hacan, Game game, GenericInteractionCreateEvent event) {
        int oldStratCC = hacan.getStrategicCC();
        if (oldStratCC < 1) {
            MessageHelper.sendMessageToChannel(
                    hacan.getCorrectChannel(),
                    hacan.getFactionEmoji() + " did not have any command tokens in their strategy pool. #rejected");
            return;
        }

        int oldTg = hacan.getTg();
        hacan.setTg(oldTg + 4);
        hacan.setStrategicCC(oldStratCC - 1);
        ButtonHelperCommanders.resolveMuaatCommanderCheck(hacan, game, event);
        MessageHelper.sendMessageToChannel(
                hacan.getCorrectChannel(),
                hacan.getFactionEmoji() + " spent a command token from their strategy pool to gain 4 trade goods ("
                        + oldTg + "->" + hacan.getTg() + ").");
        ButtonHelperAbilities.pillageCheck(hacan, game);
        ButtonHelperAgents.resolveArtunoCheck(hacan, 4);

        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == hacan) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("productionBiomes_" + p2.getFaction(), "gray", p2));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                hacan.getCorrectChannel(),
                hacan.getRepresentationUnfogged() + ", please choose who should get the two trade goods.",
                buttons);
    }

    @ButtonHandler("startQDN")
    public static void resolveQuantumDataHubNodeStep1(Player hacan, Game game, ButtonInteractionEvent event) {
        hacan.exhaustTech("qdn");
        int oldStratCC = hacan.getStrategicCC();
        if (oldStratCC < 1) {
            MessageHelper.sendMessageToChannel(
                    hacan.getCorrectChannel(),
                    hacan.getFactionEmoji() + " has no tokens in their strategy pool. #rejected");
            return;
        }

        hacan.setStrategicCC(oldStratCC - 1);
        ButtonHelperCommanders.resolveMuaatCommanderCheck(hacan, game, event);

        MessageHelper.sendMessageToChannel(
                hacan.getCorrectChannel(),
                hacan.getFactionEmoji() + " spent 3 trade goods and a command token from their strategy pool"
                        + hacan.gainTG(-3) + ".");

        List<Button> buttons = getSwapSCButtons(game, "qdn", hacan);
        MessageHelper.sendMessageToChannelWithButtons(
                hacan.getCorrectChannel(),
                hacan.getRepresentationUnfogged() + ", please choose who you wish to swap strategy cards with.",
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static List<Button> getSwapSCButtons(Game game, String type, Player hacan) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == hacan || ("qdn".equals(type) && !MegagameGroupService.allowsTarget(game, hacan, p2))) {
                continue;
            }
            if (p2.getSCs().size() > 1) {
                buttons.add(FoWHelper.fogSafeTargetButton(
                        "selectBeforeSwapSCs_" + p2.getFaction() + "_" + type, "gray", p2));
            } else {
                buttons.add(FoWHelper.fogSafeTargetButton(
                        "swapSCs_" + p2.getFaction() + "_" + type + "_"
                                + p2.getSCs().toArray()[0] + "_"
                                + hacan.getSCs().toArray()[0],
                        "gray",
                        p2));
            }
        }
        return buttons;
    }

    @ButtonHandler("selectBeforeSwapSCs_")
    public static void resolveSelectedBeforeSwapSC(Player player, Game game, String buttonID) {
        String type = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.game.secondManual"), Lang.of(game), game));
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Integer sc : p2.getSCs()) {
            for (Integer sc2 : player.getSCs()) {
                buttons.add(Buttons.gray(
                        "swapSCs_" + p2.getFaction() + "_" + type + "_" + sc + "_" + sc2,
                        "Swap " + Helper.getSCName(sc2, game) + " with " + Helper.getSCName(sc, game) + "."));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose which strategy card you wish to swap with.",
                buttons);
    }

    @ButtonHandler("swapSCs_")
    public static void resolveSwapSC(Player player1, Game game, ButtonInteractionEvent event, String buttonID) {
        String type = buttonID.split("_")[2];
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (player2 == null) {
            MessageHelper.sendMessageToChannel(
                    player1.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.game.secondManual"), Lang.of(game), game));
            return;
        }

        if ("qdn".equalsIgnoreCase(type)) {
            ButtonHelperAbilities.pillageCheck(player2, game);
            MessageHelper.sendMessageToChannel(
                    player2.getCorrectChannel(),
                    player2.getFactionEmoji()
                            + " gained 3 consolation trade goods from having their strategy card stolen via _Quantum Datahub Node_ "
                            + player2.gainTG(3, true) + ".");
        }

        int player1SC = Integer.parseInt(buttonID.split("_")[4]);
        int player2SC = Integer.parseInt(buttonID.split("_")[3]);
        player1.addSC(player2SC);
        player1.removeSC(player1SC);
        player2.addSC(player1SC);
        player2.removeSC(player2SC);
        String sb = player1.getRepresentation() + " swapped strategy card with " + player2.getRepresentation() + ".\n"
                + "> "
                + player2.getRepresentationNoPing() + CardEmojis.getSCFrontFromInteger(player2SC) + " :arrow_right: "
                + CardEmojis.getSCFrontFromInteger(player1SC) + "\n" + "> "
                + player1.getRepresentationNoPing() + CardEmojis.getSCFrontFromInteger(player1SC) + " :arrow_right: "
                + CardEmojis.getSCFrontFromInteger(player2SC) + "\n";
        MessageHelper.sendMessageToChannel(player2.getCorrectChannel(), sb);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        StartPhaseService.startActionPhase(event, game, false);
    }

    @ButtonHandler("raghsCallStepTwo_")
    public static void resolveRaghsCallStepTwo(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        // origPlanet leads both shapes this id can take - "<origPlanet>_<newPlanet>" for a real target and
        // "<origPlanet>page<N>" for a nav press - so it has to be read before telling which one this is.
        String afterPrefix = buttonID.replace("raghsCallStepTwo_", "");
        Matcher pageMatch = Pattern.compile(RegexHelper.pageRegex()).matcher(afterPrefix);
        String origPlanetForSpec = pageMatch.find()
                ? afterPrefix.substring(0, pageMatch.start())
                : afterPrefix.split("_")[0];
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, raghsCallSpec(game, origPlanetForSpec)))
            return;

        String origPlanet = buttonID.split("_")[1];
        String newPlanet = buttonID.split("_")[2];
        Player saar = game.getPNOwner("ragh");
        saar = saar == null ? game.getPNOwner("sigma_raghs_call") : saar;
        UnitHolder oriPlanet = ButtonHelper.getUnitHolderFromPlanetName(origPlanet, game);
        // newPlanet is now blind-typed-reachable, so it need not be on the map, and it must still satisfy
        // the builder's rules. Bail before removing anything from the origin planet - the units would
        // otherwise be destroyed on the way to a destination that does not exist.
        Planet destination = ButtonHelper.getUnitHolderFromPlanetName(newPlanet, game);
        // Whose planet it is, is hidden state, so it cannot narrow the fog list - it is checked here. The
        // non-fog builder already restricts to saar.getPlanetsAllianceMode(), so this changes nothing there.
        boolean saarOrAlly = saar != null && saar.getPlanetsAllianceMode().contains(newPlanet);
        // Match whichever builder produced this button: the fog spec filters on isSpaceStation(game), the
        // non-fog loop on isSpaceStation(). They differ - the game-arg overload also counts a Gledge Core
        // planet in Twilight DS - so using one unconditionally would fizzle a destination the other offered.
        boolean spaceStation = destination != null
                && (game.isFowMode() ? destination.isSpaceStation(game) : destination.isSpaceStation());
        if (saar == null
                || oriPlanet == null
                || destination == null
                || !saarOrAlly
                || spaceStation
                || "triad".equalsIgnoreCase(newPlanet)
                || newPlanet.equalsIgnoreCase(origPlanet)) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Map<UnitKey, Integer> units = new HashMap<>(oriPlanet.getUnits());
        for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
            UnitKey unitKey = unitEntry.getKey();
            UnitModel unit = saar.getUnitFromUnitKey(unitKey);
            if (saar.unitBelongsToPlayer(unitKey) && unit.getIsGroundForce()) {
                String unitName = unitKey.unitName();
                int amount = unitEntry.getValue();
                RemoveUnitService.removeUnits(
                        event,
                        game.getTileFromPlanet(origPlanet),
                        game,
                        saar.getColor(),
                        amount + " " + unitName + " " + origPlanet);
                AddUnitService.addUnits(
                        event,
                        game.getTileFromPlanet(newPlanet),
                        game,
                        saar.getColor(),
                        amount + " " + unitName + " " + newPlanet);
            }
        }
        String ident = player.getFactionEmojiOrColor();
        String message2 = ident + " moved the ground forces on the planet "
                + Helper.getPlanetRepresentation(origPlanet, game) + " to "
                + Helper.getPlanetRepresentation(newPlanet, game) + ".";
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(player.getPrivateChannel(), message2);
            MessageHelper.sendMessageToChannel(saar.getPrivateChannel(), message2);
        } else {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message2);
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("hacanMechTradeStepTwo_")
    public static void resolveHacanMechTradeStepTwo(
            Player hacan, Game game, ButtonInteractionEvent event, String buttonID) {
        String origPlanet = buttonID.split("_")[1];
        String receiverFaction = buttonID.split("_")[2];
        String newPlanet = buttonID.split("_")[3];
        Player p2 = game.getPlayerFromColorOrFaction(receiverFaction);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    hacan.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.game.secondManual"), Lang.of(game), game));
            return;
        }

        UnitHolder oriPlanet = ButtonHelper.getUnitHolderFromPlanetName(origPlanet, game);
        UnitHolder newPlan = game.getUnitHolderFromPlanet(newPlanet);
        for (UnitKey key : oriPlanet.getUnitKeys()) {
            if (!key.getColor().equalsIgnoreCase(hacan.getColor())) {
                continue;
            }
            int amt = oriPlanet.getUnitCount(key);
            var removed = oriPlanet.removeUnit(key, amt);
            if (newPlan != null) {
                newPlan.addUnitsWithStates(key, removed);
            }
        }

        AddPlanetService.addPlanet(p2, origPlanet, game, event, false);

        List<Button> goAgainButtons = new ArrayList<>();
        Button button =
                Buttons.gray("transactWith_" + p2.getColor(), Msg.of("common.faction.more.button"), Lang.of(game));
        Button done = Buttons.gray(
                "finishTransaction_" + p2.getColor(), Msg.of("common.faction.finish.button"), Lang.of(game));
        String ident = hacan.getFactionEmojiOrColor();
        String message2 = ident + " traded the planet " + Helper.getPlanetRepresentation(origPlanet, game)
                + " to " + p2.getFactionEmojiOrColor()
                + " and relocated the units to " + Helper.getPlanetRepresentation(newPlanet, game) + ".";
        goAgainButtons.add(button);
        goAgainButtons.add(done);
        goAgainButtons.add(Buttons.green(
                "demandSomething_" + p2.getColor(), Msg.of("common.faction.return.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannel(hacan.getCorrectChannel(), message2);
        if (!TransactionHelper.useNewTransactionModel(game)) {
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        hacan.getPrivateChannel(),
                        ident + ", please use the buttons to complete this transaction.",
                        goAgainButtons);
                MessageHelper.sendMessageToChannel(p2.getPrivateChannel(), message2);
            } else {

                MessageHelper.sendMessageToChannelWithButtons(
                        game.getMainGameChannel(),
                        ident + ", please use the buttons to complete this transaction.",
                        goAgainButtons);
            }
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("cabalRelease_")
    public static void resolveReleaseButton(Player cabal, Game game, String buttonID, ButtonInteractionEvent event) {
        String faction = buttonID.split("_")[1];
        Player player = game.getPlayerFromColorOrFaction(faction);
        if (player == null) {
            MessageHelper.sendMessageToChannel(
                    cabal.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.game.secondManual"), Lang.of(game), game));
            return;
        }

        String unit = buttonID.split("_")[2];
        RemoveUnitService.removeUnits(event, cabal.getNomboxTile(), game, player.getColor(), unit);
        if ("infantry".equals(unit) || "fighter".equals(unit)) {
            MessageHelper.sendMessageToChannel(
                    cabal.getCorrectChannel(),
                    cabal.getRepresentationUnfogged() + ", you released 1 " + unit + " token from your prison.");
        } else if (cabal == player) {
            MessageHelper.sendMessageToChannel(
                    cabal.getCorrectChannel(),
                    cabal.getRepresentationUnfogged() + ", you released 1 of your own " + unit + " from your prison.");
        } else if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    cabal.getCorrectChannel(),
                    cabal.getRepresentationUnfogged() + ", you released 1 " + player.getFactionEmojiOrColor() + " "
                            + unit + " from your prison.");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + ", a " + unit + " of yours has been released from prison.");
        } else {
            MessageHelper.sendMessageToChannel(
                    cabal.getCorrectChannel(),
                    cabal.getRepresentationUnfogged() + ", you released 1 " + unit
                            + " from your prison and returned it to " + player.getRepresentationUnfogged() + ".");
        }
        if (!cabal.getNomboxTile()
                .getUnitHolders()
                .get("space")
                .getUnits()
                .containsKey(Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColor()))) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
        if (cabal.hasAbility("amalgamation")) {
            double existingDiscount = 0;
            if (!game.getStoredValue("amalgAmount").isEmpty()) {
                existingDiscount = Double.parseDouble(game.getStoredValue("amalgAmount"));
            }
            UnitModel uM = cabal.getUnitFromAsyncID(AliasHandler.resolveUnit(unit));
            if (uM != null) {
                double cost = uM.getCost();
                boolean regulated = ButtonHelper.isLawInPlay(game, "conscription")
                        || ButtonHelper.isLawInPlay(game, "absol_conscription");
                if (cost == 0.5 && regulated) {
                    cost = 1;
                }
                if (cost == 0.5) {
                    if (uM.getIsShip()) {
                        int numff = 0;
                        if (!game.getStoredValue("amalgFf").isEmpty()) {
                            numff = Integer.parseInt(game.getStoredValue("amalgFf"));
                        }
                        numff++;
                        if (numff % 2 == 1) {
                            cost = 1;
                        } else {
                            cost = 0;
                        }
                        game.setStoredValue("amalgFf", "" + numff);
                    } else {
                        int numff = 0;
                        if (!game.getStoredValue("amalgInf").isEmpty()) {
                            numff = Integer.parseInt(game.getStoredValue("amalgInf"));
                        }
                        numff++;
                        if (numff % 2 == 1) {
                            cost = 1;
                        } else {
                            cost = 0;
                        }
                        game.setStoredValue("amalgInf", "" + numff);
                    }
                }
                existingDiscount += cost;
                game.setStoredValue("amalgAmount", "" + existingDiscount);
            }
        }
    }

    @ButtonHandler("kolleccRelease_")
    public static void resolveKolleccReleaseButton(
            Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String unit = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        RemoveUnitService.removeUnits(event, player.getNomboxTile(), game, player.getColor(), unit);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + " put 1 captured " + unit + " in the space area of "
                        + tile.getRepresentationForButtons(game, player) + " using **Shroud of Lith** ability.");
        AddUnitService.addUnits(event, tile, game, player.getColor(), unit);
        if (!player.getNomboxTile()
                .getUnitHolders()
                .get("space")
                .getUnits()
                .containsKey(Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColor()))) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    public static void checkBlockadeStatusOfEverything(Player player, Game game, GenericInteractionCreateEvent event) {
        for (Player p2 : game.getRealPlayers()) {
            if (doesPlayerHaveAnyCapturedUnits(p2, player)) {
                if (isCabalBlockadedByPlayer(player, game, p2)) {
                    releaseAllUnits(p2, game, player, event);
                }
            }
        }
    }

    private static boolean doesPlayerHaveAnyCapturedUnits(Player cabal, Player blockader) {
        if (cabal == blockader) {
            return false;
        }
        for (UnitHolder unitHolder : cabal.getNomboxTile().getUnitHolders().values()) {
            List<UnitKey> unitKeys = new ArrayList<>(unitHolder.getUnits().keySet());
            for (UnitKey unitKey : unitKeys) {
                if (blockader.unitBelongsToPlayer(unitKey)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void releaseAllUnits(Player cabal, Game game, Player blockader, GenericInteractionCreateEvent event) {
        for (UnitHolder unitHolder : cabal.getNomboxTile().getUnitHolders().values()) {
            Map<UnitKey, Integer> units = unitHolder.getUnits();
            List<UnitKey> unitKeys = new ArrayList<>(units.keySet());
            for (UnitKey unitKey : unitKeys) {
                if (blockader.unitBelongsToPlayer(unitKey)) {
                    int amount = units.get(unitKey);
                    String unit = unitKey.unitName();
                    RemoveUnitService.removeUnits(
                            event, cabal.getNomboxTile(), game, blockader.getColor(), amount + " " + unit);
                    MessageHelper.sendMessageToChannel(
                            cabal.getCorrectChannel(),
                            cabal.getRepresentationUnfogged() + " released " + amount + " "
                                    + blockader.getFactionEmojiOrColor() + " " + unit
                                    + " from prison.");
                    if (cabal != blockader) {
                        MessageHelper.sendMessageToChannel(
                                blockader.getCorrectChannel(),
                                blockader.getRepresentationUnfogged() + " " + amount + " " + unit
                                        + " of yours was released from prison.");
                    }
                }
            }
        }
    }

    public static List<Button> getReleaseButtons(Player cabal, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder unitHolder : cabal.getNomboxTile().getUnitHolders().values()) {
            for (UnitKey unitKey : unitHolder.getUnits().keySet()) {
                for (Player player : game.getRealPlayersNNeutral()) {
                    if (player.unitBelongsToPlayer(unitKey)) {
                        String unitName = unitKey.unitName();
                        String buttonID = "cabalRelease_" + player.getFaction() + "_" + unitName;
                        if (game.isFowMode()) {
                            buttons.add(Buttons.gray(buttonID, player.getColor() + " " + unitName));
                        } else {
                            buttons.add(Buttons.gray(buttonID, unitName)
                                    .withEmoji(Emoji.fromFormatted(player.getFactionEmoji())));
                        }
                    }
                }
            }
        }
        buttons.add(Buttons.DELETE_BUTTONS);
        return buttons;
    }

    public static List<Button> getKolleccReleaseButtons(Player kollecc, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder unitHolder : kollecc.getNomboxTile().getUnitHolders().values()) {
            for (UnitKey unitKey : unitHolder.getUnits().keySet()) {
                if (kollecc.unitBelongsToPlayer(unitKey)) {
                    String unitName = unitKey.unitName();
                    String buttonID = "kolleccRelease_" + unitName;
                    buttons.add(Buttons.gray(buttonID, "Release 1  " + unitName)
                            .withEmoji(Emoji.fromFormatted(kollecc.getFactionEmoji())));
                }
            }
        }
        buttons.add(Buttons.DELETE_BUTTONS);
        return buttons;
    }

    public static List<Button> getPharadnInf2ReleaseButtons(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        boolean hasInf = false;
        for (UnitHolder unitHolder : player.getNomboxTile().getUnitHolders().values()) {
            Map<UnitKey, Integer> units = unitHolder.getUnits();
            for (Map.Entry<UnitKey, Integer> entry : units.entrySet()) {
                if (entry.getKey().unitType() == UnitType.Infantry && entry.getValue() > 0) {
                    hasInf = true;
                    break;
                }
            }
        }
        if (!hasInf) {
            return buttons;
        }
        for (String planet : player.getPlanetsAllianceMode()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "pharadnInf2Revive_" + planet, Helper.getPlanetName(planet)));
        }
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, "valhavn_monument");
        if (monumentTile != null) {
            for (Planet planet : monumentTile.getPlanetUnitHolders()) {
                String prefix = player.factionButtonChecker() + "pharadnInf2Revive_" + planet.getName();
                if (BeansMonumentHandler.isValhavnMonumentPlanet(game, player, planet.getName())
                        && buttons.stream().noneMatch(button -> prefix.equals(button.getCustomId()))) {
                    buttons.add(Buttons.green(prefix, Helper.getPlanetName(planet.getName())));
                }
            }
        }
        return buttons;
    }

    public static List<Button> getVortexerReleaseButtons(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        boolean hasInf = false;
        boolean hasFF = false;
        for (UnitHolder unitHolder : player.getNomboxTile().getUnitHolders().values()) {
            Map<UnitKey, Integer> units = unitHolder.getUnits();
            for (Map.Entry<UnitKey, Integer> entry : units.entrySet()) {
                UnitKey unitKey = entry.getKey();
                if (unitKey.unitType() == UnitType.Infantry && entry.getValue() > 0) {
                    hasInf = true;
                }
                if (unitKey.unitType() == UnitType.Fighter && entry.getValue() > 0) {
                    hasFF = true;
                }
            }
        }
        if (!hasInf && !hasFF) {
            return buttons;
        }
        for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Carrier)) {
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                if (uH instanceof Planet && !player.getPlanetsAllianceMode().contains(uH.getName())) {
                    continue;
                }
                if (uH instanceof Planet) {
                    if (hasInf) {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "vortexRevive_" + tile.getPosition() + "_infantry_"
                                        + uH.getName(),
                                "Release Infantry On " + Helper.getPlanetRepresentation(uH.getName(), game),
                                UnitEmojis.infantry));
                    }

                } else {
                    if (hasFF) {
                        buttons.add(Buttons.blue(
                                player.factionButtonChecker() + "vortexRevive_" + tile.getPosition() + "_fighter_"
                                        + uH.getName(),
                                "Release Fighter In " + tile.getRepresentationForButtons(),
                                UnitEmojis.fighter));
                    }
                    if (hasInf) {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "vortexRevive_" + tile.getPosition() + "_infantry_"
                                        + uH.getName(),
                                "Release Infantry " + tile.getRepresentationForButtons() + " Space Area",
                                UnitEmojis.infantry));
                    }
                }
            }
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Done"));
        return buttons;
    }

    @ButtonHandler("vortexRevive_")
    public static void vortexRevive_(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        String uHName = buttonID.split("_")[3];
        Tile tile = game.getTileByPosition(pos);

        int amount = 0;
        for (UnitHolder unitHolder : player.getNomboxTile().getUnitHolders().values()) {
            if ("infantry".equalsIgnoreCase(unit)) {
                amount = Math.max(amount, unitHolder.getUnitCount(UnitType.Infantry, player));
            } else {
                amount = Math.max(unitHolder.getUnitCount(UnitType.Fighter, player), amount);
            }
        }
        amount--;
        RemoveUnitService.removeUnits(event, player.getNomboxTile(), game, player.getColor(), unit);
        if ("space".equalsIgnoreCase(uHName)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationUnfogged() + " put 1 captured " + unit + " in the space area of tile " + pos
                            + " using _Vortexer_ (" + amount + " left to revive).");
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + unit);
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationUnfogged() + " put 1 captured " + unit + " on the planet of "
                            + Helper.getPlanetRepresentation(uHName, game) + " using _Vortexer_ (" + amount
                            + " left to revive).");
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + unit + " " + uHName);
        }
        // AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + unit + " " + uHName);
        if (amount == 0) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    @ButtonHandler("pharadnInf2Revive_")
    public static void pharadnInf2Revive(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        Tile tile = game.getTileFromPlanet(planet);
        RemoveUnitService.removeUnits(event, player.getNomboxTile(), game, player.getColor(), "infantry");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + " put 1 captured infantry on the planet of "
                        + Mapper.getPlanet(planet).getAutoCompleteName() + " using the Immortal II ability.");
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planet);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("capture1Pharad")
    public static void capture1Pharad(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + " captured 1 destroyed infantry via _Death Binding_.");
        AddUnitService.addUnits(event, player.getNomboxTile(), game, player.getColor(), "1 inf");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("startPharadnInfRevive")
    public static void startPharadnInfRevive(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        List<Button> buttons = getPharadnInf2ReleaseButtons(player, game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + ", please use the buttons to release an infantry onto a planet.",
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("startVortexerRevive")
    public static void startVortexerRevive(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        List<Button> buttons = getVortexerReleaseButtons(player, game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + ", please use the buttons to release infantry and fighters.",
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static boolean checkForGeneticRecombination(Player voter, Game game) {
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == voter) {
                continue;
            }
            if (p2.hasTechReady("gr")) {
                if (game.getStoredValue("Genetic Recombination " + p2.getFaction())
                        .contains(voter.getFaction())) {
                    p2.exhaustTech("gr");
                    String msg = p2.getRepresentation(false, true) + " is using _Genetic Recombination_ to force "
                            + voter.getRepresentation(false, true)
                            + " to vote a particular way. The technology has been exhausted, the owner should elaborate on which way to vote.";
                    MessageHelper.sendMessageToChannel(voter.getCorrectChannel(), msg);
                    if (voter.getFleetCC() > 0) {
                        msg = voter.getRepresentation(false, true) + " has the option to remove 1 command token";
                        msg += " from their fleet pool to ignore the effect of _Genetic Recombination_.";

                        String prefix = voter.factionButtonChecker() + "geneticRecombination_" + p2.getUserID() + "_";
                        List<Button> buttons = new ArrayList<>();
                        buttons.add(
                                Buttons.blue(prefix + "accept", Msg.of("common.faction.vote.button"), Lang.of(game)));
                        buttons.add(
                                Buttons.red(prefix + "decline", Msg.of("common.faction.fleet.button"), Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(voter.getCorrectChannel(), msg, buttons);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @ButtonHandler("geneticRecombination")
    public static void resolveGeneticRecomb(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] fields = buttonID.split("_");
        Player mahactPlayer = game.getPlayer(fields[1]);
        String choice = fields[2];
        if ("accept".equals(choice)) {
            String msg = player.getRepresentation() + " has chosen to vote for the outcome indicated by "
                    + mahactPlayer.getRepresentation() + ".";
            MessageHelper.sendMessageToChannel(event.getChannel(), msg);
        } else {
            MahactTokenService.removeFleetCC(game, player, "due to defying the will of _Genetic Recombination_");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void resolveImpressmentPrograms(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " may produce 1 ship in the explored planet system.");
        String pos = buttonID.replace("dsdihmy_", "");
        // Sling relay works for this
        List<Button> buttons = Helper.getPlaceUnitButtons(
                event, player, game, game.getTileByPosition(pos), "sling", "placeOneNDone_dontskip");
        String message = player.getRepresentation() + ", please use the buttons to produce 1 ship. \n> "
                + ButtonHelper.getListOfStuffAvailableToSpend(player, game, game.getTileByPosition(pos));
        MessageHelper.sendSpendSummaryToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void resolveVadenSCDebt(Player player, int sc, Game game, GenericInteractionCreateEvent event) {
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getSCs().contains(sc) && p2 != player && p2.hasAbility("fine_print")) {
                SendDebtService.sendDebt(player, p2, 1, Constants.VADEN_DEBT_POOL);
                CommanderUnlockCheckService.checkPlayer(p2, "vaden");
                if (game.isFowMode()) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentationUnfogged() + ", you sent 1 debt token to "
                                    + p2.getFactionEmojiOrColor()
                                    + ", for their \"Shark Loans\" pool, due to their **Fine Print** ability.");
                    MessageHelper.sendMessageToChannel(
                            p2.getCorrectChannel(),
                            p2.getRepresentationUnfogged() + ", you collected 1 debt token from "
                                    + player.getFactionEmojiOrColor()
                                    + ", for your \"Shark Loans\" pool, due to your **Fine Print** ability."
                                    + " This is technically optional, done automatically for convenience.");
                } else {
                    MessageHelper.sendMessageToChannel(
                            p2.getCorrectChannel(),
                            p2.getRepresentationUnfogged() + ", you collected 1 debt token from "
                                    + player.getRepresentationUnfogged()
                                    + ", for your \"Shark Loans\" pool, due to your **Fine Print** ability."
                                    + " This is technically optional, done automatically for convenience.");
                }
                break;
            }
        }
    }

    public static void increaseMykoMech(Game game, Player player) {
        int amount;
        if (!game.getStoredValue("mykoMech" + player.getFaction()).isEmpty()) {
            amount = Integer.parseInt(game.getStoredValue("mykoMech" + player.getFaction()));
            amount += 1;
        } else {
            amount = 1;
        }
        game.setStoredValue("mykoMech" + player.getFaction(), "" + amount);
    }

    private static void decreaseMykoMech(Game game, Player player) {
        int amount = 0;
        if (!game.getStoredValue("mykoMech" + player.getFaction()).isEmpty()) {
            amount = Integer.parseInt(game.getStoredValue("mykoMech" + player.getFaction()));
            amount -= 1;
        }
        if (amount < 0) {
            amount = 0;
        }
        game.setStoredValue("mykoMech" + player.getFaction(), "" + amount);
    }

    @ButtonHandler("resolveMykoMech")
    public static void resolveMykoMech(Player player, Game game, ButtonInteractionEvent event) {
        decreaseMykoMech(game, player);
        if (game.isTwilightsFallMode()) {
            String message = player.getRepresentation() + ", please choose a home system planet to place a mech on.";
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    message,
                    Helper.getHSPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
            int amount = 0;
            if (!game.getStoredValue("mykoMech" + player.getFaction()).isEmpty()) {
                amount = Integer.parseInt(game.getStoredValue("mykoMech" + player.getFaction()));
            }
            if (amount == 0) {
                ButtonHelper.deleteMessage(event);
            }
            return;
        }
        List<Button> buttons =
                new ArrayList<>(ButtonHelperAbilities.getPlanetPlaceUnitButtonsForMechMitosis(player, game));
        String message = player.getRepresentationUnfogged() + ", please use buttons to replace 1 infantry with 1 mech";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveMykoMechCheck(Player player, Game game) {
        if (game.getStoredValue("mykoMech" + player.getFaction()).isEmpty()) {
            return;
        }
        int amount = Integer.parseInt(game.getStoredValue("mykoMech" + player.getFaction()));
        List<Button> buttons = new ArrayList<>();
        String message;
        if (game.isTwilightsFallMode()) {
            message = player.getRepresentationUnfogged() + ", you have " + StringHelper.pluralize(amount, "mech")
                    + " that may be placed on home system planets.";
        } else {
            message = player.getRepresentationUnfogged() + ", you have " + StringHelper.pluralize(amount, "mech")
                    + " that may replace infantry.";
        }
        buttons.add(Buttons.green("resolveMykoMech", Msg.of("common.faction.replace.button"), Lang.of(game)));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        if (amount > 0) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
    }

    @ButtonHandler("qhetInfRevival_")
    public static void qhetInfRevival(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        UnitHolder planetHolder = game.getUnitHolderFromPlanet(planet);
        if (!player.hasTech("dsqhetinf")
                || planetHolder == null
                || (planetHolder.getUnitCount(UnitType.Spacedock, player) == 0
                        && !BeansMonumentHandler.isValhavnMonumentPlanet(game, player, planet))) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.buttonHelperFactionSpecific.commandoIiCanOnlyBe"),
                                    Lang.of(game),
                                    game));
            return;
        }
        if (player.getStasisInfantry() < 1) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), player.getFactionEmoji() + " is out of infantry to revive.");
            return;
        }
        Tile tile = game.getTile(AliasHandler.resolveTile(planet));
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planet);
        player.setStasisInfantry(player.getStasisInfantry() - 1);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " placed 1 infantry on " + Helper.getPlanetRepresentation(planet, game)
                        + ". They have " + player.getStasisInfantry() + " infantry left to revive.");
    }

    @ButtonHandler("deployMykoSD_")
    public static void deployMykoSD(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        int requiredNum = 4;
        Tile tile = game.getTileFromPlanet(planet);
        if (player.hasTech("dsmykosd")) {
            requiredNum = 3;
        }
        if (ButtonHelper.getNumberOfInfantryOnPlanet(planet, game, player) + 1 > requiredNum) {
            RemoveUnitService.removeUnits(event, tile, game, player.getColor(), requiredNum + " infantry " + planet);
            AddUnitService.addUnits(event, tile, game, player.getColor(), "sd " + planet);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    player.getFactionEmoji() + " deployed 1 space dock on " + planet + " by removing " + requiredNum
                            + " infantry.");
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    player.getFactionEmoji() + " does not have " + requiredNum + " infantry on " + planet
                            + " and therefore cannot DEPLOY the space dock.");
        }
    }

    public static void offerMahactInfButtons(Player player, Game game) {
        String message =
                player.getRepresentationUnfogged() + ", please resolve Crimson Legionnaire loss using the buttons.";
        List<Button> buttons = gainOrConvertCommButtons(player, false);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    public static void offerHoldingCompanyButtons(Player player, Game game) {
        String message = player.getRepresentationUnfogged()
                + ", please resolve **Holding Company** commodity gain using the buttons. Remember you get 1 commodity per attachment you've given out. ";
        List<Button> buttons = gainOrConvertCommButtons(player, false);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("offerNecrophage")
    public static void offerNekrophageButtons(Player player, ButtonInteractionEvent event) {
        String message = player.getRepresentationUnfogged() + ", please resolve **Necrophage** ability using buttons. ";
        List<Button> buttons = gainOrConvertCommButtons(player, true);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("pharadnPNUse")
    public static void pharadnPNUse(Player player, Game game, ButtonInteractionEvent event) {
        String message =
                player.getRepresentationUnfogged() + ", drop 2 infantry on a planet you control with buttons. ";
        game.setStoredValue("pharadnPNUsed", "true");
        List<Button> buttons =
                new ArrayList<>(Helper.getPlanetPlaceUnitButtons(player, game, "2gf", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static List<Button> gainOrConvertCommButtons(Player player, boolean deleteAfter) {
        return gainOrConvertCommButtons(player, deleteAfter, null);
    }

    public static List<Button> gainOrConvertCommButtons(Player player, boolean deleteAfter, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        String ffcc = player.factionButtonChecker();
        if (deleteAfter) {
            String extra = "";
            if (tile != null) {
                extra = "_" + tile.getPosition();
            }
            buttons.add(Buttons.green(
                    ffcc + "convertComms_1" + extra,
                    Msg.of("common.faction.wash.button"),
                    Lang.of(player),
                    MiscEmojis.Wash));
            buttons.add(Buttons.blue(
                    ffcc + "gainComms_1" + extra,
                    Msg.of("common.faction.gain.button"),
                    Lang.of(player),
                    MiscEmojis.comm));
        } else {
            buttons.add(Buttons.green(
                    ffcc + "convertComms_1_stay",
                    Msg.of("common.faction.wash.button"),
                    Lang.of(player),
                    MiscEmojis.Wash));
            buttons.add(Buttons.blue(
                    ffcc + "gainComms_1_stay", Msg.of("common.faction.gain.button"), Lang.of(player), MiscEmojis.comm));
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        return buttons;
    }

    public static void checkViabilityTradeConvoys(Game game, Player p1, Player p2) {
        if (p1 == null || p2 == null) return;
        boolean p1HasConvoys = p1.getPromissoryNotesInPlayArea().contains("viability_trade_convoys");
        boolean p2HasConvoys = p2.getPromissoryNotesInPlayArea().contains("viability_trade_convoys");
        if (!p1HasConvoys && !p2HasConvoys) return;
        if (p1.getNeighbouringPlayers(true).contains(p2)) return;

        Player hacanPlayer = game.getPNOwner("viability_trade_convoys");
        if (hacanPlayer == null || !hacanPlayer.isRealPlayer()) return;

        String message = hacanPlayer.getRepresentation(true, true)
                + ", a non-neighbour transaction was completed using _Trade Convoys_."
                + " You may gain 1 commodity or convert 1 commodity to a trade good."
                + "\n-# You have (" + hacanPlayer.getCommoditiesRepresentation() + ") commodities.";
        List<Button> buttons = gainOrConvertCommButtons(hacanPlayer, true);
        MessageHelper.sendMessageToChannelWithButtons(hacanPlayer.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("orangeTFMechRepair")
    public static void resolveOrangeTFMechRepair(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        player.setStrategicCC(player.getStrategicCC() - 1);
        ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event);
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                int damaged = unitHolder.getDamagedUnitCount(UnitType.Mech, player.getColorID());
                if (damaged > 0) {
                    tile.removeUnitDamage(
                            unitHolder.getName(),
                            Mapper.getUnitKey(AliasHandler.resolveUnit("mech"), player.getColorID()),
                            damaged);
                    MessageHelper.sendMessageToChannel(
                            event.getChannel(),
                            player.getFactionEmoji() + " has repaired "
                                    + StringHelper.pluralize(damaged, "damaged mech") + " on "
                                    + tile.getRepresentationForButtons(game, player) + ".");
                }
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                player.getFactionEmoji() + " has spent a strategy command token to repair all their damaged mechs.");
    }

    @ButtonHandler("ralnelPull")
    public static void ralnelPull(ButtonInteractionEvent event, Game game, Player player, String buttonID) {

        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);

        Planet planetUnit = tile.getUnitHolderFromPlanet(buttonID.split("_")[2]);
        List<Button> buttons = getRalnelPullButtons(player, game, tile, planetUnit);

        String message =
                player.getRepresentationUnfogged() + ", please use the buttons to pull units from adjacent planets to "
                        + Helper.getPlanetRepresentation(buttonID.split("_")[2], game) + ".";
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
    }

    public static List<Button> getRalnelPullButtons(Player player, Game game, Tile tile, UnitHolder planet) {
        List<Button> buttons = new ArrayList<>();
        String planetId = planet.getName();
        for (String pos2 : Adjacency.of(game, player).forMovement().withSelf().into(tile.getPosition())) {
            Tile tile2 = game.getTileByPosition(pos2);
            for (Planet planetUnit2 : tile2.getPlanetUnitHolders()) {
                Planet planetReal2 = planetUnit2;
                int numMechs = 0;
                int numInf = 0;
                String colorID = Mapper.getColorID(player.getColor());
                if (planetUnit2.getUnits() != null) {
                    numMechs = planetUnit2.getUnitCount(UnitType.Mech, colorID);
                    numInf = planetUnit2.getUnitCount(UnitType.Infantry, colorID);
                }
                String planetId2 = planetReal2.getName();
                String planetName2 = Helper.getPlanetName(planetId2);
                if (numInf > 0 && !planetId.equalsIgnoreCase(planetId2)) {
                    String id = "ralnelMechPull_infantry_" + planetId + "_" + planetId2;
                    String label = "1 Infantry From " + planetName2;
                    buttons.add(Buttons.green(id, label, UnitEmojis.infantry));
                }
                if (numMechs > 0 && !planetId.equalsIgnoreCase(planetId2)) {
                    String id = "ralnelMechPull_mech_" + planetId + "_" + planetId2;
                    String label = "1 Mech From " + planetName2;
                    buttons.add(Buttons.blue(id, label, UnitEmojis.mech));
                }
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        return buttons;
    }

    @ButtonHandler("blackTFMechReroll")
    public static void blackTFMechReroll(ButtonInteractionEvent event, Game game, Player p1, String buttonID) {

        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);

        Planet planet = tile.getUnitHolderFromPlanet(buttonID.split("_")[2]);

        Player p2 = null;
        for (Player p : game.getRealPlayersNNeutral()) {
            if (p1.isPlayerMemberOfAlliance(p) || p1 == p) continue;
            if (FoWHelper.playerHasUnitsOnPlanet(p, planet)) {
                p2 = p;
                break;
            }
        }

        var units = Map.of(p1.getUnitByType(UnitType.Mech), 1);
        String planetN = planet.getName();

        var rollMods = CombatModHelper.getModifiers(
                p1,
                p2,
                units,
                units,
                tile.getTileModel(),
                game,
                CombatRollType.bombardment,
                CombatModType.extra_rolls.toString());
        var flatMods = CombatModHelper.getModifiers(
                p1,
                p2,
                units,
                units,
                tile.getTileModel(),
                game,
                CombatRollType.bombardment,
                planet,
                CombatModType.result_modifier.toString());

        // Temp modifiers (bunker)

        CombatTempModHelper.ensureValidTempMods(p1, tile.getTileModel(), planet);
        CombatTempModHelper.initializeNewTempMods(p1, tile.getTileModel(), planet);
        List<NamedCombatModifierModel> tempMods =
                new ArrayList<>(CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                        p1, tile.getTileModel(), planet, false, CombatRollType.combatround));

        String message = CombatMessageHelper.displayCombatSummary(p1, tile, planet, CombatRollType.combatround);
        CombatRollService.CombatRollResult roll = CombatRollService.rollForUnitsResult(
                units, rollMods, flatMods, tempMods, p1, p2, game, CombatRollType.combatround, event, tile, planet);
        message += roll.message();
        int h = roll.totalHits();
        if (message.endsWith(";\n")) {
            message = message.substring(0, message.length() - 2);
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                message + "\nThe above result was rolled against " + p2.getRepresentationNoPing() + ".\n\n");
        if (h > 0) {
            String msg = p2.getRepresentationUnfogged() + ", you may use this to assign "
                    + StringHelper.pluralize(h, "hit") + ".";
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.blue(
                    "getDamageButtons_" + tile.getPosition() + "deleteThis_groundcombat",
                    "Manually Assign Hit" + (h == 1 ? "" : "s")));
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
        }

        RemoveUnitService.removeUnits(event, p1.getNomboxTile(), game, p1.getColor(), "1 inf");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                p1.getFactionEmoji() + " has released 1 of their captured infantry (they have "
                        + p1.getNombox().getUnitCount(UnitType.Infantry, p1)
                        + " captured infantry remaining) to reroll combat dice on "
                        + Helper.getPlanetRepresentation(planetN, game)
                        + " using their **Mech Reroll** ability. Note that you may need to manually assign the correct number of hits.");
    }

    @ButtonHandler("redCreussWashPartial")
    public static void redCreussWashPartial(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (player.getCommodities() == 0) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.noCommodities"), Lang.of(game), game));
            return;
        }
        String other = buttonID.split("_")[1];
        for (Player p2 : game.getRealPlayers()) {
            if (!other.equals(p2.getUserID())) {
                continue;
            }
            if (!player.getNeighbouringPlayers(true).contains(p2)) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.buttonHelperFactionSpecific.somethingWentWrongNotNeighbours")
                                                .with("p2", String.valueOf(p2.getRepresentationNoPing())),
                                        Lang.of(game),
                                        game));
                return;
            }
            if (p2.getCommodities() == 0) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.buttonHelperFactionSpecific.somethingWentWrongDoesnT")
                                                .with("p2", String.valueOf(p2.getRepresentationNoPing())),
                                        Lang.of(game),
                                        game));
                return;
            }
            int wash = Math.min(player.getCommodities(), p2.getCommodities());
            player.setCommodities(player.getCommodities() - wash);
            p2.setCommodities(p2.getCommodities() - wash);
            resolveDarkPactCheck(game, player, p2, wash);
            resolveDarkPactCheck(game, p2, player, wash);
            String message = "";
            if (player.getCommodities() == 0) {
                message += player.getRepresentationUnfogged() + " has washed all " + wash + " of their commodit"
                        + (wash == 1 ? "y" : "ies") + " " + player.gainTG(wash) + " with " + p2.getFactionEmojiOrColor()
                        + ".";
            } else {
                int remain = player.getCommodities();
                int orig = remain + wash;
                message += player.getRepresentationUnfogged() + " has washed " + wash + " of their " + orig
                        + " commodit" + (orig == 1 ? "y" : "ies") + " " + player.gainTG(wash) + " with "
                        + p2.getFactionEmojiOrColor() + ", leaving them with " + remain + ".";
            }
            message += "\n";
            if (p2.getCommodities() == 0) {
                message += p2.getRepresentationUnfogged() + " has washed all " + wash + " of their commodit"
                        + (wash == 1 ? "y" : "ies") + " " + p2.gainTG(wash) + " with " + player.getFactionEmojiOrColor()
                        + ".";
            } else {
                int remain = p2.getCommodities();
                int orig = remain + wash;
                message += p2.getRepresentationUnfogged() + " has washed " + wash + " of their " + orig + " commodit"
                        + (orig == 1 ? "y" : "ies") + " " + p2.gainTG(wash) + " with " + player.getFactionEmojiOrColor()
                        + ", leaving them with " + remain + ".";
            }
            MessageHelper.sendMessageToChannel(event.getChannel(), message);
            ButtonHelper.deleteMessage(event);
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAbilities.pillageCheck(p2, game);
            LieInWaitService.check(player, p2, game);
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Texts.getBean().render(Msg.of("common.game.otherMissing"), Lang.of(game), game));
    }

    @ButtonHandler("redCreussWashFull")
    public static void redCreussWashFull(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (player.getCommodities() == 0) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.noCommodities"), Lang.of(game), game));
            return;
        }
        String other = buttonID.split("_")[1];
        for (Player p2 : game.getRealPlayers()) {
            if (!other.equals(p2.getUserID())) {
                continue;
            }
            if (!player.getNeighbouringPlayers(true).contains(p2)) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.buttonHelperFactionSpecific.somethingWentWrongNotNeighbours")
                                                .with("p2", String.valueOf(p2.getRepresentationNoPing())),
                                        Lang.of(game),
                                        game));
                return;
            }
            int commP1 = player.getCommodities();
            int commP2 = p2.getCommodities();
            resolveDarkPactCheck(game, player, p2, commP1);
            resolveDarkPactCheck(game, p2, player, commP2);
            int wash = Math.min(commP1 + player.getTg(), commP2 + p2.getTg());
            player.setCommodities(Math.max(commP1 - wash, 0));
            p2.setCommodities(Math.max(commP2 - wash, 0));
            String message = "";
            if (wash >= commP1) {
                message += player.getRepresentationUnfogged() + " has washed all " + commP1 + " of their commodit"
                        + (commP1 == 1 ? "y" : "ies") + " " + player.gainTG(commP1) + " with "
                        + p2.getFactionEmojiOrColor() + ".";
            } else {
                int remain = commP1 - wash;
                message += player.getRepresentationUnfogged() + " has washed " + wash + " of their " + commP1
                        + " commodit" + (commP1 == 1 ? "y" : "ies") + " " + player.gainTG(commP1) + " with "
                        + p2.getFactionEmojiOrColor() + ", leaving them with " + remain + ".";
            }
            message += "\n";
            if (wash >= commP2) {
                message += p2.getRepresentationUnfogged() + " has washed all " + commP2 + " of their commodit"
                        + (commP2 == 1 ? "y" : "ies") + " " + p2.gainTG(commP2) + " with "
                        + player.getFactionEmojiOrColor() + ".";
            } else {
                int remain = commP2 - wash;
                message += p2.getRepresentationUnfogged() + " has washed " + wash + " of their " + commP2 + " commodit"
                        + (commP2 == 1 ? "y" : "ies") + " " + p2.gainTG(commP2) + " with "
                        + player.getFactionEmojiOrColor() + ", leaving them with " + remain + ".";
            }
            MessageHelper.sendMessageToChannel(event.getChannel(), message);
            ButtonHelper.deleteMessage(event);
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAbilities.pillageCheck(p2, game);
            LieInWaitService.check(player, p2, game);
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Texts.getBean().render(Msg.of("common.game.otherMissing"), Lang.of(game), game));
    }

    public static void checkIihqAttachment(Game game) {
        Tile tile = game.getMecatolTile();
        if (tile == null) return; // no mecatol tile
        for (Planet mecatol : tile.getPlanetUnitHolders()) {
            if (game.mecatols().contains(mecatol.getName())) {
                if (mecatol.getTokenList().contains(Constants.ATTACHMENT_IIHQ_1))
                    mecatol.removeToken(Constants.ATTACHMENT_IIHQ_1);
                if (mecatol.getTokenList().contains(Constants.ATTACHMENT_IIHQ_2))
                    mecatol.removeToken(Constants.ATTACHMENT_IIHQ_2);

                for (Player player : game.getRealPlayers()) {
                    if (!player.hasIIHQ()) continue;
                    if (player.controlsMecatol(true)) {
                        mecatol.addToken(Constants.ATTACHMENT_IIHQ_1);
                    } else {
                        mecatol.addToken(Constants.ATTACHMENT_IIHQ_2);
                    }
                }
            }
        }
    }

    public static void keleresIIHQCCGainCheck(Player player, Game game) {
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            if (p2.hasIIHQ()) {
                List<Button> buttons = ButtonHelper.getGainCCButtons(p2);
                String trueIdentity = p2.getRepresentationUnfogged();
                String message = trueIdentity
                        + ", due to the Custodia Vigilia legendary ability, you gain 2 command tokens when someone scores an **Imperial** (Mecatol Rex) point.";
                String message2 = trueIdentity + "! Your current command tokens are " + p2.getCCRepresentation()
                        + ". Use buttons to gain command tokens.";
                game.setStoredValue("originalCCsFor" + p2.getFaction(), p2.getCCRepresentation());
                MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), message);
                MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), message2, buttons);
                break;
            }
        }
    }

    public static void resolveResearchAgreementCheck(Player player, String tech, Game game) {
        if (game.getPNOwner("ra") == null
                || game.getPNOwner("ra") != player
                || !Mapper.getTech(AliasHandler.resolveTech(tech))
                        .getFaction()
                        .orElse("")
                        .isEmpty()) {
            return;
        }
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player
                    || !p2.getPromissoryNotes().containsKey("ra")
                    || p2.getTechs().contains(tech)
                    || p2.getNotResearchedFactionTechs().contains(tech)) {
                continue;
            }
            boolean hasSpecialUpgrade = false;
            if (Mapper.getTech(tech).isUnitUpgrade()) {
                for (String factionTech : p2.getNotResearchedFactionTechs()) {
                    TechnologyModel fTech = Mapper.getTech(factionTech);
                    if (fTech != null
                            && !fTech.getAlias()
                                    .equalsIgnoreCase(Mapper.getTech(tech).getAlias())
                            && fTech.isUnitUpgrade()
                            && fTech.getBaseUpgrade()
                                    .orElse("bleh")
                                    .equalsIgnoreCase(Mapper.getTech(tech).getAlias())) {
                        hasSpecialUpgrade = true;
                    }
                }
            }
            if (hasSpecialUpgrade) {
                continue;
            }
            String owner = "jolnar".equalsIgnoreCase(game.getPNOwner("ra").getFaction())
                    ? "Jol-Nar player"
                    : "_Research Agreement_ owner";
            String msg = p2.getRepresentationUnfogged() + ", the " + owner + " has researched the technology "
                    + Mapper.getTech(AliasHandler.resolveTech(tech)).getRepresentation(false)
                    + ". Use the below button if you wish to play _Research Agreement_ to gain it.";
            Button transact = Buttons.green(
                    "resolvePNPlay_ra_" + AliasHandler.resolveTech(tech),
                    "Acquire " + Mapper.getTech(AliasHandler.resolveTech(tech)).getName());
            List<Button> buttons = new ArrayList<>();
            buttons.add(transact);
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
        }
    }

    public static void resolveMilitarySupportCheck(Player player, Game game) {
        if (game.getPlayerFromColorOrFaction(Mapper.getPromissoryNote("ms").getOwner()) != player) {
            return;
        }
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player || !p2.getPromissoryNotes().containsKey("ms")) {
                continue;
            }
            String msg = p2.getRepresentationUnfogged() + ", the "
                    + (game.isFrankenGame() ? "_Military Support_ owner" : "Sol player")
                    + " has started their turn, use this button to play _Military Support_ if you so wish.";
            if (!game.isFowMode()) {
                msg += " They have " + StringHelper.pluralize(player.getStrategicCC(), "command token")
                        + " in their strategy pool.";
            }
            Button transact = Buttons.green("resolvePNPlay_ms", Msg.of("common.faction.support.button"), Lang.of(game));
            List<Button> buttons = new ArrayList<>();
            buttons.add(transact);
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
        }
    }

    public static void resolveExpLook(Player player, Game game, GenericInteractionCreateEvent event, String deckType) {
        List<String> deck = game.getExploreDeck(deckType);
        String traitNameWithEmoji = ExploreEmojis.getTraitEmoji(deckType) + deckType;
        if (deck.isEmpty() && game.getExploreDiscard(deckType).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "The" + traitNameWithEmoji + " exploration deck & discard is empty - nothing to look at.");
            return;
        }
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.buttonHelperFactionSpecific.topCardExplorationDeckHas")
                                            .with("traitNameWithEmoji", String.valueOf(traitNameWithEmoji))
                                            .with("player", String.valueOf(player.getFactionEmojiOrColor())),
                                    Lang.of(game),
                                    game));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation(true, false) + " looked at top card of the " + traitNameWithEmoji
                            + " exploration deck. The card has been sent to their `#cards-info` thread.");
        }

        // Cards Info Message
        String topCard = deck.getFirst();
        if (!game.isTwilightsFallMode()) {
            game.setStoredValue("lastExpLookedAt" + player.getFaction() + deckType, topCard);
        }
        ExploreModel explore = Mapper.getExplore(topCard);
        String message = "You looked at the top of the " + traitNameWithEmoji + " exploration deck and saw _"
                + explore.getName() + "_.";
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCardsInfoThread(), message, explore.getRepresentationEmbed());
    }

    public static void resolveExpDiscard(Player player, Game game, ButtonInteractionEvent event, String deckType) {
        List<String> deck = game.getExploreDeck(deckType);
        String topCard = deck.getFirst();
        ExploreModel top = Mapper.getExplore(topCard);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " discarded the top card of the " + deckType
                        + " deck. The discarded card was _" + top.getName() + "_.");
        game.discardExplore(topCard);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static void resolveKolleccAbilities(Player player, Game game) {
        if (player.hasAbility("treasure_hunters") && game.isTwilightDS()) {
            resolveExpLook(player, game, null, "industrial");
            resolveExpLook(player, game, null, "hazardous");
            resolveExpLook(player, game, null, "cultural");
        }
        if (player.hasAbility("treasure_hunters") && !game.isTwilightDS()) {
            // resolve treasure hunters
            String msg =
                    player.getRepresentation() + ", please choose which exploration deck to look at the top card of.";

            String deckType = "industrial";
            List<String> deck = game.getExploreDeck(deckType);
            String msg2 = capitalize(deckType);
            if (game.getStoredValue("lastExpLookedAt" + player.getFaction() + deckType)
                    .equalsIgnoreCase(deck.getFirst())) {
                msg2 += " (same as last time)";
            }
            Button transact1 = Buttons.green(player.factionButtonChecker() + "resolveExp_Look_industrial", msg2);
            deckType = "hazardous";
            deck = game.getExploreDeck(deckType);
            msg2 = capitalize(deckType);
            if (game.getStoredValue("lastExpLookedAt" + player.getFaction() + deckType)
                    .equalsIgnoreCase(deck.getFirst())) {
                msg2 += " (same as last time)";
            }
            Button transact2 = Buttons.green(player.factionButtonChecker() + "resolveExp_Look_hazardous", msg2);
            deckType = "cultural";
            deck = game.getExploreDeck(deckType);
            msg2 = capitalize(deckType);
            if (game.getStoredValue("lastExpLookedAt" + player.getFaction() + deckType)
                    .equalsIgnoreCase(deck.getFirst())) {
                msg2 += " (same as last time)";
            }
            Button transact3 = Buttons.green(player.factionButtonChecker() + "resolveExp_Look_cultural", msg2);
            List<Button> buttons1 = new ArrayList<>();
            buttons1.add(transact1);
            buttons1.add(transact2);
            buttons1.add(transact3);
            buttons1.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons1);

            Button transact = Buttons.green(
                    player.factionButtonChecker() + "relic_look_top",
                    Msg.of("common.faction.relic.button"),
                    Lang.of(game));
            msg2 = player.getRepresentation() + ", you may also look at the top card of the relic deck.";
            List<Button> buttons2 = new ArrayList<>();
            buttons2.add(transact);
            buttons2.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg2, buttons2);
        }
        if (player.getPromissoryNotes().containsKey("dspnkoll") && !player.ownsPromissoryNote("dspnkoll")) {
            String msg = player.getRepresentationUnfogged() + ", please play _AI Survey_ if you so wish.";
            Button transact =
                    Buttons.green("resolvePNPlay_dspnkoll", Msg.of("common.faction.survey.button"), Lang.of(game));
            List<Button> buttons = new ArrayList<>();
            buttons.add(transact);
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
        }
    }

    public static void offerKolleccPNButtons(Game game, Player player) {
        Button transact1 = Buttons.green("explore_look_All", Msg.of("common.faction.explore.button"), Lang.of(game));
        Button transact2 = Buttons.green("relic_look_top", Msg.of("common.faction.peekRelic.button"), Lang.of(game));
        List<Button> buttons = new ArrayList<>();
        buttons.add(transact1);
        buttons.add(transact2);
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        String message = "Please choose how to use _AI Survey_.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("replacePDSWithFS_")
    public static void replacePDSWithFS(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("replacePDSWithFS_", "");
        String planet = buttonID;
        String message = player.getFactionEmojiOrColor() + " replaced " + UnitEmojis.pds + " on "
                + Helper.getPlanetRepresentation(planet, game) + " with a " + UnitEmojis.flagship;
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        Tile tile = game.getTile(AliasHandler.resolveTile(planet));
        AddUnitService.addUnits(event, tile, game, player.getColor(), "flagship");
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit("pds"), player.getColor());
        tile.removeUnit(planet, unitKey, 1);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("startChaosMapping")
    public static void firstStepOfChaos(ButtonInteractionEvent event, Game game, Player p1, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        Collection<Tile> tiles = ButtonHelper.getTilesOfUnitsWithProduction(p1, game);
        String msg = p1.getFactionEmoji() + " has chosen to use _Chaos Mapping_.";
        String msg2 = "Please choose which system you wish to produce in:";
        if (buttonID.contains("sumerian")) {
            msg = p1.getFactionEmoji() + " is producting a unit with " + UnitEmojis.spacedock + " "
                    + FactionEmojis.Nomad + " _Sumerian Relay_.";
            tiles = ButtonHelper.getTilesOfPlayersSpecificUnits(game, p1, UnitType.Spacedock);
        }

        for (Tile tile : tiles) {
            Button tileButton = Buttons.green(
                    "produceOneUnitInTile_" + tile.getPosition() + "_chaosM",
                    tile.getRepresentationForButtons(game, p1));
            buttons.add(tileButton);
        }

        MessageHelper.sendMessageToChannel(p1.getCorrectChannel(), msg);
        MessageHelper.sendMessageToChannelWithButtons(p1.getCorrectChannel(), msg2, buttons);
    }

    @ButtonHandler("startRedTFDeploy")
    public static void startRedTFDeploy(Game game, Player p1, ButtonInteractionEvent event) {
        List<Button> buttons =
                new ArrayList<>(Helper.getTileWithShipsPlaceUnitButtons(p1, game, "fs", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                p1.getFactionEmoji() + " has chosen to discard an ability or genome to DEPLOY their flagship.");
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.chooseWhichSystemWishPlace"),
                                Lang.of(game),
                                game),
                buttons);
        if (p1.hasUnit("redtf_mech") && ButtonHelper.getNumberOfUnitsOnTheBoard(game, p1, "mech", true) < 4) {
            String message3 = "Use buttons to DEPLOY a mech with the flagship, or decline.";
            List<Button> buttons2 = new ArrayList<>(
                    Helper.getTileWithShipsPlaceUnitButtons(p1, game, "mech", "placeOneNDone_skipbuild"));
            buttons.add(Buttons.red("deleteButtons", Msg.of("common.faction.declineMech.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message3, buttons2);
        }
        List<Button> buttons3 = new ArrayList<>();
        for (String tech : p1.getTechs()) {
            if ("wavelength".equalsIgnoreCase(tech) || "antimatter".equalsIgnoreCase(tech)) {
                continue;
            }
            buttons3.add(
                    Buttons.blue("discardTech_" + tech, Mapper.getTech(tech).getName()));
        }
        for (String leaderID : p1.getLeaderIDs()) {
            if (!leaderID.contains("agent")) {
                continue;
            }
            buttons3.add(Buttons.green(
                    "discardAgent_" + leaderID, Mapper.getLeader(leaderID).getName()));
        }
        if (game.isVeiledHeartMode()) {
            buttons3.addAll(VeiledHeartService.getVeiledDiscardButtonsForRedDeploy(p1));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.game.discardChoice"), Lang.of(game), game),
                buttons3);
    }

    public static boolean isCabalBlockadedByPlayer(Player player, Game game, Player cabal) {
        if (cabal == player) {
            return false;
        }
        List<Tile> tiles = CheckUnitContainmentService.getTilesContainingPlayersUnits(game, cabal, UnitType.Spacedock);
        if (tiles.isEmpty()) {
            return false;
        }
        for (Tile tile : tiles) {
            if (FoWHelper.playerHasShipsInSystem(player, tile) && !FoWHelper.playerHasShipsInSystem(cabal, tile)) {
                return true;
            }
        }
        return false;
    }

    public static void cabalEatsUnit(
            Player player, Game game, Player cabal, int amount, String unit, GenericInteractionCreateEvent event) {
        cabalEatsUnit(player, game, cabal, amount, unit, event, false);
    }

    public static void cabalEatsUnitIfItShould(
            Player player,
            Game game,
            Player owner,
            int amount,
            String unit,
            GenericInteractionCreateEvent event,
            Tile tile,
            UnitHolder uH) {
        Player cabal = Helper.getPlayerFromAbility(game, "devour");
        if (cabal == null) {
            Helper.getPlayerFromAbility(game, "amalgamation");
        }
        if (cabal == owner) {
            cabal = null;
        }
        if (cabal == null) {
            for (Player p2 : game.getRealPlayers()) {
                if (ButtonHelper.doesPlayerHaveFSHere("cabal_flagship", p2, tile)
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_vuilraith_flagship_1", p2, tile)
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_vuilraith_flagship_2", p2, tile)) {
                    cabal = p2;
                }
            }
        }
        if (cabal != null
                && (!uH.getPlayersUnitListOnHolder(cabal).isEmpty()
                        || ButtonHelper.doesPlayerHaveFSHere("cabal_flagship", cabal, tile)
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_vuilraith_flagship_1", cabal, tile)
                        || ButtonHelper.doesPlayerHaveFSHere("sigma_vuilraith_flagship_2", cabal, tile))) {
            cabalEatsUnit(player, game, cabal, amount, unit, event, false);
        }
    }

    public static void mentakHeroProducesUnit(
            Player player,
            Game game,
            Player mentak,
            int amount,
            String unit,
            GenericInteractionCreateEvent event,
            Tile tile) {
        String unitP = AliasHandler.resolveUnit(unit);
        if (mentak == player
                || unitP.contains("sd")
                || unitP.contains("pd")
                || (unitP.contains("ws") && !mentak.hasWarsunTech())
                || unitP.contains("mf")
                || unitP.contains("gf")
                || (mentak.getAllianceMembers().contains(player.getFaction()))) {
            return;
        }
        String msg = mentak.getRepresentationUnfogged() + " placed " + amount + " of the " + unit
                + (amount == 1 ? "" : "s") + " which "
                + player.getRepresentation()
                + " just had destroyed in the active system using Ipswitch, Loose Cannon, the Mentak Hero.";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        AddUnitService.addUnits(event, tile, game, mentak.getColor(), amount + " " + unit);
    }

    public static void cabalEatsUnit(
            Player player,
            Game game,
            Player cabal,
            int amount,
            String unit,
            GenericInteractionCreateEvent event,
            boolean cabalAgent) {
        String msg = cabal.getRepresentationUnfogged() + " has failed to eat " + amount + " of the " + unit
                + (amount == 1 ? "" : "s") + " owned by " + player.getRepresentationNoPing()
                + " because they were blockaded. Womp Womp.";
        String unitP = AliasHandler.resolveUnit(unit);
        unit = Units.findUnitType(unitP).humanReadableName().toLowerCase();
        if (unitP.contains("sd")
                || unitP.contains("pd")
                || (cabal.getAllianceMembers().contains(player.getFaction()) && !cabalAgent)) {
            return;
        }
        if (!isCabalBlockadedByPlayer(player, game, cabal)) {
            msg = cabal.getFactionEmoji() + " has **Devour**'d " + amount + " of the " + unit + (amount == 1 ? "" : "s")
                    + " owned by " + player.getRepresentationNoPing() + ". Chomp chomp.";
            String color = player.getColor();

            if (unitP.contains("ff") || unitP.contains("gf")) {
                color = cabal.getColor();
            }
            msg = msg.replace("infantrys", "infantry");

            AddUnitService.addUnits(event, cabal.getNomboxTile(), game, color, amount + " " + unitP);
        }
        MessageHelper.sendMessageToChannel(cabal.getCorrectChannel(), msg);
    }

    @ButtonHandler("totalWarCommGain_")
    public static void totalWarCommGain(Player player, Game game, String buttonID, ButtonInteractionEvent event) {

        String commAmount = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        int winnings = Integer.parseInt(commAmount);
        ButtonHelper.deleteMessage(event);
        Player killer = game.getPlayerFromColorOrFaction(faction);
        String planet = ButtonHelperActionCards.getBestResPlanetInHomeSystem(killer, game);
        if (planet.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.game.commodityPlanet"), Lang.of(game), game));
            return;
        }
        int newAmount = game.changeCommsOnPlanet(winnings, planet);

        MessageHelper.sendMessageToChannel(
                killer.getCorrectChannel(),
                killer.getRepresentationNoPing() + " added " + winnings + " commodit" + (winnings == 1 ? "y" : "ies")
                        + " to the planet of "
                        + Helper.getPlanetRepresentation(planet, game) + " (which now has " + newAmount + " commodit"
                        + (newAmount == 1 ? "y" : "ies")
                        + " on it) by destroying units owned by " + player.getRepresentationNoPing() + ".");
    }

    @ButtonHandler("letnevMechRes_")
    public static void resolveLetnevMech(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + unit + " " + planet);
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 infantry " + planet);
        List<Button> options = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " replaced 1 of their infantry with 1 " + unit + " on "
                        + Helper.getPlanetRepresentation(planet, game) + " using the mech's DEPLOY ability.");
        options.add(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + ", please pay two resources for your mech.",
                options);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static void resolveDarkPactCheck(Game game, Player sender, Player receiver, int numOfComms) {
        for (String pn : sender.getPromissoryNotesInPlayArea()) {
            if ("dark_pact".equalsIgnoreCase(pn)
                    && game.getPNOwner(pn).getFaction().equalsIgnoreCase(receiver.getFaction())) {
                if (numOfComms == sender.getCommoditiesTotal()) {
                    MessageChannel channel = game.getActionsChannel();
                    if (game.isFowMode()) {
                        channel = sender.getPrivateChannel();
                    }
                    String message = sender.getRepresentationUnfogged()
                            + " _Dark Pact_ triggered, your trade goods have increased by 1.";
                    sender.setTg(sender.getTg() + 1);
                    MessageHelper.sendMessageToChannel(channel, message);
                    message = receiver.getRepresentationUnfogged()
                            + " _Dark Pact_ triggered, your trade goods have increased by 1.";
                    receiver.setTg(receiver.getTg() + 1);
                    if (game.isFowMode()) {
                        channel = receiver.getPrivateChannel();
                    }
                    MessageHelper.sendMessageToChannel(channel, message);
                    // ButtonHelperAbilities.pillageCheck(sender, game);
                    ButtonHelperAgents.resolveArtunoCheck(sender, 1);
                    // ButtonHelperAbilities.pillageCheck(receiver, game);
                    ButtonHelperAgents.resolveArtunoCheck(receiver, 1);
                }
            }
        }
    }

    public static List<Button> getUnitButtonsForVortex(Player player, Game game) {
        List<Tile> tiles = CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock);
        if (tiles.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.game.tears"), Lang.of(game), game));
            return Collections.emptyList();
        }
        Set<String> adjTiles = FoWHelper.getAdjacentTiles(game, tiles.getFirst().getPosition(), player, false);
        for (Tile tile : tiles) {
            adjTiles.addAll(FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false));
        }

        Set<String> colorsBlockading = tiles.stream()
                .map(tile -> tile.getUnitHolders().get("space"))
                .flatMap(unitHolder -> unitHolder.getUnitColorsOnHolder().stream())
                .collect(Collectors.toSet());
        Set<UnitKey> availableUnits = adjTiles.stream()
                .map(game::getTileByPosition)
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .flatMap(uh -> uh.getUnits().entrySet().stream()
                        .filter(e -> e.getValue() > 0)
                        .map(Map.Entry::getKey))
                .filter(unitKey -> !colorsBlockading.contains(unitKey.colorID())
                        && !player.getColorID().equalsIgnoreCase(unitKey.colorID()))
                .collect(Collectors.toSet());
        return availableUnits.stream()
                .filter(unitKey -> vortexButtonAvailable(game, unitKey))
                .map(unitKey -> buildVortexButton(game, unitKey))
                .toList();
    }

    public static boolean vortexButtonAvailable(Game game, UnitKey unitKey) {
        int baseUnitCap = switch (unitKey.unitType()) {
            case Infantry, Fighter -> 10_000;
            case Destroyer, Cruiser -> 8;
            case Dreadnought -> 5;
            case Mech, Carrier -> 4;
            case Warsun -> 2;
            case Flagship, Deep -> 1;
            default -> 0; // everything else that can't be captured
        };
        int unitCap = game.getPlayerByColorID(unitKey.colorID())
                .filter(p -> p.getUnitCap(unitKey.asyncID()) != -1)
                .map(p -> p.getUnitCap(unitKey.asyncID()))
                .orElse(baseUnitCap);
        return (ButtonHelper.getNumberOfUnitsOnTheBoard(game, unitKey) < unitCap
                && unitKey.unitType() != UnitType.Spacedock
                && unitKey.unitType() != UnitType.Pds);
    }

    public static int remainingUnitsOfType(Game game, UnitKey unitKey) {
        int baseUnitCap = switch (unitKey.unitType()) {
            case Infantry, Fighter -> 10_000;
            case Destroyer, Cruiser -> 8;
            case Dreadnought -> 5;
            case Mech, Carrier -> 4;
            case Warsun -> 2;
            case Flagship, Deep -> 1;
            default -> 0; // everything else that can't be captured
        };
        int unitCap = game.getPlayerByColorID(unitKey.colorID())
                .filter(p -> p.getUnitCap(unitKey.asyncID()) != -1)
                .map(p -> p.getUnitCap(unitKey.asyncID()))
                .orElse(baseUnitCap);
        return unitCap - ButtonHelper.getNumberOfUnitsOnTheBoard(game, unitKey);
    }

    private static Button buildVortexButton(Game game, UnitKey unitKey) {
        String faction = game.getPlayerByColorID(unitKey.colorID())
                .map(Player::getFaction)
                .get();
        String buttonID = "cabalVortextCapture_" + unitKey.unitName() + "_" + faction;
        String buttonText = String.format(
                "Capture %s %s", unitKey.getColor(), unitKey.unitType().humanReadableName());
        return Buttons.red(buttonID, buttonText, unitKey.unitEmoji());
    }

    @ButtonHandler("cabalVortextCapture_")
    public static void resolveVortexCapture(String buttonID, Player player, Game game, ButtonInteractionEvent event) {
        String unit = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                p2.getRepresentationUnfogged() + ", a " + unit + " of yours has been consumed by _Vortex_.");
        cabalEatsUnit(p2, game, player, 1, unit, event);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void offerTerraformButtons(Player player, Game game) {
        List<String> extraAllowedPlanets = List.of("custodiavigilia", "ghoti", "thundersedge");
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            Planet planetReal = game.getPlanetsInfo().get(planet);
            boolean oneOfThree = planetReal != null
                    && isNotBlank(planetReal.getOriginalPlanetType())
                    && List.of("industrial", "cultural", "hazardous").contains(planetReal.getOriginalPlanetType());
            boolean fracture = game.getTileFromPlanet(planet) != null
                    && game.getTileFromPlanet(planet).isFracture();
            if (oneOfThree || fracture || extraAllowedPlanets.contains(planet.toLowerCase())) {
                buttons.add(Buttons.green("terraformPlanet_" + planet, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        String message = "Please choose the planet you wish to _Terraform_.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    public static void offerAutomatonsButtons(Player player, Game game) {
        List<String> extraDisAllowedPlanets = List.of("mr", "mrte");
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {

            if (game.getTileFromPlanet(planet) != null
                    && !game.getTileFromPlanet(planet).isHomeSystem(game)
                    && !extraDisAllowedPlanets.contains(planet.toLowerCase())) {
                buttons.add(Buttons.green("automatonsPlanet_" + planet, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        String message = "Please choose which planet you wish to attach _Automatons_ to.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    public static void offerBentorPNButtons(Player player, Game game) {
        List<String> extraAllowedPlanets = List.of("custodiavigilia", "ghoti");
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            Planet planetReal = game.getPlanetsInfo().get(planet);
            boolean oneOfThree = planetReal != null
                    && isNotBlank(planetReal.getOriginalPlanetType())
                    && List.of("industrial", "cultural", "hazardous").contains(planetReal.getOriginalPlanetType());
            if (oneOfThree || extraAllowedPlanets.contains(planet.toLowerCase())) {
                buttons.add(Buttons.green("bentorPNPlanet_" + planet, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        String message = "Please choose the planet you wish to attach the _Encryption Key_ to.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    public static void resolveOlradinPN(Player player, Game game, GenericInteractionCreateEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getReadiedPlanets()) {
            buttons.add(Buttons.gray(
                    "khraskHeroStep4Exhaust_" + player.getFaction() + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        String message = player.getRepresentationUnfogged() + ", please choose the planet that you wish to exhaust.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        message = player.getRepresentationUnfogged()
                + ", please choose the planet (other than Mecatol Rex) that you wish to ready.";
        buttons = new ArrayList<>();
        for (String planet : player.getExhaustedPlanets()) {
            if (game.mecatols().contains(planet)) {
                continue;
            }
            buttons.add(Buttons.gray(
                    "khraskHeroStep4Ready_" + player.getFaction() + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    public static void resolveSigmaLizixPN(Player player, Game game, GenericInteractionCreateEvent event) {
        List<String> improvedPlanets = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            if (ButtonHelper.checkForTechSkips(game, planet)) {
                game.getPlanetsInfo().get(planet).addToken("attachment_sigma_cyber.png");
                improvedPlanets.add(planet);
            }
        }
        if (improvedPlanets.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + ", applied _Cybernetic Enhancements_, but you have no technology specialty planets.\n"
                            + "-# If you gain some, you will need to add the attachment manually.");
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", applied _Cybernetic Enhancements_, to "
                        + String.join(", ", improvedPlanets) + ".\n"
                        + "-# If you gain some more or lose any, you will need to add or remove the attachment manually.");
    }

    public static void offerGledgeBaseButtons(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            Planet planetReal = game.getPlanetsInfo().get(planet);
            boolean oneOfThree = planetReal != null
                    && isNotBlank(planetReal.getOriginalPlanetType())
                    && List.of("industrial", "cultural", "hazardous").contains(planetReal.getOriginalPlanetType());
            if (oneOfThree || planet.contains("custodiavigilia") || planet.contains("ghoti")) {
                buttons.add(Buttons.green("gledgeBasePlanet_" + planet, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        String message = "Please choose which planet to attach the _Gledge Base_ to.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("scourPlanet_")
    public static void resolveScour(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String msg = player.getFactionEmoji() + " used the **Scour** ability to discard 1 action card and ready "
                + Helper.getPlanetRepresentation(planet, game) + ".";
        player.refreshPlanet(planet);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + " use buttons to discard an action card.",
                ActionCardHelper.getDiscardActionCardButtons(player, false));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    public static void offerVeldyrButtons(Player player, Game game, String pnID) {
        List<String> extraAllowedPlanets = List.of("custodiavigilia", "ghoti");
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            Planet planetReal = game.getPlanetsInfo().get(planet);
            boolean oneOfThree = planetReal != null
                    && isNotBlank(planetReal.getOriginalPlanetType())
                    && List.of("industrial", "cultural", "hazardous").contains(planetReal.getOriginalPlanetType());
            if (oneOfThree || extraAllowedPlanets.contains(planet.toLowerCase())) {
                buttons.add(Buttons.green(
                        "veldyrAttach_" + planet + "_" + pnID, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        String message = player.getRepresentationUnfogged()
                + ", please choose which planet you wish to attach the _Branch Office_ to.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    public static List<Button> getButtonsToTakeSomeonesAC(Player thief, Player victim) {
        List<Button> takeACs = new ArrayList<>();
        String secretScoreMsg = "Click a button to take an action card.";
        List<Button> acButtons = ActionCardHelper.getToBeStolenActionCardButtons(victim);
        if (!acButtons.isEmpty()) {
            List<MessageCreateData> messageList = MessageHelper.getMessageCreateDataObjects(secretScoreMsg, acButtons);
            ThreadChannel cardsInfoThreadChannel = thief.getCardsInfoThread();
            for (MessageCreateData message : messageList) {
                cardsInfoThreadChannel.sendMessage(message).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
        return takeACs;
    }

    @ButtonHandler("takeAC_")
    public static void mageon(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("takeAC_", "");
        int acNum = Integer.parseInt(buttonID.split("_")[0]);

        String faction2 = buttonID.split("_")[1];
        Player player2 = game.getPlayerFromColorOrFaction(faction2);
        if (player2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.game.playerManual"), Lang.of(game), game));
            return;
        }
        if (!player2.getActionCards().containsValue(acNum)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.buttonHelperFactionSpecific.couldNotFindActionSo"),
                                    Lang.of(game),
                                    game));
            return;
        }
        if (XinTechHandler.hasAstromanticCloakSteel(player2)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", you cannot forcibly take " + player2.getRepresentationNoPing() + "'s"
                            + " Action Cards because they have _Astromantic Cloak (Steel)!");
            return;
        }
        String ident2 = player2.getRepresentation();
        String message2 = player.getRepresentationUnfogged() + " took action card #" + acNum + " from " + ident2 + ".";
        String acID = null;
        for (Map.Entry<String, Integer> so : player2.getActionCards().entrySet()) {
            if (so.getValue().equals(acNum)) {
                acID = so.getKey();
            }
        }
        if (game.isFowMode()) {
            message2 = "Someone took action card #" + acNum + " from " + player2.getColor() + ".";
            MessageHelper.sendMessageToChannel(player.getPrivateChannel(), message2);
            MessageHelper.sendMessageToChannel(player2.getPrivateChannel(), message2);
        } else {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message2);
        }
        player2.removeActionCard(acNum);
        player.setActionCard(acID);
        KnownCardsService.recordCardPassed(
                player2, player, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(acID));
        GameEventService.commit(
                game,
                GameEventType.CARD_STOLEN,
                player,
                Map.of("cardType", "ACTION_CARD", "from", player2.getFaction()));
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(), player.getRepresentationUnfogged() + "Acquired " + acID);
        MessageHelper.sendMessageToChannel(
                player2.getCardsInfoThread(),
                "# " + player2.getRepresentationUnfogged() + " Lost " + acID + " to a players ability");
        ActionCardHelper.sendActionCardInfo(game, player2);
        ActionCardHelper.sendActionCardInfo(game, player);
        ButtonHelper.checkACLimit(game, player);
        CommanderUnlockCheckService.checkPlayer(player, "yssaril");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("terraformPlanet_")
    public static void terraformPlanet(Player player, String buttonID, ButtonInteractionEvent event, Game game) {
        String planet = buttonID.replace("terraformPlanet_", "");
        game.getPlanetsInfo().get(planet).addToken(Constants.ATTACHMENT_TITANSPN_PNG);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.attachedTerraform")
                                        .with("planet", String.valueOf(Helper.getPlanetRepresentation(planet, game))),
                                Lang.of(game),
                                game));
        game.setStoredValue("terraformedPlanet", planet);
        CommanderUnlockCheckService.checkPlayer(player, "sol");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("automatonsPlanet_")
    public static void automatonsPlanet(String buttonID, ButtonInteractionEvent event, Game game) {
        String planet = buttonID.replace("automatonsPlanet_", "");
        game.getPlanetsInfo().get(planet).addToken("attachment_automatons.png");
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.attachedAutomatons")
                                        .with("planet", String.valueOf(Helper.getPlanetRepresentation(planet, game))),
                                Lang.of(game),
                                game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("bentorPNPlanet_")
    public static void bentorPNPlanet(String buttonID, ButtonInteractionEvent event, Game game) {
        String planet = buttonID.replace("bentorPNPlanet_", "");
        Planet planetReal = game.getPlanetsInfo().get(planet);
        planetReal.addToken("attachment_encryptionkey.png");
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.attachedEncryptionKey")
                                        .with("planet", String.valueOf(Helper.getPlanetRepresentation(planet, game))),
                                Lang.of(game),
                                game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("gledgeBasePlanet_")
    public static void gledgeBasePlanet(String buttonID, ButtonInteractionEvent event, Game game) {
        String planet = buttonID.replace("gledgeBasePlanet_", "");
        Planet unitHolder = game.getPlanetsInfo().get(planet);
        unitHolder.addToken("attachment_gledgebase.png");
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.attachedGledgeBase")
                                        .with("planet", String.valueOf(Helper.getPlanetRepresentation(planet, game))),
                                Lang.of(game),
                                game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("veldyrAttach_")
    public static void resolveBranchOffice(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String planet = buttonID.split("_")[1];
        String pnID = buttonID.split("_")[2];
        Planet unitHolder = game.getPlanetsInfo().get(planet);
        switch (pnID) {
            case "dspnveld1" -> unitHolder.addToken("attachment_veldyrtaxhaven.png");
            case "dspnveld2" -> unitHolder.addToken("attachment_veldyrbroadcasthub.png");
            case "dspnveld3" -> unitHolder.addToken("attachment_veldyrreservebank.png");
            case "dspnveld4" -> unitHolder.addToken("attachment_veldyrorbitalshipyard.png");
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.attachedBranchOffice")
                                        .with("planet", String.valueOf(Helper.getPlanetRepresentation(planet, game))),
                                Lang.of(game),
                                game));
        if (game.getPNOwner(pnID).getLeaderIDs().contains("veldyrcommander")
                && !game.getPNOwner(pnID).hasLeaderUnlocked("veldyrcommander")) {
            CommanderUnlockCheckService.checkPlayer(game.getPNOwner(pnID), "veldyr");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static List<Player> getPlayersWithBranchOffices(Game game, Player player) {
        List<Player> players = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            for (String pn : p2.getPromissoryNotes().keySet()) {
                if (pn.contains("dspnveld")) {
                    players.add(p2);
                    break;
                }
            }
        }
        return players;
    }

    public static int getNumberOfBranchOffices(Game game, Player player) {
        int count = 0;
        for (String pn : player.getPromissoryNotes().keySet()) {
            if (pn.contains("dspnveld")) {
                count++;
            }
        }

        return count;
    }

    public static List<Button> getCreussIFFTypeOptions() {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("creussIFFStart_alpha", "Alpha", MiscEmojis.CreussAlpha));
        buttons.add(Buttons.green("creussIFFStart_beta", "Beta", MiscEmojis.CreussBeta));
        buttons.add(Buttons.blue("creussIFFStart_gamma", "Gamma", MiscEmojis.CreussGamma));
        return buttons;
    }

    @ButtonHandler("creussMechStep3_")
    public static void creussMechStep3(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String tilePos = buttonID.split("_")[1];
        String type = buttonID.split("_")[2];
        String tokenName = "creuss" + type;
        Tile tile = game.getTileByPosition(tilePos);
        tile.addToken(Mapper.getTokenID(tokenName), Constants.SPACE);
        String msg = player.getRepresentation() + " moved " + MiscEmojis.getCreussWormhole(tokenName) + " " + type
                + " wormhole to " + tile.getRepresentationForButtons(game, player);
        for (Tile tile_ : game.getTileMap().values()) {
            if (!tile.equals(tile_) && tile_.removeToken(Mapper.getTokenID(tokenName), Constants.SPACE)) {
                msg += " (from " + tile_.getRepresentationForButtons(game, player) + ")";
                break;
            }
        }
        msg += ".";
        for (UnitHolder uH : tile.getUnitHolders().values()) {
            if (uH.getUnitCount(UnitType.Mech, player.getColor()) > 0) {
                String name = uH.getName();
                if ("space".equals(name)) {
                    name = "";
                }
                RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 mech " + name);
                msg += "\n" + player.getFactionEmoji() + " removed 1 mech from " + tile.getRepresentation() + " ("
                        + uH.getName() + ").";
                break;
            }
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussTFCruiserStep3_")
    public static void creussTFCruiserStep3(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String tilePos = buttonID.split("_")[1];
        String type = buttonID.split("_")[2];
        String tokenName = "creuss" + type;
        Tile tile = game.getTileByPosition(tilePos);
        tile.addToken(Mapper.getTokenID(tokenName), Constants.SPACE);
        String msg = player.getRepresentation() + " moved " + MiscEmojis.getCreussWormhole(tokenName) + " " + type
                + " wormhole to " + tile.getRepresentationForButtons(game, player);
        for (Tile tile_ : game.getTileMap().values()) {
            if (!tile.equals(tile_) && tile_.removeToken(Mapper.getTokenID(tokenName), Constants.SPACE)) {
                msg += " (from " + tile_.getRepresentationForButtons(game, player) + ")";
                break;
            }
        }
        msg += ".";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("nivynMechStep2_")
    public static void nivynMechStep2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String tilePos = buttonID.split("_")[1];
        String tokenName = "wound";
        Tile tile = game.getTileByPosition(tilePos);
        StringBuilder sb = new StringBuilder(player.getRepresentation());
        tile.addToken(Mapper.getTokenID(tokenName), Constants.SPACE);
        sb.append(" moved the **Wound** token to ").append(tile.getRepresentationForButtons(game, player));
        for (Tile tile_ : game.getTileMap().values()) {
            if (!tile.equals(tile_) && tile_.removeToken(Mapper.getTokenID(tokenName), Constants.SPACE)) {
                sb.append(" (from ")
                        .append(tile_.getRepresentationForButtons(game, player))
                        .append(")");
                break;
            }
        }
        sb.append(".");
        boolean damaged = false;
        if (!game.isTwilightsFallMode()) {
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                int count = uH.getUnitCount(UnitType.Mech, player.getColor())
                        - uH.getDamagedUnitCount(UnitType.Mech, player.getColorID());
                if (count > 0 && !damaged) {
                    damaged = true;
                    uH.addDamagedUnit(Mapper.getUnitKey(AliasHandler.resolveUnit("mech"), player.getColorID()), 1);
                    sb.append('\n')
                            .append(player.getFactionEmoji())
                            .append(" damaged 1 mech on ")
                            .append(tile.getRepresentation())
                            .append("(")
                            .append(uH.getName())
                            .append(").");
                }
            }
        }
        String msg = sb.toString();
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        CommanderUnlockCheckService.checkPlayer(player, "nivyn");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("becomeDamaged_")
    public static void becomeDamaged(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String tilePos = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(tilePos);
        StringBuilder sb = new StringBuilder(player.getRepresentation());
        UnitHolder uH = tile.getSpaceUnitHolder();
        uH.addDamagedUnit(Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID()), 1);
        sb.append(" damaged their ").append(unit).append(" in ").append(tile.getRepresentation());
        if ("flagship".equalsIgnoreCase(unit)) {
            if (player.ownsUnit("belkosea_flagship")) {
                sb.append(" to produce 1 hit against the opponents non-fighter ships.");
                ButtonHelperModifyUnits.resolveAssaultCannonNDihmohnCommander(
                        "id_belkosea_" + tilePos, event, player, game);
            }
            if (player.ownsUnit("kortali_flagship")) {
                sb.append(" to gain 1 command counter.");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " gains 1 command token due to self-damaging the Magistrate.");
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                String message2 = player.getRepresentationUnfogged() + ", your current command tokens are "
                        + player.getCCRepresentation() + ". Use buttons to gain 1 command token.";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
            }
        }
        sb.append(".");
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), sb.toString());
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("creussTFCruiserStep2_")
    public static void creussTFCruiserStep2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        String tilePos = buttonID.split("_")[1];
        buttons.add(Buttons.red("creussTFCruiserStep3_" + tilePos + "_alpha", "Alpha", MiscEmojis.CreussAlpha));
        buttons.add(Buttons.green("creussTFCruiserStep3_" + tilePos + "_beta", "Beta", MiscEmojis.CreussBeta));
        buttons.add(Buttons.blue("creussTFCruiserStep3_" + tilePos + "_gamma", "Gamma", MiscEmojis.CreussGamma));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose the type of wormhole you wish to place in "
                        + tilePos + ".",
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussMechStep2_")
    public static void creussMechStep2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        String tilePos = buttonID.split("_")[1];
        buttons.add(Buttons.red("creussMechStep3_" + tilePos + "_alpha", "Alpha", MiscEmojis.CreussAlpha));
        buttons.add(Buttons.green("creussMechStep3_" + tilePos + "_beta", "Beta", MiscEmojis.CreussBeta));
        buttons.add(Buttons.blue("creussMechStep3_" + tilePos + "_gamma", "Gamma", MiscEmojis.CreussGamma));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose the type of wormhole you wish to place in "
                        + tilePos + ".",
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussMechStep1_")
    public static void creussMechStep1(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Mech)) {
            buttons.add(Buttons.green(
                    "creussMechStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose the system with the mech you wish to remove in order to place a Creuss wormhole.",
                buttons);
    }

    @ButtonHandler("creussTFCruiserStep1_")
    public static void creussTFCruiserStep1(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        Set<Tile> tiles = new HashSet<>(
                CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Cruiser));
        if (player.hasUnit("pinktf_flagship")) {
            tiles.addAll(CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Flagship));
        }
        for (Tile tile : tiles) {
            String id = "creussTFCruiserStep2_" + tile.getPosition();
            buttons.add(Buttons.green(id, tile.getRepresentationForButtons(game, player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose the system with the cruiser where you would like to place the Creuss wormhole.",
                buttons);
    }

    @ButtonHandler("nivynMechStep1_")
    public static void nivynMechStep1(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Mech)) {
            buttons.add(Buttons.green(
                    "nivynMechStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose the system where you wish to damage 1 mech and place the **Wound** token.",
                buttons);
    }

    @ButtonHandler("winnuPNPlay_")
    public static void resolveWinnuPN(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String scNum = buttonID.split("_")[1];
        int sc = Integer.parseInt(scNum);
        player.addFollowedSC(sc, event);
        PromissoryNoteHelper.resolvePNPlay("acq", player, game, event);
        String msg = player.getRepresentationUnfogged() + ", you will be marked as having followed "
                + Helper.getSCName(sc, game)
                + " without having needed to spend a command token. Please still use the strategy card buttons to resolve the strategy card effect.";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    public static List<Button> getGreyfireButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        for (UnitHolder uH : tile.getPlanetUnitHolders()) {
            buttons.add(Buttons.green("greyfire_" + uH.getName(), Helper.getPlanetRepresentation(uH.getName(), game)));
        }
        return buttons;
    }

    @ButtonHandler("greyfire_")
    public static void resolveGreyfire(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        String unit = "infantry";
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + unit + " " + planet);
        String opponent = "their opponent's";
        for (Player p2 : game.getRealPlayersNNeutral()) {
            if (p2 == player) {
                continue;
            }
            if (FoWHelper.playerHasInfantryOnPlanet(p2, tile, planet)) {
                RemoveUnitService.removeUnits(event, tile, game, p2.getColor(), "1 infantry " + planet);
                opponent = p2.getRepresentationNoPing();
                break;
            }
        }
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getFactionEmoji() + " replaced 1 of their opponent's infantry with 1 " + unit + " on "
                            + Helper.getPlanetRepresentation(planet, game) + " using _Greyfire Mutagen_.");
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + " replaced 1 of " + opponent + " infantry with 1 " + unit
                            + " on " + Helper.getPlanetRepresentation(planet, game) + " using _Greyfire Mutagen_.");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussIFFStart_")
    public static void resolveCreussIFFStart(
            Game game, @NotNull Player player, String buttonID, ButtonInteractionEvent event) {
        String type = buttonID.split("_")[1];
        List<Button> buttons = getCreusIFFLocationOptions(game, player, type);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getFactionEmojiOrColor() + ", please choose the system you wish to place the " + type
                        + " wormhole in.",
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussIFFResolve_")
    public static void resolveCreussIFF(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String type = buttonID.split("_")[1];
        String pos = buttonID.split("_")[2];
        String tokenName = "creuss" + type;
        Tile tile = game.getTileByPosition(pos);
        String msg;
        if (game.isFowMode() && !isTileCreussIFFSuitable(game, player, tile)) {
            msg = pos + " was not suitable for the _Creuss IFF_.";
        } else {
            StringBuilder sb = new StringBuilder(player.getRepresentation());
            if (tile.isScar(game)) {
                sb.append(" attempted to move ")
                        .append(MiscEmojis.getCreussWormhole(tokenName))
                        .append(" to ")
                        .append(tile.getRepresentationForButtons(game, player))
                        .append(" but it was immediately discarded because the tile is a scar. ");
            } else {
                tile.addToken(Mapper.getTokenID(tokenName), Constants.SPACE);
                sb.append(" moved ")
                        .append(MiscEmojis.getCreussWormhole(tokenName))
                        .append(" to ")
                        .append(tile.getRepresentationForButtons(game, player));
            }

            for (Tile tile_ : game.getTileMap().values()) {
                if (!tile.equals(tile_) && tile_.removeToken(Mapper.getTokenID(tokenName), Constants.SPACE)) {
                    sb.append(" (from ")
                            .append(tile_.getRepresentationForButtons(game, player))
                            .append(").");
                    break;
                }
            }
            msg = sb.toString();
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);

        for (Player p2 : game.getRealPlayers()) {
            CommanderUnlockCheckService.checkPlayer(p2, "ghost");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("severResolve_")
    public static void severCreussIFF(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        String msg;
        StringBuilder sb = new StringBuilder(player.getRepresentation());
        tile.addToken(Constants.TOKEN_SEVERED, Constants.SPACE);
        sb.append(" added the Sever token to ")
                .append(tile.getRepresentationForButtons(game, player))
                .append(".");
        msg = sb.toString();
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static List<Button> getCreusIFFLocationOptions(Game game, @NotNull Player player, String type) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (isTileCreussIFFSuitable(game, player, tile)
                    && (!game.isFowMode()
                            || FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition()))) {
                buttons.add(Buttons.green(
                        "creussIFFResolve_" + type + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        SortHelper.sortButtonsByTitle(buttons, Lang.of(game));
        if (game.isFowMode()) {
            buttons.add(Buttons.red("blindIFFSelection_" + type + "~MDL", "Blind Tile"));
        }
        return buttons;
    }

    public static List<Button> getSeverLocationOptions(Game game, @NotNull Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasUnitsInSystem(player, tile)) {
                buttons.add(Buttons.green(
                        "severResolve_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
            }
        }
        SortHelper.sortButtonsByTitle(buttons, Lang.of(game));

        return buttons;
    }

    @ButtonHandler("blindIFFSelection_")
    public static void offerBlindIFFSelection(ButtonInteractionEvent event, String buttonID) {
        String type = substringBetween(buttonID, "blindIFFSelection_", "~MDL");
        TextInput position = TextInput.create(Constants.POSITION, TextInputStyle.SHORT)
                .setRequired(true)
                .build();

        Modal blindSelectionModal = Modal.create(
                        "blindIFFSelection_" + type + "_" + event.getMessageId(), "Select position")
                .addComponents(Label.of("Position for " + type, position))
                .build();
        event.replyModal(blindSelectionModal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler("blindIFFSelection_")
    public static void doBlindIFF(ModalInteractionEvent event, Player player, Game game) {
        String[] modalId = event.getModalId().split("_");
        String type = modalId[1];
        String origMessageId = modalId[2];
        String position = event.getValue(Constants.POSITION).getAsString().trim();

        if (!MapPositionMapper.isTilePositionValid(position)) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "Position " + position + " is invalid.");
            return;
        }

        Tile tile = game.getTileByPosition(position);
        if (FOWPlusService.isVoid(game, position)) {
            tile = FOWPlusService.voidTile(position);
        }
        List<Button> chooseTileButtons = new ArrayList<>();
        chooseTileButtons.add(Buttons.green(
                "creussIFFResolve_" + type + "_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        chooseTileButtons.add(Buttons.red("blindIFFSelection_" + type + "~MDL", "Change Tile"));

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getFactionEmojiOrColor() + ", please choose the system you wish to place the " + type
                        + " wormhole in. Reminder that wormholes cannot be placed in entropic scars (well, officially they're discarded when you try).",
                chooseTileButtons);
        event.getMessageChannel().deleteMessageById(origMessageId).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static boolean isTileCreussIFFSuitable(Game game, Player player, Tile tile) {
        if (tile == null || tile.getTileModel() != null && tile.getTileModel().isHyperlane()) {
            return false;
        }

        for (String planet : player.getPlanetsAllianceMode()) {
            if (planet.toLowerCase().contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            if (game.getTileFromPlanet(planet) == null) {
                continue;
            }
            if (game.getTileFromPlanet(planet).getPosition().equalsIgnoreCase(tile.getPosition())) {
                return true;
            }
        }
        for (Player p2 : game.getRealPlayersNDummies()) {
            if (p2 == player) {
                continue;
            }
            if (FoWHelper.playerHasShipsInSystem(p2, tile)) {
                return false;
            }

            if (!game.getRealAndEliminatedPlayers().contains(p2)) {
                continue;
            }
            Tile hs = game.getTile(AliasHandler.resolveTile(p2.getFaction()));
            if (hs == null) {
                hs = p2.getHomeSystemTile();
            }
            if (hs != null && hs.getPosition().equalsIgnoreCase(tile.getPosition())) {
                return false;
            }
        }
        return true;
    }

    @ButtonHandler("exhaustTCS_")
    public static void resolveTCSExhaust(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("absol_jr", "absoljr");
        String agent = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) return;
        player.exhaustTech("tcs");
        Leader playerLeader = p2.getLeader(agent).orElse(null);
        String agentName = agent;
        if (Mapper.getLeader(agent) != null) {
            agentName = Mapper.getLeader(agent).getName();
        }
        if (playerLeader == null) {
            if (Mapper.getRelic(agent) != null) {
                agentName = Mapper.getRelic(agent).getName();
            }
            if (agent.contains("titanprototype")) {
                p2.removeExhaustedRelic("titanprototype");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getFactionEmoji() + " exhausted _ Temporal Command Suite_ to ready " + agentName
                                + ", owned by " + p2.getColor() + ".");
                if (p2 != player) {
                    MessageHelper.sendMessageToChannel(
                            p2.getCorrectChannel(),
                            p2.getRepresentationUnfogged() + ", _ Temporal Command Suite_ was exhausted by "
                                    + player.getColor() + " to ready your " + agentName + ".");
                }
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            if (agent.contains("absol")) {
                p2.removeExhaustedRelic("absol_jr");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getFactionEmoji() + " exhausted _ Temporal Command Suite_ to ready " + agent
                                + ", owned by " + p2.getColor() + ".");
                if (p2 != player) {
                    MessageHelper.sendMessageToChannel(
                            p2.getCorrectChannel(),
                            p2.getRepresentationUnfogged() + ", _Temporal Command Suite_ was exhausted by "
                                    + player.getColor() + " to ready your " + agent + ".");
                }
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            return;
        }
        RefreshLeaderService.refreshLeader(p2, playerLeader, game);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " exhausted _Temporal Command Suite_ to ready " + agentName + ", owned by "
                        + p2.getColor() + ".");

        if (p2 != player) {
            MessageHelper.sendMessageToChannel(
                    p2.getCorrectChannel(),
                    p2.getRepresentationUnfogged() + ", _Temporal Command Suite_ was exhausted by " + player.getColor()
                            + " to ready your " + agentName + ".");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("useTCS_")
    public static void resolveTCSUse(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("absol_jr", "absoljr");
        String agent = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) return;

        String finsFactionCheckerPrefix = player.factionButtonChecker();
        Button loseTactic = Buttons.red(finsFactionCheckerPrefix + "decrease_tactic_cc", "Lose 1 Tactic Token");
        Button loseFleet = Buttons.red(finsFactionCheckerPrefix + "decrease_fleet_cc", "Lose 1 Fleet Token");
        Button loseStrat = Buttons.red(finsFactionCheckerPrefix + "decrease_strategy_cc", "Lose 1 Strategy Token");
        Button DoneGainingCC = Buttons.red(finsFactionCheckerPrefix + "deleteButtons", "Done Losing Tokens");
        List<Button> buttons = List.of(loseTactic, loseFleet, loseStrat, DoneGainingCC);
        String message2 = player.getRepresentationUnfogged() + "! Your current command tokens are "
                + player.getCCRepresentation() + ". Use buttons to lose a token.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        Leader playerLeader = p2.getLeader(agent).orElse(null);
        String agentName = agent;
        if (Mapper.getLeader(agent) != null) {
            agentName = Mapper.getLeader(agent).getName();
        }
        if (playerLeader == null) {
            if (Mapper.getRelic(agent) != null) {
                agentName = Mapper.getRelic(agent).getName();
            }
            if (agent.contains("titanprototype")) {
                p2.removeExhaustedRelic("titanprototype");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getFactionEmoji() + " spent 1 command token via _ Temporal Command Suite_ to ready "
                                + agentName + ", owned by " + p2.getColor() + ".");
                if (p2 != player) {
                    MessageHelper.sendMessageToChannel(
                            p2.getCorrectChannel(),
                            p2.getRepresentationUnfogged() + ", 1 command token was spent by " + player.getColor()
                                    + " to ready your " + agentName + ".");
                }
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            if (agent.contains("absol")) {
                p2.removeExhaustedRelic("absol_jr");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getFactionEmoji() + " spent 1 command token via _ Temporal Command Suite_ to ready "
                                + agentName + ", owned by " + p2.getColor() + ".");
                if (p2 != player) {
                    MessageHelper.sendMessageToChannel(
                            p2.getCorrectChannel(),
                            p2.getRepresentationUnfogged() + ", 1 command token was spent by " + player.getColor()
                                    + " to ready your " + agentName + ".");
                }
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            return;
        }
        RefreshLeaderService.refreshLeader(p2, playerLeader, game);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " spent 1 command token with _Temporal Command Suite_ to ready " + agentName
                        + ", owned by " + p2.getColor() + ".");

        if (p2 != player) {
            MessageHelper.sendMessageToChannel(
                    p2.getCorrectChannel(),
                    p2.getRepresentationUnfogged() + ", 1 command token was spent by " + player.getColor()
                            + " to ready your " + agentName + ".");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static boolean isNextToEmpyMechs(Game game, Player acPlayer, Player empyPlayer) {
        if (acPlayer == null || empyPlayer == null) {
            return false;
        }
        if (acPlayer.getFaction().equalsIgnoreCase(empyPlayer.getFaction())) {
            return false;
        }
        List<Tile> tiles = CheckUnitContainmentService.getTilesContainingPlayersUnits(game, empyPlayer, UnitType.Mech);
        Adjacency adjacency = Adjacency.of(game, empyPlayer).forEffects().withSelf();
        for (Tile tile : tiles) {
            Set<String> adjTiles = adjacency.from(tile.getPosition());
            for (String adjTile : adjTiles) {
                Tile adjT = game.getTileMap().get(adjTile);
                if (FoWHelper.playerHasUnitsInSystem(acPlayer, adjT)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isNextToTriunes(Game game, Player acPlayer, Player empyPlayer) {
        if (acPlayer == null || empyPlayer == null) {
            return false;
        }
        if (acPlayer.getFaction().equalsIgnoreCase(empyPlayer.getFaction())) {
            return false;
        }
        List<Tile> tiles =
                CheckUnitContainmentService.getTilesContainingPlayersUnits(game, empyPlayer, UnitType.Fighter);
        int count = 0;
        Adjacency adjacency = Adjacency.of(game, empyPlayer).forEffects().withSelf();
        for (Tile tile : tiles) {
            int systemFF = tile.getSpaceUnitHolder().getUnitCount(UnitType.Fighter, empyPlayer.getColor());
            Set<String> adjTiles = adjacency.from(tile.getPosition());
            for (String adjTile : adjTiles) {
                Tile adjT = game.getTileMap().get(adjTile);
                if (FoWHelper.playerHasUnitsInSystem(acPlayer, adjT)) {
                    count += systemFF;
                    break;
                }
            }
        }
        return count > 2;
    }

    public static List<Button> getLanefirATSButtons(Player p1, Player p2) {
        List<Button> ats = new ArrayList<>();

        for (int i = 0; i < p1.getAtsCount(); i++) {
            ats.add(Buttons.gray("FFCC_" + p1.getFaction() + "_" + "lanefirATS_" + (i + 1), String.valueOf(i + 1)));
        }

        for (int i = 0; i < p2.getAtsCount(); i++) {
            ats.add(Buttons.gray("FFCC_" + p2.getFaction() + "_" + "lanefirATS_" + (i + 1), String.valueOf(i + 1)));
        }

        return ats;
    }

    @ButtonHandler("salvageOps_")
    public static void resolveSalvageOps(Player player, ButtonInteractionEvent event, String buttonID, Game game) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        player.setTg(player.getTg() + 1);
        if (!FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
            String type = "sling";
            List<Button> buttons;
            buttons = Helper.getPlaceUnitButtons(
                    event, player, game, game.getTileByPosition(pos), type, "placeOneNDone_dontskip");
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            String message = player.getRepresentation()
                    + " Use the buttons to produce 1 ship that was destroyed in the combat. "
                    + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile);
            MessageHelper.sendSpendSummaryToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        String msg = player.getRepresentation() + " used _Salvage Operations_ to gain 1 trade good (you now have "
                + StringHelper.pluralize(player.getTg(), "trade good") + ").";
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    @ButtonHandler("lanefirATS_")
    public static void resolveLanefirATS(Player player, ButtonInteractionEvent event, String buttonID) {
        String count = buttonID.split("_")[1];
        int origATS = player.getAtsCount();

        if (player.getAtsCount() < Integer.parseInt(count)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation(true, false) + " does not have "
                            + ("1".equals(count) ? "a commodity" : count + " commodities")
                            + " to remove from _ATS Armaments_. Current count: " + player.getAtsCount() + ".");
            return;
        }

        player.setAtsCount(player.getAtsCount() - Integer.parseInt(count));

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation(true, false) + " removed " + count + " commodities from _ATS Armaments_ ("
                        + origATS + "->" + player.getAtsCount() + ").");
    }

    @ButtonHandler("rohdhnaIndustrious_")
    public static void resolveRohDhnaIndustrious(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String tilePos = buttonID.split("_")[1];
        String toRemove = buttonID.split("_")[2];
        String planet = toRemove.split(" ")[1];
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
        buttons.add(DoneExhausting);
        AddUnitService.addUnits(event, game.getTileByPosition(tilePos), game, player.getColor(), "warsun");
        RemoveUnitService.removeUnits(event, game.getTileByPosition(tilePos), game, player.getColor(), toRemove);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " replaced " + UnitEmojis.spacedock + " on "
                        + Helper.getPlanetRepresentationPlusEmoji(planet) + " with a " + UnitEmojis.warsun + ".");
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.choosePlanetsWishExhaustPay")
                                        .with("miscEmojis", String.valueOf(MiscEmojis.Resources_6)),
                                Lang.of(game),
                                game),
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static List<Button> getRohDhnaRecycleButtons(Game game, Tile tile, Player player) {
        List<Button> buttons = new ArrayList<>();
        if (tile == null) return buttons;

        List<UnitKey> availableUnits = new ArrayList<>();
        Map<UnitKey, Integer> units = tile.getUnitHolders().get("space").getUnits();
        for (UnitKey unit : units.keySet()) {
            if (Objects.equals(unit.getColor(), player.getColor())
                    && (unit.unitType() == UnitType.Cruiser
                            || unit.unitType() == UnitType.Carrier
                            || unit.unitType() == UnitType.Dreadnought)) {
                // if unit is not in the list, add it
                if (!availableUnits.contains(unit)) {
                    availableUnits.add(unit);
                }
            }
        }

        for (UnitKey unit : availableUnits) {
            buttons.add(Buttons.green(
                    "FFCC_" + player.getFaction() + "_rohdhnaRecycle_" + unit.unitName(),
                    unit.unitType().humanReadableName(),
                    unit.unitEmoji()));
        }

        if (!buttons.isEmpty()) {
            buttons.add(Buttons.red("FFCC_" + player.getFaction() + "_deleteButtons", "Decline"));
        }

        return buttons;
    }

    @ButtonHandler("rohdhnaRecycle_")
    public static void resolveRohDhnaRecycle(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String unitName = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 " + unitName);
        UnitModel unit = Mapper.getUnit(unitName);
        int toGain = (int) unit.getCost() - 1;

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationUnfoggedNoPing() + " recycled " + unit.getUnitEmoji() + " " + unit.getName()
                        + " for " + StringHelper.pluralize(toGain, "trade good") + " " + player.gainTG(toGain)
                        + ".");

        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, toGain);

        if (player.hasAbility("rohdhna_mech")
                && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech", true) < 4) {
            List<Button> buttons = new ArrayList<>();
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                String id = "rohdhnaDeploy_" + unitHolder.getName() + "_" + tile.getPosition();
                String label;
                if ("space".equalsIgnoreCase(unitHolder.getName())) {
                    label = "Deploy Mech in Space";
                } else {
                    label = "Deploy Mech on " + Helper.getPlanetRepresentation(unitHolder.getName(), game);
                    if (!player.getPlanetsAllianceMode().contains(unitHolder.getName())) {
                        continue;
                    }
                }
                buttons.add(Buttons.green(id, label, FactionEmojis.rohdhna));
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    player.getRepresentation() + ", you may DEPLOY a mech on a planet you control or the space area.",
                    buttons);
        }

        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("edynCommanderSODraw")
    public static void edynCommanderSODraw(ButtonInteractionEvent event, Player player, Game game) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "edyncommander")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getFactionEmoji() + " you don't have Kadryn, the Edyn commander, silly.");
        }
        String message =
                "Drew a secret objective instead of scoring a public objective, using Kadryn, the Edyn commander.";
        game.drawSecretObjective(player.getUserID());
        if (player.hasAbility("plausible_deniability")) {
            game.drawSecretObjective(player.getUserID());
            message += " Drew a second secret objective due to **Plausible Deniability**.";
        }
        if (player.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
        }
        if (player.hasUnlockedBreakthrough("lunariumbt")) {
            LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
        }
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player, event);
        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("quash")
    public static void quash(ButtonInteractionEvent event, Player player, Game game) {
        int stratCC = player.getStrategicCC();
        player.setStrategicCC(stratCC - 1);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.agendaOtherHasBeenQuash")
                                        .with("joke", RandomHelper.isOneInX(50) ? "yes" : "no")
                                        .with("player", String.valueOf(player.getRepresentationUnfogged()))
                                        .with("stratCC", String.valueOf(stratCC))
                                        .with("stratCC4", String.valueOf((stratCC - 1))),
                                Lang.of(game),
                                game));
        ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "**Quash**'d");
        AgendaHistory.recordQuashed(game, defaultString(AgendaHelper.getCurrentAgendaId(game)));
        AgendaEvents.discarded(game, player, AgendaHelper.getCurrentAgendaId(game), AgendaEvents.QUASH);
        String agendaCount = game.getStoredValue("agendaCount");
        int aCount;
        if (agendaCount.isEmpty()) {
            aCount = 0;
        } else {
            aCount = Integer.parseInt(agendaCount) - 1;
        }
        game.setStoredValue("agendaCount", aCount + "");
        String agendaid = game.getCurrentAgendaInfo().split("_")[2];
        if ("CL".equalsIgnoreCase(agendaid)) {
            String id2 = game.revealAgenda(false);
            AgendaModel agendaDetails = Mapper.getAgenda(id2);
            String agendaName = agendaDetails.getName();
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.buttonHelperFactionSpecific.hiddenAgendaWasHasBeen")
                                            .with("agendaName", String.valueOf(agendaName)),
                                    Lang.of(game),
                                    game));
        }
        AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("nullificationField_")
    public static void nullificationField(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.split("_")[1];
        String color = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        Player attacker = game.getPlayerFromColorOrFaction(color);
        ButtonHelper.resolveNullificationFieldUse(player, attacker, game, tile, event);
    }

    @ButtonHandler("mahactMechHit_")
    public static void mahactMechHit(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.split("_")[1];
        String color = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        Player attacker = game.getPlayerFromColorOrFaction(color);
        ButtonHelper.resolveMahactMechAbilityUse(player, attacker, game, tile, event);
    }
}
