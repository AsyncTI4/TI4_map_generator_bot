package ti4.service.planet;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.service.emoji.MiscEmojis;

@UtilityClass
public class PlanetInfoService {

    public static void sendPlanetInfo(Player player) {
        List<MessageEmbed> planetEmbeds = player.getPlanets().stream()
                .map(planetID -> getPlanetEmbed(player, planetID))
                .toList();

        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(), "__**Planets:**__", planetEmbeds, List.of(Buttons.REFRESH_PLANET_INFO));
    }

    private static MessageEmbed getPlanetEmbed(Player player, String planetID) {
        Game game = player.getGame();
        Planet planet = game.getPlanetsInfo().get(planetID);
        PlanetModel planetModel = Mapper.getPlanet(planetID);
        Tile tile = game.getTileFromPlanet(planetID);

        EmbedBuilder eb = new EmbedBuilder();

        StringBuilder sb = new StringBuilder();
        sb.append(planetModel.getEmoji())
                .append("__")
                .append(planetModel.getName())
                .append("__");
        if (tile != null) sb.append(" (").append(tile.getPosition()).append(")");
        eb.setTitle(sb.toString());

        sb = new StringBuilder();
        if (player.getReadiedPlanets().contains(planetID)) {
            sb.append("Ready: ");
        } else {
            sb.append("Exhausted: ");
        }
        int resources = planet != null ? planet.getResources() : planetModel.getResources();
        int influence = planet != null ? planet.getInfluence() : planetModel.getInfluence();
        sb.append(MiscEmojis.getResourceEmoji(resources))
                .append(MiscEmojis.getInfluenceEmoji(influence))
                .append('\n');
        eb.setDescription(sb.toString());
        if (planet != null && !planet.getTokenList().isEmpty())
            eb.addField(
                    "Attachments",
                    planet.getTokenList().stream()
                            .map(Mapper::getTokenIDFromTokenPath)
                            .toList()
                            .toString(),
                    true);

        String legendaryAbilityName = planet == null ? null : planet.getLegendaryAbilityName();
        String legendaryAbilityText = planet == null ? null : planet.getLegendaryAbilityText();
        if (legendaryAbilityName == null) {
            legendaryAbilityName = planetModel.getLegendaryAbilityName();
            legendaryAbilityText = planetModel.getLegendaryAbilityText();
        }
        if (legendaryAbilityName != null) {
            eb.addField(MiscEmojis.LegendaryPlanet + legendaryAbilityName, legendaryAbilityText, false);
        }

        return eb.build();
    }
}
