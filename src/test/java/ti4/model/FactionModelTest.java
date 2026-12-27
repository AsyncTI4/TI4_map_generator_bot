package ti4.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

class FactionModelTest extends BaseTi4Test {
    @Test
    void testFactions() {
        for (FactionModel faction : Mapper.getFactionsValues()) {
            assertTrue(faction.isValid(), faction.getAlias() + ": invalid");
            assertTrue(validateAbilities(faction), faction.getAlias() + ": invalid Abilities");
            assertTrue(
                    validateFactionTech(faction),
                    faction.getAlias() + ": invalid FactionTech: " + faction.getFactionTech());
            assertTrue(validateHomeSystem(faction), faction.getAlias() + ": invalid HomeSystem");
            assertTrue(validateHomePlanets(faction), faction.getAlias() + ": invalid HomePlanets");
            assertTrue(validateStartingTech(faction), faction.getAlias() + ": invalid StartingTech");
            assertTrue(validateLeaders(faction), faction.getAlias() + ": invalid Leaders");
            assertTrue(validatePromissoryNotes(faction), faction.getAlias() + ": invalid PromissoryNotes");
            assertTrue(validateUnits(faction), faction.getAlias() + ": invalid Units");
            assertTrue(validateHomebrewReplacesID(faction), faction.getAlias() + ": invalid HomebrewReplacesID");
        }
    }

    @Test
    void russianFactionDraftUsesPublishedNames() {
        var cards = Mapper.getFaction("sol").fancyEmbeds(SupportedLanguage.RU);
        assertTrue(cards.getFirst().getTitle().contains("Федерация Сол"));
        assertTrue(cards.stream()
                .flatMap(card -> card.getFields().stream())
                .anyMatch(field -> "__Начальный флот__".equals(field.getName())));
    }

    @Test
    void factionsLinkTheWikiOfTheGameLanguage() {
        FactionModel sol = Mapper.getFaction("sol");
        assertTrue(sol.getFactionSheetMessage(SupportedLanguage.EN).contains("https://ti4ultimate.com/"));
        assertTrue(cardUrl(sol, SupportedLanguage.EN).startsWith("https://ti4ultimate.com/"));

        String russianMessage = sol.getFactionSheetMessage(SupportedLanguage.RU);
        assertTrue(russianMessage.contains("[Федерация Сол](<https://twilight-imperium.fandom.com/ru/wiki/"));
        assertFalse(russianMessage.contains("ti4ultimate.com"));
        assertTrue(cardUrl(sol, SupportedLanguage.RU).startsWith("https://twilight-imperium.fandom.com/ru/wiki/"));
    }

    @Test
    void factionsWithoutARussianWikiPageGetNoLink() {
        // The Russian wiki has no Thunder's Edge faction pages.
        FactionModel bastion = Mapper.getFaction("bastion");
        assertNull(bastion.getFactionSheetMessage(SupportedLanguage.RU));
        assertNull(cardUrl(bastion, SupportedLanguage.RU));
    }

