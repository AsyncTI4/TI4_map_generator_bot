package ti4.helpers;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.PlotCardsService;
import ti4.discord.interactions.buttons.ids.DoneLandingIds;
import ti4.discord.interactions.commands.planet.PlanetExhaust;
import ti4.discord.interactions.listeners.context.ButtonContext;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.RelicModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.TechnologyModel;
import ti4.service.RemoveCommandCounterService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.agenda.LookAgendaService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.planet.FlipTileService;
import ti4.service.tactical.TacticalActionService;
import ti4.service.tech.PlayerTechService;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class ButtonHelperCommanders {

    @ButtonHandler("cheiranCommanderBlock_")
    public static void cheiranCommanderBlock(Player player, ButtonInteractionEvent event) {
        String msg2;
        int oldThing;
        int newThing;
        if (player.getCommodities() > 0) {
            oldThing = player.getCommodities();
            player.setCommodities(oldThing - 1);
            newThing = player.getCommodities();
            msg2 = "commodity (" + oldThing + "->" + newThing + ")";
        } else if (player.getTg() > 0) {
            oldThing = player.getTg();
            player.setTg(oldThing - 1);
            newThing = player.getTg();
            msg2 = "trade good (" + oldThing + "->" + newThing + ")";
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.buttonHelperCommanders.canTAffordCostSpc"),
                                    Lang.of(player.getGame()),
                                    player.getGame()));
            return;
        }
        String msg = player.getFactionEmojiOrColor() + " used Spc. Phquaiset, the Cheiran commander, spending 1 " + msg2
                + " to cancel 1 hit.\n-# They may do this once per round of combat.";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    @ButtonHandler("kortaliCommanderBlock_")
    public static void kortaliCommanderBlock(Player player, ButtonInteractionEvent event) {
        String msg = player.getFactionEmojiOrColor()
                + " used Queen Lorena, the Kortali commander, to cancel 1 hit in the first round of combat.";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static void olradinCommanderStep1(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getReadiedPlanets()) {
            Tile tile = game.getTileFromPlanet(planet);
            if (game.mecatols().contains(planet) || tile == null || tile.isHomeSystem(game)) {
                continue;
            }
            buttons.add(Buttons.green("olradinCommanderStep2_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        String msg = player.getRepresentationUnfogged()
                + " you may exhaust 1 planet to gain trade goods equal to its influence or resources.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("mentakCommander_")
    public static void mentakCommander(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String color = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(color);
        if (p2 != null) {
            List<Button> stuffToTransButtons = ButtonHelper.getForcedPNSendButtons(game, player, p2);
            String message = p2.getRepresentationUnfogged()
                    + " You've been hit by"
                    + (RandomHelper.isOneInX(1000) ? ", you've been struck by" : "")
                    + " S'ula Mentarion, the Mentak commander. Please choose the promissory note you would most like to send and/or least like to keep.";
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), message, stuffToTransButtons);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "Sent " + color + " the buttons for resolving S'ula Mentarion, the Mentak commander.");
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    @ButtonHandler("qhetHero_")
    public static void qhetHero(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String systemPos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(systemPos);
        // if (player.getTg() < 2) {
        //     MessageHelper.sendMessageToChannel(event.getChannel(), player.getRepresentation() + " you don't have the
        // required two trade goods");
        //     return;
        // }
        // if (player.getStrategicCC() < 1) {
        //     MessageHelper.sendMessageToChannel(event.getChannel(), player.getRepresentation() + " you don't have the
        // required strategy token");
        //     return;
        // }
        if (!CommandCounterHelper.hasCC(player, tile)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    player.getRepresentation() + " the system does not have your command token in it.");
            return;
        }
        RemoveCommandCounterService.fromTile(player.getColor(), tile, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " remove the command token from " + tile.getRepresentationForButtons()
                        + " using Tvor Khage, the Qhet hero.");
    }

    @ButtonHandler("olradinCommanderStep2_")
    public static void olradinCommanderStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planetID = buttonID.split("_")[1];
        Planet planet = ButtonHelper.getUnitHolderFromPlanetName(planetID, game);
        int count = Math.max(planet.getInfluence(), planet.getResources());
        PlanetExhaust.doAction(player, planetID, game);
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, count);
        String msg = player.getRepresentationUnfogged() + " used Knak Halfear, the Olradin Commander, to exhaust "
                + Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetID, game) + " and gain "
                + StringHelper.pluralize(count, "trade good") + " " + player.gainTG(count);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("cymiaeCommanderRes_")
    public static void cymiaeCommanderRes(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String msg = player.getFactionEmoji() + " will discard 1 action card to move or place 1 " + UnitEmojis.mech
                + "mech on " + Helper.getPlanetRepresentation(planet, game) + ".";
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "mech " + planet);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + " use buttons to discard.",
                ActionCardHelper.getDiscardActionCardButtons(player, false));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void yinCommanderSummary(Player player, Game game) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "yincommander")) {
            return;
        }
        StringBuilder summary = new StringBuilder(
                player.getRepresentation()
                        + " you could potentially use Brother Omar, the Yin Commander, to sacrifice 1 infantry"
                        + " and ignore the prerequisites for these technologies (the bot did not check if you have the prerequisites otherwise):\n");
        List<String> techsSummed = getVeldyrCommanderTechs(player, game, true);
        for (String tech : techsSummed) {
            TechnologyModel model = Mapper.getTech(tech);
            summary.append(model.getRepresentation(false)).append('\n');
        }
        if (!techsSummed.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), summary.toString());
        }
    }

    public static List<String> getVeldyrCommanderTechs(Player player, Game game, boolean yin) {
        List<String> techsSummed = new ArrayList<>();
        List<Player> players = ButtonHelperFactionSpecific.getPlayersWithBranchOffices(game, player);
        if (yin) {
            if (!game.playerHasLeaderUnlockedOrAlliance(player, "yincommander")) {
                return techsSummed;
            }
            players = game.getRealPlayersExcludingThis(player);
        } else {
            if (!game.playerHasLeaderUnlockedOrAlliance(player, "veldyrcommander")) {
                return techsSummed;
            }
        }
        for (Player p2 : players) {
            for (String tech : p2.getTechs()) {
                if (!player.getTechs().contains(tech) && !techsSummed.contains(tech)) {
                    TechnologyModel model = Mapper.getTech(tech);
                    if (model.getFaction().isPresent()
                            || model.getFaction().isPresent()
                            || model.getRequirements().isEmpty()
                            || model.getRequirements().isEmpty()) {
                        continue;
                    }
                    techsSummed.add(tech);
                }
            }
        }
        return techsSummed;
    }

    public static void veldyrCommanderSummary(Player player, Game game) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "veldyrcommander")) {
            return;
        }
        StringBuilder summary = new StringBuilder(
                player.getRepresentation() + " you could potentially use Vera Khage, the Veldyr Commander,"
                        + " to ignore one prerequisite for these technologies (the bot did not check if you have the prerequisites otherwise):\n");
        List<String> techsSummed = getVeldyrCommanderTechs(player, game, false);
        for (String tech : techsSummed) {
            TechnologyModel model = Mapper.getTech(tech);
            summary.append(model.getRepresentation(false)).append('\n');
        }
        if (!techsSummed.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), summary.toString());
        }
    }

    @ButtonHandler("yinCommanderStep1_")
    public static void yinCommanderStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Infantry)) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder.getUnitCount(UnitType.Infantry, player.getColor()) > 0) {
                    buttons.add(Buttons.green(
                            "yinCommanderRemoval_" + tile.getPosition() + "_" + unitHolder.getName(),
                            "Remove 1 infantry from " + ButtonHelper.getUnitHolderRep(unitHolder, tile, game)));
                }
            }
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + " use buttons to remove 1 infantry",
                buttons);
    }

    @ButtonHandler("yinCommanderRemoval_")
    public static void resolveYinCommanderRemoval(
            Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        String unitHName = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        UnitHolder unitHolder = tile.getUnitHolders().get(unitHName);
        if ("space".equalsIgnoreCase(unitHName)) {
            unitHName = "";
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " removed 1 infantry from "
                        + ButtonHelper.getUnitHolderRep(unitHolder, tile, game)
                        + " using Brother Omar, the Yin Commander.");
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 infantry " + unitHName);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("resolveMykoCommander")
    public static void mykoCommanderUsage(Player player, Game game, ButtonInteractionEvent event) {
        String msg = player.getFactionEmoji() + " spent 1 ";
        if (player.getCommodities() > 0) {
            msg += MiscEmojis.comm + " commodity (" + player.getCommodities() + "->" + (player.getCommodities() - 1)
                    + ") ";
            player.setCommodities(player.getCommodities() - 1);
        } else {
            msg += " trade good (" + player.gainTG(-1) + ") ";
        }
        msg += " to cancel one hit.";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    @ButtonHandler("ravenMigration")
    public static void handleRavenCommander(ButtonContext context) {
        Game game = context.getGame();
        Player player = context.getPlayer();
        String buttonID = context.getButtonID();

        String part1 = "ravenMigration";
        String part2 = part1 + "_" + RegexHelper.posRegex(game, "posfrom");
        String part3 =
                part2 + "_" + RegexHelper.unitHolderRegex(game, "planetfrom") + "_" + RegexHelper.unitTypeRegex();
        String part4 = part3 + "_" + RegexHelper.posRegex(game, "posto");
        String part5 = part4 + "_" + RegexHelper.unitHolderRegex(game, "planetto");

        Matcher matcher;
        String newMessage = null;
        List<Button> newButtons = new ArrayList<>();
        if (Pattern.compile(part1).matcher(buttonID).matches()) {
            String message = player.getRepresentation() + ", please choose a system to migrate from:";
            Predicate<Tile> pred = t -> t.containsPlayersUnitsWithModelCondition(player, um -> !um.getIsStructure());
            List<Button> buttons = ButtonHelper.getTilesWithPredicateForAction(player, game, buttonID, pred, false);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(context.getEvent());

        } else if ((matcher = Pattern.compile(part2).matcher(buttonID)).matches()) {
            Tile from = game.getTileByPosition(matcher.group("posfrom"));
            newMessage = player.getRepresentation() + " You are migrating from "
                    + from.getRepresentationForButtons(game, player) + ". Please choose the unit you wish to move:";
            for (UnitHolder uh : from.getUnitHolders().values()) {
                PlanetModel planet = Mapper.getPlanet(uh.getName());
                String planetName = planet == null ? uh.getName() : planet.getName();

                Set<UnitKey> keys = uh.getUnits().keySet().stream()
                        .filter(unit -> uh.getUnits().get(unit) > 0)
                        .filter(player::unitBelongsToPlayer)
                        .collect(Collectors.toSet());
                String prefix = player.factionButtonChecker() + "ravenMigration_" + from.getPosition() + "_"
                        + uh.getName() + "_";
                keys.stream()
                        .filter(uk -> !player.getUnitFromUnitKey(uk).getIsStructure())
                        .map(uk -> Buttons.gray(
                                prefix + uk.asyncID(),
                                uk.unitType().humanReadableName() + " " + planetName,
                                uk.unitEmoji()))
                        .forEach(newButtons::add);
            }

        } else if ((matcher = Pattern.compile(part3).matcher(buttonID)).matches()) {
            Tile from = game.getTileByPosition(matcher.group("posfrom"));
            String unitHolderFrom = matcher.group("planetfrom");
            PlanetModel planet = Mapper.getPlanet(unitHolderFrom);
            String planetName = planet == null ? unitHolderFrom : planet.getName();
            UnitType unitType = Units.findUnitType(matcher.group("unittype"));
            boolean ship = player.getUnitFromAsyncID(unitType.getValue()).getIsShip();

            String prefix = player.factionButtonChecker() + "ravenMigration_" + from.getPosition() + "_"
                    + unitHolderFrom + "_" + unitType.value + "_";
            String suffix = ship ? "_space" : "";

            newMessage = player.getRepresentation() + " You are migrating a " + unitType.humanReadableName() + " from "
                    + planetName + " in " + from.getRepresentationForButtons(game, player) + ".";
            newMessage += "\nChoose your destination:";
            for (Tile t : game.getTileMap().values()) {
                boolean hasPlanet = t.getPlanetUnitHolders().stream().anyMatch(uh -> player.hasPlanet(uh.getName()));
                if (t.containsPlayersUnits(player) || hasPlanet) {
                    newButtons.add(Buttons.green(
                            prefix + t.getPosition() + suffix, t.getRepresentationForButtons(game, player)));
                }
            }

        } else if ((matcher = Pattern.compile(part4).matcher(buttonID)).matches()) {
            Tile from = game.getTileByPosition(matcher.group("posfrom"));
            String unitHolderFrom = matcher.group("planetfrom");
            PlanetModel planet = Mapper.getPlanet(unitHolderFrom);
            String planetName = planet == null ? unitHolderFrom : planet.getName();
            UnitType unitType = Units.findUnitType(matcher.group("unittype"));
            Tile to = game.getTileByPosition(matcher.group("posto"));

            String prefix = player.factionButtonChecker() + "ravenMigration_" + from.getPosition() + "_"
                    + unitHolderFrom + "_" + unitType.value + "_" + to.getPosition() + "_";

            newMessage = player.getRepresentation() + " You are migrating a " + unitType.humanReadableName() + " from "
                    + planetName + " in " + from.getRepresentationForButtons(game, player) + ".";
            newMessage += "\nYour destination is " + to.getRepresentationForButtons(game, player);
            newMessage += "\nChoose the planet where your unit will go:";
            for (UnitHolder uh : to.getUnitHolders().values()) {
                PlanetModel planetTo = Mapper.getPlanet(uh.getName());
                String planetNameTo = planetTo == null ? uh.getName() : planetTo.getName();
                newButtons.add(Buttons.green(prefix + uh.getName(), planetNameTo));
            }

        } else if ((matcher = Pattern.compile(part5).matcher(buttonID)).matches()) {
            Tile from = game.getTileByPosition(matcher.group("posfrom"));
            String unitHolderFrom = matcher.group("planetfrom");
            PlanetModel planet = Mapper.getPlanet(unitHolderFrom);
            String planetName = planet == null ? unitHolderFrom : planet.getName();
            UnitType unitType = Units.findUnitType(matcher.group("unittype"));
            Tile to = game.getTileByPosition(matcher.group("posto"));
            String unitHolderTo = matcher.group("planetto");
            PlanetModel planetTo = Mapper.getPlanet(unitHolderTo);
            String planetNameTo = planetTo == null ? unitHolderFrom : planetTo.getName();

            String unitStringFrom = unitType.value + " " + unitHolderFrom;
            RemoveUnitService.removeUnits(context.getEvent(), from, game, player.getColor(), unitStringFrom);
            String unitStringTo = unitType.value + " " + unitHolderTo;
            AddUnitService.addUnits(context.getEvent(), to, game, player.getColor(), unitStringTo);

            String fromLang = "from " + planetName
                    + ("space".equals(planetName) ? " in " + from.getRepresentationForButtons(game, player) : "");
            String toLang = "space".equals(planetNameTo)
                    ? "in space of tile " + to.getRepresentationForButtons(game, player)
                    : "on " + planetNameTo;
            String message = player.getRepresentation() + " your " + unitType.humanReadableName()
                    + " successfully migrated " + fromLang + ", and has landed itself " + toLang;

            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(context.getEvent());
        }

        if (newMessage != null) {
            // edit the message with the new partX buttons
            context.getEvent()
                    .getMessage()
                    .editMessage(newMessage)
                    .setComponents(ButtonHelper.turnButtonListIntoActionRowList(newButtons))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    @ButtonHandler("titansCommanderUsage")
    public static void titansCommanderUsage(ButtonInteractionEvent event, Game game, Player player) {
        String msg = player.getFactionEmojiOrColor()
                + " Automatically used Tungstantus, the Ul commander, to gain 1 trade good " + player.gainTG(1) + ".";
        if (Helper.getPlayerFromAbility(game, "pillage") != null) {
            msg += "\nThis trade good can be spent before " + FactionEmojis.Mentak
                    + "**Pillage** resolves, since the gaining occurs at the same time as the spending.";
        }
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    public static void resolveLetnevCommanderCheck(Player player, Game game, GenericInteractionCreateEvent event) {
        if (game.playerHasLeaderUnlockedOrAlliance(player, "letnevcommander")) {
            switch (ButtonHelperAbilities.resolveOptionalTgGainMode(player, game)) {
                case FOW_OPT_IN -> {
                    String mMessage = player.getRepresentationUnfogged()
                            + ", you have Rear Admiral Farran, the Letnev commander, unlocked,"
                            + " so you __may__ gain 1 trade good.";
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "gain1tgFromLetnevCommander",
                            Msg.of("common.faction.trade.button"),
                            Lang.of(game),
                            MiscEmojis.tg));
                    buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), mMessage, buttons);
                }
                case RANGE_OPT_IN -> {
                    String mMessage = player.getRepresentationUnfogged()
                            + ", you have Rear Admiral Farran, the Letnev commander, unlocked,"
                            + " so you __may__ gain 1 trade good, but since you are in **Pillage** range, this has not been done automatically.";
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "gain1tgFromLetnevCommander",
                            Msg.of("common.faction.trade.button"),
                            Lang.of(game),
                            MiscEmojis.tg));
                    buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), mMessage, buttons);
                }
                case AUTO -> {
                    String mMessage = player.getRepresentationUnfogged()
                            + " Since you have Rear Admiral Farran, the Letnev commander, unlocked,"
                            + " 1 trade good has been added automatically " + player.gainTG(1) + ".";
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), mMessage);
                    ButtonHelperAbilities.pillageCheck(player, game);
                    ButtonHelperAgents.resolveArtunoCheck(player, 1);
                }
            }
        }
    }

    @ButtonHandler("placeGhostCommanderFF_")
    public static void resolveGhostCommanderPlacement(
            Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "fighter");
        player.setGhostCommanderCounter(player.getGhostCommanderCounter() + 1);
        String factionEmoji = player.getFactionEmoji();

        // isTwilightKart is Deprecated. Once removed, just check for DestroyerCup here
        String method = game.isTwilightKart() || game.isTkDestroyerCup()
                ? "IFF Support Wing"
                : "Sai Seravus, the Creuss commander";
        String msg = factionEmoji + " placed 1 fighter in " + tile.getRepresentation()
                + " using " + method + ".\n-# " + factionEmoji
                + " has placed a total of " + player.getGhostCommanderCounter()
                + " fighters over the course of this game.";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    @ButtonHandler("placeKhraskCommanderInf_")
    public static void resolveKhraskCommanderPlacement(
            Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "inf");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " placed 1 infantry in " + tile.getRepresentation()
                        + " using Hkot Tokal, the Khrask Commander.");
        List<Button> systemButtons = TacticalActionService.getLandingTroopsButtons(
                game, player, tile, DoneLandingIds.onMovedAllUnitsPrompt(event.getMessage()));
        event.getMessage()
                .editMessage(event.getMessage().getContentRaw())
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static List<Button> resolveFlorzenCommander(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getExhaustedPlanets()) {
            Planet planetReal = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
            if (planetReal != null
                    && StringUtils.isNotBlank(planetReal.getOriginalPlanetType())
                    && player.getPlanetsAllianceMode().contains(planet)) {
                List<Button> planetButtons = ButtonHelper.getPlanetExplorationButtons(game, planetReal, player);
                buttons.addAll(planetButtons);
            }
        }
        return buttons;
    }

    public static List<Button> getUydaiCommanderButtons(Game game, boolean ableToBottom, Player player) {
        List<Button> buttons = new ArrayList<>();
        String abletobot = "_no";
        if (ableToBottom) {
            abletobot = "_yes";
        }
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "uydaiCommanderLook_industrial" + abletobot,
                "Industrial",
                ExploreEmojis.Industrial));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "uydaiCommanderLook_hazardous" + abletobot,
                "Hazardous",
                ExploreEmojis.Hazardous));
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "uydaiCommanderLook_cultural" + abletobot,
                "Cultural",
                ExploreEmojis.Cultural));
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "uydaiCommanderLook_frontier" + abletobot,
                "Frontier",
                ExploreEmojis.Frontier));
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "uydaiCommanderLook_relics" + abletobot, "Relic", ExploreEmojis.Relic));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "uydaiCommanderLook_secrets" + abletobot,
                "Secret",
                CardEmojis.SecretObjective));
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "uydaiCommanderLook_agenda" + abletobot, "Agenda", CardEmojis.Agenda));
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "uydaiCommanderLook_acs" + abletobot,
                Msg.of("common.faction.action.button"),
                Lang.of(game),
                CardEmojis.ActionCard));
        return buttons;
    }

    @ButtonHandler("uydaiCommander")
    public static void uydaiCommander(Player player, Game game, String buttonID, ButtonInteractionEvent event) {

        if (game.getActivePlayer() != player) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", you need to be the active player to use this ability.");
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " is looking at the top card of a deck.");
        List<Button> buttons = getUydaiCommanderButtons(game, true, player);
        String message =
                player.getRepresentationUnfogged() + ", please choose which deck you wish to look at the top of.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("uydaiCommanderLook_")
    public static void uydaiCommanderLook(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String target = buttonID.split("_")[1];
        String ableToBot = buttonID.split("_")[2];
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " is choosing to look at the top of the "
                        + event.getButton().getLabel() + " deck.");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        switch (target) {
            case "industrial", "hazardous", "frontier", "cultural" ->
                ButtonHelperFactionSpecific.resolveExpLook(player, game, event, target);
            case "agenda" -> LookAgendaService.lookAtAgendas(game, player, 1, false);
            case "relics" -> {
                List<String> relicDeck = game.getAllRelics();
                if (relicDeck.isEmpty()) {
                    MessageHelper.sendMessageToEventChannel(
                            event, Texts.getBean().render(Msg.of("common.game.relicDeckEmpty"), Lang.of(game), game));
                    return;
                }
                String relicID = relicDeck.getFirst();
                RelicModel relicModel = Mapper.getRelic(relicID);
                String sb = player.getRepresentation() + "*, the top card of the relic deck is:\n"
                        + relicModel.getSimpleRepresentation();
                MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb);
            }
            case "secrets" -> {
                List<String> secretDeck = game.getSecretObjectives();
                String secretID = secretDeck.getFirst();
                SecretObjectiveModel secretModel = Mapper.getSecretObjective(secretID);
                String sb = player.getRepresentation() + "*, the top card of the secret objective deck is:\n"
                        + secretModel.getText();
                MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb);
            }
            case "acs" -> {
                List<String> acDeck = game.getActionCards();
                String acID = acDeck.getFirst();
                ActionCardModel acModel = Mapper.getActionCard(acID);
                String sb = player.getRepresentation() + "*, the top card of the action card deck is:\n"
                        + acModel.getRepresentation(game);
                MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb);
            }
        }
        if ("yes".equalsIgnoreCase(ableToBot)) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "uydaiCommanderBottom_" + target,
                    Msg.of("common.faction.bottom.button"),
                    Lang.of(game)));
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "deleteButtons",
                    Msg.of("common.faction.top.button"),
                    Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentation() + ", would you like to bottom the card or leave it on top?",
                    buttons);
        }
    }

    @ButtonHandler("uydaiCommanderBottom_")
    public static void uydaiCommanderBottom(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String target = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " is choosing to bottom the card they saw.");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        switch (target) {
            case "industrial", "hazardous", "frontier", "cultural" ->
                game.putExploreBottom(game.getExploreDeck(target).getFirst());
            case "agenda" -> AgendaHelper.putBottom(game.getAgendas().getFirst(), game);
            case "relics" -> {
                List<String> relicDeck = game.getAllRelics();
                if (relicDeck.isEmpty()) {
                    MessageHelper.sendMessageToEventChannel(
                            event, Texts.getBean().render(Msg.of("common.game.relicEmpty"), Lang.of(game), game));
                    return;
                }
                String relicID = relicDeck.getFirst();
                game.putRelicBottom(relicID);
            }
            case "secrets" -> {
                List<String> secretDeck = game.getSecretObjectives();
                String secretID = secretDeck.getFirst();
                game.putSOBottom(secretID);
            }
            case "acs" -> {
                List<String> acDeck = game.getActionCards();
                String acID = acDeck.getFirst();
                game.putACBottom(acID);
            }
        }
    }

    public static void resolveMuaatCommanderCheck(Player player, Game game, GenericInteractionCreateEvent event) {
        resolveMuaatCommanderCheck(player, game, event, "some unknown trigger");
    }

    public static List<Button> getPharadnCommanderUnlockButtons(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
            if (uH != null) {
                int amountToKill = uH.getUnitCount(UnitType.Infantry, player.getColor());
                if (amountToKill > 1) {
                    buttons.add(Buttons.gray(
                            "pharadnCommanderUnlockKill_" + planet, Helper.getPlanetRepresentation(planet, game)));
                }
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        return buttons;
    }

    public static void resolveMuaatCommanderCheck(
            Player player, Game game, GenericInteractionCreateEvent event, String reason) {

        if (reason != null
                && reason.contains("followed")
                && IsPlayerElectedService.isPlayerElected(game, player, "tk-endorse")) {
            return;
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "muaatcommander") || player.hasTech("tf-stellargenesis")) {
            switch (ButtonHelperAbilities.resolveOptionalTgGainMode(player, game)) {
                case FOW_OPT_IN -> {
                    String mMessage =
                            player.getRepresentationUnfogged() + ", you have Magmus, the Muaat Commander, unlocked,"
                                    + " so you __may__ gain 1 trade good when you " + reason + ".";
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "gain1tgFromMuaatCommander",
                            Msg.of("common.faction.trade.button"),
                            Lang.of(game),
                            MiscEmojis.tg));
                    buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), mMessage, buttons);
                }
                case RANGE_OPT_IN -> {
                    String mMessage =
                            player.getRepresentationUnfogged() + ", you have Magmus, the Muaat Commander, unlocked,"
                                    + " so you __may__ gain 1 trade good when you " + reason
                                    + ", but since you are in **Pillage** range, this has not been done automatically.";
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "gain1tgFromMuaatCommander",
                            Msg.of("common.faction.trade.button"),
                            Lang.of(game),
                            MiscEmojis.tg));
                    buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                    MessageChannel channel = event == null ? player.getCorrectChannel() : event.getMessageChannel();
                    MessageHelper.sendMessageToChannelWithButtons(channel, mMessage, buttons);
                }
                case AUTO -> {
                    String message = player.getRepresentationUnfogged()
                            + " you gained a trade good from Magmus, the Muaat Commander, " + player.gainTG(1)
                            + ", when you " + reason + ".";
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
                    ButtonHelperAbilities.pillageCheck(player, game);
                    ButtonHelperAgents.resolveArtunoCheck(player, 1);
                }
            }
        }
        if (player.hasUnit("kolume_mech")) {
            for (Tile tile : game.getTileMap().values()) {
                for (UnitHolder uH : tile.getUnitHolders().values()) {
                    if (uH.getDamagedUnitCount(UnitType.Mech, player.getColorID()) > 0) {
                        uH.removeDamagedUnit(
                                Mapper.getUnitKey(AliasHandler.resolveUnit("mech"), player.getColorID()),
                                uH.getDamagedUnitCount(UnitType.Mech, player.getColorID()));
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                player.getRepresentation() + " repaired damaged mech in " + tile.getRepresentation()
                                        + " due to spending a strategy token.");
                    }
                }
            }
        }
        if (player.hasUnlockedBreakthrough("freesystemsbt") || player.hasTech("tf-rallyingmarshalls")) {
            List<Button> buttons = new ArrayList<>();
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                buttons.add(Buttons.green(
                        "freeSystemsBT_" + p2.getFaction(), p2.getFactionNameOrColor(), p2.getFactionEmojiOrColor()));
            }
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + ", please tell the bot who was the active player when you spent this strategy token. You will be able to coexist with them due to _Galactic Movement_.",
                    buttons);
        }
        if (player.hasTech("tf-peaceaccords")) {
            List<Button> buttons2 = ButtonHelperAbilities.getXxchaPeaceAccordsButtons(
                    game, player, event, player.factionButtonChecker());
            if (!buttons2.isEmpty()) {
                buttons2.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged() + ", please resolve _Peace Accords_.",
                        buttons2);
            }
        }
        if (player.hasUnit("tk-sumerianrelay")) {
            String msg = "Please choose the system in which you wish to produce a ship using ";
            msg += Mapper.getUnit("tk-sumerianrelay").getNameRepresentation() + ".";
            List<Button> buttons = PlayerTechService.getSlingRelayButtons(game, player);
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
        }
    }

    @ButtonHandler("freeSystemsBT_")
    public static void freeSystemsBT(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String colorID = buttonID.split("_")[1];
        Player target = game.getPlayerFromColorOrFaction(colorID);
        if (target == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", the selected player could not be found.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        if (game.isFowMode()) {
            // Ground forces and explorability are both hidden state, so neither can narrow the fog list -
            // which planets are explorable would also disclose their traits and attachments.
            buttons = PlanetTargetService.targetButtons(
                    game, player, PlanetTargetSpec.of(player.factionButtonChecker() + "exchangeProgramPart3"), buttons);
        } else {
            for (String planet : target.getPlanetsAllianceMode()) {
                if (game.getUnitHolderFromPlanet(planet) != null
                        && game.getUnitHolderFromPlanet(planet).hasGroundForces(target)
                        && !ButtonHelper.getPlanetExplorationButtons(
                                        game, game.getUnitHolderFromPlanet(planet), player, false, true)
                                .isEmpty()) {
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + "exchangeProgramPart3_" + planet,
                            Helper.getPlanetRepresentation(planet, game)));
                }
            }
        }
        buttons.add(Buttons.CANCEL_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose a planet to coexist on with "
                        + target.getFactionNameOrColor() + ".",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveNekroCommanderCheck(Player player, String tech, Game game) {
        TechnologyModel techModel = Mapper.getTech(AliasHandler.resolveTech(tech));
        String techID = tech;
        PlotCardsService.offerExtract(game, player, techID, techModel);

        if (game.playerHasLeaderUnlockedOrAlliance(player, "nekrocommander")) {
            if (Mapper.getTech(AliasHandler.resolveTech(tech))
                            .getFaction()
                            .orElse("")
                            .isEmpty()
                    || !player.hasAbility("technological_singularity")) {
                List<Button> buttons = new ArrayList<>();

                buttons.add(Buttons.DRAW_1_ACTION_CARD_DELETE);
                buttons.add(Buttons.DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", you gained a technology while having Nekro Acidos, the Nekro commander. Use the buttons to draw 1 action card.",
                        buttons);
            } else {
                if (player.hasAbility("technological_singularity")) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentationUnfogged()
                                    + ", you acquired access to a technology while having Nekro Acidos, the Nekro commander, but since it is a faction technology and so you used one of your Valefar Assimilators,"
                                    + " the number of technologies you owned did not increase, and therefore you do not draw an action card.");
                    List<Button> removeTechButtons = new ArrayList<>();
                    for (String nekroTech : player.getTechs()) {
                        if ("vax".equalsIgnoreCase(nekroTech) || "vay".equalsIgnoreCase(nekroTech)) {
                            continue;
                        }
                        techModel = Mapper.getTech(AliasHandler.resolveTech(nekroTech));
                        if (!techModel.getFaction().orElse("").isEmpty()) {
                            removeTechButtons.add(
                                    Buttons.blue("removeValefar_" + nekroTech, "Remove " + techModel.getName()));
                        }
                    }
                    if (removeTechButtons.size() > 2) {
                        removeTechButtons.add(Buttons.DELETE_BUTTONS);
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                player.getRepresentationUnfogged()
                                        + ", heads up, that was your third faction technology, and so you should probably remove one.",
                                removeTechButtons);
                    }
                }
            }
        }
    }

    @ButtonHandler("unlockPharadnCommander")
    public static void unlockPharadnCommander(Player player, Game game, ButtonInteractionEvent event) {
        CommanderUnlockCheckService.checkPlayer(player, "pharadn");
        List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
        TurnMessages.sendEndTurnPrompt(
                event.getMessageChannel(), player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", use buttons to destroy infantry on 5 planets in order to unlock Avhkan, your commander.",
                getPharadnCommanderUnlockButtons(player, game));
    }

    @ButtonHandler("pharadnCommanderUnlockKill_")
    public static void pharadnCommanderUnlockKill(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String planet = buttonID.split("_")[1];
        String message = player.getRepresentation() + " chose to destroy 2 infantry on "
                + Helper.getPlanetRepresentation(planet, game)
                + " in the process of unlocking Avhkan, the Pharad’n commander.";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        int amountToKill = 2;
        DestroyUnitService.destroyUnits(
                event, game.getTileFromPlanet(planet), game, player.getColor(), amountToKill + " inf " + planet, false);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("utilizeSolCommander_")
    public static void resolveSolCommander(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planet);

        String msg = player.getFactionEmoji() + " placed 1 infantry on " + Helper.getPlanetRepresentation(planet, game);
        if (player.hasUnit("tk-genesiscorps")) {
            msg += " using " + UnitEmojis.infantry + " " + FactionEmojis.Sol + " _Genesis Corps_.";
        } else {
            msg += " using Claire Gibson, the Sol Commander.";
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    @ButtonHandler("utilizeMykoBT_")
    public static void resolveMykoBT(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        Die d1 = new Die(7);
        String msg = player.getFactionEmoji() + " is rolling a dice to place 1 captured infantry on "
                + Helper.getPlanetRepresentation(planet, game)
                + " using _Dreamwalkers_. They rolled a " + d1.getResult();
        if (d1.isSuccess()) {
            Tile tile = game.getTileFromPlanet(planet);
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planet);
            RemoveUnitService.removeUnits(event, player.getNomboxTile(), game, player.getColor(), "infantry");
            msg += ", and successfully placed an infantry on " + Helper.getPlanetRepresentation(planet, game) + ". ";
        } else {
            msg += ", and failed to place an infantry. ";
        }
        msg += "They have " + player.getNombox().getUnitCount(UnitType.Infantry, player)
                + " captured infantry remaining.";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    @ButtonHandler("utilizePharadnCommander_")
    public static void utilizePharadnCommander(
            Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        Tile tile = game.getTileFromPlanet(planet);
        for (Player p2 : game.getPlayers().values()) {
            if (p2.getColor() == null
                    || p2 == player
                    || player.getAllianceMembers().contains(p2.getFaction())) {
                continue; // fix indoctrinate vs neutral
            }
            if (FoWHelper.playerHasInfantryOnPlanet(p2, tile, planet)
                    && !player.getAllianceMembers().contains(p2.getFaction())) {
                DestroyUnitService.destroyUnits(event, tile, game, p2.getColor(), "1 infantry " + planet, true);
                break;
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji() + " destroyed 1 opposing infantry on "
                        + Helper.getPlanetRepresentation(planet, game) + " using the Avhkan, the Pharad’n commander.");
    }

    @ButtonHandler("yssarilcommander_")
    public static void yssarilCommander(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("yssarilcommander_", "");
        String enemyFaction = buttonID.split("_")[1];
        Player enemy = game.getPlayerFromColorOrFaction(enemyFaction);
        if (enemy == null) return;
        if (XinTechHandler.hasAstromanticCloakSteel(enemy)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", you cannot look at this player's Action Cards, Promissory Notes, or Secret Objectives"
                            + " because they have _Astromantic Cloak (Steel)_!");
            return;
        }
        String message = player.getFactionEmoji() + " used So Ata, the Yssaril commander, to look at the ";
        String type = buttonID.split("_")[0];
        if ("ac".equalsIgnoreCase(type)) {
            ActionCardHelper.showAll(enemy, player, game);
            message += "action card";
        }
        if ("so".equalsIgnoreCase(type)) {
            SecretObjectiveHelper.showAll(enemy, player, game);
            message += "secret objective";
        }
        if ("pn".equalsIgnoreCase(type)) {
            PromissoryNoteHelper.showAll(enemy, player, game);
            message += "promissory note";
        }
        message += " hand of " + enemy.getRepresentation(false, false) + ".";
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(enemy.getPrivateChannel(), message);
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("pay1tgforKeleres")
    public static void pay1tgToUnlockKeleres(Player player, Game game, ButtonInteractionEvent event) {
        CommanderUnlockCheckService.checkPlayer(player, "keleres");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmojiOrColor() + " paid 1 trade good to unleash Suffi An, the Keleres commander "
                        + player.gainTG(-1) + ".");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("sardakkcommander_")
    public static void resolveSardakkCommander(
            Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String mechorInf = buttonID.split("_")[1];
        String planet1 = buttonID.split("_")[2];
        String planet2 = buttonID.split("_")[3];
        String planetRepresentation2 = Helper.getPlanetRepresentation(planet2, game);
        String planetRepresentation = Helper.getPlanetRepresentation(planet1, game);

        String message = player.getFactionEmojiOrColor() + " moved 1 " + mechorInf + " from " + planetRepresentation2
                + " to " + planetRepresentation + " using G'hom Sek'kus, the Sardakk Commander.";
        Tile origin = game.getTileFromPlanet(planet2);
        planet1 = FlipTileService.unlockMalliceIfNeeded(event, planet1, game);
        Tile destination = game.getTileFromPlanet(planet1);
        if (origin == null || destination == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "Could not find " + planetRepresentation2 + " or " + planetRepresentation + " on the map.");
            return;
        }
        RemoveUnitService.removeUnits(event, origin, game, player.getColor(), "1 " + mechorInf + " " + planet2);
        AddUnitService.addUnits(event, destination, game, player.getColor(), "1 " + mechorInf + " " + planet1);

        rememberSardakkCommanderSource(game, player, planet2);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        CommanderUnlockCheckService.checkPlayer(player, "naaz");
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    private static String sardakkCommanderMarker(String planet) {
        return " Sardakk commander used " + planet + ".";
    }

    static void rememberSardakkCommanderSource(Game game, Player player, String planet) {
        String key = "currentActionSummary" + player.getFaction();
        game.setStoredValue(key, game.getStoredValue(key) + sardakkCommanderMarker(planet));
    }

    static boolean sardakkCommanderUsedThisActivation(Game game, Player player, String planet) {
        String summary = game.getStoredValue("currentActionSummary" + player.getFaction());
        return StringUtils.substringAfterLast(summary, " Activated ").contains(sardakkCommanderMarker(planet));
    }

    @ButtonHandler("ralnelMechPull_")
    public static void ralnelMechPull(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String mechorInf = buttonID.split("_")[1];
        String planet1 = buttonID.split("_")[2];
        String planet2 = buttonID.split("_")[3];
        String planetRepresentation2 = Helper.getPlanetRepresentation(planet2, game);
        String planetRepresentation = Helper.getPlanetRepresentation(planet1, game);

        String message = player.getFactionEmojiOrColor() + " moved 1 " + mechorInf + " from " + planetRepresentation2
                + " to " + planetRepresentation + " using the Ralnel Mech ability.";
        RemoveUnitService.removeUnits(
                event, game.getTileFromPlanet(planet2), game, player.getColor(), "1 " + mechorInf + " " + planet2);
        game.setStoredValue("coexistFlag", "yes");
        AddUnitService.addUnits(
                event, game.getTileFromPlanet(planet1), game, player.getColor(), "1 " + mechorInf + " " + planet1);
        game.removeStoredValue("coexistFlag");
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getSardakkCommanderButtons(
            Game game, Player player, GenericInteractionCreateEvent event) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        List<Button> buttons = new ArrayList<>();
        for (Planet planetUnit : tile.getPlanetUnitHolders()) {

            Planet planetReal = planetUnit;
            String planetId = planetReal.getName();
            String planetName = Helper.getPlanetName(planetId);

            for (String pos2 :
                    Adjacency.of(game, player).forMovement().withSelf().into(tile.getPosition())) {
                Tile tile2 = game.getTileByPosition(pos2);
                if (CommandCounterHelper.hasCC(event, player.getColor(), tile2)
                        && !game.isDominusOrb()
                        && tile2 != tile) {
                    continue;
                }
                if (tile2 == tile && tile.getPlanetUnitHolders().size() == 3) {
                    continue;
                }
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
                    if (sardakkCommanderUsedThisActivation(game, player, planetId2)) continue;
                    if (numInf > 0 && !planetId.equalsIgnoreCase(planetId2)) {
                        String id = "sardakkcommander_infantry_" + planetId + "_" + planetId2;
                        String label = "1 Inf From " + planetName2 + " To " + planetName + " With Commander";
                        buttons.add(Buttons.green(id, label, FactionEmojis.Sardakk));
                    }
                    if (numMechs > 0 && !planetId.equalsIgnoreCase(planetId2)) {
                        String id = "sardakkcommander_mech_" + planetId + "_" + planetId2;
                        String label = "1 Mech From " + planetName2 + " To " + planetName + " With Commander";
                        buttons.add(Buttons.blue(id, label, FactionEmojis.Sardakk));
                    }
                }
            }
        }
        return buttons;
    }
}
