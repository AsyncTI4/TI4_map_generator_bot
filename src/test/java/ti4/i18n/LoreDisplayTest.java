package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.GalacticEventModel;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class LoreDisplayTest extends BaseTi4Test {

    @Test
    void factionLoreStartsWithTheQuotesAndKeepsEveryParagraph() {
        FactionModel arborec = Mapper.getFaction("arborec");
        String shown = text(arborec.loreEmbeds(SupportedLanguage.EN));

        assertThat(shown).startsWith("> ").contains(arborec.getQuotes().getFirst());
        for (String paragraph : arborec.getLore().strip().split("\n\n+"))
            assertThat(shown).contains(paragraph);
        assertThat(text(arborec.loreEmbeds(SupportedLanguage.RU))).contains("симфония");
    }

    @Test
    void russianGamesDoNotGetEnglishLore() {
        String shown = text(Mapper.getFaction("deepwrought").loreEmbeds(SupportedLanguage.RU));
        assertThat(shown).isNotBlank().doesNotContain("Facing grave threats");
    }

    @ParameterizedTest
    @EnumSource(SupportedLanguage.class)
    void everyFactionFitsInDiscordMessages(SupportedLanguage language) {
        for (FactionModel faction : Mapper.getFactionsValues()) {
            List<MessageEmbed> embeds = faction.loreEmbeds(language);
            if (embeds.isEmpty()) continue;
            assertThat(MessageHelper.getPartitionedEmbedLists(embeds))
                    .as(faction.getAlias())
                    .allSatisfy(message -> assertThat(message).isNotEmpty())
                    .allSatisfy(message -> assertThat(message.stream()
                                    .mapToInt(MessageEmbed::getLength)
                                    .sum())
                            .isLessThanOrEqualTo(MessageEmbed.EMBED_MAX_LENGTH_BOT));
        }
    }

    @ParameterizedTest
    @EnumSource(SupportedLanguage.class)
    void everyEventEmbedShowsItsFlavorText(SupportedLanguage language) {
        for (GalacticEventModel event : Mapper.getGalacticEvents().values()) {
            assertThat(event.getRepresentationEmbed(false, language).getDescription())
                    .as(event.getAlias())
                    .endsWith(event.flavorQuote(language));
        }
        assertThat(Mapper.getGalacticEvent("total_war").flavorQuote(language)).startsWith("\n> *");
        assertThat(Mapper.getGalacticEvent("minor_factions").flavorQuote(language))
                .isEmpty();
    }

    private static String text(List<MessageEmbed> embeds) {
        return embeds.stream().map(MessageEmbed::getDescription).collect(Collectors.joining("\n\n"));
    }
}
