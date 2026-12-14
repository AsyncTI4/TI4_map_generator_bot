package ti4.discord.interactions.buttons.handlers.milty;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.draft.DraftMessages;
import ti4.service.emoji.MiltyDraftEmojis;
import ti4.service.milty.MiltyDraftDisplayService;
import ti4.service.milty.MiltyDraftManager;
import ti4.service.milty.MiltyService;
import ti4.service.regex.RegexService;

@UtilityClass
class MiltyDraftButtonHandlers {

    @ButtonHandler(value = "showMiltyDraft", save = false)
    private void postDraftInfo(ButtonInteractionEvent event, Game game) {
        MiltyDraftManager manager = game.getMiltyDraftManager();
        MiltyDraftDisplayService.repostDraftInformation(manager, game);
    }

    @ButtonHandler("milty_")
    private void doMiltyDraftPick(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        MiltyDraftManager manager = game.getMiltyDraftManager();
        manager.doMiltyPick(event, game, buttonID, player);
    }

    @ButtonHandler("restartAllMiltyQueue")
    private void restartAllMiltyQueue(ButtonInteractionEvent event, Game game, String buttonID) {
        ButtonHelper.deleteMessage(event);
        for (Player player : game.getPlayers().values()) {
            game.setStoredValue(player.getUserID() + "queuedMiltyPick", "");
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("setup.milty.queue.resetAll"), Lang.of(game), game));
    }

    @ButtonHandler("restartMiltyQueue")
    private void restartMiltyQueue(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        ButtonHelper.deleteMessage(event);
        game.setStoredValue(player.getUserID() + "queuedMiltyPick", "");
        MiltyDraftManager manager = game.getMiltyDraftManager();
        List<Button> buttons = manager.getQueueButtons(player, game);
        String msg = getMiltyQueueMessage(game, player);
        buttons.add(Buttons.gray("restartMiltyQueue", Msg.of("setup.milty.queue.restart.button"), Lang.of(game)));
        if (buttons.size() == 1) {
            msg += Texts.getBean().render(Msg.of("setup.milty.queue.retry"), Lang.of(game), game);
        } else {
            msg += Texts.getBean().render(Msg.of("setup.milty.queue.add"), Lang.of(game), game);
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    private static String getMiltyQueueMessage(Game game, Player player) {
        String alreadyQueued = game.getStoredValue(player.getUserID() + "queuedMiltyPick");
        int numQueued = alreadyQueued.split("_").length;
        if (alreadyQueued.isEmpty()) {
            numQueued = 0;
        }
        StringBuilder msg = new StringBuilder(player.getRepresentationNoPing()
                + Texts.getBean().render(Msg.of("setup.milty.queue.title"), Lang.of(game), game));
        if (numQueued > 0) {
            int count = 1;
            for (String num : alreadyQueued.split("_")) {
                if (num.isEmpty()) {
                    continue;
                }
                msg.append(count).append(". ");
                String pick = num.replace("fin", "_");
                String category = pick.substring(0, pick.indexOf('_'));
                String item = pick.substring(pick.indexOf('_') + 1);
                String name = switch (category) {
                    case "slice" -> MiltyDraftEmojis.getMiltyDraftEmoji(item).emojiString();
                    case "faction" ->
                        DraftMessages.factionName(item, Mapper.getFaction(item).getFactionName(), Lang.of(game)) + " "
                                + Mapper.getFaction(item).getFactionEmoji();
                    case "order" ->
                        MiltyDraftEmojis.getSpeakerPickEmoji(Integer.parseInt(item))
                                .emojiString();
                    default -> "Unknown";
                };
                if (item.startsWith("keleres"))
                    name = "The Council Keleres" + " " + Mapper.getFaction(item).getFactionEmoji();
                msg.append(name);
                msg.append('\n');
            }
        } else {
            msg.append(Texts.getBean().render(Msg.of("setup.milty.queue.empty"), Lang.of(game), game));
        }
        return msg.toString();
    }

    @ButtonHandler("queueMilyPick_")
    private void queueMiltyDraftPick(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        MiltyDraftManager manager = game.getMiltyDraftManager();
        ButtonHelper.deleteMessage(event);
        Player currentDraftPlayer = manager.getCurrentDraftPlayer(game);
        if (currentDraftPlayer == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.milty.queue.inactive"), Lang.of(game), game));
            return;
        }
        if (currentDraftPlayer.equals(player)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.milty.queue.active"), Lang.of(game), game));
            return;
        }
        String remainingID = buttonID.replace("queueMilyPick_", "").replace("_", "fin");
        game.setStoredValue(
                player.getUserID() + "queuedMiltyPick",
                game.getStoredValue(player.getUserID() + "queuedMiltyPick") + "_" + remainingID);
        List<Button> buttons = manager.getQueueButtons(player, game);
        String msg = getMiltyQueueMessage(game, player);
        buttons.add(Buttons.gray("restartMiltyQueue", Msg.of("setup.milty.queue.restart.button"), Lang.of(game)));
        if (buttons.size() == 1) {
            msg += Texts.getBean().render(Msg.of("setup.milty.queue.retry"), Lang.of(game), game);
        } else {
            msg += Texts.getBean().render(Msg.of("setup.milty.queue.more"), Lang.of(game), game);
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler(value = "miltyFactionInfo_", save = false)
    private void sendAvailableFactionInfo(Game game, Player player, String buttonID) {
        if (player == null) return;
        String whichOnes = buttonID.replace("miltyFactionInfo_", "");
        List<FactionModel> displayFactions = new ArrayList<>();
        switch (whichOnes) {
            case "all" -> displayFactions.addAll(game.getMiltyDraftManager().allFactions());
            case "picked" -> displayFactions.addAll(game.getMiltyDraftManager().pickedFactions());
            case "remaining" ->
                displayFactions.addAll(game.getMiltyDraftManager().remainingFactions());
        }

        List<MessageEmbed> embeds = displayFactions.stream()
                .flatMap(faction -> faction.fancyEmbeds(Lang.of(game)).stream())
                .toList();
        MessageHelper.sendMessageToChannelWithEmbeds(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + " "
                        + Texts.getBean().render(Msg.of("setup.milty.queue.factions"), Lang.of(game), game),
                embeds);
        if (!game.isTwilightsFallMode() && game.isThundersEdge()) {
            List<MessageEmbed> teEmbeds = new ArrayList<>();
            for (FactionModel faction : displayFactions) {
                String btId = faction.getID() + "bt";
                if (btId.contains("keleres")) {
                    btId = "keleresbt";
                }
                if (Mapper.getBreakthrough(btId) != null) {
                    teEmbeds.addAll(
                            Mapper.getBreakthrough(btId).getRepresentationEmbedsWithLinkedUnit(false, Lang.of(game)));
                }
            }
            if (!teEmbeds.isEmpty()) {
                MessageHelper.sendMessageToChannelWithEmbeds(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged()
                                + Texts.getBean()
                                        .render(Msg.of("setup.milty.queue.breakthroughs"), Lang.of(game), game),
                        teEmbeds);
            }
        }
    }

    @ButtonHandler("draftPresetKeleres_")
    private void presetKeleresFlavor(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        RegexService.runMatcher("draftPresetKeleres_(?<flavor>(mentak|xxcha|argent))", buttonID, matcher -> {
            String flavor = matcher.group("flavor");
            game.setStoredValue("keleresFlavorPreset", flavor);
            String preset = game.getStoredValue("keleresFlavorPreset");
            if (preset != null) {
                String keleresName =
                        Mapper.getFaction("keleres" + preset.charAt(0)).getFactionTitle();
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("setup.milty.queue.preset"), Lang.of(game), game) + " "
                                + keleresName);
                MiltyService.offerKeleresSetupButtons(game.getMiltyDraftManager(), player);
                ButtonHelper.deleteMessage(event);
            }
        });
    }
}
