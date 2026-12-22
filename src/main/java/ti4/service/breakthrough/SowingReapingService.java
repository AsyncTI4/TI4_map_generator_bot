package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.regex.RegexService;

@UtilityClass
public class SowingReapingService {

    private Msg goods(int count) {
        return Msg.of("faction.sowing.goods").with("count", Arg.count(count));
    }

    public void sendTheSowingButtons(Game game) {
        Player firmament = Helper.getPlayerFromUnlockedBreakthrough(game, "firmamentbt");
        if (firmament == null) return;
        if (firmament.getTg() <= 0) return;

        // At the start of the status phase, you may place up to 3 of your trade goods on this card.
        List<Button> buttons = new ArrayList<>();
        for (int i = 1; i <= Math.min(3, firmament.getTg()); i++) {
            buttons.add(Buttons.green(
                    firmament.factionButtonChecker() + "theSowingAddTg_" + i,
                    Msg.of("faction.sowing.amount.button").with("count", Arg.count(i)),
                    Lang.of(game),
                    MiscEmojis.getTGorNomadCoinEmoji(game)));
        }
        buttons.add(Buttons.gray("deleteButtons", Msg.of("common.noThanks.button"), Lang.of(game)));

        String message = Msg.of("faction.sowing.offer")
                .withPlayer(firmament, PlayerForm.REPRESENTATION)
                .with("card", Mapper.getBreakthrough("firmamentbt").getNameRepresentation(Lang.of(game)))
                .with("stored", goods(firmament.getBreakthroughTGs("firmamentbt")))
                .with("emoji", MiscEmojis.tg(firmament.getTg()))
                .with("available", goods(firmament.getTg()))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(firmament.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("theSowingAddTg_")
    private void addTgsToTheSowing(ButtonInteractionEvent event, Player player, String buttonID) {
        String regex = "theSowingAddTg_" + RegexHelper.intRegex("amt");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            int amt = Integer.parseInt(matcher.group("amt"));
            player.setBreakthroughTGs("firmamentbt", player.getBreakthroughTGs("firmamentbt") + amt);
            player.setTg(player.getTg() - amt);

            String message = Msg.of("faction.sowing.added")
                    .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                    .with("amount", goods(amt))
                    .with("card", Mapper.getBreakthrough("firmamentbt").getNameRepresentation(Lang.of(player)))
                    .with("stored", goods(player.getBreakthroughTGs("firmamentbt")))
                    .with("available", goods(player.getTg()))
                    .build(player);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        });
    }

    public void resolveTheReaping(Game game) {
        Player obsidian = Helper.getPlayerFromUnlockedBreakthrough(game, "obsidianbt");
        if (obsidian == null) return;
        if (obsidian.getBreakthroughTGs("obsidianbt") <= 0) {
            obsidian.setBreakthroughTGs("obsidianbt", 0);
            return;
        }

        // Place 1 trade good from the supply onto this card each time you win a combat against a puppeted player.
        // At the start of the status phase, gain all trade goods on this card, then gain an equal number of trade goods
        // from the supply.
        int tgs = obsidian.getBreakthroughTGs("obsidianbt");
        obsidian.setBreakthroughTGs("obsidianbt", 0);

        String change = obsidian.gainTG(tgs * 2);
        String message = Msg.of("faction.reaping.collected")
                .withPlayer(obsidian, PlayerForm.REPRESENTATION)
                .with("amount", goods(tgs))
                .with("card", Mapper.getBreakthrough("obsidianbt").getNameRepresentation(Lang.of(game)))
                .with("extra", tgs)
                .with("emoji", MiscEmojis.getTGorNomadCoinEmoji(game).toString())
                .with("change", change)
                .build(game);
        MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), message);

        ButtonHelperAgents.resolveArtunoCheck(obsidian, tgs);
        ButtonHelperAbilities.pillageCheck(obsidian);
        ButtonHelperAbilities.pillageCheck(obsidian);
    }

    @ButtonHandler("theReapingAddTg")
    private void addTgToTheReaping(ButtonInteractionEvent event, Player player) {
        int total = player.getBreakthroughTGs("obsidianbt") + 1;
        player.setBreakthroughTGs("obsidianbt", total);
        String message = Msg.of("faction.reaping.added")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("card", Mapper.getBreakthrough("obsidianbt").getNameRepresentation(Lang.of(player)))
                .with("stored", goods(total))
                .build(player);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
    }
}
