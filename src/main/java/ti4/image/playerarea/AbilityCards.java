package ti4.image.playerarea;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import ti4.game.Player;
import ti4.i18n.ModelType;
import ti4.image.draw.FactionIcons;
import ti4.image.draw.Strokes;
import ti4.image.draw.VerticalText;
import ti4.image.io.Fonts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.logging.BotLogger;
import ti4.model.AbilityModel;
import ti4.model.Mapper;

final class AbilityCards {

    private static final int CARD_STEP = 48;
    private static final Map<String, String> CARD_IMAGES = Map.of(
            "grace", "pa_ds_edyn_grace",
            "policy_the_people_connect", "pa_ds_olra_policy_cpos",
            "policy_the_people_control", "pa_ds_olra_policy_cneg",
            "policy_the_environment_preserve", "pa_ds_olra_policy_hpos",
            "policy_the_environment_plunder", "pa_ds_olra_policy_hneg",
            "policy_the_economy_empower", "pa_ds_olra_policy_ipos",
            "policy_the_economy_exploit", "pa_ds_olra_policy_ineg");
    private static final Map<String, String> POLICY_TRAIT_ICONS = Map.of(
            "policy_the_people_connect", "pc_attribute_cultural.png",
            "policy_the_people_control", "pc_attribute_cultural.png",
            "policy_the_environment_preserve", "pc_attribute_hazardous.png",
            "policy_the_environment_plunder", "pc_attribute_hazardous.png",
            "policy_the_economy_empower", "pc_attribute_industrial.png",
            "policy_the_economy_exploit", "pc_attribute_industrial.png");
    private static final int POLICY_SIGN_TOP = 114;
    private static final Comparator<String> BY_NAME = (ability1, ability2) -> Mapper.getAbility(ability1)
            .getName()
            .compareToIgnoreCase(Mapper.getAbility(ability2).getName());

    private AbilityCards() {}

    static int draw(PlayerAreaContext ctx, Player player, int x, int y) {
        if (player.getAbilities().isEmpty()) {
            return x;
        }
        ctx.g2().setStroke(Strokes.STROKE_2);
        List<String> allAbilities = new ArrayList<>(player.getAbilities());
        allAbilities.sort(BY_NAME);

        int deltaX = 0;
        boolean addedAbilities = false;
        for (String abilityID : allAbilities) {
            if (drawAbility(ctx, player, abilityID, x + deltaX, y)) {
                deltaX += CARD_STEP;
                addedAbilities = true;
            }
        }
        return x + deltaX + (addedAbilities ? 20 : 0);
    }

    private static boolean drawAbility(PlayerAreaContext ctx, Player player, String abilityID, int x, int y) {
        Graphics2D g2 = ctx.g2();
        boolean isExhaustedLocked = player.getExhaustedAbilities().contains(abilityID);
        g2.setColor(isExhaustedLocked ? Color.GRAY : Color.WHITE);

        AbilityModel abilityModel = Mapper.getAbility(abilityID);
        if (abilityModel == null) {
            BotLogger.error("Ability null: " + abilityID);
            return false;
        }
        String cardImage = CARD_IMAGES.get(abilityID);
        boolean translated = !abilityModel.getShortName().equals(localizedShortName(ctx, abilityModel));
        if (cardImage != null && !translated) {
            String fileName = cardImage + (isExhaustedLocked ? "_exh" : "_rdy") + ".png";
            BufferedImage image = ImageHelper.read(ImageResources.playerArea(fileName));
            g2.drawImage(image, x, y, null);
        } else if (POLICY_TRAIT_ICONS.containsKey(abilityID)) {
            drawTranslatedPolicy(ctx, abilityModel, x, y);
        } else {
            String iconFaction = ctx.game().isLiberationC4Mode() && "ghost".equals(abilityModel.getFaction())
                    ? "redcreuss"
                    : abilityModel.getFaction();
            FactionIcons.drawFaction(g2, iconFaction, x - 1, y, 42, 42);
            drawName(ctx, abilityModel, x, y);
        }
        CardRect.draw(ctx, x - 2, y - 2, CardRect.WIDTH, CardRect.HEIGHT, abilityModel);
        return true;
    }

    private static void drawTranslatedPolicy(PlayerAreaContext ctx, AbilityModel policy, int x, int y) {
        Graphics2D g2 = ctx.g2();
        String traitIcon = ImageResources.planetCard(POLICY_TRAIT_ICONS.get(policy.getAlias()));
        g2.drawImage(ImageHelper.readScaled(traitIcon, 36, 36), x + 2, y, null);
        drawPolicySign(g2, CARD_IMAGES.get(policy.getAlias()), x, y);
        String effect = policyEffect(localizedShortName(ctx, policy));
        VerticalText.drawFitted(g2, effect, x + 8, y + POLICY_SIGN_TOP, 100, 30, Fonts.ti(18));
    }

    private static void drawPolicySign(Graphics2D g2, String cardImage, int x, int y) {
        BufferedImage card = ImageHelper.read(ImageResources.playerArea(cardImage + "_rdy.png"));
        if (card == null) return;
        BufferedImage sign = card.getSubimage(0, POLICY_SIGN_TOP, card.getWidth(), card.getHeight() - POLICY_SIGN_TOP);
        g2.drawImage(sign, x, y + POLICY_SIGN_TOP, null);
    }

    private static String policyEffect(String policyName) {
        return policyName
                .substring(policyName.lastIndexOf(':') + 1)
                .replaceAll("[➕➖]", "")
                .strip();
    }

    static String localizedShortName(PlayerAreaContext ctx, AbilityModel ability) {
        return Mapper.getLocalizedText()
                .shortName(ModelType.ABILITY, ability.getAlias(), ability.getShortName(), ctx.language());
    }

    static void drawName(PlayerAreaContext ctx, AbilityModel ability, int x, int y) {
        Graphics2D g2 = ctx.g2();
        String english = ability.getShortName();
        String name = localizedShortName(ctx, ability);
        boolean shrink = ability.getShrinkName();
        Font font = Fonts.ti(shrink ? 16 : 18);
        if (english.equals(name)) {
            g2.setFont(font);
            VerticalText.drawOneOrTwoLines(g2, english, x + (shrink ? 9 : 7), y + 144, 130);
        } else {
            VerticalText.drawFitted(g2, name, x, y + 144, 130, CARD_STEP - 2, font);
        }
    }
}
