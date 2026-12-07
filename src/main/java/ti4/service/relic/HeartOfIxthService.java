package ti4.service.relic;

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
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.RelicExploreTexts;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;

@UtilityClass
public class HeartOfIxthService {

    public String rep() {
        return Mapper.getRelic("heartofixth").getSimpleRepresentation(false);
    }

    public MessageEmbed embed() {
        return Mapper.getRelic("heartofixth").getRepresentationEmbed();
    }

    public boolean isHeartAvailable(Game game) {
        return getHeartOfIxthPlayer(game, false) != null;
    }

    public Player getHeartOfIxthPlayer(Game game, boolean includeExhausted) {
        for (Player p : game.getRealPlayers()) {
            if (includeExhausted && p.hasRelic("heartofixth")) return p;
            if (p.hasRelicReady("heartofixth")) return p;
        }
        return null;
    }

    public List<Button> makeHeartOfIxthButtons(Game game, Player rollingPlayer, Button good, Button bad, Die result) {
        if (rollingPlayer == null) return null;
        List<Button> buttons = new ArrayList<>();
        Player heart = getHeartOfIxthPlayer(game, false);

        boolean blockForFog = !rollingPlayer.is(heart) && game.isFowMode();
        // For now, not sure how to handle this in FoW unless the "player rolling" also has heart

        if (heart == null || !result.eligibleForHeart() || blockForFog) {
            if (result.isSuccess()) buttons.add(good);
            if (!result.isSuccess()) buttons.add(bad);
        } else {
            // add basic resolve buttons
            Button goodNoHeart = good.withCustomId(good.getCustomId() + "_noheart");
            Button badNoHeart = bad.withCustomId(bad.getCustomId() + "_noheart");
            if (result.isSuccess()) buttons.add(goodNoHeart);
            if (!result.isSuccess()) buttons.add(badNoHeart);

            // add heart resolve buttons
            Button goodHeart = good.withCustomId(good.getCustomId() + "_heart");
            Button badHeart = bad.withCustomId(bad.getCustomId() + "_heart");
            SupportedLanguage lang = RelicExploreTexts.lang(rollingPlayer);
            if (rollingPlayer.is(heart)) {
                goodHeart = goodHeart.withLabel(withHeartSuffix(good.getLabel(), lang, game));
                badHeart = badHeart.withLabel(withHeartSuffix(bad.getLabel(), lang, game));
            }
            if (result.eligibleForHeartPlus()) buttons.add(goodHeart);
            if (result.eligibleForHeartMinus()) buttons.add(badHeart);

            if (!rollingPlayer.is(heart)) {
                String idPre = heart.factionButtonChecker() + "exhaustHeartOfIxth_";
                Msg exhaust = Msg.of("explore.relic.heartOfIxth.exhaust.button");
                if (result.eligibleForHeartPlus())
                    buttons.add(Buttons.blue(idPre + "plus", exhaust, lang, ExploreEmojis.Relic));
                if (result.eligibleForHeartMinus())
                    buttons.add(Buttons.blue(idPre + "minus", exhaust, lang, ExploreEmojis.Relic));
                buttons.add(Buttons.gray(
                        heart.factionButtonChecker() + "declineHeartOfIxth",
                        Msg.of("explore.relic.heartOfIxth.decline.button"),
                        lang,
                        ExploreEmojis.Relic));

                if (game.getStoredValue("heartWarnedThisTurn").isBlank()) {
                    game.setStoredValue("heartWarnedThisTurn", "y");
                    MessageHelper.sendMessageToCorrectChannel(
                            rollingPlayer,
                            RelicExploreTexts.withPlayer(
                                            Msg.of("explore.relic.heartOfIxth.warning"),
                                            rollingPlayer,
                                            PlayerForm.REPRESENTATION)
                                    .with("heart", Arg.player(heart, PlayerForm.REPRESENTATION)));
                }
            }
        }
        return buttons;
    }

    public boolean waitForHeartToResolve(ButtonInteractionEvent event, Game game, Player player) {
        boolean wait = false;
        for (Button b : event.getMessage().getComponentTree().findAll(Button.class)) {
            if (b.getCustomId().contains("exhaustHeartOfIxth")) wait = true;
            if (b.getCustomId().contains("declineHeartOfIxth")) wait = true;
        }

        Player heart = getHeartOfIxthPlayer(game, false);
        if (wait && heart != null && !player.is(heart)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    RelicExploreTexts.withRaw(
                            RelicExploreTexts.withPlayer(
                                    Msg.of("explore.relic.heartOfIxth.stillDeciding"),
                                    heart,
                                    PlayerForm.REPRESENTATION),
                            "relic",
                            rep()),
                    RelicExploreTexts.lang(player),
                    game);
            return true;
        }

        return false;
    }

    private List<Button> getButtonsAfterUsingHeart(ButtonInteractionEvent event, boolean used) {
        List<Button> originalButtons = event.getMessage().getComponentTree().findAll(Button.class);
        List<Button> newButtons = new ArrayList<>();
        for (Button button : originalButtons) {
            // get rid of the exhaust/decline buttons
            if (button.getCustomId().contains("exhaustHeartOfIxth")) continue;
            if (button.getCustomId().contains("declineHeartOfIxth")) continue;

            // get rid of the "decline" outcomes if we used it
            if (used && button.getCustomId().endsWith("_noheart")) continue;
            // get rid of the "exhaust" outcomes if we didn't use it
            if (!used && button.getCustomId().endsWith("_heart")) continue;

            newButtons.add(button);
        }
        return newButtons;
    }

    @ButtonHandler("exhaustHeartOfIxth_minus")
    @ButtonHandler("exhaustHeartOfIxth_plus")
    private void exhaustHeartOfIxth(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        exhaustHeartOfIxth(game, player, buttonID.endsWith("_plus"));
        MessageHelper.editMessageButtons(event, getButtonsAfterUsingHeart(event, true));
    }

    public void exhaustHeartOfIxth(Game game, Player player, Boolean plus) {
        String use = plus == null ? "none" : plus ? "plus" : "minus";
        String msg = RelicExploreTexts.text(
                RelicExploreTexts.withRaw(
                                RelicExploreTexts.withPlayer(
                                        Msg.of("explore.relic.heartOfIxth.exhausted"),
                                        player,
                                        PlayerForm.REPRESENTATION),
                                "relic",
                                rep())
                        .with("use", use),
                player);
        player.addExhaustedRelic("heartofixth");
        MessageHelper.sendMessageToChannelWithEmbed(player.getCorrectChannel(), msg, embed());
    }

    @ButtonHandler("declineHeartOfIxth")
    private void declineHeartOfIxth(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                RelicExploreTexts.withRaw(
                        RelicExploreTexts.withPlayer(
                                Msg.of("explore.relic.heartOfIxth.declined"), player, PlayerForm.REPRESENTATION),
                        "relic",
                        rep()),
                RelicExploreTexts.lang(player),
                game);
        MessageHelper.editMessageButtons(event, getButtonsAfterUsingHeart(event, false));
    }

    private String withHeartSuffix(String label, SupportedLanguage lang, Game game) {
        return Texts.getBean()
                .render(
                        Msg.of("explore.relic.heartOfIxth.exhaustSuffix.button").with("label", Arg.raw(label)),
                        lang,
                        game);
    }
}
