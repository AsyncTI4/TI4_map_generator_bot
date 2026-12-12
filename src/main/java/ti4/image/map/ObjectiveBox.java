package ti4.image.map;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import ti4.game.Game;
import ti4.game.Player;
import ti4.image.draw.ImageText;
import ti4.image.draw.PlayerTokens;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.model.Mapper;

class ObjectiveBox {
    private static final int objectiveBoxHeight = 38;
    private static final int spacingBetweenBoxes = 5;
    private static final int bufferBetweenTextAndTokens = 15;
    private static final int textVerticalOffset = 23;
    private static final int horizontalBoxOffset = 4;
    private static final float controlTokenScale = 0.55f;

    private static final Color Stage1RevealedColor = new Color(230, 126, 34);
    private static final Color Stage1HiddenColor = new Color(130, 70, 0);
    private static final Color Stage2RevealedColor = new Color(93, 173, 226);
    private static final Color Stage2HiddenColor = new Color(30, 60, 128);

    private int x;
    private final int y;
    private final int boxWidth;
    private final int maxTextWidth;
    private final int scoreTokenSpacing;
    private final int spaceForTokens;

    ObjectiveBox(int x, int y, int boxWidth, int maxTextWidth, int scoreTokenSpacing) {
        this.x = x;
        this.y = y;
        this.boxWidth = boxWidth;
        this.maxTextWidth = maxTextWidth;
        this.scoreTokenSpacing = scoreTokenSpacing;
        spaceForTokens = boxWidth - (maxTextWidth + bufferBetweenTextAndTokens * 2);
    }

    static int scoreTokenSpacing() {
        String controlID = Mapper.getControlID("red");
        BufferedImage bufferedImage = ImageHelper.readScaled(ImageResources.commandToken(controlID), 0.45f);
        return bufferedImage != null ? bufferedImage.getWidth() + 6 : 30;
    }

    public void display(Game game, Graphics2D graphics, FogView fog, WebsiteOverlays overlays, Objective objective) {
        setColor(graphics, objective);

        ImageText.drawString(graphics, objective.getDisplayText(game), x, y + textVerticalOffset);
        graphics.drawRect(x - horizontalBoxOffset, y - spacingBetweenBoxes, boxWidth, objectiveBoxHeight);
        if ((objective.revealed() || game.isRedTapeMode() || game.isCivilizedSocietyMode())
                && Mapper.getPublicObjective(objective.key()) != null) {
            overlays.add(
                    Mapper.getPublicObjective(objective.key()),
                    x - horizontalBoxOffset,
                    y - spacingBetweenBoxes,
                    boxWidth,
                    objectiveBoxHeight);
        }

        x += maxTextWidth + bufferBetweenTextAndTokens;
        displayScoreMarkers(game, graphics, fog, objective);
    }

    public static Integer getMaxTextWidth(Game game, Graphics2D graphics, List<Objective> objectives) {
        int maxTextWidth = 0;
        for (Objective objective : objectives) {
            maxTextWidth = Math.max(maxTextWidth, ImageText.stringWidth(graphics, objective.getDisplayText(game)));
        }
        return maxTextWidth;
    }

    private static Integer getMinimumBoxWidth(Game game) {
        return game.isRedTapeMode() ? 800 : 400;
    }

    public static Integer getBoxWidth(Game game, Integer maxTextWidth, Integer scoreTokenSpacing) {
        return Math.clamp(
                getMaxLengthOfTokens(game, maxTextWidth, scoreTokenSpacing),
                getMinimumBoxWidth(game),
                BoardLayout.getMaxObjectiveWidth(game));
    }

    public static Integer getVerticalSpacing() {
        return objectiveBoxHeight + spacingBetweenBoxes;
    }

    private static Integer getMaxLengthOfTokens(Game game, Integer maxTextWidth, Integer scoreTokenSpacing) {
        return maxTextWidth
                + (bufferBetweenTextAndTokens * 2)
                + (game.getRealAndEliminatedAndDummyPlayers().size() * scoreTokenSpacing);
    }

    private void displayScoreMarkers(Game game, Graphics2D graphics, FogView fog, Objective objective) {
        List<String> playerIDs;
        if (objective.revealed() && objective.scoredPlayerIDs() != null) {
            playerIDs = objective.scoredPlayerIDs();
        } else if (objective.peekPlayerIDs() != null && !game.isFowMode()) {
            playerIDs = objective.peekPlayerIDs();
        } else {
            return;
        }
        try {
            int numberOfRealPlayers = game.getRealAndEliminatedAndDummyPlayers().size();
            int minimumTokenSpacingToStayInsideBox = numberOfRealPlayers == 0
                    ? 1
                    : spaceForTokens
                                    / game.getRealAndEliminatedAndDummyPlayers().size()
                            + 1;
            int controlTokenSpacing = Math.min(scoreTokenSpacing, minimumTokenSpacingToStayInsideBox);

            for (String playerID : playerIDs) {
                Player player = game.getPlayer(playerID);
                if (player == null) continue;

                boolean convertToGeneric = fog.shouldConvertToGeneric(player);
                String controlID =
                        convertToGeneric ? Mapper.getControlID("gray") : Mapper.getControlID(player.getColor());

                if (controlID.contains("null")) {
                    continue;
                }

                BufferedImage controlTokenImage =
                        ImageHelper.readScaled(ImageResources.commandToken(controlID), controlTokenScale);
                if (objective.isMultiScoring(game) || game.isFowMode()) {
                    PlayerTokens.drawControlToken(
                            graphics, controlTokenImage, player, x, y, convertToGeneric, controlTokenScale);
                    x += controlTokenSpacing;

                } else {
                    int xPosition = x
                            + controlTokenSpacing
                                    * (game.getRealPlayers().indexOf(player)); // TODO: fix cabal at index 0 for pbd1000
                    PlayerTokens.drawControlToken(
                            graphics, controlTokenImage, player, xPosition, y, convertToGeneric, controlTokenScale);
                }
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Error drawing score control token markers", e);
        }
    }

    private static void setColor(Graphics2D graphics, Objective objective) {
        switch (objective.type()) {
            case Stage1 -> {
                if (objective.revealed()) {
                    graphics.setColor(Stage1RevealedColor);
                } else {
                    graphics.setColor(Stage1HiddenColor);
                }
            }
            case Stage2 -> {
                if (objective.revealed()) {
                    graphics.setColor(Stage2RevealedColor);
                } else {
                    graphics.setColor(Stage2HiddenColor);
                }
            }
            case Custom -> graphics.setColor(Color.WHITE);
        }
    }
}
