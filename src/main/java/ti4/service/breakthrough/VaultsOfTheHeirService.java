package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.RelicHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;

@UtilityClass
public class VaultsOfTheHeirService {

    public void postInitialButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        String message = Msg.of("faction.vaultsOfTheHeir.chooseTechnology")
                .withPlayer(player)
                .with("breakthrough", Mapper.getBreakthrough("mahactbt").getNameRepresentation(Lang.of(game)))
                .build(game);
        List<Button> buttons = new ArrayList<>();
        for (String tech : player.getTechs()) {
            TechnologyModel model = Mapper.getTech(tech);
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "purgeTechVaults_" + tech,
                    model.localizedName(Lang.of(game)),
                    model.getCondensedReqsEmojis(true)));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("purgeTechVaults_")
    private static void resolveVaultsOfTheHeir(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String tech = buttonID.replace("purgeTechVaults_", "");
        ButtonHelperHeroes.purgeTech(player, event, tech); // deletes message
        RelicHelper.drawRelicAndNotify(player, event, game);
        ButtonHelper.deleteMessage(event);
    }
}
