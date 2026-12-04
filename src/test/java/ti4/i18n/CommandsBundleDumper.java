package ti4.i18n;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/**
 * Regenerates src/main/resources/i18n/commands.properties from the live command tree. Runs only with
 * {@code -Dcommands.bundle.write=true}; see CommandsBundleCatalogue.REGENERATE_COMMAND.
 */
class CommandsBundleDumper {

    @Test
    void writeCommandsBundle() throws IOException {
        assumeTrue(Boolean.getBoolean("commands.bundle.write"), "set -Dcommands.bundle.write=true to regenerate");
        Files.createDirectories(CommandsBundleCatalogue.BUNDLE.getParent());
        Files.writeString(CommandsBundleCatalogue.BUNDLE, CommandsBundleCatalogue.render(), StandardCharsets.UTF_8);
    }
}