    private static String cardUrl(FactionModel faction, SupportedLanguage language) {
        return faction.getRepresentationEmbed(false, false, language).getUrl();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(
            value = SupportedLanguage.class,
            names = {"EN", "RU"})
    void testFancyEmbedsStayWithinDiscordLimits(SupportedLanguage language) {
        for (FactionModel faction : Mapper.getFactionsValues()) {
            for (MessageEmbed embed : faction.fancyEmbeds(language)) {
                assertTrue(
                        embed.getLength() <= MessageEmbed.EMBED_MAX_LENGTH_BOT,
                        faction.getAlias() + ": fancy embed exceeds Discord's total character limit");
                assertTrue(
                        embed.getFields().size() <= 25,
                        faction.getAlias() + ": fancy embed exceeds Discord's field limit");
                for (MessageEmbed.Field field : embed.getFields()) {
                    assertTrue(
                            field.getName().length() <= MessageEmbed.TITLE_MAX_LENGTH,
                            faction.getAlias() + ": fancy embed field name exceeds Discord's character limit");
                    assertTrue(
                            field.getValue().length() <= MessageEmbed.VALUE_MAX_LENGTH,
                            faction.getAlias() + ": fancy embed field value exceeds Discord's character limit");
                }
            }
        }
    }

    private static boolean validateLeaders(FactionModel faction) {
        if (Mapper.getLeaders().keySet().containsAll(faction.getLeaders())) return true;
        List<String> invalidLeaderIDs = new ArrayList<>();
        for (String leaderID : faction.getLeaders()) {
            if (!Mapper.getLeaders().containsKey(leaderID)) invalidLeaderIDs.add(leaderID);
        }
        System.out.println("Faction **" + faction.getAlias() + "** failed validation due to invalid leader IDs: `"
                + invalidLeaderIDs + "`");
        return false;
    }

    private static boolean validateUnits(FactionModel faction) {
        if (Mapper.getUnits().keySet().containsAll(faction.getUnits())) return true;
        List<String> invalidUnitIDs = new ArrayList<>();
        for (String unitID : faction.getUnits()) {
            if (!Mapper.getUnits().containsKey(unitID)) invalidUnitIDs.add(unitID);
        }
        System.out.println("Faction **" + faction.getAlias() + "** failed validation due to invalid unit IDs: `"
                + invalidUnitIDs + "`");
        return false;
    }

    private static boolean validatePromissoryNotes(FactionModel faction) {
        if (Mapper.getPromissoryNotes().keySet().containsAll(faction.getPromissoryNotes())) return true;
        List<String> invalidPromissoryNoteIDs = new ArrayList<>();
        for (String promissoryNoteID : faction.getPromissoryNotes()) {
            if (!Mapper.getPromissoryNotes().containsKey(promissoryNoteID))
                invalidPromissoryNoteIDs.add(promissoryNoteID);
        }
        System.out.println("Faction **" + faction.getAlias()
                + "** failed validation due to invalid promissory note IDs: `" + invalidPromissoryNoteIDs + "`");
        return false;
    }

    private static boolean validateAbilities(FactionModel faction) {
        if (Mapper.getAbilities().keySet().containsAll(faction.getAbilities())) return true;
        List<String> invalidAbilityIDs = new ArrayList<>();
        for (String abilityID : faction.getAbilities()) {
            if (!Mapper.getAbilities().containsKey(abilityID)) invalidAbilityIDs.add(abilityID);
        }
        System.out.println("Faction **" + faction.getAlias() + "** failed validation due to invalid ability IDs: `"
                + invalidAbilityIDs + "`");
        return false;
    }

    private static boolean validateHomePlanets(FactionModel faction) {
        if (faction.getHomePlanets().stream().allMatch(TileHelper::isValidPlanet)) return true;
        List<String> invalidPlanetIDs = new ArrayList<>();
        for (String planetID : faction.getHomePlanets()) {
            if (!TileHelper.isValidPlanet(planetID)) invalidPlanetIDs.add(planetID);
        }
        System.out.println("Faction **" + faction.getAlias() + "** failed validation due to invalid home planet IDs: `"
                + invalidPlanetIDs + "`");
        return false;
    }

    private static boolean validateHomeSystem(FactionModel faction) {
        if (TileHelper.isValidTile(faction.getHomeSystem())
                || faction.getHomeSystem().isEmpty()) {
            return true;
        }
        System.out.println("Faction **" + faction.getAlias() + "** failed validation due to invalid home system IDs: `"
                + faction.getHomeSystem() + "`");
        return false;
    }

    private static boolean validateStartingTech(FactionModel faction) {
        List<String> testTechIDs = new ArrayList<>();
        if (faction.getStartingTech() != null) testTechIDs.addAll(faction.getStartingTech());
        if (faction.getStartingTechOptions() != null) testTechIDs.addAll(faction.getStartingTechOptions());
        if (Mapper.getTechs().keySet().containsAll(testTechIDs)) return true;

        List<String> invalidStartingTechIDs = new ArrayList<>();
        for (String startingTechID : testTechIDs) {
            if (!Mapper.getTechs().containsKey(startingTechID)) invalidStartingTechIDs.add(startingTechID);
        }
        System.out.println("Faction **" + faction.getAlias()
                + "** failed validation due to invalid starting tech IDs: `" + invalidStartingTechIDs + "`");
        return false;
    }

    private static boolean validateFactionTech(FactionModel faction) {
        if (Mapper.getTechs().keySet().containsAll(faction.getFactionTech())) return true;
        List<String> invalidFactionTechIDs = new ArrayList<>();
        for (String factionTechID : faction.getFactionTech()) {
            if (!Mapper.getTechs().containsKey(factionTechID)) invalidFactionTechIDs.add(factionTechID);
        }
        System.out.println("Faction **" + faction.getAlias() + "** failed validation due to invalid faction tech IDs: `"
                + invalidFactionTechIDs + "`");
        return false;
    }

    private static boolean validateHomebrewReplacesID(FactionModel faction) {
        if (faction.getHomebrewReplacesID().isEmpty()) return true;
        if (Mapper.isValidFaction(faction.getHomebrewReplacesID().get())) return true;
        System.out.println(
                "Faction **" + faction.getAlias() + "** failed validation due to invalid HomebrewReplacesID: `"
                        + faction.getHomebrewReplacesID().get() + "`");
        return false;
    }
}
