package ti4.i18n;

public final class Plural {

    public static final String ORDINAL_KEY = "common.ordinal";

    private Plural() {}

    public static String count(SupportedLanguage lang, long n, String nounKey) {
        return Texts.getBean().build(Msg.of(nounKey).with("count", Arg.count(n)), lang);
    }

    public static String ordinal(SupportedLanguage lang, long n) {
        return Texts.getBean().build(Msg.of(ORDINAL_KEY).with("n", Arg.count(n)).with("num", String.valueOf(n)), lang);
    }
}
