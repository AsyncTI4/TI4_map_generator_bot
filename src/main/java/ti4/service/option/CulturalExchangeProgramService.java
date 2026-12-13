package ti4.service.option;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantAbilityHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.leader.UnlockLeaderService;

@UtilityClass
public class CulturalExchangeProgramService {

    private static final String EXEMPT_FACTION = "firmament";

    public static void exchangeLeaders(Game game) {
        if (!game.isCulturalExchangeProgramMode()) return;
        List<String> factions = new ArrayList<>(game.getRealFactions());
        Collections.shuffle(factions, RandomHelper.current());
        factions.remove(EXEMPT_FACTION);
        for (Player player : game.getRealPlayers()) {
            if (EXEMPT_FACTION.equalsIgnoreCase(player.getFaction())) continue;
            String faction = factions.removeFirst();
            takeLeadersOf(game, player, faction);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.choice.exchange")
                                            .with("player", player.getRepresentation())
                                            .with(
                                                    "faction",
                                                    Mapper.getLocalizedText()
                                                            .field(
                                                                    ModelType.FACTION,
                                                                    faction,
                                                                    "name",
                                                                    Mapper.getFaction(faction)
                                                                            .getFactionName(),
                                                                    Lang.of(game))),
                                    Lang.of(game),
                                    game));
        }
    }

    private static void takeLeadersOf(Game game, Player player, String faction) {
        List<Leader> pantheonLeaders = RevenantAbilityHandler.pantheonLeaders(player);
        player.initLeadersForFaction(faction);
        for (Leader leader : List.copyOf(player.getLeaders())) {
            if (leader.getId().contains("commander")) {
                UnlockLeaderService.unlockLeader(leader.getId(), game, player);
            }
        }
        pantheonLeaders.forEach(player::addLeader);
    }
}
