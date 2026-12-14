package ti4.image.draw;

import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;

public final class ImageLabels {

    private ImageLabels() {}

    public static String passed(SupportedLanguage language) {
        return text(language, Msg.of("image.status.passed"));
    }

    public static String active(SupportedLanguage language) {
        return text(language, Msg.of("image.status.active"));
    }

    public static String afk(SupportedLanguage language) {
        return text(language, Msg.of("image.status.afk"));
    }

    public static String afkAside(SupportedLanguage language) {
        return text(language, Msg.of("image.status.afkAside"));
    }

    public static String eliminated(SupportedLanguage language) {
        return text(language, Msg.of("image.status.eliminated"));
    }

    public static String dummy(SupportedLanguage language) {
        return text(language, Msg.of("image.status.dummy"));
    }

    public static String npc(SupportedLanguage language) {
        return text(language, Msg.of("image.status.npc"));
    }

    public static String out(SupportedLanguage language) {
        return text(language, Msg.of("image.status.out"));
    }

    public static String victoryPoints(SupportedLanguage language) {
        return text(language, Msg.of("image.stats.vp"));
    }

    public static String faceDownPlot(SupportedLanguage language, int number) {
        return text(language, Msg.of("image.plot.faceDown").with("n", String.valueOf(number)));
    }

    public static String text(SupportedLanguage language, Msg label) {
        return Texts.getBean().render(label, language, null);
    }
}
