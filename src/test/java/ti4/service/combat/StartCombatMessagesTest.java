package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the combat start texts moved to combat.* keys. Each assertion copies the string-building
 * expression StartCombatService used before the move and compares it with the English rendering.
 */
class StartCombatMessagesTest extends BaseTi4Test {

    private static final String PLANET = "Jord";
    private static final String SYSTEM = "Jord/Sol (001)";

    private Game game;
    private Player player;
    private Player opponent;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("combat");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        opponent = game.addPlayer("hacan-user", "hacan-user");
        opponent.setFaction("hacan");
        opponent.setColor("yellow");
    }

    private String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
    }

    private Msg rep(String key) {
        return Msg.of(key).with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    private void inBothFogModes(Runnable check) {
        game.setFowMode(false);
        check.run();
        game.setFowMode(true);
        check.run();
        game.setFowMode(false);
    }

    @Test
    void startOfCombatPromptsMatch() {
        inBothFogModes(() -> {
            assertThat(en(rep("combat.start.coexistOrFight").with("planet", Arg.raw(PLANET))))
                    .isEqualTo(player.getRepresentation() + " the game is unsure if a combat should occur on " + PLANET
                            + " or if you are coexisting. Please inform it with the buttons.");
            assertThat(en(rep("combat.start.removeStructures").with("planet", Arg.raw("jord"))))
                    .isEqualTo(
                            player.getRepresentation() + ", you may wish to remove structures on " + "jord"
                                    + " if your opponent is not playing _Infiltrate_ or using **Assimilate**. Use buttons to resolve.");
        });
        assertThat(en(Msg.of("combat.start.engage.button"))).isEqualTo("Engage in Combat");
        assertThat(en(Msg.of("combat.start.coexisting.button"))).isEqualTo("They Are Coexisting");
        assertThat(en(Msg.of("combat.start.removeStructures.button"))).isEqualTo("Remove Structures");
        assertThat(en(Msg.of("combat.start.keepStructures.button"))).isEqualTo("Don't Remove Structures");
    }

    @Test
    void threadIntroMatches() {
        String spaceSteps = """
            ## Steps for End of Movement & Space Combat:
            > 1. End of movement abilities (**Foresight**, _Stymie_, etc.)
            > 2. Space Cannon Offense
            > 3. Start of Combat (_Skilled Retreat_, Assault Cannon, _Morale Boost_, etc.)
            > 4. Anti-Fighter Barrage
            > 5. Declare Retreats (including _Rout_)
            > 6. Roll Dice!
            > 7. Rerolls (Thundarian, War Funding, Thalnos, etc.)
            > 8. Cancel hits (Shields Holding, Sustain Damage, Titans agent)
            > 9. Assign Hits (This is the only step that is done simultaneously)
            > 10. Retreat (if declared in step 5)
            > 11. After a round of combat abilities (Yin Devotion, Sardakk Exo 2)
            """;
        String groundSteps = """
            ## Steps for Invasion:
            > 1. Start of invasion abilities (_Tekklar Legion_, _Blitz_, _Bunker_, etc.)
            > 2. Bombardment
            > 3. Commit Ground Forces
            > 4. After commit window (_Parley_, _Ghost Squad_, etc.)
            > 5. Space Cannon Defense
            > 6. Start of Combat (_Morale Boost_, etc.)
            > 7. Roll Dice!
            """;
        String players = player.getRepresentationUnfogged() + opponent.getRepresentation();
        String resolveHere = en(Msg.of("combat.thread.resolveHere").with("players", Arg.raw(players))) + "\n";
        String image = "\n" + en(Msg.of("combat.thread.systemImage"));

        String oldPrefix = players + ", please resolve the interaction here.\n";
        assertThat(resolveHere + en(Msg.of("combat.thread.spaceSteps")) + "\n" + image)
                .isEqualTo(oldPrefix + spaceSteps + "\nImage of System:");
        assertThat(resolveHere + en(Msg.of("combat.thread.groundSteps")) + "\n" + image)
                .isEqualTo(oldPrefix + groundSteps + "\nImage of System:");
        assertThat(resolveHere + image).isEqualTo(oldPrefix + "\nImage of System:");

        assertThat(en(Msg.of("combat.thread.starter"))).isEqualTo("Resolve combat in this thread:");
        assertThat(en(Msg.of("combat.thread.failed").with("system", Arg.raw(SYSTEM))))
                .isEqualTo("The bot could not create the combat thread for " + SYSTEM
                        + ". Please wait 5 minutes, then use `/combat start_combat` to start the combat.");
        assertThat(en(Msg.of("combat.thread.startOfSpaceCombat")))
                .isEqualTo("Buttons for start of space combat abilities.");
        assertThat(en(Msg.of("combat.thread.startOfGroundCombat")))
                .isEqualTo("Buttons for start of ground combat abilities.");
        assertThat(en(Msg.of("combat.thread.combatButtons"))).isEqualTo("Buttons for combat.");
    }

    @Test
    void threadRemindersMatch() {
        inBothFogModes(() -> {
            String rep = player.getRepresentation();
            assertThat(en(rep("combat.thread.noActionCards")))
                    .isEqualTo(
                            rep
                                    + ", your opponent has no action cards to play, so if they have no applicable technologies/abilities/retreats you can roll.");
            for (boolean dreads : new boolean[] {true, false}) {
                assertThat(en(rep("combat.thread.l1z1xFlagship").with("dreadnought", dreads ? "yes" : "no")))
                        .isEqualTo(rep
                                + ", a reminder that your opponent has the [0.0.1] here, and so their flagship"
                                + (dreads ? " and dreadnought" : "")
                                + " hits must be assigned to non-fighter ships if possible."
                                + " The bot will not enforce this.");
            }
            assertThat(en(rep("combat.thread.quietus")))
                    .isEqualTo(
                            rep
                                    + ", you are affected by the Quietus (the Rebellion flagship), and your units will have lost all unit abilities.");
            assertThat(en(rep("combat.breach.inRange")))
                    .isEqualTo(
                            rep
                                    + ", at the end of the combat, if your destroyer is still within or adjacent to the tile containing the combat, you may place an inactive Breach.");
            assertThat(en(rep("combat.breach.inUpgradedRange")))
                    .isEqualTo(
                            rep
                                    + ", at the end of the combat, if your destroyer is still in the active system or within 2 tiles away, you may place a Breach (active or inactive).");
            assertThat(en(Msg.of("combat.rebellionCommander")
                            .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                            .with("system", Arg.raw(SYSTEM))
                            .with("commodities", Arg.raw(player.getCommoditiesRepresentation()))))
                    .isEqualTo(player.getRepresentation(true, true)
                            + ", you may, at the __end__ of the combat occurring in " + SYSTEM
                            + ", gain 1 commodity or convert 1 of your commodities to a trade good,"
                            + " with Ahk Siever, the Rebellion commander. Reminder to double check that a combat has actually occurred, as sometimes the bot is mistaken about this."
                            + "\n-# You have " + player.getCommoditiesRepresentation() + " commodities.");
        });
        assertThat(en(Msg.of("combat.breach.placeActive.button"))).isEqualTo("Place Active Breach");
        assertThat(en(Msg.of("combat.breach.placeInactive.button"))).isEqualTo("Place Inactive Breach");
        assertThat(en(Msg.of("combat.breach.decline.button"))).isEqualTo("Decline to place");
    }

    @Test
    void automationTextsMatch() {
        String offer = "You may automate the entire combat if neither side has action cards or fancy tricks."
                + " Press this button to do so, and it will ask your opponent to confirm."
                + " Note that SPACE CANNON and BOMBARDMENT are __not__ part of combat and will __not__ be automated.";
        assertThat(en(Msg.of("combat.automate.offer"))).isEqualTo(offer);
        assertThat(en(Msg.of("combat.automate.offerThalnos")))
                .isEqualTo(offer
                        + " One of you may have __The Crown of Thalnos__, and thus not wish to automate the combat.");
        assertThat(en(Msg.of("combat.automate.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Automate Combat For " + PLANET);
        inBothFogModes(() -> {
            assertThat(en(Msg.of("combat.automate.x89")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))))
                    .isEqualTo("This is a reminder that " + player.getRepresentationNoPing()
                            + " has X89 and thus their ground forces' hits will be doubled.");
            String magenFmt = "%s, a reminder to use _%s_. The button should be above, ";
            magenFmt += "but it (and SPACE CANNON) are not part of automated ground combat.";
            assertThat(en(rep("combat.automate.groundDefense").with("tech", Arg.raw("Magen Defense Grid"))))
                    .isEqualTo(String.format(magenFmt, player.getRepresentation(), "Magen Defense Grid"));
        });
    }

    @Test
    void spectatorTextsMatch() {
        String old = player.getRepresentationUnfogged() + " Please spectate the interaction here.\n" + "## Invasion"
                + "\nPlease note, that although you can see the combat participants' messages, you cannot communicate with them.\n"
                + "\nImage of System:";
        String rebuilt = en(Msg.of("combat.spectate.here").with("player", Arg.player(player, PlayerForm.UNFOGGED)))
                + "\n" + en(Msg.of("combat.spectate.invasion"))
                + "\n" + en(Msg.of("combat.spectate.noTalking")) + "\n"
                + "\n" + en(Msg.of("combat.thread.systemImage"));
        assertThat(rebuilt).isEqualTo(old);
        assertThat(en(Msg.of("combat.spectate.spaceCombat"))).isEqualTo("## Space Combat");
        assertThat(en(Msg.of("combat.spectate.starter"))).isEqualTo("Spectate Combat in this thread:");
    }

    @Test
    void spaceCannonAndBarrageTextsMatch() {
        assertThat(en(Msg.of("combat.entropicScar")))
                .isEqualTo("## Reminder that you cannot use any unit abilities in an Entropic Scar.");
        assertThat(en(Msg.of("combat.spaceCannon.coverage")) + "\n")
                .isEqualTo("These players have SPACE CANNON coverage against ships in this system:\n");
        Msg argent = Msg.of("combat.spaceCannon.argentFlagship")
                .with("player", Arg.player(player, PlayerForm.FACTION_EMOJI_OR_COLOR));
        assertThat(en(argent))
                .isEqualTo("Reminder that you cannot use SPACE CANNON against the ships of "
                        + player.getFactionEmojiOrColor()
                        + " due to the ability of the Quetzecoatl (the Argent flagship).");
        Msg naalu =
                Msg.of("combat.afb.naaluMech").with("player", Arg.player(player, PlayerForm.FACTION_EMOJI_OR_COLOR));
        assertThat(en(naalu))
                .isEqualTo("Reminder that you cannot use ANTI-FIGHTER BARRAGE against "
                        + player.getFactionEmojiOrColor() + " due to their mech power.");
        assertThat(en(Msg.of("combat.spaceCannon.roll.button"))).isEqualTo("Roll SPACE CANNON Offence");
        assertThat(en(Msg.of("combat.spaceCannon.decline.button"))).isEqualTo("Decline SPACE CANNON");
        assertThat(en(Msg.of("combat.spaceCannon.gravitonLaserSystem.button")))
                .isEqualTo("Exhaust Graviton Laser System");
        assertThat(en(Msg.of("combat.afb.roll.button"))).isEqualTo("Roll ANTI-FIGHTER BARRAGE");
        assertThat(en(Msg.of("combat.afb.rollForDummy.button"))).isEqualTo("Roll ANTI-FIGHTER BARRAGE For Dummy");
        assertThat(en(Msg.of("combat.afb.prompt"))).isEqualTo("Buttons to roll ANTI-FIGHTER BARRAGE (if applicable).");
        assertThat(en(Msg.of("combat.startOfCombat.assaultCannon.button"))).isEqualTo("Use Assault Cannon");
        assertThat(en(Msg.of("combat.startOfCombat.dimensionalSplicer.button"))).isEqualTo("Use Dimensional Splicer");
        assertThat(en(Msg.of("combat.startOfCombat.ambush.button"))).isEqualTo("Ambush");
        assertThat(en(Msg.of("combat.startOfCombat.mentakHero.button"))).isEqualTo("Purge Mentak Hero");
    }

    @Test
    void dummySpaceCannonButtonKeepsIdAndLabel() {
        String rollId = "combatRoll_001_space_spacecannonoffence";
        Button dummy = StartCombatService.spaceCannonForDummyButton(opponent, rollId, SupportedLanguage.EN);
        assertThat(dummy.getLabel()).isEqualTo("Roll SPACE CANNON Offence" + " For Dummy");
        assertThat(dummy.getCustomId()).isEqualTo(opponent.dummyPlayerSpoof() + rollId);
        opponent.setFaction("neutral");
        Button neutral = StartCombatService.spaceCannonForDummyButton(opponent, rollId, SupportedLanguage.EN);
        assertThat(neutral.getLabel()).isEqualTo("Roll SPACE CANNON Offence" + " For Neutral");
    }

    @Test
    void cardsInfoRemindersMatch() {
        inBothFogModes(() -> {
            String msg = player.getRepresentation();
            assertThat(en(rep("combat.reminder.unveilFlagship")))
                    .isEqualTo(
                            msg
                                    + ", a reminder that if you win the combat, and your flagship survives, you could score _Unveil Flagship_.");
            assertThat(en(rep("combat.reminder.destroyTheirGreatestShip")))
                    .isEqualTo(
                            msg
                                    + ", a reminder that you could potentially score _Destroy Their Greatest Ship_ in this combat.");
            assertThat(en(rep("combat.reminder.sparkARebellion")))
                    .isEqualTo(msg + ", a reminder that if you win the combat, you could score _Spark a Rebellion_.");
            assertThat(en(rep("combat.reminder.braveTheVoid")))
                    .isEqualTo(msg + ", a reminder that if you win the combat, you could score _Brave the Void_.");
            assertThat(en(rep("combat.reminder.darkenTheSkies")))
                    .isEqualTo(msg + ", a reminder that if you win the combat, you could score _Darken the Skies_.");
            assertThat(en(rep("combat.reminder.demonstrateYourPower")))
                    .isEqualTo(
                            msg
                                    + ", a reminder that if you keep alive at least 3 non-fighter ships in the active system until the end of combat, you could score _Demonstrate Your Power_.");
            assertThat(en(rep("combat.reminder.phoenixStandard")))
                    .isEqualTo(
                            msg
                                    + ", a reminder that at the end of this combat, you may galvanize 1 of your units that participated.");
            for (boolean primacy : new boolean[] {true, false}) {
                assertThat(en(rep("combat.reminder.mahactToken")
                                .with("primacy", primacy ? "yes" : "no")
                                .with("color", Arg.raw("yellow"))))
                        .isEqualTo(msg + ", a reminder that if you win this combat, you may add the opponents ("
                                + "yellow" + ") command token to your "
                                + (primacy ? "Primacy ability." : "fleet pool."));
                String location = primacy ? "Primacy" : "Fleet";
                assertThat(en(Msg.of("combat.reminder.mahactToken.button")
                                .with("primacy", primacy ? "yes" : "no")
                                .with("color", Arg.raw("yellow"))))
                        .isEqualTo("Add " + "yellow" + " Token to " + location);
            }
            assertThat(en(rep("combat.reminder.norrSupremacy")))
                    .isEqualTo(
                            msg
                                    + ", a reminder that if you win this combat, you may resolve _N'orr Supremacy_ for a unit upgrade technology or a command token.");
            String copy = msg
                    + ", a reminder that when you first kill an opponent's unit this combat, you may use the button to copy a technology.";
            assertThat(en(rep("combat.reminder.copyTechnology"))).isEqualTo(copy);
            assertThat(en(rep("combat.reminder.copyTechnologySingularity")))
                    .isEqualTo(
                            copy
                                    + " If you copy more techs than you have singularities, manually remove old ones with `/tech remove`.");
            assertThat(en(rep("combat.reminder.theReaping")))
                    .isEqualTo(
                            msg
                                    + ", a reminder that if you win this combat, you may use the button to add a trade good to _The Reaping_.");
            assertThat(en(rep("combat.reminder.salvageOperations")))
                    .isEqualTo(
                            msg
                                    + ", a reminder that if the combat does not end in a draw, you may use the button to resolve _Salvage Operations_.");
            assertThat(en(rep("combat.reminder.mentakCommander")))
                    .isEqualTo(msg + ", a reminder that if you win the combat, "
                            + "you may use the button to resolve S'ula Mentarion, the Mentak commander.");
        });
        assertThat(en(Msg.of("combat.reminder.scoreSecret.button"))).isEqualTo("Score A Secret Objective");
        assertThat(en(Msg.of("combat.reminder.norrSupremacy.button"))).isEqualTo("Resolve N'orr Supremacy (Upon Win)");
        assertThat(en(Msg.of("combat.reminder.copyTechnology.button")
                        .with("color", Arg.raw(StringUtils.capitalize("yellow")))))
                .isEqualTo("Copy a Technology From " + StringUtils.capitalize("yellow"));
        assertThat(en(Msg.of("combat.reminder.theReaping.button"))).isEqualTo("Add TG to The Reaping");
        assertThat(en(Msg.of("combat.reminder.salvageOperations.button"))).isEqualTo("Salvage Operations");
        assertThat(en(Msg.of("combat.reminder.mentakCommander.button").with("color", Arg.raw("yellow"))))
                .isEqualTo("Resolve Mentak Commander on " + "yellow");
    }
}
