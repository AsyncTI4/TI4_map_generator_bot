package ti4.i18n;

public final class Plural {

    public static final String ORDINAL_KEY = "common.ordinal";

    private Plural() {}

    public static String count(SupportedLanguage lang, long n, String nounKey) {
        return Msg.of(nounKey).with("count", Arg.count(n)).build(lang);
    }

    public static String ordinal(SupportedLanguage lang, long n) {
        return Msg.of(ORDINAL_KEY)
                .with("n", Arg.count(n))
                .with("num", String.valueOf(n))
                .build(lang);
    }
}
