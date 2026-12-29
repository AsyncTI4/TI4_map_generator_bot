package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.WebsiteOverlays;
import ti4.model.Mapper;
import ti4.service.fow.FogViewer;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;
import ti4.testUtils.BaseTi4Test;

class DossierAreasTest extends BaseTi4Test {

    // set -DplayerAreaPreviewDir=<folder> to look at the rendered styles
    private static final String PREVIEW_DIR = System.getProperty("playerAreaPreviewDir");

    @ParameterizedTest
    @EnumSource(
            value = PlayerAreaStyle.class,
            names = {"ORIGINAL", "GLANCE"},
            mode = EnumSource.Mode.EXCLUDE)
    void everyStyleDrawsBothSeatsSideBySide(PlayerAreaStyle style) throws Exception {
        Game game = twoSeatGame();
        BufferedImage canvas = new BufferedImage(3800, 2000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        int bottom;
        try {
            FogViewer privateView = new FogViewer(game, true, game.getPlayer("user0"));
            PlayerAreaContext ctx =
                    PlayerAreaContext.of(g2, game, privateView, new WebsiteOverlays(), new NeighbourMap(game));
            bottom = DossierAreas.drawAll(ctx, style, PlayerAreaLayout.SIDE_BY_SIDE, new Point(20, 20), 3780);
        } finally {
            g2.dispose();
        }
        // two seats fit in one row at 3800 px, so the section is one dossier tall (body + extras band)
        assertThat(bottom).isBetween(300, 1400);
        preview(
                canvas.getSubimage(0, 0, 3800, bottom),
                "dossier_" + style.name().toLowerCase());
    }

    @Test
    void fullWidthLayoutGivesEverySeatItsOwnRow() {
        Game game = twoSeatGame();
        FogViewer privateView = new FogViewer(game, true, game.getPlayer("user0"));
        int sideBySide = drawnBottom(game, privateView, PlayerAreaStyle.EMOJI, PlayerAreaLayout.SIDE_BY_SIDE);
        int fullWidth = drawnBottom(game, FogViewer.unfogged(game), PlayerAreaStyle.EMOJI, PlayerAreaLayout.FULL_WIDTH);
        // the glance style draws one short line per seat instead of a dossier
        assertThat(drawnBottom(game, privateView, PlayerAreaStyle.GLANCE, PlayerAreaLayout.AUTO))
                .isLessThan(sideBySide);
        // full width stacks one dossier per row, so the section is about twice as tall
        assertThat(fullWidth).isGreaterThan(sideBySide + 200);
        // auto goes side by side in fog games (players and GMs alike), full width otherwise
        assertThat(PlayerAreaLayout.AUTO.sideBySide(true)).isTrue();
        assertThat(PlayerAreaLayout.AUTO.sideBySide(false)).isFalse();
        assertThat(PlayerAreaLayout.FULL_WIDTH.sideBySide(true)).isFalse();
        assertThat(PlayerAreaLayout.SIDE_BY_SIDE.sideBySide(false)).isTrue();
    }

    @Test
    void scoringBandStartsEachStageOnItsOwnRow() {
        List<ScoringBand.Card> cards = List.of(
                card(ScoringBand.Stage.STAGE_ONE),
                card(ScoringBand.Stage.STAGE_ONE),
                card(ScoringBand.Stage.STAGE_TWO),
                card(ScoringBand.Stage.CUSTOM));
        ScoringBand.Data data = new ScoringBand.Data(10, 0, 3, Map.of(), cards);
        BufferedImage canvas = new BufferedImage(2940, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        List<java.awt.Rectangle> bounds;
        try {
            bounds = ScoringBand.draw(g2, PlayerAreaStyle.EMOJI, data, 0, 0, 2900)
                    .cardBounds();
        } finally {
            g2.dispose();
        }
        assertThat(bounds.get(1).y).isEqualTo(bounds.get(0).y);
        assertThat(bounds.get(2).y).isGreaterThan(bounds.get(0).y);
        // custom objectives (Custodians, Imperial, ...) share the last stage's row
        assertThat(bounds.get(3).y).isEqualTo(bounds.get(2).y);
    }

    @Test
    void lawsBandPutsFourCardsInARowOnANormalMap() {
        List<LawsBand.Card> cards = new java.util.ArrayList<>();
        for (int number = 1; number <= 5; number++) {
            cards.add(new LawsBand.Card(
                    LawsBand.Kind.LAW, number, "Law " + number, "Some rule text.", null, null, false, List.of()));
        }
        BufferedImage canvas = new BufferedImage(2940, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        LawsBand.Drawn drawn;
        try {
            drawn = LawsBand.draw(g2, PlayerAreaStyle.EMOJI, cards, 0, 0, 2900, SupportedLanguage.EN);
            // no laws and no events: nothing is drawn and the section takes no room
            assertThat(LawsBand.draw(g2, PlayerAreaStyle.EMOJI, List.of(), 0, 40, 2900, SupportedLanguage.EN)
                            .bottom())
                    .isEqualTo(40);
        } finally {
            g2.dispose();
        }
        List<java.awt.Rectangle> bounds = drawn.cardBounds();
        assertThat(bounds.get(3).y).isEqualTo(bounds.get(0).y);
        assertThat(bounds.get(4).y).isGreaterThan(bounds.get(0).y);
    }

    @Test
    void sixTokensInTheNarrowestScoreBoxSitTwoAcross() {
        // the narrowest box leaves 52 px: two small tokens fit side by side, so six players on one score make 2x3
        assertThat(ScoringBand.tokenColumns(52, 27)).isEqualTo(2);
        assertThat(ScoringBand.tokenColumns(52, 36)).isEqualTo(1);
        assertThat(ScoringBand.tokenColumns(10, 27)).isEqualTo(1);
    }

    private static ScoringBand.Card card(ScoringBand.Stage stage) {
        return new ScoringBand.Card(stage, 1, "Objective", 1, true, List.of());
    }

    private static int drawnBottom(Game game, FogViewer viewer, PlayerAreaStyle style, PlayerAreaLayout layout) {
        // a normal 2940 px map: full width is one dossier per row, side by side fits two
        BufferedImage canvas = new BufferedImage(2940, 3000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        try {
            PlayerAreaContext ctx =
                    PlayerAreaContext.of(g2, game, viewer, new WebsiteOverlays(), new NeighbourMap(game));
            return DossierAreas.drawAll(ctx, style, layout, new Point(20, 20), 2920);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void glanceStripHasOneRowPerSeat() throws Exception {
        Game game = twoSeatGame();
        List<Player> seats = List.copyOf(game.getRealPlayers());
        BufferedImage strip = PlayerAreaGlance.strip(game, seats);
        assertThat(strip.getHeight()).isGreaterThanOrEqualTo(2 * PlayerAreaGlance.ROW_HEIGHT);
        assertThat(strip.getWidth()).isGreaterThanOrEqualTo(PlayerAreaGlance.WIDTH);
        preview(strip, "glance");
    }

    private static Game twoSeatGame() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("dossierTest");
        Player sol = game.addPlayer("user0", "Sol Player");
        sol.setFaction("sol");
        sol.setColor("blue");
        // list access avoids the lore/exhaust side effects of addPlanet/exhaustPlanet
        sol.getTechs().addAll(List.of("amd", "gd", "nm", "sar", "dn2"));
        sol.getExhaustedTechs().add("gd");
        sol.getPlanets().addAll(List.of("jord", "mr", "abyz", "fria"));
        sol.getExhaustedPlanets().addAll(List.of("abyz", "fria"));
        sol.getRelics().add("shard");
        sol.getFragments().addAll(List.of("crf1", "hrf1"));
        sol.getAbilities().addAll(List.of("orbital_drop", "versatile"));
        sol.addLeader(new Leader("solagent", "agent", 0, true, false, false));
        sol.addLeader(new Leader("solcommander", "commander", 0, false, false, false));
        sol.addLeader(new Leader("solhero", "hero", 0, false, true, false));
        sol.setTg(3);
        sol.getUnitsOwned().addAll(Mapper.getFaction("sol").getUnits());
        sol.getSecretsScored().put("dyp", 4);
        sol.getBreakthroughIDs().add("solbt");
        sol.getMahactCC().add("yellow");
        Player hacan = game.addPlayer("user1", "Hacan Player");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        hacan.getTechs().add("sdn");
        hacan.getPlanets().add("arretze");
        hacan.addLeader(new Leader("hacanagent", "agent", 0, false, false, true));
        hacan.getUnitsOwned().addAll(Mapper.getFaction("hacan").getUnits());
        // values of different widths, so the glance preview shows whether its columns line up
        hacan.setPassed(true);
        hacan.setTg(12);
        // extras tiles: two debt pools, captured units, face-up plots and a token supply
        sol.addDebtTokens("yellow", 2);
        sol.addDebtTokens("red", 3);
        sol.addDebtTokens("yellow", 1, "Vault of the Accord");
        hacan.getNomboxTile().getSpaceUnitHolder().addUnit(Units.getUnitKey(UnitType.Carrier, "blue"), 1);
        hacan.getNomboxTile().getSpaceUnitHolder().addUnit(Units.getUnitKey(UnitType.Fighter, "blue"), 3);
        hacan.getAbilities().addAll(List.of("bladesorchestra", "awaken"));
        hacan.setPlotCard("bsp_seethe");
        hacan.setPlotCardFaction("bsp_seethe", "sol");
        hacan.setPlotCard("bsp_assail");
        return game;
    }

    private static void preview(BufferedImage image, String name) throws Exception {
        if (PREVIEW_DIR != null) {
            ImageIO.write(image, "png", new File(PREVIEW_DIR, name + ".png"));
        }
    }
}
