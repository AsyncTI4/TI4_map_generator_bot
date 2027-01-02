package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.DiceHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.helpers.UnusedCommanderHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.leader.HeroUnlockCheckService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.objectives.DrawSecretService;
import ti4.service.tech.ListTechService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;
import ti4.testUtils.BaseTi4Test;

class Acd2CardUpdatesTest extends BaseTi4Test {
    private Game game;
    private Player player;
    private Tile tile;
    private ButtonInteractionEvent event;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("acd2-updates");
        game.setExploreDeck(new java.util.ArrayList<>());
        game.addPlayer("actor", "Actor");
        player = game.getPlayer("actor");
        player.setFaction("sol");
        player.setColor("blue");
        player.getUnitsOwned()
                .addAll(List.of(
                        "fighter",
                        "destroyer",
                        "cruiser",
                        "carrier",
                        "dreadnought",
                        "infantry",
                        "pds",
                        "spacedock",
                        "sol_mech",
                        "sol_flagship"));
        game.addPlayer("opponent", "Opponent");
        Player opponent = game.getPlayer("opponent");
        opponent.setFaction("hacan");
        opponent.setColor("red");
        opponent.getUnitsOwned()
                .addAll(List.of("fighter", "destroyer", "cruiser", "carrier", "dreadnought", "hacan_flagship"));
        tile = new Tile("37", "101");
        game.setTile(tile);
        game.setActiveSystem("101");
        event = mock(ButtonInteractionEvent.class);
    }

    @Test
    void amendmentPurgedObjectiveDoesNotCountTowardsUnlockingAHero() {
        player.setLeaders(new ArrayList<>(List.of(new Leader("solhero"))));
        player.setSecretScored("dhw");
        player.setSecretScored("btv");
        game.scorePublicObjective(player.getUserID(), game.addCustomPO("expand_borders", 1));
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var unlocks = mockStatic(UnlockLeaderService.class)) {
            HeroUnlockCheckService.checkIfHeroUnlocked(game, player);
            unlocks.verify(() -> UnlockLeaderService.unlockLeader("solhero", game, player), times(1));

            AmendmentAcd2ButtonHandler.amendmentChooseObjective(
                    player, game, event, "amendmentChooseObjective_expand_borders");
            HeroUnlockCheckService.checkIfHeroUnlocked(game, player);
            unlocks.verify(() -> UnlockLeaderService.unlockLeader("solhero", game, player), times(1));
        }
    }

    @Test
    void syndicateTriggersSchemingWhenItsOwnerDraws() {
        Player opponent = game.getPlayer("opponent");
        opponent.addAbility("scheming");
        game.setActionCards(new ArrayList<>(List.of("miracle", "silence")));
        game.setStoredValue("syndicateRevealedCards", "amendment,cache");
        game.setStoredValue("syndicateRemainingPlayers", "hacan,sol");
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var cards = mockStatic(ActionCardHelper.class)) {
            SyndicateAcd2ButtonHandler.resolveSyndicateAssign(player, game, event, "syndicateAssign_hacan_amendment");
            SyndicateAcd2ButtonHandler.resolveSyndicateAssign(player, game, event, "syndicateAssign_sol_cache");
            cards.verify(() -> ActionCardHelper.finishActionCardDraw(game, opponent, 2, true, false));
            cards.verify(() -> ActionCardHelper.sendActionCardInfo(game, player));
        }
        assertThat(opponent.getActionCards()).containsOnlyKeys("amendment", "miracle");
        assertThat(player.getActionCards()).containsOnlyKeys("cache");
    }

    @Test
    void fracturedRealityOffersOnlyShipsWithinTheRoll() {
        assertThat(FracturedRealityAcd2ButtonHandler.getReplacementShips(player, tile, 1))
                .extracting(UnitModel::getUnitType)
                .containsExactlyInAnyOrder(UnitType.Fighter, UnitType.Destroyer);
        assertThat(FracturedRealityAcd2ButtonHandler.getReplacementShips(player, tile, 2))
                .extracting(UnitModel::getUnitType)
                .containsExactlyInAnyOrder(UnitType.Fighter, UnitType.Destroyer, UnitType.Cruiser);
    }

    @Test
    void boardingPartyOffersOnlyShipsWithCostAtMostFour() {
        assertThat(BoardingPartyAcd2ButtonHandler.getEligibleShips(player, game, tile))
                .extracting(UnitModel::getUnitType)
                .contains(
                        UnitType.Fighter, UnitType.Destroyer, UnitType.Cruiser, UnitType.Carrier, UnitType.Dreadnought)
                .doesNotContain(UnitType.Infantry, UnitType.Mech, UnitType.Flagship, UnitType.Pds);
    }

    @Test
    void boardingPartyUsesTheDestroyedShipsCostRatherThanTheReplacementShipsCost() {
        Player actor = spy(player);
        UnitModel expensiveCarrier = new UnitModel();
        expensiveCarrier.setBaseType("carrier");
        expensiveCarrier.setAsyncId("cv");
        expensiveCarrier.setIsShip(true);
        expensiveCarrier.setCost(5);
        doReturn(expensiveCarrier).when(actor).getPriorityUnitByAsyncID("cv", tile.getSpaceUnitHolder());
        assertThat(BoardingPartyAcd2ButtonHandler.getEligibleShips(actor, game, tile))
                .contains(expensiveCarrier);
    }

    @Test
    void boardingPartyPlacesExactlyOneFighter() {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var units = mockStatic(AddUnitService.class)) {
            BoardingPartyAcd2ButtonHandler.resolveBoardingPartyPlace(player, game, event, "boardingPartyPlace_101_ff");
            units.verify(() -> AddUnitService.addUnits(event, tile, game, player.getColor(), "1 ff"));
        }
    }

    @Test
    void fracturedRealityRollsOnceAndConsumesTheReplacementChoice() {
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, player.getColorID()), 1);
        DiceHelper.Die die = DiceHelper.spoof(10, 1);
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var dice = mockStatic(DiceHelper.class);
                var units = mockStatic(AddUnitService.class)) {
            dice.when(() -> DiceHelper.rollDice(10, 1)).thenReturn(List.of(die));
            dice.when(() -> DiceHelper.formatDiceOutput(List.of(die))).thenCallRealMethod();
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityShip(
                    player, game, event, "fracturedRealityShip_101_Cruiser");
            assertThat(tile.getSpaceUnitHolder().getUnitCount(UnitType.Cruiser, player))
                    .isZero();
            String pending = game.getStoredValue("fracturedRealityPending_actor");
            assertThat(pending).startsWith("101_");
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityPlace(
                    player, game, event, "fracturedRealityPlace_gf");
            units.verifyNoInteractions();
            assertThat(game.getStoredValue("fracturedRealityPending_actor")).isEqualTo(pending);

            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityPlace(
                    player, game, event, "fracturedRealityPlace_ff");
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityPlace(
                    player, game, event, "fracturedRealityPlace_ff");
            units.verify(() -> AddUnitService.addUnits(event, tile, game, player.getColor(), "1 ff"), times(1));
            assertThat(game.getStoredValue("fracturedRealityPending_actor")).isEmpty();
        }
    }

    @Test
    void artifactResearchDiscardsRatherThanPurgesTheFragment() {
        player.addFragment("crf1");
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class)) {
            ArtifactResearchAcd2ButtonHandler.artifactResearchDiscard(
                    player, game, event, "artifactResearchDiscard_0_crf1");
            assertThat(player.getFragments()).isEmpty();
            assertThat(game.getExploreDiscard("cultural")).contains("crf1");
        }
    }

    @Test
    void artifactResearchAllowsGainWithoutMatchingResearchPrerequisites() {
        List<TechnologyModel> eligible = ArtifactResearchAcd2ButtonHandler.getEligibleTechs(player, game, 1);
        assertThat(eligible)
                .extracting(TechnologyModel::getAlias)
                .contains("dxa")
                .doesNotContain("fl", "lgf", "so");
        assertThat(eligible).allMatch(tech -> tech.getRequirements().orElse("").length() <= 1);
        assertThat(eligible).extracting(TechnologyModel::getAlias).doesNotHaveDuplicates();
        player.addTech("dxa");
        assertThat(ArtifactResearchAcd2ButtonHandler.getEligibleTechs(player, game, 1))
                .extracting(TechnologyModel::getAlias)
                .doesNotContain("dxa");
    }

    @Test
    void artifactResearchUsesGainButtonsRatherThanResearchButtons() {
        player.addFragment("crf1");
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var techs = mockStatic(ListTechService.class, org.mockito.Mockito.CALLS_REAL_METHODS)) {
            ArtifactResearchAcd2ButtonHandler.artifactResearchDiscard(
                    player, game, event, "artifactResearchDiscard_0_crf1");
            techs.verify(() -> ListTechService.getTechButtons(anyList(), eq(player), eq("free")));
        }
    }

    @Test
    void artifactResearchCountsDiscardedFragmentsEvenWhenTheyShareAType() {
        player.addFragment("crf1");
        player.addFragment("crf2");
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var techs = mockStatic(ListTechService.class, org.mockito.Mockito.CALLS_REAL_METHODS)) {
            ArtifactResearchAcd2ButtonHandler.artifactResearchDiscard(
                    player, game, event, "artifactResearchDiscard_0_crf1");
            ArtifactResearchAcd2ButtonHandler.artifactResearchDiscard(
                    player, game, event, "artifactResearchDiscard_1_crf2");
            assertThat(game.getExploreDiscard("cultural")).contains("crf1", "crf2");
            techs.verify(() -> ListTechService.getTechButtons(
                    org.mockito.ArgumentMatchers.argThat(
                            eligible -> eligible.stream().anyMatch(tech -> "fl".equals(tech.getAlias()))),
                    eq(player),
                    eq("free")));
        }
    }

    @Test
    void fracturedRealityOffersOnlyShipsInReinforcements() {
        assertThat(FracturedRealityAcd2ButtonHandler.getReplacementShips(player, tile, 10))
                .extracting(UnitModel::getUnitType)
                .contains(UnitType.Flagship, UnitType.Dreadnought);

        tile.addUnit("space", Units.getUnitKey(UnitType.Flagship, player.getColorID()), 1);
        tile.addUnit("space", Units.getUnitKey(UnitType.Dreadnought, player.getColorID()), 5);
        tile.addUnit("space", Units.getUnitKey(UnitType.Fighter, player.getColorID()), 20);
        assertThat(FracturedRealityAcd2ButtonHandler.getReplacementShips(player, tile, 10))
                .extracting(UnitModel::getUnitType)
                .contains(UnitType.Fighter, UnitType.Carrier)
                .doesNotContain(UnitType.Flagship, UnitType.Dreadnought);
    }

    @Test
    void fracturedRealityIgnoresLeftoverShipButtonsUntilItIsPlayedAgain() {
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, player.getColorID()), 2);
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var units = mockStatic(AddUnitService.class)) {
            FracturedRealityAcd2ButtonHandler.resolveFracturedReality(player, game, event);
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityShip(
                    player, game, event, "fracturedRealityShip_101_Cruiser");
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityPlace(
                    player, game, event, "fracturedRealityPlace_ff");
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityShip(
                    player, game, event, "fracturedRealityShip_101_Cruiser");
            assertThat(tile.getSpaceUnitHolder().getUnitCount(UnitType.Cruiser, player))
                    .isEqualTo(1);

            FracturedRealityAcd2ButtonHandler.resolveFracturedReality(player, game, event);
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityShip(
                    player, game, event, "fracturedRealityShip_101_Cruiser");
            assertThat(tile.getSpaceUnitHolder().getUnitCount(UnitType.Cruiser, player))
                    .isZero();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void fracturedRealityOffersEverySystemActiveFirstAndClearsAnUnfinishedReplacement() {
        Tile otherTile = new Tile("19", "102");
        game.setTile(otherTile);
        game.setActiveSystem("102");
        tile.addUnit("space", Units.getUnitKey(UnitType.Cruiser, player.getColorID()), 1);
        otherTile.addUnit("space", Units.getUnitKey(UnitType.Carrier, player.getColorID()), 1);
        game.setStoredValue("fracturedRealityPending_actor", "101_5");
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class)) {
            FracturedRealityAcd2ButtonHandler.resolveFracturedReality(player, game, event);
            ArgumentCaptor<List<Button>> captor = ArgumentCaptor.forClass(List.class);
            messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(
                    eq(player.getCorrectChannel()), contains("Fractured Reality"), captor.capture()));
            assertThat(captor.getValue()).hasSize(2);
            assertThat(captor.getValue().getFirst().getCustomId()).endsWith("fracturedRealityShip_102_Carrier");
            assertThat(captor.getValue().getLast().getCustomId()).endsWith("fracturedRealityShip_101_Cruiser");
        }
        assertThat(game.getStoredValue("fracturedRealityPending_actor")).isEmpty();
    }

    @Test
    void fracturedRealityRejectsAReplacementMoreExpensiveThanTheRoll() {
        game.setStoredValue("fracturedRealityPending_actor", "101_1");
        try (var units = mockStatic(AddUnitService.class)) {
            FracturedRealityAcd2ButtonHandler.resolveFracturedRealityPlace(
                    player, game, event, "fracturedRealityPlace_dn");
            units.verifyNoInteractions();
            assertThat(game.getStoredValue("fracturedRealityPending_actor")).isEqualTo("101_1");
        }
    }

    @Test
    void brokeredAllianceOffersTradeGoodsAlongsidePlanetsForInfluence() {
        player.setTg(3);
        player.addPlanet("arinam");
        try (var messages = mockStatic(MessageHelper.class)) {
            BrokeredAllianceAcd2ButtonHandler.resolveBrokeredAlliance(player, game, null);

            ArgumentCaptor<List<Button>> buttons = ArgumentCaptor.captor();
            messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(
                    eq(player.getCorrectChannel()), contains("spend 3 influence"), buttons.capture()));
            assertThat(buttons.getValue())
                    .extracting(Button::getCustomId)
                    .contains("spend_arinam_inf", "reduceTG_1_inf", "reduceTG_2_inf", "reduceTG_3_inf");
        }
    }

    @Test
    void brokeredAllianceGrantsTheRevealedAbilityWhenAnotherPlayerAllowsIt() {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var commanders = mockStatic(UnusedCommanderHelper.class)) {
            commanders
                    .when(() -> UnusedCommanderHelper.getUnusedCommander(eq(game), anySet()))
                    .thenReturn("jolnarcommander");
            BrokeredAllianceAcd2ButtonHandler.revealBrokeredAlliance(player, game, event);
            Player opponent = game.getPlayer("opponent");
            BrokeredAllianceAcd2ButtonHandler.allowBrokeredAlliance(opponent, game, event, "brokeredAllianceAllow_sol");
            assertThat(player.hasLeader("jolnarcommander")).isTrue();
            assertThat(player.getLeader("jolnarcommander").orElseThrow().isLocked())
                    .isFalse();
            assertThat(opponent.hasLeader("jolnarcommander")).isFalse();
        }
    }

    @Test
    void brokeredAlliancePurgesTheAbilityWhenEveryOtherPlayerRefuses() {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var commanders = mockStatic(UnusedCommanderHelper.class)) {
            commanders
                    .when(() -> UnusedCommanderHelper.getUnusedCommander(eq(game), anySet()))
                    .thenReturn("jolnarcommander");
            BrokeredAllianceAcd2ButtonHandler.revealBrokeredAlliance(player, game, event);
            BrokeredAllianceAcd2ButtonHandler.refuseBrokeredAlliance(
                    game.getPlayer("opponent"), game, event, "brokeredAllianceRefuse_sol");
            assertThat(player.hasLeader("jolnarcommander")).isFalse();
            assertThat(BrokeredAllianceAcd2ButtonHandler.purgedAllies(game)).contains("jolnarcommander");
            buttons.verify(() -> ButtonHelper.getGainCCButtons(player));
        }
    }

    @Test
    void tombRaidersKeepsRevealedFragmentsAndGainsCommoditiesForTheRest() {
        game.setExploreDeck(new java.util.ArrayList<>(List.of("crf1", "irf1", "cm1", "lc1")));
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var stats = mockStatic(ButtonHelperStats.class)) {
            TombRaidersAcd2ButtonHandler.resolveTombRaiders(player, game, event);
            assertThat(player.getFragments()).containsExactlyInAnyOrder("crf1", "irf1");
            assertThat(game.getAllExplores()).doesNotContain("crf1", "irf1");
            stats.verify(() -> ButtonHelperStats.gainComms(event, game, player, 2, false));
        }
    }

    @Test
    void sacrificeDestroysOnlyThePlayersUnitsAcrossTheWholeSystem() {
        tile.addUnit("space", Units.getUnitKey(UnitType.Carrier, player.getColorID()), 1);
        tile.addUnit("meer", Units.getUnitKey(UnitType.Infantry, player.getColorID()), 2);
        tile.addUnit("arinam", Units.getUnitKey(UnitType.Pds, player.getColorID()), 1);
        tile.addUnit("meer", Units.getUnitKey(UnitType.Infantry, "red"), 3);
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var secrets = mockStatic(DrawSecretService.class)) {
            SacrificeAcd2ButtonHandler.resolveSacrificeReward(player, game, event, "sacrificeReward_so_101");
            assertThat(tile.getSpaceUnitHolder().getUnitCount(UnitType.Carrier, player))
                    .isZero();
            assertThat(tile.getUnitHolders().get("meer").getUnitCount(UnitType.Infantry, player))
                    .isZero();
            assertThat(tile.getUnitHolders().get("arinam").getUnitCount(UnitType.Pds, player))
                    .isZero();
            assertThat(tile.getUnitHolders().get("meer").getUnitCount(Units.getUnitKey(UnitType.Infantry, "red")))
                    .isEqualTo(3);
            secrets.verify(() -> DrawSecretService.drawSO(event, game, player));
        }
    }

    @Test
    void sacrificeDoesNotGrantARewardFromAnEmptySystem() {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var secrets = mockStatic(DrawSecretService.class);
                var destroy = mockStatic(DestroyUnitService.class)) {
            SacrificeAcd2ButtonHandler.resolveSacrificeReward(player, game, event, "sacrificeReward_so_101");
            secrets.verifyNoInteractions();
            destroy.verifyNoInteractions();
        }
    }

    @Test
    void deckListsMatchTheRevisedCardCatalog() {
        for (String deck : List.of("action_deck_2", "action_deck_2_pok", "action_deck_2_te", "action_deck_2_pok_te")) {
            List<String> cards = Mapper.getDeck(deck).getNewDeck();
            assertThat(cards).contains("concord", "scorched_earth").doesNotContain("hijacked_signal", "oracle");
            if (deck.endsWith("te")) {
                assertThat(cards).contains("brokered_alliance", "fractured_reality");
            } else {
                assertThat(cards).doesNotContain("brokered_alliance", "fractured_reality");
            }
        }
        assertThat(Mapper.getActionCard("hijacked_signal").getSource()).isEqualTo(ComponentSource.deprecated);
        assertThat(Mapper.getActionCard("oracle").getSource()).isEqualTo(ComponentSource.deprecated);
        assertThat(Mapper.getActionCard("fractured_reality").getSource()).isEqualTo(ComponentSource.action_deck_2);
    }

    @Test
    void deckListsMatchTheDecemberCardsTab() {
        List<String> base = Mapper.getDeck("action_deck_2").getNewDeck();
        assertThat(base).hasSize(100).contains("misallocated_funding").doesNotContain("unexpected_strategy");
        List<String> pok = Mapper.getDeck("action_deck_2_pok").getNewDeck();
        assertThat(pok)
                .hasSize(120)
                .contains("counterfeit", "tomb_raiders")
                .doesNotContain("mysterious_brokers", "plunder");
        List<String> te = Mapper.getDeck("action_deck_2_te").getNewDeck();
        assertThat(te)
                .hasSize(120)
                .contains("hijack", "mysterious_brokers", "unexpected_strategy", "overthrow1", "plunder")
                .doesNotContain("overthrow2", "overthrow3", "overthrow4");
        assertThat(Mapper.getDeck("action_deck_2_pok_te").getNewDeck()).hasSize(140);
        for (String retired : List.of("overthrow2", "overthrow3", "overthrow4")) {
            assertThat(Mapper.getActionCard(retired).getSource()).isEqualTo(ComponentSource.deprecated);
        }
        assertThat(Mapper.getActionCard("collusion").getSource()).isEqualTo(ComponentSource.deprecated);
        assertThat(te).doesNotContain("collusion");
        assertThat(Mapper.getActionCard("plunder").getAutomationID()).isEqualTo("plunder");
    }
}
