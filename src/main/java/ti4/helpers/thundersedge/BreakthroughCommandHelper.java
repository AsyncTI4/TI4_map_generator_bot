package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaBreakthroughHandler;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.BreakthroughHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.service.breakthrough.AlRaithService;
import ti4.service.breakthrough.DataSkimmerService;
import ti4.service.breakthrough.SowingReapingService;
import ti4.service.breakthrough.StellarGenesisService;
import ti4.service.breakthrough.VoidTetherService;
import ti4.service.emoji.DiceEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.info.ComponentCards;
import ti4.service.map.FractureService;

public final class BreakthroughCommandHelper {

    public static List<String> getBreakthroughsFromEvent(SlashCommandInteractionEvent event, Player player) {
        return getBreakthroughsFromEvent(event, player, false);
    }

    public static List<String> getBreakthroughsFromEvent(
            SlashCommandInteractionEvent event, Player player, boolean limitOne) {
        String btID = event.getOption(Constants.BREAKTHROUGH, null, OptionMapping::getAsString);
        if (btID == null || btID.isEmpty()) {
            if (player == null) return List.of();
            if (player.getBreakthroughIDs().size() == 1) return player.getBreakthroughIDs();
        } else if (player == null) {
            for (BreakthroughModel model : Mapper.getBreakthroughs().values()) {
                if (btID.equals(model.getAlias()) || btID.startsWith(model.getName())) {
                    return List.of(btID);
                }
            }
            return List.of();
        } else if (player.hasBreakthrough(btID)) {
            return List.of(btID);
        } else if (!limitOne && "all".equalsIgnoreCase(btID)) {
            return player.getBreakthroughIDs();
        } else {
            for (String id : player.getBreakthroughIDs()) {
                BreakthroughModel model = player.getBreakthroughModel(btID);
                if (model != null && model.getName().equalsIgnoreCase(btID.trim())) {
                    return List.of(id);
                }
            }
        }

        if (player.getBreakthroughIDs().size() == 1) return player.getBreakthroughIDs();
        return List.of();
    }

    private static void withBreakthrough(Player player, String btID, Consumer<BreakthroughModel> action) {
        BreakthroughModel bt = player.getBreakthroughModel(btID);
        if (bt == null) {
            BreakthroughModel model = Mapper.getBreakthrough(btID);
            String message =
                    Msg.of("common.action.breakthroughCommandHelper.none").build(player.getGame());
            if (model == null) {
                message = Msg.of("common.action.breakthroughCommandHelper.invalid")
                        .with("btID", btID)
                        .build(player.getGame());
            } else if (!player.getBreakthroughIDs().isEmpty()) {
                message = Msg.of("common.action.breakthroughCommandHelper.missing")
                        .with("player", player.getRepresentationNoPing())
                        .with("name", model.localizedName(Lang.of(player.getGame())))
                        .build(player.getGame());
            }
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        } else {
            action.accept(bt);
        }
    }

    private static void withEachBreakthrough(Player player, List<String> btIDs, Consumer<BreakthroughModel> action) {
        if (btIDs.isEmpty()) {
            String message =
                    Msg.of("common.action.breakthroughCommandHelper.none").build(player.getGame());
            if (!player.getBreakthroughIDs().isEmpty())
                message = Msg.of("common.action.breakthroughCommandHelper.absent")
                        .with("player", player.getRepresentationNoPing())
                        .build(player.getGame());
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        } else {
            for (String bt : btIDs) {
                BreakthroughModel model = player.getBreakthroughModel(bt);
                if (model == null) continue;
                action.accept(model);
            }
        }
    }

    private static void withAllBreakthroughs(Player player, Consumer<List<BreakthroughModel>> action) {
        List<BreakthroughModel> models = player.getBreakthroughModels();
        if (models.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.game.breakthrough").build(player.getGame()));
        } else {
            action.accept(models);
        }
    }

    public static void sendBreakthroughInfo(Game game, Player player) {
        SupportedLanguage language = Lang.of(player);
        withAllBreakthroughs(player, bts -> {
            List<MessageEmbed> embeds =
                    ComponentCards.breakthroughs(bts, new ComponentCards.View(game, player, language, false));
            MessageHelper.sendMessageEmbedsToCardsInfoThread(player, "", embeds);
        });
    }

