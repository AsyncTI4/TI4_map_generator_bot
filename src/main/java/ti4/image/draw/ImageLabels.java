package ti4.image.draw;

import ti4.game.Player;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;

public final class ImageLabels {

    private ImageLabels() {}

    public static String passed(SupportedLanguage language) {
        return Msg.of("image.status.passed").build(language);
    }

    public static String active(SupportedLanguage language) {
        return Msg.of("image.status.active").build(language);
    }

    public static String afk(SupportedLanguage language) {
        return Msg.of("image.status.afk").build(language);
    }

    public static String afkAside(SupportedLanguage language) {
        return Msg.of("image.status.afkAside").build(language);
    }

    public static String eliminated(SupportedLanguage language) {
        return Msg.of("image.status.eliminated").build(language);
    }

    public static String dummy(SupportedLanguage language) {
        return Msg.of("image.status.dummy").build(language);
    }

    public static String npc(SupportedLanguage language) {
        return Msg.of("image.status.npc").build(language);
    }

    public static String out(SupportedLanguage language) {
        return Msg.of("image.status.out").build(language);
    }

    public static String victoryPoints(SupportedLanguage language) {
        return Msg.of("image.stats.vp").build(language);
    }

    public static String factionShortName(Player player, String english, SupportedLanguage language) {
        if (player.getFaction() == null) return english;
        return Mapper.getLocalizedText().shortName(ModelType.FACTION, player.getFaction(), english, language);
    }

    public static String factionName(Player player, String english, SupportedLanguage language) {
        if (player.getFaction() == null) return english;
        return Mapper.getLocalizedText().field(ModelType.FACTION, player.getFaction(), "name", english, language);
    }

    public static String faceDownPlot(SupportedLanguage language, int number) {
        return Msg.of("image.plot.faceDown").with("n", String.valueOf(number)).build(language);
    }
}
