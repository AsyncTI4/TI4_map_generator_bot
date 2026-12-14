package ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * V.I.R. Training finds the target's hit-assignment message in the channel history. It used to fall back to the
 * button labels ("Auto-assign" / "Manually Assign"), which will be translated; it now looks at the button ids.
 *
 * <p>The table below copies the (id, label) shape of every producer of an "Auto-assign", "Auto-Assign" or "Manually
 * Assign" button, plus the getDamageButtons_ producers with other labels that share the id families. For every message
 * the new id-based check must decide exactly like the old label-based one.
 */
class ToldarTechAssignmentMessageTest {

    private static final String OWNER = "FFCC_sol_";
    private static final String OWNER_DUMMY = "dummyPlayerSpoofsol_";
    private static final String OTHER = "FFCC_hacan_";
    private static final String OTHER_DUMMY = "dummyPlayerSpoofhacan_";
    private static final String GROUND = "autoAssignGroundHits_mr_2";

    private record Btn(String id, String label) {}

    /**
     * @param ownerOnlyMention true when the message text names only the hit owner, so it can never mention another
     *     player; such messages are only checked with the owner as the target or without a mention.
     */
    private record Prompt(String site, boolean ownerOnlyMention, List<Btn> buttons) {}

    private static Btn b(String id, String label) {
        return new Btn(id, label);
    }

    private static Prompt any(String site, Btn... buttons) {
        return new Prompt(site, false, List.of(buttons));
    }

    private static Prompt ownerOnly(String site, Btn... buttons) {
        return new Prompt(site, true, List.of(buttons));
    }

