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
import ti4.i18n.Texts;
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

        Texts texts = Texts.getBean();
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(),
                texts.format("data_vocab.planet.header", null, language),
                planetEmbeds,
                List.of(Buttons.REFRESH_PLANET_INFO.withLabel(
                        texts.format("data_vocab.planet.refresh", null, language))));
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

        Texts texts = Texts.getBean();
        String statusKey = player.getReadiedPlanets().contains(planetID)
                ? "data_vocab.planet.ready"
                : "data_vocab.planet.exhausted";
        StringBuilder sb = new StringBuilder(texts.format(statusKey, null, language)).append(' ');
        int resources = planet != null ? planet.getResources() : planetModel.getResources();
        int influence = planet != null ? planet.getInfluence() : planetModel.getInfluence();
        sb.append(MiscEmojis.getResourceEmoji(resources))
                .append(MiscEmojis.getInfluenceEmoji(influence))
                .append('\n');
        eb.setDescription(sb.toString());
        if (planet != null && !planet.getTokenList().isEmpty())
            eb.addField(
                    texts.format("data_vocab.planet.attachments", null, language),
                    planet.getTokenList().stream()
                            .map(Mapper::getTokenIDFromTokenPath)
                            .toList()
                            .toString(),
                    true);

        String legendaryAbilityName = planet == null ? null : planet.getLegendaryAbilityName();
        String legendaryAbilityText = planet == null ? null : planet.getLegendaryAbilityText();
        if (legendaryAbilityName == null) {
            legendaryAbilityName = planetModel.localizedLegendaryAbilityName(language);
            legendaryAbilityText = planetModel.localizedLegendaryAbilityText(language);
        } else if (legendaryAbilityName.equals(planetModel.getLegendaryAbilityName())) {
            legendaryAbilityName = planetModel.localizedLegendaryAbilityName(language);
            legendaryAbilityText = planetModel.localizedLegendaryAbilityText(language);
        }
        if (legendaryAbilityName != null) {
            String title = StringUtils.abbreviate(
                    MiscEmojis.LegendaryPlanet + legendaryAbilityName, MessageEmbed.TITLE_MAX_LENGTH);
            eb.addField(title, legendaryAbilityText, false);
        }

        return eb.build();
    }
}
