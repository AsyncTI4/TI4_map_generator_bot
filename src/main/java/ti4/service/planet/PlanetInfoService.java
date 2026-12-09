package ti4.service.planet;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.service.emoji.MiscEmojis;

@UtilityClass
public class PlanetInfoService {

    public static void sendPlanetInfo(Player player) {
        SupportedLanguage language = Lang.of(player);
        List<MessageEmbed> planetEmbeds = player.getPlanets().stream()
                .map(planetID -> getPlanetEmbed(player, planetID, language))
                .toList();

        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(), "__**Planets:**__", planetEmbeds, List.of(Buttons.REFRESH_PLANET_INFO));
    }

    private static MessageEmbed getPlanetEmbed(Player player, String planetID, SupportedLanguage language) {
        Game game = player.getGame();
        Planet planet = game.getPlanetsInfo().get(planetID);
        PlanetModel planetModel = Mapper.getPlanet(planetID);
        Tile tile = game.getTileFromPlanet(planetID);

        EmbedBuilder eb = new EmbedBuilder();

        String prefix = planetModel.getEmoji() + "__";
        String suffix = tile == null ? "__" : "__ (" + tile.getPosition() + ")";
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix
                + StringUtils.abbreviate(String.valueOf(planetModel.localizedName(language)), nameLimit)
                + suffix);

        StringBuilder sb = new StringBuilder();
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
