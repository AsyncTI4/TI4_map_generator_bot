package ti4.i18n;

import java.util.Objects;
import ti4.game.Player;
import ti4.service.emoji.TI4Emoji;

public final class Arg {

    public sealed interface Value permits PlayerName, Model, Count, Decimal, Emoji, Raw {}

    public record PlayerName(Player player, boolean ping) implements Value {
        public PlayerName {
            Objects.requireNonNull(player, "player");
        }
    }

    public record Model(ModelType type, String id) implements Value {
        public Model {
            Objects.requireNonNull(type, "type");
        }
    }

    public record Count(long value) implements Value {}

    public record Decimal(double value) implements Value {}

    public record Emoji(String text) implements Value {}

    public record Raw(String text) implements Value {
        public Raw {
            Objects.requireNonNull(text, "text");
        }
    }

    private Arg() {}

    public static Value player(Player player) {
        return new PlayerName(player, false);
    }

    public static Value playerPing(Player player) {
        return new PlayerName(player, true);
    }

    public static Value model(ModelType type, String id) {
        return new Model(type, id);
    }

    public static Value count(long n) {
        return new Count(n);
    }

    public static Value number(double d) {
        return new Decimal(d);
    }

    public static Value emoji(TI4Emoji emoji) {
        return new Emoji(String.valueOf(emoji));
    }

    public static Value raw(String preEscaped) {
        return new Raw(preEscaped);
    }
}
