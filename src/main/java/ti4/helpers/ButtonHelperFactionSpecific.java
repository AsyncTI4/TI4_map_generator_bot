package ti4.helpers;

import static org.apache.commons.lang3.StringUtils.*;
import static ti4.helpers.ButtonHelperTexts.emojiArg;
import static ti4.helpers.ButtonHelperTexts.nameArg;
import static ti4.helpers.ButtonHelperTexts.planetArg;
import static ti4.helpers.ButtonHelperTexts.render;
import static ti4.helpers.ButtonHelperTexts.sendToCardsInfo;
import static ti4.helpers.ButtonHelperTexts.sendToCorrectChannel;
import static ti4.helpers.ButtonHelperTexts.systemArg;
import static ti4.helpers.ButtonHelperTexts.unfoggedArg;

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
import javax.annotation.Nullable;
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
import ti4.i18n.Arg;
import ti4.i18n.DiscordLimits;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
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
        Tile homeSystem = player.getHomeSystemTile();
        List<Button> buttons =
                Helper.getPlaceUnitButtons(event, player, game, homeSystem, "sling", "placeOneNDone_dontskip");
        String message = render(
                        Msg.of("common.faction.subatomicSplicer.produce").with("player", nameArg(player)),
                        Lang.of(game),
                        game)
                + "\n> "
                + ButtonHelper.getListOfStuffAvailableToSpend(player, game, homeSystem);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("common.faction.subatomicSplicer.used").with("player", emojiArg(player)),
                game);
        MessageHelper.sendSpendSummaryToChannelWithButtons(event.getChannel(), message, buttons);
    }

    @ButtonHandler("c4redtech_")
    public static void resolvec4redtech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        TechnologyModel red = Mapper.getTech("nekroc4r");
        switch (buttonID) {
            case "c4redtech_pds" -> {
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "pds", "placeOneNDone_skipbuild");
                sendToCorrectChannel(player, Msg.of("common.faction.errorTech.placePds"), buttons);
            }
            case "c4redtech_actionCard" -> {
                List<Button> buttons = ActionCardHelper.getDiscardActionCardButtonsWithSuffix(player, "redraw");
                sendToCardsInfo(player, Msg.of("common.faction.errorTech.discard"), buttons);
            }
            case "c4redtech_repair" -> {
                game.getTileMap().values().stream()
                        .flatMap(t -> t.getUnitHolders().values().stream())
                        .forEach(uh -> uh.removeAllUnitDamage(player.getColorID()));
                sendToCorrectChannel(
                        player,
                        Msg.of("common.faction.errorTech.repaired")
                                .with("player", nameArg(player))
                                .with("tech", Arg.raw(red.getRepresentation(false))));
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
        buttons.add(Buttons.red("deleteButtons", Msg.of("common.faction.norrSupremacy.neither.button"), Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("sardakkbtRes")
    public static void sardakkbtRes(Player player, Game game, String buttonID, ButtonInteractionEvent event) {

        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        List<Button> buttons = norrSupremacyButtons(game);

        sendToCorrectChannel(
                player, Msg.of("common.faction.norrSupremacy.resolving").with("player", nameArg(player)));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("common.faction.norrSupremacy.choose").with("player", nameArg(player)),
                game,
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
        sendToCardsInfo(
                player,
                Msg.of("common.faction.plotsWithinPlots.chooseSecret").with("player", nameArg(player)),
                buttons);
    }

    @ButtonHandler("scoreOtherPsSO")
    public static void scoreOtherPsSO(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String so = buttonID.replace("scoreOtherPsSO_", "");
        SecretObjectiveModel soM = Mapper.getSecretObjective(so);
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.plotsWithinPlots.scored")
                        .with("player", nameArg(player))
                        .with("objective", Arg.model(ModelType.SECRET_OBJECTIVE, so)));
        int poIndex = game.addCustomPO("(Plotted) " + soM.getName(), 0);
        game.scorePublicObjective(player.getUserID(), poIndex);
        if (player.hasUnlockedBreakthrough("revenantbt")) {
            RevenantBreakthroughHandler.gainAttachedAgent(game, player);
        }
        HeroUnlockCheckService.checkIfHeroUnlocked(game, player);
        ActionCardHelper.sendPlotCardInfo(game, player);
        ButtonHelper.deleteMessage(event);
        sendToCardsInfo(
                player, Msg.of("common.faction.plotsWithinPlots.choosePlot").with("player", nameArg(player)));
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
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.bellumGloriosum.resolving")
                        .with("player", nameArg(player))
                        .with("system", Arg.raw(game.getTileByPosition(pos).getRepresentationForButtons())));
        sendToCorrectChannel(
                player, Msg.of("common.faction.bellumGloriosum.produce").with("player", nameArg(player)), buttons);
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
        Msg msg = Msg.of("common.faction.cavalry.choose").with("player", nameArg(player));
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
                Button validTile2 = Buttons.red(
                        buttonID,
                        Msg.of("common.faction.cavalry.damaged.button").with("unit", Arg.raw(unitKey.unitName())),
                        Lang.forCorrectChannel(player),
                        unitKey.unitEmoji());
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
        sendToCorrectChannel(player, msg, buttons);
    }

    @ButtonHandler("empyreanFlagshipAbilityStep1_")
    public static void empyreanFlagshipAbilityStep1(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        MessageHelper.sendMessageToEventChannel(
                event, Msg.of("common.faction.empyreanFlagship.using").with("player", nameArg(player)), game);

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
                Msg.of("common.faction.empyreanFlagship.choose").with("player", nameArg(player)),
                game,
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
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("common.faction.empyreanFlagship.repaired")
                        .with("player", nameArg(player))
                        .with("unit", Arg.raw(Mapper.getUnitBaseTypeFromAsyncID(unit)))
                        .with("owner", Arg.raw(p2 == player ? "self" : "other"))
                        .with("ownerName", nameArg(p2)),
                game);
        UnitHolder space = tile.getUnitHolders().get(unitHolderName);
        space.removeDamagedUnit(Mapper.getUnitKey(AliasHandler.resolveUnit(unit), p2.getColorID()), 1);
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
        buttons.add(DoneExhausting);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("common.faction.empyreanFlagship.pay").with("player", nameArg(player)),
                game,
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
        Msg msg = Msg.of("common.faction.cavalry.chosen")
                .with("player", emojiArg(player))
                .with("unit", Arg.raw(unit));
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
        sendToCorrectChannel(player, msg);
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
        String jrMessage =
                render(Msg.of("common.faction.yssarilJr.using").with("player", emojiArg(player)), Lang.of(game), game);
        if (RevenantBreakthroughHandler.isReadyRevenantRisingAttachedAgent(game, player, yssarilAgent)) {
            jrMessage += "\n" + render(Msg.of("common.faction.yssarilJr.exhaustRevenantRising"), Lang.of(game), game);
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
            sendToCardsInfo(player, Msg.of("common.faction.titansMech.noneLeft").with("player", unfoggedArg(player)));
            return;
        }
        for (String planet : player.getPlanetsAllianceMode()) {
            buttons.add(Buttons.green(
                    "titansConstructionMechDeployStep2_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        sendToCardsInfo(
                player, Msg.of("common.faction.titansMech.choosePlanet").with("player", unfoggedArg(player)), buttons);
    }

    @ButtonHandler("mahactStealCC_")
    public static void mahactStealCC(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String color = buttonID.replace("mahactStealCC_", "");
        Arg.Value ident = Arg.player(player, Arg.PlayerForm.UNFOGGED_NO_PING);
        Arg.Value location = Arg.raw(player.hasAbility("primacy") ? "primacy" : "fleetPool");
        if (!player.getMahactCC().contains(color)) {
            MahactTokenService.addMahactToken(game, player, color);
            Helper.isCCCountCorrect(game, color);
            sendToCorrectChannel(
                    player,
                    Msg.of("common.faction.mahactTokens.added")
                            .with("player", ident)
                            .with("color", Arg.raw(color))
                            .with("location", location));
        } else {
            sendToCorrectChannel(
                    player,
                    Msg.of("common.faction.mahactTokens.alreadyHad")
                            .with("player", ident)
                            .with("color", Arg.raw(color))
                            .with("location", location));
        }
        CommanderUnlockCheckService.checkPlayer(player, "mahact");

        if (ButtonHelper.isLawInPlay(game, "regulations") && player.getEffectiveFleetCC() > 4) {
            var buttons = ButtonHelper.getLoseFleetCCButtons(player);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Msg.of("common.faction.mahactTokens.fleetRegulations").with("player", nameArg(player)),
                    game,
                    buttons);
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("nekroStealTech_")
    public static void nekroStealTech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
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
            sendToCorrectChannel(
                    player, Msg.of("common.faction.nekroCopy.antivirus").with("player", nameArg(player)));
        } else if (!buttons.isEmpty()) {
            sendToCorrectChannel(
                    player, Msg.of("common.faction.nekroCopy.choose").with("player", nameArg(player)), buttons);
        } else {
            sendToCorrectChannel(player, Msg.of("common.faction.nekroCopy.none").with("player", nameArg(player)));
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
        String msg = render(
                Msg.of("common.faction.titansMech.deployed")
                        .with("player", unfoggedArg(player))
                        .with("planet", planetArg(planet, game)),
                Lang.of(game),
                game);
        ButtonHelper.sendMessageToRightStratThread(player, game, msg, "construction");
        if (!player.getSCs().contains(Integer.parseInt("4"))
                && !game.playerHasLeaderUnlockedOrAlliance(player, "rohdhnacommander")
                && !"te".equalsIgnoreCase(game.getStrategyCardSet().getAlias())) {
            CommandCounterHelper.addCC(event, player, tile);
            ButtonHelper.sendMessageToRightStratThread(
                    player,
                    game,
                    render(
                            Msg.of("common.faction.titansMech.placedToken")
                                    .with("player", emojiArg(player))
                                    .with("planet", planetArg(planet, game)),
                            Lang.of(game),
                            game),
                    "construction");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void checkForStymie(Game game, Player activePlayer, Tile tile) {
        for (Player p2 : ButtonHelper.getOtherPlayersWithUnitsInTheSystem(activePlayer, game, tile)) {
            if ((p2.getPromissoryNotes().containsKey("stymie") && game.getPNOwner("stymie") != p2)
                    || p2.hasTech("tf-stymie")) {
                Msg msg = Msg.of("common.faction.stymie.offer")
                        .with("player", unfoggedArg(p2))
                        .with("target", Arg.raw(activePlayer.getFactionEmojiOrColor()));
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "stymiePlayerStep1_" + activePlayer.getFaction(),
                        Msg.of("common.faction.stymie.button"),
                        Lang.of(p2)));
                buttons.add(Buttons.declineDeleteButtons(Lang.of(p2)));
                sendToCardsInfo(p2, msg, buttons);
            }
        }
    }

    @ButtonHandler("stymiePlayerStep1_")
    public static void resolveStymiePlayerStep1(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player activePlayer = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        Msg msg = Msg.of("common.faction.stymie.chooseSystem").with("player", unfoggedArg(player));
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
        sendToCorrectChannel(player, msg, buttons);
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
                render(
                        Msg.of("common.faction.stymie.byYou")
                                .with("player", unfoggedArg(player))
                                .with("system", systemArg(tile, game, player)),
                        Lang.forCorrectChannel(player),
                        game),
                p2,
                render(
                        Msg.of("common.faction.stymie.againstYou")
                                .with("player", unfoggedArg(p2))
                                .with("system", systemArg(tile, game, p2)),
                        Lang.forCorrectChannel(p2),
                        game),
                render(
                        Msg.of("common.faction.stymie.public")
                                .with("player", unfoggedArg(player))
                                .with("target", unfoggedArg(p2))
                                .with("system", systemArg(tile, game, player)),
                        Lang.of(game),
                        game));
    }

    public static void offerASNButtonsStep1(Game game, Player player, String warfareOrTactical) {
        Msg msg = Msg.of("common.faction.agencySupplyNetwork.offer").with("player", unfoggedArg(player));
        List<Button> buttons = new ArrayList<>();
        Set<Tile> tiles = ButtonHelper.getTilesOfUnitsWithProduction(player, game);
        for (Tile tile : tiles) {
            buttons.add(Buttons.green(
                    "asnStep2_" + tile.getPosition() + "_" + warfareOrTactical, tile.getRepresentation()));
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(player)));
        sendToCardsInfo(player, msg, buttons);
    }

    @ButtonHandler("asnStep2_")
    public static void resolveASNStep2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        String msg = render(
                Msg.of("common.faction.agencySupplyNetwork.resolving")
                        .with("player", emojiArg(player))
                        .with("system", Arg.raw(tile.getRepresentation())),
                Lang.of(game),
                game);
        game.setStoredValue("ASN" + player.getFaction(), "used");
        String warfareOrTactical = buttonID.split("_")[2];
        ButtonHelper.sendMessageToRightStratThread(player, game, msg, warfareOrTactical);
        List<Button> buttons;
        buttons = Helper.getPlaceUnitButtons(event, player, game, tile, warfareOrTactical + "asn", "place");
        String message = render(
                        Msg.of("common.faction.agencySupplyNetwork.produce").with("player", nameArg(player)),
                        Lang.of(player),
                        game)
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
            Msg msg2 = Msg.of("common.faction.agencySupplyNetwork.productionBiomes")
                    .with("player", nameArg(player));
            List<Button> buttons2 = new ArrayList<>();
            buttons2.add(Buttons.USE_PRODUCTION_BIOMES);
            sendToCorrectChannel(player, msg2, buttons2);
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
        Msg msg = Msg.of("common.faction.saarMech.placed")
                .with("player", emojiArg(player))
                .with("tradeGoods", Arg.raw(player.gainTG(-1)))
                .with("planet", planetArg(planet, game));
        delete(event);
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "mech " + planet);
        sendToCorrectChannel(player, msg);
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
        sendToCorrectChannel(player, startingTechPrompt("common.faction.startingTech.keleres", player, "first"), techs);
        sendToCorrectChannel(
                player, startingTechPrompt("common.faction.startingTech.keleres", player, "second"), techs2);
    }

    private static Msg startingTechPrompt(String key, Player player, String order) {
        return Msg.of(key).with("player", unfoggedArg(player)).with("order", Arg.raw(order));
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
        sendToCorrectChannel(player, startingTechPrompt("common.faction.startingTech.argent", player, "first"), techs);
        sendToCorrectChannel(
                player, startingTechPrompt("common.faction.startingTech.argent", player, "second"), techs2);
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
        sendToCorrectChannel(
                player, Msg.of("common.faction.startingTech.winnu").with("player", unfoggedArg(player)), techs);
    }

    public static void offerSpyNetOptions(Player player) {
        Msg msg = Msg.of("common.faction.spyNet.choose").with("player", nameArg(player));
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("spyNetPlayerChooses", Msg.of("common.faction.choose.button"), Lang.of(player)));
        buttons.add(Buttons.green("spyNetYssarilChooses", Msg.of("common.faction.delegate.button"), Lang.of(player)));
        sendToCardsInfo(player, msg, buttons);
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
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("common.faction.fightersToSpace")
                        .with("player", emojiArg(player))
                        .with("position", Arg.raw(pos)),
                game);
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
                        Msg.of("common.faction.raghsCall.use.button").with("planet", planetArg(uH.getName(), game)),
                        Lang.of(game)));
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

        String result = render(
                        Msg.of("common.faction.ambush.rolling")
                                .with("player", Arg.raw(player.getFactionEmojiOrColor())),
                        Lang.of(game),
                        game)
                + "\n";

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
                            Msg.of("common.faction.ambush.assignHits")
                                    .with("player", nameArg(p2))
                                    .with("count", totalHits),
                            game,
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
                Msg msg = Msg.of("common.faction.giftOfPrescience.prePlay").with("player", nameArg(player));
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "resolvePreassignment_Play Naalu PN",
                        Msg.of("common.faction.prescience.button"),
                        Lang.of(game)));
                buttons.add(Buttons.declineDeleteButtons(Lang.of(player)));
                sendToCardsInfo(player, msg, buttons);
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
                    Msg.of("common.faction.raghsCall.choosePlanet").with("player", unfoggedArg(player)),
                    game,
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
                        Msg.of("common.faction.relocateTo.button").with("planet", planetArg(planet, game)),
                        Lang.of(game)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("common.faction.raghsCall.choosePlanet").with("player", unfoggedArg(player)),
                game,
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
                        Msg.of("common.faction.relocateTo.button").with("planet", planetArg(planet, game)),
                        Lang.of(game)));
            }
        }
        sendToCorrectChannel(
                hacan,
                Msg.of("common.faction.hacanMech.chooseDestination").with("player", unfoggedArg(hacan)),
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
        String message = render(
                Msg.of("common.faction.productionBiomes.receiverGained")
                        .with("player", nameArg(player))
                        .with("emoji", Arg.emoji(FactionEmojis.Hacan))
                        .with("before", oldTg)
                        .with("after", player.getTg()),
                Lang.of(game),
                game);
        FoWHelper.notifyPlayerAndAffectedInFog(game, player, hacan, message);
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 2);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void resolveProductionBiomesStep1(Player hacan, Game game, GenericInteractionCreateEvent event) {
        int oldStratCC = hacan.getStrategicCC();
        if (oldStratCC < 1) {
            sendToCorrectChannel(
                    hacan, Msg.of("common.faction.productionBiomes.noTokens").with("player", emojiArg(hacan)));
            return;
        }

        int oldTg = hacan.getTg();
        hacan.setTg(oldTg + 4);
        hacan.setStrategicCC(oldStratCC - 1);
        ButtonHelperCommanders.resolveMuaatCommanderCheck(hacan, game, event);
        sendToCorrectChannel(
                hacan,
                Msg.of("common.faction.productionBiomes.gained")
                        .with("player", emojiArg(hacan))
                        .with("before", oldTg)
                        .with("after", hacan.getTg()));
        ButtonHelperAbilities.pillageCheck(hacan, game);
        ButtonHelperAgents.resolveArtunoCheck(hacan, 4);

        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == hacan) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("productionBiomes_" + p2.getFaction(), "gray", p2));
        }
        sendToCorrectChannel(
                hacan,
                Msg.of("common.faction.productionBiomes.choosePlayer").with("player", unfoggedArg(hacan)),
                buttons);
    }

    @ButtonHandler("startQDN")
    public static void resolveQuantumDataHubNodeStep1(Player hacan, Game game, ButtonInteractionEvent event) {
        hacan.exhaustTech("qdn");
        int oldStratCC = hacan.getStrategicCC();
        if (oldStratCC < 1) {
            sendToCorrectChannel(
                    hacan, Msg.of("common.faction.quantumDatahub.noTokens").with("player", emojiArg(hacan)));
            return;
        }

        hacan.setStrategicCC(oldStratCC - 1);
        ButtonHelperCommanders.resolveMuaatCommanderCheck(hacan, game, event);

        sendToCorrectChannel(
                hacan,
                Msg.of("common.faction.quantumDatahub.spent")
                        .with("player", emojiArg(hacan))
                        .with("tradeGoods", Arg.raw(hacan.gainTG(-3))));

        List<Button> buttons = getSwapSCButtons(game, "qdn", hacan);
        sendToCorrectChannel(
                hacan,
                Msg.of("common.faction.quantumDatahub.choosePlayer").with("player", unfoggedArg(hacan)),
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
                        Msg.of("common.faction.swapStrategyCards.swap.button")
                                .with("mine", Arg.raw(Helper.getSCName(sc2, game)))
                                .with("theirs", Arg.raw(Helper.getSCName(sc, game))),
                        Lang.forCorrectChannel(player)));
            }
        }
        sendToCorrectChannel(
                player, Msg.of("common.faction.swapStrategyCards.choose").with("player", unfoggedArg(player)), buttons);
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
            sendToCorrectChannel(
                    player2,
                    Msg.of("common.faction.quantumDatahub.consolation")
                            .with("player", emojiArg(player2))
                            .with("tradeGoods", Arg.raw(player2.gainTG(3, true))));
        }

        int player1SC = Integer.parseInt(buttonID.split("_")[4]);
        int player2SC = Integer.parseInt(buttonID.split("_")[3]);
        player1.addSC(player2SC);
        player1.removeSC(player1SC);
        player2.addSC(player1SC);
        player2.removeSC(player2SC);
        String sb = render(
                        Msg.of("common.faction.swapStrategyCards.swapped")
                                .with("player", nameArg(player1))
                                .with("other", nameArg(player2)),
                        Lang.forCorrectChannel(player2),
                        game)
                + "\n> "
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
        Msg message2 = Msg.of("common.faction.raghsCall.moved")
                .with("player", Arg.raw(player.getFactionEmojiOrColor()))
                .with("planet", planetArg(origPlanet, game))
                .with("destination", planetArg(newPlanet, game));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(player.getPrivateChannel(), message2, Lang.of(player), game);
            MessageHelper.sendMessageToChannel(saar.getPrivateChannel(), message2, Lang.of(saar), game);
        } else {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message2, game);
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
        Arg.Value ident = Arg.raw(hacan.getFactionEmojiOrColor());
        Msg message2 = Msg.of("common.faction.hacanMech.traded")
                .with("player", ident)
                .with("planet", planetArg(origPlanet, game))
                .with("receiver", Arg.raw(p2.getFactionEmojiOrColor()))
                .with("destination", planetArg(newPlanet, game));
        Msg completeTransaction = Msg.of("common.faction.hacanMech.complete").with("player", ident);
        goAgainButtons.add(button);
        goAgainButtons.add(done);
        goAgainButtons.add(Buttons.green(
                "demandSomething_" + p2.getColor(), Msg.of("common.faction.return.button"), Lang.of(game)));
        sendToCorrectChannel(hacan, message2);
        if (!TransactionHelper.useNewTransactionModel(game)) {
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        hacan.getPrivateChannel(), completeTransaction, Lang.of(hacan), game, goAgainButtons);
                MessageHelper.sendMessageToChannel(p2.getPrivateChannel(), message2, Lang.of(p2), game);
            } else {

                MessageHelper.sendMessageToChannelWithButtons(
                        game.getMainGameChannel(), completeTransaction, game, goAgainButtons);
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
            sendToCorrectChannel(cabal, prisonText("common.faction.prison.releasedToken", cabal, unit));
        } else if (cabal == player) {
            sendToCorrectChannel(cabal, prisonText("common.faction.prison.releasedOwn", cabal, unit));
        } else if (game.isFowMode()) {
            sendToCorrectChannel(
                    cabal,
                    prisonText("common.faction.prison.releasedFrom", cabal, unit)
                            .with("owner", Arg.raw(player.getFactionEmojiOrColor())));
            sendToCorrectChannel(player, prisonText("common.faction.prison.yoursReleased", player, unit));
        } else {
            sendToCorrectChannel(
                    cabal,
                    prisonText("common.faction.prison.releasedAndReturned", cabal, unit)
                            .with("owner", unfoggedArg(player)));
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

    private static Msg prisonText(String key, Player player, String unit) {
        return Msg.of(key).with("player", unfoggedArg(player)).with("unit", Arg.raw(unit));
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
                    sendToCorrectChannel(
                            cabal,
                            prisonText("common.faction.prison.blockadeReleased", cabal, unit)
                                    .with("count", amount)
                                    .with("owner", Arg.raw(blockader.getFactionEmojiOrColor())));
                    if (cabal != blockader) {
                        sendToCorrectChannel(
                                blockader,
                                prisonText("common.faction.prison.blockadeYours", blockader, unit)
                                        .with("count", amount));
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
                                Msg.of("common.faction.vortexer.infantryOnPlanet.button")
                                        .with("planet", planetArg(uH.getName(), game)),
                                Lang.of(game),
                                UnitEmojis.infantry));
                    }

                } else {
                    if (hasFF) {
                        buttons.add(Buttons.blue(
                                player.factionButtonChecker() + "vortexRevive_" + tile.getPosition() + "_fighter_"
                                        + uH.getName(),
                                Msg.of("common.faction.vortexer.fighter.button")
                                        .with("system", Arg.raw(tile.getRepresentationForButtons())),
                                Lang.of(game),
                                UnitEmojis.fighter));
                    }
                    if (hasInf) {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "vortexRevive_" + tile.getPosition() + "_infantry_"
                                        + uH.getName(),
                                Msg.of("common.faction.vortexer.infantryInSpace.button")
                                        .with("system", Arg.raw(tile.getRepresentationForButtons())),
                                Lang.of(game),
                                UnitEmojis.infantry));
                    }
                }
            }
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons", Msg.of("common.done.button"), Lang.of(game)));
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
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("common.faction.vortexer.placedInSpace")
                            .with("player", unfoggedArg(player))
                            .with("unit", Arg.raw(unit))
                            .with("position", Arg.raw(pos))
                            .with("count", amount),
                    game);
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + unit);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("common.faction.vortexer.placedOnPlanet")
                            .with("player", unfoggedArg(player))
                            .with("unit", Arg.raw(unit))
                            .with("planet", planetArg(uHName, game))
                            .with("count", amount),
                    game);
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
                Msg.of("common.faction.vortexer.choose").with("player", unfoggedArg(player)),
                game,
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
                    sendToCorrectChannel(
                            voter,
                            Msg.of("common.faction.geneticRecombination.forced")
                                    .with("player", nameArg(p2))
                                    .with("target", nameArg(voter)));
                    if (voter.getFleetCC() > 0) {

                        String prefix = voter.factionButtonChecker() + "geneticRecombination_" + p2.getUserID() + "_";
                        List<Button> buttons = new ArrayList<>();
                        buttons.add(
                                Buttons.blue(prefix + "accept", Msg.of("common.faction.vote.button"), Lang.of(game)));
                        buttons.add(
                                Buttons.red(prefix + "decline", Msg.of("common.faction.fleet.button"), Lang.of(game)));
                        sendToCorrectChannel(
                                voter,
                                Msg.of("common.faction.geneticRecombination.option")
                                        .with("player", nameArg(voter)),
                                buttons);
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
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("common.faction.geneticRecombination.accepted")
                            .with("player", nameArg(player))
                            .with("owner", nameArg(mahactPlayer)),
                    game);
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
                            Msg.of("common.faction.mechRepair.repaired")
                                    .with("player", emojiArg(player))
                                    .with("count", damaged)
                                    .with("system", systemArg(tile, game, player)),
                            game);
                }
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Msg.of("common.faction.mechRepair.spent").with("player", emojiArg(player)), game);
    }

    @ButtonHandler("ralnelPull")
    public static void ralnelPull(ButtonInteractionEvent event, Game game, Player player, String buttonID) {

        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);

        Planet planetUnit = tile.getUnitHolderFromPlanet(buttonID.split("_")[2]);
        List<Button> buttons = getRalnelPullButtons(player, game, tile, planetUnit);

        Msg message = Msg.of("common.faction.ralNelMech.pull")
                .with("player", unfoggedArg(player))
                .with("planet", planetArg(buttonID.split("_")[2], game));
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, game, buttons);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, game, buttons);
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
                    Msg label = Msg.of("common.faction.ralNelMech.unit.button")
                            .with("unit", Arg.raw("infantry"))
                            .with("planet", Arg.raw(planetName2));
                    buttons.add(Buttons.green(id, label, Lang.of(game), UnitEmojis.infantry));
                }
                if (numMechs > 0 && !planetId.equalsIgnoreCase(planetId2)) {
                    String id = "ralnelMechPull_mech_" + planetId + "_" + planetId2;
                    Msg label = Msg.of("common.faction.ralNelMech.unit.button")
                            .with("unit", Arg.raw("mech"))
                            .with("planet", Arg.raw(planetName2));
                    buttons.add(Buttons.blue(id, label, Lang.of(game), UnitEmojis.mech));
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
                message + "\n"
                        + render(
                                Msg.of("common.faction.mechReroll.rolledAgainst")
                                        .with("opponent", Arg.raw(p2.getRepresentationNoPing())),
                                Lang.of(game),
                                game)
                        + "\n\n");
        if (h > 0) {
            Msg msg = Msg.of("common.faction.mechReroll.assignHits")
                    .with("player", unfoggedArg(p2))
                    .with("count", h);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.blue(
                    "getDamageButtons_" + tile.getPosition() + "deleteThis_groundcombat",
                    Msg.of("common.faction.mechReroll.assignHits.button").with("count", h),
                    Lang.of(game)));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, game, buttons);
        }

        RemoveUnitService.removeUnits(event, p1.getNomboxTile(), game, p1.getColor(), "1 inf");
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("common.faction.mechReroll.used")
                        .with("player", emojiArg(p1))
                        .with("count", p1.getNombox().getUnitCount(UnitType.Infantry, p1))
                        .with("planet", planetArg(planetN, game)),
                game);
    }

    private static String creussWashText(
            Game game, Player player, Player other, int washed, int remaining, int tradeGoodsGained) {
        Arg.Value tradeGoods = Arg.raw(player.gainTG(tradeGoodsGained));
        Arg.Value otherName = Arg.raw(other.getFactionEmojiOrColor());
        Msg text = remaining <= 0
                ? Msg.of("common.faction.creussWash.all").with("count", washed)
                : Msg.of("common.faction.creussWash.some")
                        .with("washed", washed)
                        .with("total", washed + remaining)
                        .with("remaining", remaining);
        return render(
                text.with("player", unfoggedArg(player))
                        .with("tradeGoods", tradeGoods)
                        .with("other", otherName),
                Lang.of(game),
                game);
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
            String message = creussWashText(game, player, p2, wash, player.getCommodities(), wash) + "\n"
                    + creussWashText(game, p2, player, wash, p2.getCommodities(), wash);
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
            String message = creussWashText(game, player, p2, Math.min(wash, commP1), commP1 - wash, commP1) + "\n"
                    + creussWashText(game, p2, player, Math.min(wash, commP2), commP2 - wash, commP2);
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
                Msg message = Msg.of("common.faction.custodiaVigilia.gain").with("player", unfoggedArg(p2));
                Msg message2 = Msg.of("common.tokens.redistribute")
                        .with("player", unfoggedArg(p2))
                        .with("tokens", Arg.raw(p2.getCCRepresentation()));
                game.setStoredValue("originalCCsFor" + p2.getFaction(), p2.getCCRepresentation());
                sendToCorrectChannel(p2, message);
                sendToCorrectChannel(p2, message2, buttons);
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
            TechnologyModel researched = Mapper.getTech(AliasHandler.resolveTech(tech));
            boolean ownerIsJolNar =
                    "jolnar".equalsIgnoreCase(game.getPNOwner("ra").getFaction());
            Msg msg = Msg.of("common.faction.researchAgreement.offer")
                    .with("player", unfoggedArg(p2))
                    .with("owner", Arg.raw(ownerIsJolNar ? "jolnar" : "other"))
                    .with("tech", Arg.raw(researched.getRepresentation(false)));
            Button transact = Buttons.green(
                    "resolvePNPlay_ra_" + AliasHandler.resolveTech(tech),
                    Msg.of("common.faction.researchAgreement.acquire.button")
                            .with("tech", Arg.model(ModelType.TECHNOLOGY, researched.getAlias())),
                    Lang.of(p2));
            List<Button> buttons = new ArrayList<>();
            buttons.add(transact);
            buttons.add(Buttons.declineDeleteButtons(Lang.of(p2)));
            sendToCardsInfo(p2, msg, buttons);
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
            String msg = render(
                    Msg.of("common.faction.militarySupport.offer")
                            .with("player", unfoggedArg(p2))
                            .with("owner", Arg.raw(game.isFrankenGame() ? "other" : "sol")),
                    Lang.of(p2),
                    game);
            if (!game.isFowMode()) {
                msg += " "
                        + render(
                                Msg.of("common.faction.militarySupport.tokens").with("count", player.getStrategicCC()),
                                Lang.of(p2),
                                game);
            }
            Button transact = Buttons.green("resolvePNPlay_ms", Msg.of("common.faction.support.button"), Lang.of(p2));
            List<Button> buttons = new ArrayList<>();
            buttons.add(transact);
            buttons.add(Buttons.declineDeleteButtons(Lang.of(p2)));
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
        }
    }

    public static void resolveExpLook(Player player, Game game, GenericInteractionCreateEvent event, String deckType) {
        List<String> deck = game.getExploreDeck(deckType);
        String traitNameWithEmoji = ExploreEmojis.getTraitEmoji(deckType) + deckType;
        if (deck.isEmpty() && game.getExploreDiscard(deckType).isEmpty()) {
            sendToCorrectChannel(player, exploreDeckText("common.faction.exploreLook.empty", deckType));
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
            sendToCorrectChannel(
                    player,
                    exploreDeckText("common.faction.exploreLook.looked", deckType)
                            .with("player", Arg.player(player, Arg.PlayerForm.UNFOGGED_NO_PING)));
        }

        // Cards Info Message
        String topCard = deck.getFirst();
        if (!game.isTwilightsFallMode()) {
            game.setStoredValue("lastExpLookedAt" + player.getFaction() + deckType, topCard);
        }
        ExploreModel explore = Mapper.getExplore(topCard);
        String message = render(
                exploreDeckText("common.faction.exploreLook.saw", deckType)
                        .with("card", Arg.model(ModelType.EXPLORE, topCard)),
                Lang.of(player),
                game);
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCardsInfoThread(), message, explore.getRepresentationEmbed());
    }

    private static Msg exploreDeckText(String key, String deckType) {
        return Msg.of(key)
                .with("emoji", Arg.emoji(ExploreEmojis.getTraitEmoji(deckType)))
                .with("trait", Arg.raw(deckType));
    }

    public static void resolveExpDiscard(Player player, Game game, ButtonInteractionEvent event, String deckType) {
        List<String> deck = game.getExploreDeck(deckType);
        String topCard = deck.getFirst();

        sendToCorrectChannel(
                player,
                Msg.of("common.faction.exploreLook.discarded")
                        .with("player", nameArg(player))
                        .with("trait", Arg.raw(deckType))
                        .with("card", Arg.model(ModelType.EXPLORE, topCard)));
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
        String msg = render(
                Msg.of("common.faction.chaosMapping.using").with("player", emojiArg(p1)),
                Lang.forCorrectChannel(p1),
                game);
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
        sendToCorrectChannel(p1, Msg.of("common.faction.chaosMapping.chooseSystem"), buttons);
    }

    @ButtonHandler("startRedTFDeploy")
    public static void startRedTFDeploy(Game game, Player p1, ButtonInteractionEvent event) {
        List<Button> buttons =
                new ArrayList<>(Helper.getTileWithShipsPlaceUnitButtons(p1, game, "fs", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToEventChannel(
                event, Msg.of("common.faction.discardDeploy.flagship").with("player", emojiArg(p1)), game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.buttonHelperFactionSpecific.chooseWhichSystemWishPlace"),
                                Lang.of(game),
                                game),
                buttons);
        if (p1.hasUnit("redtf_mech") && ButtonHelper.getNumberOfUnitsOnTheBoard(game, p1, "mech", true) < 4) {
            Msg message3 = Msg.of("common.faction.discardDeploy.mech");
            List<Button> buttons2 = new ArrayList<>(
                    Helper.getTileWithShipsPlaceUnitButtons(p1, game, "mech", "placeOneNDone_skipbuild"));
            buttons.add(Buttons.red("deleteButtons", Msg.of("common.faction.declineMech.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message3, game, buttons2);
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
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("common.faction.mentakHero.placed")
                        .with("player", unfoggedArg(mentak))
                        .with("count", amount)
                        .with("unit", Arg.raw(unit))
                        .with("owner", nameArg(player)),
                game);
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
        Msg msg = Msg.of("common.faction.devour.blockaded")
                .with("player", unfoggedArg(cabal))
                .with("count", amount)
                .with("unit", Arg.raw(unit))
                .with("owner", Arg.raw(player.getRepresentationNoPing()));
        String unitP = AliasHandler.resolveUnit(unit);
        unit = Units.findUnitType(unitP).humanReadableName().toLowerCase();
        if (unitP.contains("sd")
                || unitP.contains("pd")
                || (cabal.getAllianceMembers().contains(player.getFaction()) && !cabalAgent)) {
            return;
        }
        if (!isCabalBlockadedByPlayer(player, game, cabal)) {
            msg = Msg.of("common.faction.devour.eaten")
                    .with("player", emojiArg(cabal))
                    .with("count", amount)
                    .with("unit", Arg.raw(unit))
                    .with("owner", Arg.raw(player.getRepresentationNoPing()));
            String color = player.getColor();

            if (unitP.contains("ff") || unitP.contains("gf")) {
                color = cabal.getColor();
            }

            AddUnitService.addUnits(event, cabal.getNomboxTile(), game, color, amount + " " + unitP);
        }
        sendToCorrectChannel(cabal, msg);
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

        sendToCorrectChannel(
                killer,
                Msg.of("common.faction.totalWar.gained")
                        .with("player", Arg.raw(killer.getRepresentationNoPing()))
                        .with("count", winnings)
                        .with("planet", planetArg(planet, game))
                        .with("total", newAmount)
                        .with("owner", Arg.raw(player.getRepresentationNoPing())));
    }

    @ButtonHandler("letnevMechRes_")
    public static void resolveLetnevMech(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + unit + " " + planet);
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 infantry " + planet);
        List<Button> options = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("common.faction.letnevMech.replaced")
                        .with("player", Arg.raw(player.getRepresentationNoPing()))
                        .with("unit", Arg.raw(unit))
                        .with("planet", planetArg(planet, game)),
                game);
        options.add(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("common.faction.letnevMech.pay").with("player", unfoggedArg(player)),
                game,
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
                    Msg message = Msg.of("common.faction.darkPact.triggered").with("player", unfoggedArg(sender));
                    sender.setTg(sender.getTg() + 1);
                    MessageHelper.sendMessageToChannel(channel, message, Lang.forCorrectChannel(sender), game);
                    message = Msg.of("common.faction.darkPact.triggered").with("player", unfoggedArg(receiver));
                    receiver.setTg(receiver.getTg() + 1);
                    if (game.isFowMode()) {
                        channel = receiver.getPrivateChannel();
                    }
                    MessageHelper.sendMessageToChannel(channel, message, Lang.forCorrectChannel(receiver), game);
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
        Msg buttonText = Msg.of("common.faction.vortex.capture.button")
                .with("color", Arg.raw(unitKey.getColor()))
                .with("unit", Arg.raw(unitKey.unitType().humanReadableName()));
        return Buttons.red(buttonID, buttonText, Lang.of(game), unitKey.unitEmoji());
    }

    @ButtonHandler("cabalVortextCapture_")
    public static void resolveVortexCapture(String buttonID, Player player, Game game, ButtonInteractionEvent event) {
        String unit = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        sendToCorrectChannel(
                p2,
                Msg.of("common.faction.vortex.consumed")
                        .with("player", unfoggedArg(p2))
                        .with("unit", Arg.raw(unit)));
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
        sendToCorrectChannel(player, Msg.of("common.faction.terraform.choosePlanet"), buttons);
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
        String secretScoreMsg = render(Msg.of("common.faction.takeActionCard.choose"), Lang.of(thief), thief.getGame());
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

        String acID = null;
        for (Map.Entry<String, Integer> so : player2.getActionCards().entrySet()) {
            if (so.getValue().equals(acNum)) {
                acID = so.getKey();
            }
        }
        if (game.isFowMode()) {
            Msg taken = Msg.of("common.faction.takeActionCard.takenAnonymously")
                    .with("number", acNum)
                    .with("target", Arg.raw(player2.getColor()));
            MessageHelper.sendMessageToChannel(player.getPrivateChannel(), taken, Lang.of(player), game);
            MessageHelper.sendMessageToChannel(player2.getPrivateChannel(), taken, Lang.of(player2), game);
        } else {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("common.faction.takeActionCard.taken")
                            .with("player", unfoggedArg(player))
                            .with("number", acNum)
                            .with("target", nameArg(player2)),
                    game);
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
        sendToCardsInfo(
                player,
                Msg.of("common.faction.takeActionCard.acquired")
                        .with("player", unfoggedArg(player))
                        .with("card", Arg.raw(acID)));
        sendToCardsInfo(
                player2,
                Msg.of("common.faction.takeActionCard.lost")
                        .with("player", unfoggedArg(player2))
                        .with("card", Arg.raw(acID)));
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

    public static List<Button> getCreussIFFTypeOptions(Game game) {
        return getCreussWormholeTypeButtons(game, "creussIFFStart");
    }

    private static List<Button> getCreussWormholeTypeButtons(Game game, String idPrefix) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(
                idPrefix + "_alpha",
                Msg.of("common.faction.creussWormhole.alpha.button"),
                Lang.of(game),
                MiscEmojis.CreussAlpha));
        buttons.add(Buttons.green(
                idPrefix + "_beta",
                Msg.of("common.faction.creussWormhole.beta.button"),
                Lang.of(game),
                MiscEmojis.CreussBeta));
        buttons.add(Buttons.blue(
                idPrefix + "_gamma",
                Msg.of("common.faction.creussWormhole.gamma.button"),
                Lang.of(game),
                MiscEmojis.CreussGamma));
        return buttons;
    }

    private static Msg moveCreussWormhole(Game game, Player player, Tile tile, String type) {
        String tokenName = "creuss" + type;
        tile.addToken(Mapper.getTokenID(tokenName), Constants.SPACE);
        Tile origin = removeCreussWormholeFromOtherTile(game, tile, tokenName);
        return withOrigin(Msg.of("common.faction.creussWormhole.moved"), origin, game, player)
                .with("player", nameArg(player))
                .with("token", Arg.raw(MiscEmojis.getCreussWormhole(tokenName).toString()))
                .with("type", Arg.raw(type))
                .with("system", systemArg(tile, game, player));
    }

    @Nullable
    private static Tile removeCreussWormholeFromOtherTile(Game game, Tile destination, String tokenName) {
        for (Tile tile : game.getTileMap().values()) {
            if (!destination.equals(tile) && tile.removeToken(Mapper.getTokenID(tokenName), Constants.SPACE)) {
                return tile;
            }
        }
        return null;
    }

    private static Msg withOrigin(Msg msg, @Nullable Tile origin, Game game, Player player) {
        return msg.with("from", Arg.raw(origin == null ? "none" : "yes"))
                .with("origin", origin == null ? Arg.raw("") : systemArg(origin, game, player));
    }

    @ButtonHandler("creussMechStep3_")
    public static void creussMechStep3(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String tilePos = buttonID.split("_")[1];
        String type = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(tilePos);
        String msg = render(moveCreussWormhole(game, player, tile, type), Lang.forCorrectChannel(player), game);
        for (UnitHolder uH : tile.getUnitHolders().values()) {
            if (uH.getUnitCount(UnitType.Mech, player.getColor()) > 0) {
                String name = uH.getName();
                if ("space".equals(name)) {
                    name = "";
                }
                RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 mech " + name);
                msg += "\n"
                        + render(
                                Msg.of("common.faction.creussWormhole.mechRemoved")
                                        .with("player", emojiArg(player))
                                        .with("system", Arg.raw(tile.getRepresentation()))
                                        .with("holder", Arg.raw(uH.getName())),
                                Lang.forCorrectChannel(player),
                                game);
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
        Tile tile = game.getTileByPosition(tilePos);
        sendToCorrectChannel(player, moveCreussWormhole(game, player, tile, type));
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
        String tilePos = buttonID.split("_")[1];
        List<Button> buttons = getCreussWormholeTypeButtons(game, "creussTFCruiserStep3_" + tilePos);
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.creussWormhole.chooseType")
                        .with("player", unfoggedArg(player))
                        .with("position", Arg.raw(tilePos)),
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussMechStep2_")
    public static void creussMechStep2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String tilePos = buttonID.split("_")[1];
        List<Button> buttons = getCreussWormholeTypeButtons(game, "creussMechStep3_" + tilePos);
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.creussWormhole.chooseType")
                        .with("player", unfoggedArg(player))
                        .with("position", Arg.raw(tilePos)),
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
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.creussWormhole.chooseMech").with("player", unfoggedArg(player)),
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
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.creussWormhole.chooseCruiser").with("player", unfoggedArg(player)),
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
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.acquiescence.marked")
                        .with("player", unfoggedArg(player))
                        .with("strategyCard", Arg.raw(Helper.getSCName(sc, game))));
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
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + planet);
        String opponent = "";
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
        boolean hideOpponent = game.isFowMode() || opponent.isEmpty();
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("common.faction.greyfireMutagen.replaced")
                        .with("player", game.isFowMode() ? emojiArg(player) : Arg.raw(player.getRepresentationNoPing()))
                        .with("opponent", Arg.raw(hideOpponent ? "unnamed" : "named"))
                        .with("opponentName", Arg.raw(hideOpponent ? "" : opponent))
                        .with("planet", planetArg(planet, game)),
                game);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussIFFStart_")
    public static void resolveCreussIFFStart(
            Game game, @NotNull Player player, String buttonID, ButtonInteractionEvent event) {
        String type = buttonID.split("_")[1];
        List<Button> buttons = getCreusIFFLocationOptions(game, player, type);
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.creussIff.chooseSystem")
                        .with("player", Arg.raw(player.getFactionEmojiOrColor()))
                        .with("type", Arg.raw(type)),
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("creussIFFResolve_")
    public static void resolveCreussIFF(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String type = buttonID.split("_")[1];
        String pos = buttonID.split("_")[2];
        String tokenName = "creuss" + type;
        Tile tile = game.getTileByPosition(pos);
        Msg msg;
        if (game.isFowMode() && !isTileCreussIFFSuitable(game, player, tile)) {
            msg = Msg.of("common.faction.creussIff.unsuitable").with("position", Arg.raw(pos));
        } else {
            boolean scar = tile.isScar(game);
            if (!scar) {
                tile.addToken(Mapper.getTokenID(tokenName), Constants.SPACE);
            }
            Msg moved = Msg.of(scar ? "common.faction.creussIff.scar" : "common.faction.creussIff.moved")
                    .with("player", nameArg(player))
                    .with(
                            "token",
                            Arg.raw(MiscEmojis.getCreussWormhole(tokenName).toString()))
                    .with("system", systemArg(tile, game, player));
            msg = withOrigin(moved, removeCreussWormholeFromOtherTile(game, tile, tokenName), game, player);
        }
        sendToCorrectChannel(player, msg);

        for (Player p2 : game.getRealPlayers()) {
            CommanderUnlockCheckService.checkPlayer(p2, "ghost");
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("severResolve_")
    public static void severCreussIFF(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        tile.addToken(Constants.TOKEN_SEVERED, Constants.SPACE);
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.creussIff.severed")
                        .with("player", nameArg(player))
                        .with("system", systemArg(tile, game, player)));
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
            buttons.add(Buttons.red(
                    "blindIFFSelection_" + type + "~MDL",
                    Msg.of("common.faction.creussIff.blindTile.button"),
                    Lang.of(game)));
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
    public static void offerBlindIFFSelection(ButtonInteractionEvent event, Game game, String buttonID) {
        String type = substringBetween(buttonID, "blindIFFSelection_", "~MDL");
        TextInput position = TextInput.create(Constants.POSITION, TextInputStyle.SHORT)
                .setRequired(true)
                .build();

        Modal blindSelectionModal = Modal.create(
                        "blindIFFSelection_" + type + "_" + event.getMessageId(),
                        DiscordLimits.modalTitle(
                                Msg.of("common.faction.creussIff.position.modalTitle"), Lang.of(game), game))
                .addComponents(Label.of(
                        DiscordLimits.modalLabel(
                                Msg.of("common.faction.creussIff.position.modalLabel")
                                        .with("type", Arg.raw(type)),
                                Lang.of(game),
                                game),
                        position))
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
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.faction.creussIff.invalidPosition").with("position", position),
                    game);
            return;
        }

        Tile tile = game.getTileByPosition(position);
        if (FOWPlusService.isVoid(game, position)) {
            tile = FOWPlusService.voidTile(position);
        }
        List<Button> chooseTileButtons = new ArrayList<>();
        chooseTileButtons.add(Buttons.green(
                "creussIFFResolve_" + type + "_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        chooseTileButtons.add(Buttons.red(
                "blindIFFSelection_" + type + "~MDL",
                Msg.of("common.faction.creussIff.changeTile.button"),
                Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("common.faction.creussIff.chooseSystemBlind")
                        .with("player", Arg.raw(player.getFactionEmojiOrColor()))
                        .with("type", Arg.raw(type)),
                game,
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
                announceTemporalCommandSuiteExhausted(player, p2, agentName);
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            if (agent.contains("absol")) {
                p2.removeExhaustedRelic("absol_jr");
                announceTemporalCommandSuiteExhausted(player, p2, agent);
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            return;
        }
        RefreshLeaderService.refreshLeader(p2, playerLeader, game);

        announceTemporalCommandSuiteExhausted(player, p2, agentName);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void announceTemporalCommandSuiteExhausted(Player player, Player agentOwner, String agent) {
        announceReadiedAgent(
                player,
                agentOwner,
                agent,
                Msg.of("common.faction.temporalCommandSuite.exhausted"),
                Msg.of("common.faction.temporalCommandSuite.exhaustedForYou"));
    }

    private static void announceTemporalCommandSuiteTokenSpent(Player player, Player agentOwner, String agent) {
        announceReadiedAgent(
                player,
                agentOwner,
                agent,
                Msg.of("common.faction.temporalCommandSuite.spent"),
                Msg.of("common.faction.temporalCommandSuite.spentForYou"));
    }

    private static void announceReadiedAgent(
            Player player, Player agentOwner, String agent, Msg announcement, Msg ownerNotice) {
        sendToCorrectChannel(
                player,
                announcement
                        .with("player", emojiArg(player))
                        .with("agent", Arg.raw(agent))
                        .with("owner", Arg.raw(agentOwner.getColor())));
        if (agentOwner == player) {
            return;
        }
        sendToCorrectChannel(
                agentOwner,
                ownerNotice
                        .with("player", unfoggedArg(agentOwner))
                        .with("user", Arg.raw(player.getColor()))
                        .with("agent", Arg.raw(agent)));
    }

    @ButtonHandler("useTCS_")
    public static void resolveTCSUse(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("absol_jr", "absoljr");
        String agent = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) return;

        String finsFactionCheckerPrefix = player.factionButtonChecker();
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        Button loseTactic = Buttons.red(
                finsFactionCheckerPrefix + "decrease_tactic_cc", Msg.of("common.tokens.loseTactic.button"), lang);
        Button loseFleet = Buttons.red(
                finsFactionCheckerPrefix + "decrease_fleet_cc", Msg.of("common.tokens.loseFleet.button"), lang);
        Button loseStrat = Buttons.red(
                finsFactionCheckerPrefix + "decrease_strategy_cc", Msg.of("common.tokens.loseStrategy.button"), lang);
        Button DoneGainingCC = Buttons.red(
                finsFactionCheckerPrefix + "deleteButtons",
                Msg.of("common.faction.temporalCommandSuite.doneLosing.button"),
                lang);
        List<Button> buttons = List.of(loseTactic, loseFleet, loseStrat, DoneGainingCC);
        sendToCorrectChannel(
                player,
                Msg.of("common.faction.temporalCommandSuite.loseToken")
                        .with("player", unfoggedArg(player))
                        .with("tokens", Arg.raw(player.getCCRepresentation())),
                buttons);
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
                announceTemporalCommandSuiteTokenSpent(player, p2, agentName);
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            if (agent.contains("absol")) {
                p2.removeExhaustedRelic("absol_jr");
                announceTemporalCommandSuiteTokenSpent(player, p2, agentName);
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            return;
        }
        RefreshLeaderService.refreshLeader(p2, playerLeader, game);

        announceTemporalCommandSuiteTokenSpent(player, p2, agentName);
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
            buttons.add(Buttons.declineDeleteButtons(Lang.forCorrectChannel(player)));
            String message = render(
                            Msg.of("common.faction.salvageOperations.produce").with("player", nameArg(player)),
                            Lang.forCorrectChannel(player),
                            game)
                    + " "
                    + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile);
            MessageHelper.sendSpendSummaryToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        Msg msg = Msg.of("common.faction.salvageOperations.gained")
                .with("player", nameArg(player))
                .with("count", player.getTg());
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        sendToCorrectChannel(player, msg);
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
