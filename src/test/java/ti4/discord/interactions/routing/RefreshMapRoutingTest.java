package ti4.discord.interactions.routing;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.listeners.context.ButtonContext;
import ti4.service.map.PlayerAreaPreview;

// The tester-only V2 preview must not take over Refresh Map or any other existing button for everyone else.
class RefreshMapRoutingTest {

    private static final List<String> KEYS = new ArrayList<>();
    private static final HandlerRegistry<ButtonContext> REGISTRY = new HandlerRegistry<>();

    @BeforeAll
    static void registerTheBotsButtonHandlers() {
        for (Class<?> klass : AnnotationHandler.getAllClasses()) {
            for (Method method : klass.getDeclaredMethods()) {
                if (!Modifier.isStatic(method.getModifiers())) continue;
                for (ButtonHandler handler : method.getAnnotationsByType(ButtonHandler.class)) {
                    KEYS.add(handler.value());
                    REGISTRY.register(handler.value(), context -> {}, handler.save());
                }
            }
        }
    }

    @Test
    void refreshMapAndTheOtherMapButtonsKeepTheirHandlers() {
        assertThat(REGISTRY.findMatchedKey("showGameAgain")).isEqualTo("showGameAgain");
        assertThat(REGISTRY.findMatchedKey("showGameAgain_A")).isEqualTo("showGameAgain");
        assertThat(REGISTRY.findMatchedKey("showGameEphemeral")).isEqualTo("showGameEphemeral");
        assertThat(REGISTRY.findMatchedKey("showMap")).isEqualTo("showMap");
        assertThat(REGISTRY.findMatchedKey("showPlayerAreas")).isEqualTo("showPlayerAreas");
        assertThat(REGISTRY.findMatchedKey("showFullMap")).isEqualTo("showFullMap");
    }

    @Test
    void onlyThePreviewButtonsUseThePreviewPrefix() {
        String prefix = PlayerAreaPreview.BUTTON_PREFIX;
        assertThat(KEYS.stream().filter(key -> key.startsWith(prefix)))
                .containsExactlyInAnyOrder(prefix + "Classic", prefix + "V2");
        assertThat(KEYS.stream().filter(prefix::startsWith)).isEmpty();
        assertThat(REGISTRY.findMatchedKey(prefix + "Classic_A")).isEqualTo(prefix + "Classic");
        assertThat(REGISTRY.findMatchedKey(prefix + "V2")).isEqualTo(prefix + "V2");
    }

    @Test
    void theRefreshMapHandlersTakeTheReadLock() {
        assertThat(REGISTRY.resolve("showGameAgain").shouldSave()).isFalse();
        assertThat(REGISTRY.resolve(PlayerAreaPreview.BUTTON_PREFIX + "Classic").shouldSave())
                .isFalse();
        assertThat(REGISTRY.resolve(PlayerAreaPreview.BUTTON_PREFIX + "V2").shouldSave())
                .isFalse();
    }
}
