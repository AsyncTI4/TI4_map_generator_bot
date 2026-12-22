package ti4.service.planet;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.service.regex.RegexService;

@UtilityClass
public class FaunusService {

    private static final Set<String> TOKENS_FAUNUS_IGNORES = Set.of("token_relictoken.png", "token_freepeople.png");

    public PlanetModel faunus() {
        return Mapper.getPlanet("faunus");
    }

    public boolean isFaunusTarget(Game game, Planet planet) {
        if (planet.getUnitCount() > 0 || planet.isLegendary()) return false;
        if (planet.isHomePlanet(game) || planet.isSpaceStation(game)) return false;
        return TOKENS_FAUNUS_IGNORES.containsAll(planet.getAttachments());
    }

    public List<Button> getFaunusButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        Set<String> tiles = FoWHelper.getTilePositionsToShow(game, player);
        for (Planet p : game.getPlanetsInfo().values()) {
            Tile t = game.getTileFromPlanet(p.getName());
            if (t == null || player.hasPlanet(p.getName())) continue;
            if (!isFaunusTarget(game, p)) continue;

            // in fow, skip planets you can't see
            if (game.isFowMode() && !tiles.contains(t.getPosition())) continue;

            String id = player.factionButtonChecker() + "faunusTake_" + p.getName();
            String label = Helper.getPlanetRepresentation(p.getName(), game);

            Player owner = game.getPlayerThatControlsPlanet(p.getName());
            if (owner != null) {
                buttons.add(Buttons.red(id, label, owner.fogSafeEmoji()));
            } else {
                buttons.add(Buttons.green(id, label, p.getPlanetModel().getEmoji()));
            }
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("common.noThanks.button"), Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("faunusTake_")
    private static void gainPlanetWithFaunus(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "faunusTake_" + RegexHelper.unitHolderRegex(game, "planet");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String planet = matcher.group("planet");
            AddPlanetService.addPlanet(player, planet, game, event, false);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("planet.planetAbility.faunusControl")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .with("faunus", faunus().localizedName(Lang.of(game)))
                            .build(game));
            ButtonHelper.deleteMessage(event);
        });
    }
}
