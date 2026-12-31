package ti4.discord.interactions.buttons.handlers.relics;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornLeadersHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.Helper;
import ti4.helpers.RelicHelper;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.tactical.TacticalActionService;

@UtilityClass
class RelicButtonHandler {

    @ButtonHandler("useRelic_")
    static void useRelic(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String relic = buttonID.replace("useRelic_", "");
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        if ("boon".equals(relic)) { // Sarween Tools
            player.addSpentThing("boon");
            String exhaustedMessage = Helper.buildSpentThingsMessage(player, game, "res");
            event.getMessage().editMessage(exhaustedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    @ButtonHandler("exhaustRelic_")
    static void exhaustRelic(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String relic = buttonID.replace("exhaustRelic_", "");
        if (!player.hasRelicReady(relic)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("explore.relicUse.notReady")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                            .with("relic", relic)
                            .build(game));
            return;
        }
        player.addExhaustedRelic(relic);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("explore.relicUse.exhausted")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("relic", Mapper.getRelic(relic).localizedName(Lang.of(game)))
                        .build(game));
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        if ("absol_luxarchtreatise".equalsIgnoreCase(relic)) {
            game.setStoredValue("absolLux", "true");
        }
    }

    @ButtonHandler("relic_look_top")
    static void relicLookTop(ButtonInteractionEvent event, Game game, Player player) {
        List<String> deck = game.getAllRelics();
        if (deck.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("explore.relicUse.deckEmpty")
                            .with("emoji", ExploreEmojis.Relic)
                            .build(game));
            return;
        }
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("explore.relic.topCardRelicDeckHas")
                            .with("exploreEmojis", ExploreEmojis.Relic)
                            .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                            .build(game));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("explore.relicUse.lookedTop")
                            .withPlayer(player, PlayerForm.UNFOGGED_NO_PING)
                            .with("emoji", ExploreEmojis.Relic)
                            .build(game));
        }

        String topCard = deck.getFirst();
        RelicModel relic = Mapper.getRelic(topCard);
        String message = Msg.of("explore.relicUse.sawTop")
                .with("emoji", ExploreEmojis.Relic)
                .with("relic", relic.localizedName(Lang.of(game)))
                .build(game);
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCardsInfoThread(), message, relic.getRepresentationEmbed(Lang.of(game)));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("drawRelicFromFrag")
    static void drawRelicFromFrag(ButtonInteractionEvent event, Player player, Game game) {
        RelicHelper.drawRelicAndNotify(player, event, game);
        DSHelperBreakthroughs.doLanefirBtCheck(game, player);
        StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("drawRelic")
    static void drawRelic(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        RelicHelper.drawRelicAndNotify(player, event, game);
        if (!buttonID.contains("_sc")) {
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("resolveEvenFall3Primary")
    static void resolveEvenFall3Primary(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        if (player.getPlanets().contains("mr") || player.getPlanets().contains("mrte")) {
            RelicHelper.drawWithAdvantage(player, game, 2);
            ActionCardHelper.drawActionCards(player, 3);
        } else {
            RelicHelper.drawRelicAndNotify(player, event, game);
            ActionCardHelper.drawActionCards(player, 1);
        }
    }

    @ButtonHandler("dominusOrb")
    static void dominusOrb(ButtonInteractionEvent event, Player player, Game game) {
        game.setDominusOrb(true);
        String relicId = "dominusorb";
        player.removeRelic(relicId);
        DSHelperBreakthroughs.doLanefirBtCheck(game, player);
        OblivionUnitHandler.doOblivionMechCheck(game, player);
        StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
        player.removeExhaustedRelic(relicId);
        String relicName = Mapper.getRelic(relicId).getName();
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("explore.relicUse.dominusPurged")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("relic", Mapper.getRelic(relicId).localizedName(Lang.of(game)))
                        .build(game));
        ButtonHelper.deleteMessage(event);
        String message = Msg.of("common.chooseSystemMove").build(game);
        List<Button> systemButtons = TacticalActionService.getTilesToMoveFrom(player, game, event);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, systemButtons);
    }

    @ButtonHandler("eyeOfVogul")
    static void eyeOfVogul(ButtonInteractionEvent event, Player player, Game game) {
        String relicId = "eye_of_vogul";
        player.removeRelic(relicId);
        DSHelperBreakthroughs.doLanefirBtCheck(game, player);
        OblivionUnitHandler.doOblivionMechCheck(game, player);
        StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
        player.removeExhaustedRelic(relicId);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.eyeOfVogul.purged")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game));
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("exhauste6g0network")
    static void exhaustE6G0Network(ButtonInteractionEvent event, Player player, Game game) {
        player.addExhaustedRelic("e6-g0_network");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.e6g0Network.exhausted").withFaction(player).build(game));

        ActionCardHelper.drawActionCards(player, 1);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("crownofemphidiaexplore")
    static void crownOfEmphidiaExplore(ButtonInteractionEvent event, Player player, Game game) {
        player.addExhaustedRelic("emphidia");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("explore.relicUse.crownExhausted")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("relic", Mapper.getRelic("emphidia").localizedName(Lang.of(game)))
                        .build(game));
        List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(player, game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("explore.explore").build(game), buttons);
        ButtonHelper.deleteMessage(event);
    }
}