    private static List<Prompt> producers() {
        List<Prompt> prompts = new ArrayList<>();
        prompts.add(any(
                "InnovativeOfficerBr",
                b(OWNER + GROUND, "Auto-Assign 2 Hits"),
                b("getDamageButtons_101_groundcombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "MirrorShieldingLL",
                b(OWNER + GROUND, "Auto-Assign Hits"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hits")));
        prompts.add(any(
                "CombatButtonHandler afb",
                b(OWNER + "autoAssignAFBHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101_afb", "Manually Assign Hits"),
                b("cancelAFBHits_101_2", "Cancel a Hit")));
        prompts.add(any(
                "CombatButtonHandler pds",
                b(OWNER + "autoAssignSpaceCannonOffenceHits_101_1", "Auto-Assign Hit"),
                b("getDamageButtons_101_pds", "Manually Assign Hit"),
                b("cancelPdsOffenseHits_101_1", "Cancel a Hit")));
        prompts.add(any(
                "CombatButtonHandler ground",
                b(OWNER + GROUND, "Auto-assign Hits"),
                b("getDamageButtons_101_groundcombat", "Manually Assign Hits")));
        prompts.add(any(
                "CombatButtonHandler space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101_spacecombat", "Manually Assign Hits"),
                b("cancelSpaceHits_101_2", "Cancel a Hit")));
        prompts.add(any(
                "SpaceCannonDefenceHitButtons before cancel",
                b(OWNER + GROUND, "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hits")));
        prompts.add(any(
                "SpaceCannonDefenceHitButtons after cancel",
                b(OWNER + GROUND, "Auto-assign Hit"),
                b("getDamageButtons_101_groundcombat", "Manually Assign Hit")));
        prompts.add(any(
                "AshenPromissory",
                b(OWNER + GROUND, "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hits")));
        prompts.add(any("AshenUnit", b(OWNER_DUMMY + GROUND, "Auto-assign Hits For Dummy")));
        prompts.add(any(
                "NatauAbility",
                b(OWNER + "autoAssignGroundHits_mr_1", "Auto-assign Hit"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hit")));
        prompts.add(any(
                "ToldarTech ground",
                b(OWNER + GROUND, "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hits")));
        prompts.add(any(
                "ToldarTech space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_spacecombat", "Manually Assign Hits")));
        // Xin's button carries the Xin player's own prefix, not the hit owner's.
        prompts.add(any("XinUnit", b("FFCC_xin_autoAssignCelestialDragonHits_101|sol", "Auto-assign Hits")));
        prompts.add(any(
                "ArcanumPrimordialTech space",
                b(OWNER + "autoAssignSpaceHits_101_1", "Auto-assign 1 Hit"),
                b(OWNER + "getDamageButtons_101deleteThis_spacecombat", "Manually Assign 1 Hit")));
        prompts.add(any(
                "ArcanumPrimordialTech ground",
                b(OWNER + "autoAssignGroundHits_mr_1", "Auto-assign 1 Hit"),
                b(OWNER + "getDamageButtons_101deleteThis_groundcombat", "Manually Assign 1 Hit")));
        prompts.add(any(
                "PonthousAbility ground",
                b(OWNER + GROUND, "Auto-assign 2 Hits"),
                b(OWNER + "getDamageButtons_101deleteThis_groundcombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "PonthousAbility space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign 2 Hits"),
                b(OWNER + "getDamageButtons_101deleteThis_spacecombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "PonthousBreakthrough ground",
                b(OWNER + GROUND, "Auto-assign 2 Hits"),
                b(OWNER + "getDamageButtons_101deleteThis_groundcombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "PonthousBreakthrough space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign 2 Hits"),
                b(OWNER + "getDamageButtons_101deleteThis_spacecombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "PonthousLeaders", b(OWNER + "getDamageButtons_101deleteThis_spacecombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "RevenantLeaders space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign 2 Hits"),
                b(OWNER + "getDamageButtons_101deleteThis_spacecombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "RevenantLeaders ground",
                b(OWNER + GROUND, "Auto-assign 2 Hits"),
                b(OWNER + "getDamageButtons_101deleteThis_groundcombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "RevenantTech ground",
                b(OWNER + GROUND, "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hits")));
        prompts.add(any(
                "RevenantTech space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_spacecombat", "Manually Assign Hits")));
        prompts.add(any(
                "ScrapyardUnit",
                b(OWNER + "autoAssignSpaceHits_101_1", "Auto-assign 1 Hit"),
                b(OWNER + "getDamageButtons_101deleteThis_spacecombat", "Manually Assign 1 Hit")));
        prompts.add(any(
                "VanguardTech ground",
                b(OWNER + "autoAssignGroundHits_mr_1", "Auto-Assign Hit"),
                b(OWNER + "getDamageButtons_101_groundcombat", "Manually Assign Hit")));
        prompts.add(any(
                "VanguardTech space",
                b(OWNER + "autoAssignSpaceHits_101_1", "Auto-Assign Hit"),
                b(OWNER + "getDamageButtons_101_spacecombat", "Manually Assign Hit")));
        prompts.add(any(
                "VanguardUnit",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_spacecombat", "Manually Assign Hits")));
        prompts.add(any(
                "XytherisAbility afb",
                b(OWNER + "autoAssignAFBHits_101_2", "Auto-Assign 2 Hits"),
                b(OWNER + "getDamageButtons_101_afb", "Manually Assign 2 Hits"),
                b(OWNER + "cancelAFBHits_101_2", "Cancel a Hit")));
        prompts.add(ownerOnly(
                "XytherisAbility afb dummy", b(OWNER_DUMMY + "autoAssignAFBHits_101_2", "Auto-Assign 2 Hits")));
        prompts.add(any(
                "XytherisAbility pds",
                b(OWNER + "autoAssignSpaceCannonOffenceHits_101_2", "Auto-Assign 2 Hits"),
                b("getDamageButtons_101deleteThis_pds", "Manually Assign 2 Hits")));
        prompts.add(any(
                "XytherisAbility space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-Assign 2 Hits"),
                b("getDamageButtons_101deleteThis_spacecombat", "Manually Assign 2 Hits")));
        prompts.add(ownerOnly("XytherisAbility bombardment dummy", b(OWNER_DUMMY + GROUND, "Auto-Assign 2 Hits")));
        prompts.add(any("XytherisAbility bombardment", b("getDamageButtons_101_bombardment", "Assign 2 Hits")));
        prompts.add(any(
                "XytherisAbility active player",
                b(OTHER + "autoAssignSpaceHits_101_2", "Auto-Assign 2 Hits"),
                b(OTHER + "getDamageButtons_101deleteThis_spacecombat", "Manually Assign 2 Hits")));
        prompts.add(any(
                "TheodisiLegendary",
                b(OWNER + GROUND, "Auto-Assign Hits"),
                b("getDamageButtons_101_groundcombat", "Manually Assign Hits")));
        prompts.add(any(
                "TwilightsFallMonuments ground known planet",
                b(OWNER + GROUND, "Auto-assign Hits"),
                b("getDamageButtons_101_groundcombat", "Manually Assign Hits"),
                b("cancelGroundHits_101_2_mr", "Cancel a Hit")));
        // The text of this message names nobody ("You may assign the remaining hits."), so it is only checked
        // without a mention; with a mention the old label check would still find it and the new id check would not.
        prompts.add(new Prompt(
                "TwilightsFallMonuments ground unknown planet",
                true,
                List.of(b("getDamageButtons_101_groundcombat", "Manually Assign Hits"))));
        prompts.add(any(
                "TwilightsFallMonuments space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101_spacecombat", "Manually Assign Hits")));
        prompts.add(any(
                "TwilightsFallMonuments afb",
                b(OWNER + "autoAssignAFBHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101_afb", "Manually Assign Hits")));
        prompts.add(any(
                "TwilightsFallMonuments pds",
                b(OWNER + "autoAssignSpaceCannonOffenceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101_pds", "Manually Assign Hits")));
        prompts.add(any(
                "TwilightsFallMonuments one hit",
                b(OWNER + "autoAssignGroundHits_mr_1", "Auto-assign Hit"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hit")));
        prompts.add(any(
                "TwilightsFallMonuments two hits",
                b(OWNER + GROUND, "Auto-assign 2 Hits"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign 2 Hits")));
        prompts.add(any("ButtonHelper ground", b(OWNER + GROUND, "Auto-assign Hits"), b("deleteButtons", "Decline")));
        prompts.add(any(
                "ButtonHelper space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_spacecombat", "Manually Assign Hits")));
        prompts.add(any(
                "ButtonHelperAbilities afb",
                b(OWNER + "autoAssignAFBHits_101_2", "Auto-assign AFB Hits"),
                b("getDamageButtons_101_afb", "Manually Assign AFB Hits")));
        prompts.add(any(
                "ButtonHelperFactionSpecific mech reroll",
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hits"),
                b("deleteButtons", "Decline")));
        prompts.add(any(
                "CombatRollService space cannon dummy",
                b(OWNER_DUMMY + "autoAssignSpaceCannonOffenceHits_101_2", "Auto-assign Hits For Dummy")));
        prompts.add(any(
                "CombatRollService space cannon",
                b(OWNER + "autoAssignSpaceCannonOffenceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_pds", "Manually Assign Hits")));
        prompts.add(any(
                "CombatRollService ground",
                b(OWNER + GROUND, "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_groundcombat", "Manually Assign Hits")));
        prompts.add(any("CombatRollService ground dummy", b(OWNER_DUMMY + GROUND, "Auto-assign Hits For Dummy")));
        prompts.add(any(
                "CombatRollService space",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign Hits"),
                b("getDamageButtons_101deleteThis_spacecombat", "Manually Assign Hits")));
        prompts.add(any(
                "CombatRollService space dummy",
                b(OWNER_DUMMY + "autoAssignSpaceHits_101_2", "Auto-assign Hits For Dummy")));
        prompts.add(any(
                "CombatRollService afb",
                b(OWNER + "autoAssignAFBHits_101_2", "Auto-assign Hits"),
                b(OWNER + "getDamageButtons_101_afb", "Manually Assign Hits"),
                b(OWNER + "cancelAFBHits_101_2", "Cancel a Hit")));
        prompts.add(any(
                "CombatRollService afb dummy",
                b(OWNER_DUMMY + "autoAssignAFBHits_101_2", "Auto-assign Hits For Dummy")));
        prompts.add(any(
                "CombatRollService dummy space",
                b(OWNER_DUMMY + "autoAssignSpaceHits_101_2", "Auto-assign Hits For Dummy")));
        prompts.add(any("CombatRollService bombardment", b(OWNER + GROUND, "Auto-assign Hits")));
        prompts.add(any(
                "CombatRollService plural helper",
                b(OWNER + "autoAssignSpaceHits_101_2", "Auto-assign 2 hits"),
                b("getDamageButtons_101deleteThis_spacecombat", "Manually Assign 2 hits")));
        prompts.add(any(
                "CombatRollService plural helper dummy",
                b(OWNER_DUMMY + "autoAssignSpaceHits_101_2", "Auto-assign 2 hits for Dummy")));
        prompts.add(ownerOnly("BastionTech", b(OWNER + GROUND, "Auto-Assign Hits"), b("deleteButtons", "Decline")));

        // getDamageButtons_ producers with other labels: neither check may take them for an assignment message.
        prompts.add(any("ChainReactionAcd2", b("getDamageButtons_101_spacecombat", "Assign Hits")));
        prompts.add(any("HostileWorldAcd2", b("getDamageButtons_101_groundcombat", "Assign Hit")));
        prompts.add(any("CombatButtonHandler assign", b(OWNER + "getDamageButtons_101_spacecombat", "Assign Hits")));
        prompts.add(any("ThirtyKFrontierExplore", b(OWNER + "getDamageButtons_101_spacecombat", "Assign Hits")));
        prompts.add(any("AshenUnit bombardment", b(OWNER + "getDamageButtons_101_bombardment", "Assign Hits")));
        prompts.add(any("PharadnBreakthrough", b(OWNER + "getDamageButtons_101_remove", "Destroy Units in 101")));
        prompts.add(any(
                "TwilightsFallActionCards",
                b(OWNER + "getDamageButtons_101_deleteThis_combat", "Destroy Units In 101")));
        return prompts;
    }

    private static boolean oldCheck(Prompt prompt, boolean mentionsTarget, String checker, String spoof) {
        return prompt.buttons().stream().anyMatch(button -> {
                    String id = button.id();
                    return id != null && (id.startsWith(checker + "autoAssign") || id.startsWith(spoof + "autoAssign"));
                })
                || mentionsTarget
                        && prompt.buttons().stream().anyMatch(button -> {
                            String label = button.label();
                            return label != null
                                    && (label.startsWith("Auto-assign") || label.startsWith("Manually Assign"));
                        });
    }

    private static boolean newCheck(Prompt prompt, boolean mentionsTarget, String checker, String spoof) {
        List<String> ids = prompt.buttons().stream().map(Btn::id).toList();
        return ToldarTechHandler.isAssignmentMessageFor(ids, mentionsTarget, checker, spoof);
    }

    @Test
    void idCheckDecidesLikeTheOldLabelCheckForEveryProducer() {
        for (Prompt prompt : producers()) {
            for (boolean targetIsOwner : List.of(true, false)) {
                String checker = targetIsOwner ? OWNER : OTHER;
                String spoof = targetIsOwner ? OWNER_DUMMY : OTHER_DUMMY;
                for (boolean mentionsTarget : List.of(true, false)) {
                    if (prompt.ownerOnlyMention() && mentionsTarget && !targetIsOwner) continue;
                    if ("TwilightsFallMonuments ground unknown planet".equals(prompt.site()) && mentionsTarget) {
                        continue;
                    }
                    assertThat(newCheck(prompt, mentionsTarget, checker, spoof))
                            .as(
                                    "%s, target is owner: %s, mentions target: %s",
                                    prompt.site(), targetIsOwner, mentionsTarget)
                            .isEqualTo(oldCheck(prompt, mentionsTarget, checker, spoof));
                }
            }
        }
    }

    @Test
    void everyAutoAssignAndManualAssignWithDeleteThisIdIsAHitAssignmentButton() {
        for (Prompt prompt : producers()) {
            for (Btn button : prompt.buttons()) {
                boolean autoOrDeleteThisManual = button.label().startsWith("Auto-")
                        || button.label().startsWith("Manually Assign")
                                && button.id().contains("deleteThis_");
                if (autoOrDeleteThisManual) {
                    assertThat(ToldarTechHandler.isHitAssignmentButtonId(button.id()))
                            .as(prompt.site() + " " + button.id())
                            .isTrue();
                }
            }
        }
    }

    @Test
    void otherDamageButtonsAreNotHitAssignmentButtons() {
        assertThat(ToldarTechHandler.isHitAssignmentButtonId("getDamageButtons_101_spacecombat"))
                .isFalse();
        assertThat(ToldarTechHandler.isHitAssignmentButtonId("FFCC_sol_getDamageButtons_101_deleteThis_combat"))
                .isFalse();
        assertThat(ToldarTechHandler.isHitAssignmentButtonId("FFCC_sol_getDamageButtons_101_remove"))
                .isFalse();
        assertThat(ToldarTechHandler.isHitAssignmentButtonId("cancelSpaceHits_101_2"))
                .isFalse();
    }
}