    public static void sendBreakthroughInfo(
            GenericInteractionCreateEvent event, Game game, Player player, Player target) {
        if (target == null) target = player;
        SupportedLanguage language = Lang.of(player);
        withAllBreakthroughs(target, bts -> {
            List<MessageEmbed> embeds =
                    ComponentCards.breakthroughs(bts, new ComponentCards.View(game, player, language, false));
            String headerText = player.getRepresentation() + CommandHelper.getHeaderText(event);
            MessageHelper.sendMessageEmbedsToCardsInfoThread(player, headerText, embeds);
        });
    }

    public static void exhaustBreakthroughs(Player player, List<String> btIDs) {
        withEachBreakthrough(player, btIDs, bt -> {
            player.getBreakthroughExhausted().put(bt.getAlias(), true);
            SupportedLanguage language = Lang.forCorrectChannel(player);
            String message = Msg.of("common.action.breakthroughCommandHelper.exhaust")
                    .with("player", player.getRepresentation())
                    .with("name", bt.localizedName(language))
                    .build(player.getGame());
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(), message, bt.getRepresentationEmbed(false, language));
            if ("nataubt".equals(bt.getAlias())) {
                NatauBreakthroughHandler.offerTether(player.getGame(), player);
            }
        });
    }

    public static void exhaustBreakthrough(Player player, String... btIDs) {
        exhaustBreakthroughs(player, Arrays.asList(btIDs));
    }

    public static void readyBreakthroughs(Player player, List<String> btIDs) {
        withEachBreakthrough(player, btIDs, bt -> {
            player.getBreakthroughExhausted().put(bt.getAlias(), false);
            SupportedLanguage language = Lang.forCorrectChannel(player);
            String message = Msg.of("common.action.breakthroughCommandHelper.ready")
                    .with("player", player.getRepresentation())
                    .with("name", bt.localizedName(language))
                    .build(player.getGame());
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(), message, bt.getRepresentationEmbed(false, language));
        });
    }

    public static void readyBreakthrough(Player player, String... btIDs) {
        readyBreakthroughs(player, Arrays.asList(btIDs));
    }

    public static void unlockAllBreakthroughs(Game game, Player player) {
        List<String> lockedBtIDs = player.getBreakthroughUnlocked().entrySet().stream()
                .filter(e -> !e.getValue())
                .map(Map.Entry::getKey)
                .toList();
        if (!lockedBtIDs.isEmpty()) {
            unlockBreakthroughs(game, player, lockedBtIDs);
        } else {
            if (game.isCosmicConvergenceMode()) {
                serveRollFractureButtons(player, "eh");
            }
        }
    }

    public static void unlockBreakthroughs(Game game, Player player, List<String> btIDs) {
        withEachBreakthrough(player, btIDs, bt -> {
            String btID = bt.getID();
            if (player.isBreakthroughUnlocked(btID)) return;

            player.setBreakthroughUnlocked(btID, true);
            player.setBreakthroughExhausted(btID, false);
            SupportedLanguage language = Lang.forCorrectChannel(player);
            String message = Msg.of("common.action.breakthroughCommandHelper.unlock")
                    .with("player", player.getRepresentation())
                    .with("name", bt.localizedName(language))
                    .build(game);
            if ("naazbt".equalsIgnoreCase(bt.getID())) {
                message += Msg.of("common.eidolon.style").build(game);
            }
            List<MessageEmbed> embeds = Collections.singletonList(bt.getRepresentationEmbed(false, language));
            MessageHelper.sendMessageToChannelWithEmbeds(player.getCorrectChannel(), message, embeds);
            if ("yinbt".equalsIgnoreCase(bt.getID())) {
                BreakthroughHelper.resolveYinBreakthroughAbility(player.getGame(), player);
            }
            if ("kjalengardbt".equalsIgnoreCase(bt.getID())) {
                ButtonHelperAbilities.oceanBoundCheck(game);
            }
            if ("kairnbt".equalsIgnoreCase(bt.getID())) {
                KairnBreakthroughHandler.refreshRelics(game, player);
            }
            if ("khraskbt".equalsIgnoreCase(bt.getID())) {
                player.addPlanet("grove");
                Planet grove = game.getPlanetsInfo().get("grove");
                if (grove != null) grove.updateGroveStats(player);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("common.breakthroughCommand.addedGrovePlanetCardPlay")
                                .build(game));
            }
            if ("celdauribt".equalsIgnoreCase(bt.getID())) {
                player.addOwnedUnitByID("celdauri_celagrom");
                String output = player.getRepresentation()
                        + ", please choose the system in which you wish to place the _Celagrom_.";
                List<Button> buttons =
                        Helper.getTileWithShipsPlaceUnitButtons(player, game, "celagrom", "placeOneNDone_skipbuild");
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), output, buttons);
            }
            if ("veldyrbt".equalsIgnoreCase(bt.getID())) {
                Tile tile = player.getHomeSystemTile();
                if (tile != null) {
                    tile.addToken("token_nebula_async.png", "space");
                }
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("common.action.breakthroughCommandHelper.nebula")
                                .with("player", player.getRepresentation())
                                .build(game));
            }
            if ("cabalbt".equalsIgnoreCase(bt.getID())) {
                if (btIDs.size() == 1) {
                    // If there are other BTs to potentially roll, don't automatically spawn
                    if (FractureService.enterPlayOrExplain(null, game, player, bt.getID())) {
                        String msg = Msg.of("common.action.breakthroughCommandHelper.fracture")
                                .with("player", player.getRepresentation(false, false))
                                .build(game);
                        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                    }
                    // Only offer the move if The Fracture is actually on the board
                    if (FractureService.isFractureInPlay(game)) {
                        AlRaithService.serveBeginCabalBreakthroughButtons(null, game, player);
                    }
                }
            }
            if (OnyxxaBreakthroughHandler.entersFractureWithoutRoll(bt.getID()) && btIDs.size() == 1) {
                if (FractureService.enterPlayOrExplain(null, game, player, bt.getID())) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("common.action.breakthroughCommandHelper.stones")
                                    .with("player", player.getRepresentation(false, false))
                                    .build(game));
                }
            }
            if ("firmamentbt".equalsIgnoreCase(bt.getID())) {
                SowingReapingService.sendTheSowingButtons(game);
            }
            if ("revenantbt".equalsIgnoreCase(bt.getID())) {
                RevenantBreakthroughHandler.gainAttachedAgent(game, player);
            }
            if (player.hasBreakthrough("arcanumbt")) {
                ArcanumBreakthroughHandler.offerArcanumBTFlipOnGain(game, player);
            }
            if ("thronesbt".equalsIgnoreCase(bt.getID())) {
                player.addOwnedUnitByID("thrones_aurelion");
                ThronesUnitHandler.offerAurelionPlacement(game, player);
            }
            if ("toldarbt".equalsIgnoreCase(bt.getID())
                    || "toldarbthonor".equalsIgnoreCase(bt.getID())
                    || "toldarbtdishonor".equalsIgnoreCase(bt.getID())) {
                if (player.getHonorCounter() == player.getDishonorCounter()) {
                    ButtonHelperFactionSpecific.offerToldarBtSideChoice(player);
                } else {
                    ButtonHelperFactionSpecific.correctHonorAbilities(player, game);
                }
            }
            if (FractureService.canFractureEnterPlay(game)) serveRollFractureButtons(player, btID);
            if ("muaatbt".equals(bt.getAlias())) StellarGenesisService.serveAvernusButtons(game, player);
            if ("keleresbt".equals(bt.getAlias())) player.gainCustodiaVigilia();
        });
    }

    public static void unlockBreakthrough(Game game, Player player, String... btIDs) {
        unlockBreakthroughs(game, player, Arrays.asList(btIDs));
    }

    private static String rollFractureMessage(Game game) {
        Msg message = Msg.of(
                        game.isCosmicConvergenceMode()
                                ? "common.fracture.roll.cosmicConvergence"
                                : "common.fracture.roll.prompt")
                .with("one", DiceEmojis.d10blue_1.toString())
                .with("zero", DiceEmojis.d10blue_0.toString());
        return message.build(game);
    }

    private static void serveRollFractureButtons(Player player, String btID) {
        String id = player.factionButtonChecker() + "rollFracture_" + btID;
        SupportedLanguage lang = Lang.of(player.getGame());
        Button rollFracture = Buttons.green(id, Msg.of("common.fracture.roll.button"), lang, MiscEmojis.RollDice);
        String message = rollFractureMessage(player.getGame());
        String spawnLabel = Msg.of("common.fracture.spawn.button").build(lang);
        if ("cabalbt".equals(btID)) {
            rollFracture = rollFracture.withLabel(spawnLabel).withEmoji(FactionEmojis.Cabal.asEmoji());
            message = Msg.of("common.action.breakthroughCommandHelper.roll").build(player.getGame());
        }
        if (OnyxxaBreakthroughHandler.entersFractureWithoutRoll(btID)) {
            rollFracture = rollFracture.withLabel(spawnLabel).withEmoji(FactionEmojis.onyxxa.asEmoji());
            message =
                    Msg.of("common.action.breakthroughCommandHelper.rollStones").build(player.getGame());
        }
        MessageHelper.sendMessageToChannelWithButton(player.getCorrectChannel(), message, rollFracture);
        FractureService.markRollPending(player.getGame(), player);
    }

    public static void lockBreakthroughs(Player player, List<String> btIDs) {
        withEachBreakthrough(player, btIDs, bt -> {
            String btID = bt.getID();
            if (!player.isBreakthroughUnlocked(btID)) return;

            player.setBreakthroughUnlocked(btID, false);
            String message = Msg.of("common.action.breakthroughCommandHelper.lock")
                    .with("player", player.getRepresentation())
                    .with("name", bt.localizedName(Lang.of(player.getGame())))
                    .build(player.getGame());
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        });
    }

    public static void lockBreakthrough(Player player, String... btIDs) {
        lockBreakthroughs(player, Arrays.asList(btIDs));
    }

    public static void activateBreakthroughs(GenericInteractionCreateEvent event, Player player, List<String> btIDs) {
        withEachBreakthrough(player, btIDs, bt -> {
            String btID = bt.getID();
            List<String> activatable = List.of("naazbt");
            if (activatable.contains(btID)) {
                if (!player.isBreakthroughActive(btID)) {
                    player.setBreakthroughActive(btID, true);
                    String message = Msg.of("common.action.breakthroughCommandHelper.activate")
                            .with("player", player.getRepresentation())
                            .with("name", bt.localizedName(Lang.of(player.getGame())))
                            .build(player.getGame());
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
                    if ("naazbt".equalsIgnoreCase(bt.getAlias())) {
                        player.addOwnedUnitByID("naaz_voltron");
                        player.removeOwnedUnitByID("naaz_mech");
                        player.removeOwnedUnitByID("naaz_mech_space");
                    }
                } else {
                    player.setBreakthroughActive(btID, false);
                    String message = Msg.of("common.action.breakthroughCommandHelper.deactivate")
                            .with("player", player.getRepresentation())
                            .with("name", bt.localizedName(Lang.of(player.getGame())))
                            .build(player.getGame());
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
                    if ("naazbt".equalsIgnoreCase(bt.getAlias())) {
                        player.removeOwnedUnitByID("naaz_voltron");
                        player.addOwnedUnitByID("naaz_mech");
                        player.addOwnedUnitByID("naaz_mech_space");
                    }
                }
            } else {
                switch (btID) {
                    case "ralnelbt" -> DataSkimmerService.fixDataSkimmer(player.getGame(), player);
                    case "empyreanbt" -> VoidTetherService.fixVoidTether(player.getGame(), player);
                    case "nekrobt" -> {
                        Game game = player.getGame();
                        List<Button> buttons = getNekroBtFixButtons(game, player);
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                Msg.of("common.breakthroughCommand.useTheseButtonsFixBreakthrough")
                                        .build(game),
                                buttons);
                    }
                    default -> {
                        String msg = Msg.of("common.action.breakthroughCommandHelper.failed")
                                .with("player", player.getRepresentation())
                                .with("name", bt.localizedName(Lang.of(player.getGame())))
                                .build(player.getGame());
                        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
                    }
                }
            }
        });
    }

    @ButtonHandler("removeNekroToken_")
    public static void removeNekroToken(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String f2 = buttonID.split("_")[1];
        game.setStoredValue("valefarZ", game.getStoredValue("valefarZ").replace(f2 + "|", ""));
        List<Button> buttons = getNekroBtFixButtons(game, player);
        event.getMessage()
                .editMessage(event.getMessage().getContentRaw())
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Msg.of("common.game.tokenRemoved").build(game));
    }

    @ButtonHandler("addNekroToken_")
    public static void addNekroToken(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String f2 = buttonID.split("_")[1];
        game.setStoredValue("valefarZ", game.getStoredValue("valefarZ") + f2 + "|");
        List<Button> buttons = getNekroBtFixButtons(game, player);
        event.getMessage()
                .editMessage(event.getMessage().getContentRaw())
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Msg.of("common.game.tokenAdded").build(game));
    }

    private static List<Button> getNekroBtFixButtons(Game game, Player player) {
        List<String> factionsWithToken =
                Arrays.asList(game.getStoredValue("valefarZ").split("\\|"));
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            if (factionsWithToken.contains(p2.getFaction())) {
                buttons.add(Buttons.red(
                        "removeNekroToken_" + p2.getFaction(),
                        Msg.of("common.nekroBreakthrough.removeToken.button")
                                .with("faction", p2.getFactionNameOrColor()),
                        Lang.of(game),
                        p2.getFactionEmojiOrColor()));
            } else {
                buttons.add(Buttons.green(
                        "addNekroToken_" + p2.getFaction(),
                        Msg.of("common.nekroBreakthrough.addToken.button").with("faction", p2.getFactionNameOrColor()),
                        Lang.of(game),
                        p2.getFactionEmojiOrColor()));
            }
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    public static void activateBreakthrough(GenericInteractionCreateEvent event, Player player, String... btIDs) {
        activateBreakthroughs(event, player, Arrays.asList(btIDs));
    }

    private static void deactivateBreakthroughs(Player player, List<String> btIDs) {
        withEachBreakthrough(player, btIDs, bt -> {
            String btID = bt.getID();
            if (player.isBreakthroughActive(btID)) {
                player.setBreakthroughActive(btID, false);
                String message = Msg.of("common.action.breakthroughCommandHelper.disabled")
                        .with("player", player.getRepresentation())
                        .with("name", bt.localizedName(Lang.of(player.getGame())))
                        .build(player.getGame());
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
                if ("naazbt".equalsIgnoreCase(bt.getAlias())) {
                    player.removeOwnedUnitByID("naaz_voltron");
                    player.addOwnedUnitByID("naaz_mech");
                    player.addOwnedUnitByID("naaz_mech_space");
                }
            }
        });
    }

    public static void deactivateBreakthrough(Player player, String... btIDs) {
        deactivateBreakthroughs(player, Arrays.asList(btIDs));
    }

    private static void setBreakthroughTGs(Player player, int newTgs, String btID) {
        if (newTgs < 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.breakthroughCommand.cannotNegativeTradeGoodsBreakthrough")
                            .build(player.getGame()));
        } else if (!player.isBreakthroughUnlocked(btID)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.breakthroughCommand.doNotBreakthroughUnlockedSo")
                            .build(player.getGame()));
        } else {
            int initial = player.getBreakthroughTGs(btID);
            player.getBreakthroughTGs().put(btID, newTgs);
            String msg = Msg.of("common.action.breakthroughCommandHelper.goods")
                    .with("player", player.getRepresentation())
                    .with("newTgs", newTgs)
                    .with("initial", initial)
                    .with("newTgs3", newTgs)
                    .build(player.getGame());
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        }
    }

    public static void updateBreakthroughTradeGoods(Player player, String option, String btID) {
        withBreakthrough(player, btID, bt -> {
            int newTgs = readPlusMinus(player.getBreakthroughTGs(btID), option);
            setBreakthroughTGs(player, newTgs, btID);
        });
    }

    private static int readPlusMinus(int initial, String option) {
        Pattern pattern = Pattern.compile("(?<pm>([\\+\\-]?))(?<amt>(\\d+))");
        Matcher matcher = pattern.matcher(option);
        if (matcher.matches()) {
            String pm = matcher.group("pm");
            int amt = Integer.parseInt(matcher.group("amt"));
            if (pm != null && !pm.isBlank()) {
                if ("-".equals(pm)) return initial - amt;
                return initial + amt;
            }
            return amt;
        }
        return initial;
    }
}
