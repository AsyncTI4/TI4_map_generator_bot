package ti4.i18n;

import java.util.List;
import java.util.Objects;
import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.service.emoji.TI4Emoji;

public final class Arg {

    public static final String FOG_SOMEONE = "fow.someone";
    public static final String FOG_SOMEONE_CAPITAL = "fow.someoneCapital";
    public static final String FOG_A_PLAYER = "fow.aPlayer";
    public static final String FOG_A_PLAYER_CAPITAL = "fow.aPlayerCapital";
    public static final String FOG_ANOTHER_PLAYER = "fow.anotherPlayer";

    public enum PlayerForm {
        ACTOR_OR_ANON,
        REPRESENTATION,
        REPRESENTATION_NO_PING,
        UNFOGGED,
        UNFOGGED_NO_PING,
        FACTION_EMOJI,
        FACTION_EMOJI_OR_COLOR
    }

    public sealed interface Value permits PlayerName, Model, Count, Decimal, Emoji, Raw, SlashCommand, Msg {}

    public record PlayerName(
            Player player,
            boolean ping,
            PlayerForm form,
            @Nullable String fogKey) implements Value {
        public PlayerName {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(form, "form");
        }

        public PlayerName(Player player, boolean ping) {
            this(player, ping, PlayerForm.ACTOR_OR_ANON, null);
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

    public record SlashCommand(String text, List<CommandOption> options) implements Value {
        public SlashCommand {
            Objects.requireNonNull(text, "text");
            options = List.copyOf(options);
        }
    }

    public record CommandOption(String name, String value) {}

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

    public static Value player(Player player, PlayerForm form) {
        return new PlayerName(player, false, form, null);
    }

    public static Value playerOrFog(Player player, String fogKey) {
        Objects.requireNonNull(fogKey, "fogKey");
        return new PlayerName(player, false, PlayerForm.ACTOR_OR_ANON, fogKey);
    }

    public static Value model(ModelType type, String id) {
        return new Model(type, id);
    }

    public static Value color(@Nullable String color) {
        return new Model(ModelType.COLOR, color);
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

    public static Value command(String text) {
        return new SlashCommand(text, List.of());
    }

    public static Value command(String text, List<CommandOption> options) {
        return new SlashCommand(text, options);
    }

    public static Value raw(String preEscaped) {
        return new Raw(preEscaped);
    }

    public static Value yesNo(boolean yes) {
        return new Raw(yes ? "yes" : "no");
    }

    public static Value spaceOrPlanet(boolean space) {
        return new Raw(space ? "space" : "planet");
    }
}
