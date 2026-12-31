package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.DataTranslations;
import ti4.i18n.Lang;
import ti4.i18n.LocalizedText;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.WebsiteOverlays;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class LocalizedCardStripTest extends BaseTi4Test {
    @Test
    void planetAndTechnologyStripsUseTranslatedShortNames(@TempDir Path overlays) throws IOException {
        Path planets = Files.createDirectories(overlays.resolve("ru/planets"));
        Path techs = Files.createDirectories(overlays.resolve("ru/technologies"));
        Files.writeString(planets.resolve("test.json"), """
                {"mr": {"shortName": "Сверхдальнеепространство"}}
                """);
        Files.writeString(techs.resolve("test.json"), """
                {"aida": {"shortName": "Испытание усиленного интеллекта"}}
                """);
        var translations = new LocalizedText(DataTranslations.load(overlays));
        Game russian = new Game();
        Game english = new Game();
        BufferedImage defaults = drawNames(english);

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(translations);
            lang.when(() -> Lang.of(russian)).thenReturn(SupportedLanguage.RU);

            BufferedImage localized = drawNames(russian);
            assertThat(pixels(localized, 5, 26)).isNotEqualTo(pixels(defaults, 5, 26));
            assertThat(pixels(localized, 55, 46)).isNotEqualTo(pixels(defaults, 55, 46));
            assertThat(pixels(localized, 0, 110)).isEqualTo(pixels(drawNames(russian), 0, 110));
            assertThat(pixels(drawNames(english), 0, 110)).isEqualTo(pixels(defaults, 0, 110));

            mapper.when(Mapper::getLocalizedText).thenReturn(new LocalizedText(DataTranslations.empty()));
            assertThat(pixels(drawNames(russian), 0, 110)).isEqualTo(pixels(defaults, 0, 110));
        }
    }

    @Test
    void relicAndNoteStripsKeepBothLocalizedAttachmentColumnsVisible(@TempDir Path overlays) throws IOException {
        Path complete = overlays.resolve("complete");
        Path relics = Files.createDirectories(complete.resolve("ru/relics"));
        Path notes = Files.createDirectories(complete.resolve("ru/promissory_notes"));
        Path planets = Files.createDirectories(complete.resolve("ru/planets"));
        Files.writeString(relics.resolve("test.json"), """
                {"obsidian": {"shortName": "Сверхдальнеепространство"}}
                """);
        Files.writeString(notes.resolve("test.json"), """
                {"<color>_sftt": {"shortName": "Проверочное обещание"}}
                """);
        Files.writeString(planets.resolve("test.json"), """
                {"mr": {"shortName": "Проверочная планета"}}
                """);
        Path withoutPlanet = Files.createDirectories(overlays.resolve("without-planet/ru/promissory_notes"));
        Files.copy(notes.resolve("test.json"), withoutPlanet.resolve("test.json"));
        Files.copy(
                relics.resolve("test.json"),
                Files.createDirectories(overlays.resolve("without-planet/ru/relics"))
                        .resolve("test.json"));
        var fallbackPlanet = new LocalizedText(DataTranslations.load(overlays.resolve("without-planet")));
        var translations = new LocalizedText(DataTranslations.load(complete));
        Game russian = new Game();
        var english = drawRelicAndNotes(new Game());

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            lang.when(() -> Lang.of(russian)).thenReturn(SupportedLanguage.RU);
            mapper.when(Mapper::getLocalizedText).thenReturn(translations);
            var image = drawRelicAndNotes(russian);

            for (int x : new int[] {5, 55, 105, 128}) {
                int width = x >= 105 ? 23 : 46;
                int[] label = pixels(image, x, width);
                assertThat(Arrays.stream(label).anyMatch(pixel -> pixel != 0)).isTrue();
                assertThat(label).isNotEqualTo(pixels(english, x, width));
            }

            mapper.when(Mapper::getLocalizedText).thenReturn(fallbackPlanet);
            var imageWithEnglishPlanet = drawRelicAndNotes(russian);
            assertThat(pixels(imageWithEnglishPlanet, 105, 23)).isEqualTo(pixels(image, 105, 23));
            assertThat(pixels(imageWithEnglishPlanet, 128, 23)).isNotEqualTo(pixels(image, 128, 23));

            mapper.when(Mapper::getLocalizedText).thenReturn(new LocalizedText(DataTranslations.empty()));
            assertThat(pixels(drawRelicAndNotes(russian), 0, 155)).isEqualTo(pixels(english, 0, 155));
        }
    }

    // These cards have the English name baked into their picture, so a translated name has to replace the picture.
    @Test
    void fakeRelicsWithEnglishArtShowTheirTranslatedName(@TempDir Path overlays) throws IOException {
        List<String> relics =
                List.of("starchartcultural", "starcharthazardous", "starchartindustrial", "enigmaticdevice");
        Files.writeString(Files.createDirectories(overlays.resolve("ru/relics")).resolve("test.json"), """
                {"starchartcultural": {"shortName": "Звёздная Карта"},
                 "starcharthazardous": {"shortName": "Звёздная Карта"},
                 "starchartindustrial": {"shortName": "Звёздная Карта"},
                 "enigmaticdevice": {"shortName": "Таинственное Устройство"}}
                """);
        var translations = new LocalizedText(DataTranslations.load(overlays));
        Game russian = new Game();
        BufferedImage english = drawRelics(new Game(), relics);

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            lang.when(() -> Lang.of(russian)).thenReturn(SupportedLanguage.RU);
            mapper.when(Mapper::getLocalizedText).thenReturn(translations);
            BufferedImage localized = drawRelics(russian, relics);
            for (int card = 0; card < relics.size(); card++) {
                assertThat(pixels(localized, 15 + card * 48, 46))
                        .as(relics.get(card))
                        .isNotEqualTo(pixels(english, 15 + card * 48, 46));
            }
            assertThat(pixels(localized, 15, 46)).isNotEqualTo(pixels(localized, 63, 46));

            mapper.when(Mapper::getLocalizedText).thenReturn(new LocalizedText(DataTranslations.empty()));
            assertThat(pixels(drawRelics(russian, relics), 0, 220)).isEqualTo(pixels(english, 0, 220));
        }
    }

    private static BufferedImage drawRelics(Game game, List<String> relics) {
        var image = new BufferedImage(220, 166, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            Player player = game.addPlayer("1", "Tester");
            player.setRelics(new ArrayList<>(relics));
            RelicCards.draw(PlayerAreaContext.publicView(graphics, game, new WebsiteOverlays()), player, 5, 8);
            return image;
        } finally {
            graphics.dispose();
        }
    }

    // Uses the shipped Russian names, since what matters is that no English picture is left where a name exists.
    @Test
    void factionCardsWithEnglishArtShowTheirTranslatedName() throws Exception {
        List<String> abilities = List.of(
                "grace",
                "policy_the_people_connect",
                "policy_the_people_control",
                "policy_the_environment_preserve",
                "policy_the_environment_plunder",
                "policy_the_economy_empower",
                "policy_the_economy_exploit");
        Game russian = new Game();
        Game english = new Game();
        for (Game game : List.of(russian, english)) {
            Player player = game.addPlayer("1", "Tester");
            player.setFaction(game, "mahact");
            player.setColor("yellow");
            Player other = game.addPlayer("2", "Other");
            other.setFaction(game, "sol");
            other.setColor("blue");
        }
        BufferedImage englishAbilities = drawAbilities(english, abilities);
        BufferedImage englishBlueprints = drawBlueprints(english);
        BufferedImage englishImperia = drawImperia(english);

        try (var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            lang.when(() -> Lang.of(russian)).thenReturn(SupportedLanguage.RU);
            BufferedImage russianAbilities = drawAbilities(russian, abilities);
            BufferedImage russianBlueprints = drawBlueprints(russian);
            BufferedImage russianImperia = drawImperia(russian);
            for (int card = 0; card < abilities.size(); card++) {
                assertThat(pixels(russianAbilities, 5 + card * 48, 40))
                        .isNotEqualTo(pixels(englishAbilities, 5 + card * 48, 40));
            }
            for (int card = 0; card < 4; card++) {
                assertThat(pixels(russianBlueprints, 5 + card * 48, 40))
                        .isNotEqualTo(pixels(englishBlueprints, 5 + card * 48, 40));
            }
            assertThat(russianImperia.getRGB(0, 40, 400, 70, null, 0, 400))
                    .isNotEqualTo(englishImperia.getRGB(0, 40, 400, 70, null, 0, 400));
        }
    }

    private interface Drawing {
        void draw(PlayerAreaContext context, Player player);
    }

    private static BufferedImage drawCards(Game game, Drawing drawing) {
        var image = new BufferedImage(400, 166, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            drawing.draw(PlayerAreaContext.publicView(graphics, game, new WebsiteOverlays()), game.getPlayer("1"));
            return image;
        } finally {
            graphics.dispose();
        }
    }

    private static BufferedImage drawAbilities(Game game, List<String> abilities) {
        game.getPlayer("1").setAbilities(new HashSet<>(abilities));
        return drawCards(game, (context, player) -> AbilityCards.draw(context, player, 5, 8));
    }

    private static BufferedImage drawBlueprints(Game game) {
        Player player = game.getPlayer("1");
        player.setAbilities(new HashSet<>(List.of("ancient_blueprints")));
        player.setHasFoundCulFrag(true);
        player.setHasFoundHazFrag(true);
        player.setHasFoundIndFrag(true);
        player.setHasFoundUnkFrag(true);
        return drawCards(game, (context, owner) -> HomebrewStripCards.drawBentorBlueprints(context, owner, 5, 8));
    }

    private static BufferedImage drawImperia(Game game) {
        Player player = game.getPlayer("1");
        player.setAbilities(new HashSet<>(List.of("imperia")));
        player.setMahactCC(new ArrayList<>(List.of("blue")));
        return drawCards(game, (context, owner) -> LeaderCards.draw(context, owner, 5, 8));
    }

    @Test
    void leaderAndAbilityStripsUseTheNameForTheActiveMode(@TempDir Path overlays) throws IOException {
        Path leaders = Files.createDirectories(overlays.resolve("ru/leaders"));
        Path abilities = Files.createDirectories(overlays.resolve("ru/abilities"));
        Files.writeString(leaders.resolve("test.json"), """
                {"yssarilagent": {"shortName": "Проверка лидера", "tfShortName": "Проверка генома"}}
                """);
        Files.writeString(abilities.resolve("test.json"), """
                {"scheming": {"shortName": "Сверхдальнеепространство"}}
                """);
        var translations = new LocalizedText(DataTranslations.load(overlays));
        Game russian = new Game();
        Game english = new Game();
        Game russianTwilightsFall = new Game();
        russianTwilightsFall.setTwilightsFallMode(true);

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(translations);
            lang.when(() -> Lang.of(russian)).thenReturn(SupportedLanguage.RU);
            lang.when(() -> Lang.of(russianTwilightsFall)).thenReturn(SupportedLanguage.RU);

            var localized = drawLeaderAndAbility(russian);
            var defaults = drawLeaderAndAbility(english);
            var translatedGenome = drawLeaderAndAbility(russianTwilightsFall);
            assertThat(pixels(localized, 5, 46)).isNotEqualTo(pixels(defaults, 5, 46));
            assertThat(pixels(localized, 55, 46)).isNotEqualTo(pixels(defaults, 55, 46));
            assertThat(pixels(translatedGenome, 5, 46)).isNotEqualTo(pixels(localized, 5, 46));
            assertThat(pixels(translatedGenome, 55, 46)).isEqualTo(pixels(localized, 55, 46));

            mapper.when(Mapper::getLocalizedText).thenReturn(new LocalizedText(DataTranslations.empty()));
            assertThat(pixels(drawLeaderAndAbility(russian), 0, 105)).isEqualTo(pixels(defaults, 0, 105));
        }
    }

    private static BufferedImage drawLeaderAndAbility(Game game) {
        var image = new BufferedImage(105, 166, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            var context = PlayerAreaContext.publicView(graphics, game, new WebsiteOverlays());
            LeaderCards.drawName(context, Mapper.getLeader("yssarilagent"), 5, 12);
            AbilityCards.drawName(context, Mapper.getAbility("scheming"), 55, 12);
            return image;
        } finally {
            graphics.dispose();
        }
    }

    private static BufferedImage drawRelicAndNotes(Game game) {
        var image = new BufferedImage(155, 166, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            var context = PlayerAreaContext.publicView(graphics, game, new WebsiteOverlays());
            var note = Mapper.getPromissoryNote("red_sftt");
            RelicCards.drawRelicName(context, Mapper.getRelic("obsidian"), "obsidian", 5, 12);
            OwnedPromissoryNotes.drawName(context, note, 55, 12);
            PromissoryNotesInPlay.drawName(context, note, 105, 12, Mapper.getPlanet("mr"));
            return image;
        } finally {
            graphics.dispose();
        }
    }

    private static BufferedImage drawNames(Game game) {
        var image = new BufferedImage(110, 166, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            var context = PlayerAreaContext.publicView(graphics, game, new WebsiteOverlays());
            PlanetCard.drawName(context, Mapper.getPlanet("mr"), 5, 12);
            TechCards.drawName(context, Mapper.getTech("aida"), 55, 12);
            return image;
        } finally {
            graphics.dispose();
        }
    }

    private static int[] pixels(BufferedImage image, int x, int width) {
        return image.getRGB(x, 0, width, image.getHeight(), null, 0, width);
    }
}
