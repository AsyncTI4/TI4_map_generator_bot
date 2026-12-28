package ti4.service.fow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;
import ti4.model.ColorModel;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class AnonymousCommsThreadNameTest extends BaseTi4Test {

    // Sidebars cut long names, so the partner's color leads; "-private" stays last for the fog checks
    // (the tile renderer, /game info, spin) that look at the thread's own name.
    @Test
    void partnerThreadLeadsWithHueAndColor() {
        assertEquals("🔴 Red-comms-private", AnonymousCommsService.partnerThreadName("red", SupportedLanguage.EN));
        assertEquals(
                "🔴🖤 Splitred-comms-private",
                AnonymousCommsService.partnerThreadName("splitred", SupportedLanguage.EN));
        assertEquals("📨 Inbox-comms-private", AnonymousCommsService.inboxThreadName(SupportedLanguage.EN));
    }

    // Threads created before the rename keep the old name until the bot next touches them.
    @Test
    void parsesOldAndNewNames() {
        assertEquals("red", AnonymousCommsService.threadTarget("fow123-comms-red-private"));
        assertEquals("inbox", AnonymousCommsService.threadTarget("fow123-comms-inbox-private"));
        assertEquals("red", AnonymousCommsService.threadTarget("🔴 Red-comms-private"));
        assertEquals("splitred", AnonymousCommsService.threadTarget("🔴 Splitred-comms-private"));
        assertEquals("inbox", AnonymousCommsService.threadTarget("📨 Inbox-comms-private"));
        assertEquals("pink", AnonymousCommsService.threadTarget("🩷 Pink-comms-private"));
    }

    @Test
    void namesItBuildsParseBack() {
        for (ColorModel color : Mapper.getColors()) {
            String name = AnonymousCommsService.partnerThreadName(color.getName(), SupportedLanguage.EN);
            assertEquals(color.getName(), AnonymousCommsService.threadTarget(name), name);
        }
        assertEquals(
                "inbox",
                AnonymousCommsService.threadTarget(AnonymousCommsService.inboxThreadName(SupportedLanguage.EN)));
    }

    @Test
    void ignoresOtherPrivateThreads() {
        assertNull(AnonymousCommsService.threadTarget("fow123-red-private"));
        assertNull(AnonymousCommsService.threadTarget("fow123-round-2-system-305-turn-3-red-vs-blue-private"));
        assertNull(AnonymousCommsService.threadTarget("🔴 Red-comms"));
        assertFalse(AnonymousCommsService.isCommsThreadName("Cards Info-fow123-red-private"));
    }

    @Test
    void russianNamesParseBack() {
        String partner = AnonymousCommsService.partnerThreadName("red", SupportedLanguage.RU);
        String inbox = AnonymousCommsService.inboxThreadName(SupportedLanguage.RU);
        assertEquals("🔴 Red-связь-private", partner);
        assertEquals("red", AnonymousCommsService.threadTarget(partner));
        assertEquals("📨 Входящие-связь-private", inbox);
        assertEquals("inbox", AnonymousCommsService.threadTarget(inbox));
    }
}
