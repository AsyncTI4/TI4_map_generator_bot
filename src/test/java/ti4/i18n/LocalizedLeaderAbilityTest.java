package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import ti4.draft.DraftCategory;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.franken.FrankenAlternateTextService;
import ti4.service.info.AbilityInfoService;
import ti4.service.info.LeaderInfoService;
import ti4.testUtils.BaseTi4Test;

class LocalizedLeaderAbilityTest extends BaseTi4Test {

    @TempDir
    Path overlays;

    private LocalizedText localized;

    @BeforeEach
    void loadOverlays() throws IOException {
        writeOverlay("leaders", """
                {
                    "yssarilagent": {"name": "Проверка лидера", "tfName": "Проверка генома"},
                    "hacanagent": {"name": "Проверка обычного имени", "shortName": "Краткое имя"}
                }
                """);
        writeOverlay("factions", """
                {"yssaril": {"name": "Проверка фракции"}}
                """);
        writeOverlay("abilities", """
                {"dark_whispers": {"name": "Проверка способности"}}
                """);
        localized = new LocalizedText(DataTranslations.load(overlays));
    }

    @Test
    void leaderEmbedUsesLocalizedNameForTheActiveVariantAndKeepsItsRulesText() {
        var model = Mapper.getLeader("yssarilagent");

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);

            var base = model.getRepresentationEmbed(false, true, false, false, false, SupportedLanguage.RU);
            var genome = model.getRepresentationEmbed(false, true, false, false, true, SupportedLanguage.RU);
            assertThat(base.getTitle()).contains("Проверка лидера");
            assertThat(genome.getTitle()).contains("Проверка генома", model.getTFTitleIfAble());
            assertThat(base.getDescription()).contains("Проверка фракции");
            assertThat(base.getFields().getFirst().getValue()).contains("player's agent");
            assertThat(genome.getFields().getFirst().getValue()).contains("player's genomes");

            var hacan = Mapper.getLeader("hacanagent");
            assertThat(hacan.getRepresentationEmbed(false, true, false, false, true, SupportedLanguage.RU)
                            .getTitle())
                    .contains(hacan.getTFNameIfAble());
            assertThat(hacan.localizedShortName(true, SupportedLanguage.RU)).isEqualTo(hacan.getTFShortName());
            assertThat(hacan.localizedShortName(false, SupportedLanguage.RU)).isEqualTo("Краткое имя");
        }
    }

    @Test
    void cardsInfoUsesRecipientLanguageAndKeepsFrankenTextAndLeaderState() {
        Game game = mock(Game.class);
        when(game.isFrankenGame()).thenReturn(true);
        Player player = mock(Player.class);
        ThreadChannel thread = mock(ThreadChannel.class);
        when(player.getGame()).thenReturn(game);
        when(player.getCardsInfoThread()).thenReturn(thread);
        when(player.getAbilities()).thenReturn(Set.of("dark_whispers"));
        Leader leader = new Leader("yssarilagent");
        leader.setLocked(true);
        when(player.getLeaders()).thenReturn(List.of(leader));

        var sentAbilities = ArgumentCaptor.<List<MessageEmbed>>captor();
        var sentLeaders = ArgumentCaptor.<List<MessageEmbed>>captor();
        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, CALLS_REAL_METHODS);
                var messages = mockStatic(MessageHelper.class)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);
            lang.when(() -> Lang.of(player)).thenReturn(SupportedLanguage.RU);

            AbilityInfoService.sendAbilityInfo(player);
            LeaderInfoService.sendLeadersInfo(game, player);

            messages.verify(() -> MessageHelper.sendMessageEmbedsToCardsInfoThread(
                    eq(player), eq("__Abilities:__"), sentAbilities.capture()));
            MessageEmbed ability = sentAbilities.getValue().getFirst();
            String alternate = FrankenAlternateTextService.getAlternateText(DraftCategory.ABILITY, "dark_whispers");
            assertThat(alternate).isNotBlank();
            assertThat(ability.getTitle()).contains("Проверка способности");
            assertThat(ability.getDescription()).isEqualTo(alternate);

            messages.verify(() -> MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                    eq(thread), eq("**Leaders Information:**"), sentLeaders.capture(), anyList()));
            MessageEmbed leaderEmbed = sentLeaders.getValue().getFirst();
            assertThat(leaderEmbed.getTitle()).contains("Проверка лидера");
            assertThat(leaderEmbed.getAuthor().getName()).contains("Locked");
        }
    }

    private void writeOverlay(String type, String content) throws IOException {
        Path dir = Files.createDirectories(overlays.resolve("ru").resolve(type));
        Files.writeString(dir.resolve("test.json"), content);
    }
}
