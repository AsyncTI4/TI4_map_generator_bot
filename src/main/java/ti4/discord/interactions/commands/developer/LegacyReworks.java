package ti4.discord.interactions.commands.developer;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

final class LegacyReworks {

    static final LegacyRework ONYXXA = LegacyRework.of("onyxxa", "Onyxxa", LocalDate.of(2026, 12, 5))
            .breakthrough("onyxxabt", "onyxxabt_legacy")
            .leader("onyxxacommander", "onyxxacommander_legacy")
            .leader("onyxxahero", "onyxxahero_legacy")
            .tech("baconcy", "baconcy_legacy")
            .unit("onyxxa_flagship", "onyxxa_flagship_legacy");

    static final LegacyRework ZEPHYRION = LegacyRework.of("zephyrion", "Zephyrion", LocalDate.of(2026, 12, 16))
            .breakthrough("zephyrionbt", "zephyrionbt_legacy")
            .leader("zephyrionagent", "zephyrionagentlegacy");

    static final List<LegacyRework> ALL = List.of(ONYXXA, ZEPHYRION);

    private LegacyReworks() {}

    static Optional<LegacyRework> find(String id) {
        return ALL.stream().filter(rework -> rework.id().equals(id)).findFirst();
    }
}
