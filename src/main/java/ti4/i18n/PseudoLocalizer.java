package ti4.i18n;

import com.ibm.icu.text.MessagePattern;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PseudoLocalizer {

    static final String PADDING = fromCodePoints(
            0x0436, 0x0449, 0x0444, 0x044B, 0x0434, 0x0439, 0x0451, 0x044E, 0x00E5, 0x00F8, 0x0161, 0x017E);
    static final double EXPANSION = 0.4;

    private static final String PLAIN = "aeioucnAEIOUCN";
    private static final String ACCENTED = "áéíóúçñÁÉÍÓÚÇÑ";
    private static final List<String> MARKDOWN_PREFIXES = List.of("-# ", "### ", "## ", "# ", ">>> ", "> ");
    private static final Pattern PROTECTED =
            Pattern.compile("```[\\s\\S]*?```|`[^`\\n]*`|<[^<>\\s]*>|https?://[^\\s<>()\\[\\]{}]+|:[A-Za-z0-9_~+-]+:");

    private PseudoLocalizer() {}

    private static String fromCodePoints(int... codePoints) {
        return new String(codePoints, 0, codePoints.length);
    }

    public static String transformPattern(String icuPattern) {
        MessagePattern parsed;
        try {
            parsed = new MessagePattern(icuPattern);
        } catch (IllegalArgumentException e) {
            return icuPattern;
        }
        boolean[] literal = literalPositions(parsed, icuPattern.length());
        unmarkProtected(icuPattern, literal);
        StringBuilder out = new StringBuilder(icuPattern.length());
        for (int i = 0; i < icuPattern.length(); i++) {
            char c = icuPattern.charAt(i);
            out.append(literal[i] ? accent(c) : c);
        }
        return out.toString();
    }

    public static String decorate(String rendered) {
        String prefix = markdownPrefix(rendered);
        String body = rendered.substring(prefix.length());
        String padding = padding(letterCount(body));
        return prefix + "[" + body + (padding.isEmpty() ? "" : " " + padding) + "]";
    }

    private static boolean[] literalPositions(MessagePattern parsed, int length) {
        boolean[] literal = new boolean[length];
        Deque<Boolean> containers = new ArrayDeque<>();
        int gapStart = 0;
        for (int i = 0; i < parsed.countParts(); i++) {
            MessagePattern.Part part = parsed.getPart(i);
            if (Boolean.TRUE.equals(containers.peek())) {
                for (int position = gapStart; position < part.getIndex(); position++) {
                    literal[position] = true;
                }
            }
            switch (part.getType()) {
                case MSG_START -> containers.push(Boolean.TRUE);
                case ARG_START -> containers.push(Boolean.FALSE);
                case MSG_LIMIT, ARG_LIMIT -> containers.pop();
                default -> {}
            }
            gapStart = part.getLimit();
        }
        return literal;
    }

    private static void unmarkProtected(String pattern, boolean[] literal) {
        Matcher matcher = PROTECTED.matcher(pattern);
        while (matcher.find()) {
            for (int position = matcher.start(); position < matcher.end(); position++) {
                literal[position] = false;
            }
        }
    }

    private static char accent(char c) {
        int index = PLAIN.indexOf(c);
        return index < 0 ? c : ACCENTED.charAt(index);
    }

    private static String markdownPrefix(String rendered) {
        return MARKDOWN_PREFIXES.stream()
                .filter(rendered::startsWith)
                .findFirst()
                .orElse("");
    }

    private static int letterCount(String text) {
        return (int) text.codePoints().filter(Character::isLetter).count();
    }

    private static String padding(int letters) {
        int length = (int) Math.ceil(letters * EXPANSION);
        StringBuilder padding = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            padding.append(PADDING.charAt(i % PADDING.length()));
        }
        return padding.toString();
    }
}
