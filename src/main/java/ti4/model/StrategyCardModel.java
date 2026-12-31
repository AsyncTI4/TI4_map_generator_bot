package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.ResourceHelper;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.CardEmojis;

@Data
public class StrategyCardModel implements ModelInterface, EmbeddableModel {

    private String id;
    private int initiative; // 0 though integer max
    private String group; // used for grouped SC games (pbd100 style)
    private String name;
    private List<String> primaryTexts;
    private List<String> secondaryTexts;
    private String notes;
    private String botSCAutomationID; // ID of another SCModel to use the automation/button suite of
    private String imageFileName;
    private String flavourText;
    private String colourHexCode;
    private String imageURL;
    private ComponentSource source;

    @Override
    public boolean isValid() {
        return id != null
                && name != null
                && initiative >= 0
                && primaryTexts != null
                && secondaryTexts != null
                && source != null;
    }

    public String getNameRepresentation() {
        return CardEmojis.getSCFrontFromInteger(initiative) + " _" + name + "_ " + source.emoji();
    }

    @Override
    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.STRATEGY_CARD, id, "name", name, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID) {
        return getRepresentationEmbed(includeID, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();
        StringBuilder sb = new StringBuilder();

        // TITLE
        String sourceEmoji = source.emoji().toString();
        String displayName = localizedName(language);
        String title;
        if (name.equals(displayName)) {
            title = String.valueOf(getEmojiWordRepresentation()) + sourceEmoji;
        } else {
            title = localizedTitle(displayName, MessageEmbed.TITLE_MAX_LENGTH - sourceEmoji.length()) + sourceEmoji;
        }
        eb.setTitle(title);

        // PRIMARY
        Texts texts = Texts.getBean();
        eb.addField(
                texts.format("data_vocab.strategy.primary", null, language), getPrimaryTextFormatted(language), false);

        // SECONDARY
        eb.addField(
                texts.format("data_vocab.strategy.secondary", null, language),
                getSecondaryTextFormatted(language),
                false);

        // FLAVOUR
        if (getFlavourText().isPresent()) {
            eb.addField("", getFlavourText().get(), false);
        }

        // COLOR
        eb.setColor(Color.decode(getColourHexCode()));

        // FOOTER
        if (includeID && !language.isEnglish()) {
            eb.setFooter(Msg.of("common.embed.source")
                    .with("id", id)
                    .with("source", String.valueOf(source))
                    .build(language));
        } else if (includeID) {
            sb = new StringBuilder();
            sb.append("ID: ").append(id).append("  source: ").append(source.toString());
            if (!id.equals(getBotSCAutomationID())) {
                sb.append("\nUses automation of SCID: ").append(getBotSCAutomationID());
            }
            eb.setFooter(sb.toString());
        }
        return eb.build();
    }

    private List<String> localizedTexts(String field, List<String> english, SupportedLanguage language) {
        String translated = Mapper.getLocalizedText().field(ModelType.STRATEGY_CARD, id, field, null, language);
        return translated == null ? english : List.of(translated.split("\n"));
    }

    @JsonIgnore
    private String getPrimaryTextFormatted(SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();
        for (String s : localizedTexts("primary", primaryTexts, language)) {
            sb.append("- ").append(s).append('\n');
        }
        return sb.toString();
    }

    @JsonIgnore
    private String getSecondaryTextFormatted(SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();
        for (String s : localizedTexts("secondary", secondaryTexts, language)) {
            sb.append("- ").append(s).append('\n');
        }
        return sb.toString();
    }

    @Override
    public boolean search(String searchString) {
        return id.contains(searchString)
                || name.contains(searchString)
                || source.toString().contains(searchString);
    }

    @Override
    public String getAutoCompleteName() {
        return initiative + " " + name + " (" + id + ") [" + source.toString() + "]";
    }

    @Override
    public String getAlias() {
        return id;
    }

    public Optional<String> getGroup() {
        return Optional.ofNullable(group);
    }

    private Optional<String> getFlavourText() {
        return Optional.ofNullable(flavourText);
    }

    public Color getColour() {
        return Color.decode(getColourHexCode());
    }

    private String getColourHexCode() {
        if (colourHexCode == null && id.equals(getBotSCAutomationID())) {
            return "#ffffff";
        } else if (colourHexCode == null) {
            if (Mapper.getStrategyCard(getBotSCAutomationID()) == null
                    || Mapper.getStrategyCard(getBotSCAutomationID()).getColourHexCode() == null) {
                return "#ffffff";
            }
            return Mapper.getStrategyCard(getBotSCAutomationID()).getColourHexCode();
        }
        return Optional.of(colourHexCode).orElse("#ffffff");
    }

    /**
     * SC ID used for automation - buttons/resolving/etc.
     * Example: You have a Homebrew Leadership on Initiative 3 (instead of 1),
     * but it can safely use the normal Leadership buttons.
     * Then set botSCAutomationID = "pok1leadership".
     */
    public String getBotSCAutomationID() {
        return Optional.ofNullable(botSCAutomationID).orElse(id);
    }

    public boolean usesAutomationForSCID(String scID) {
        return getBotSCAutomationID().equals(scID);
    }

    public boolean hasImageFile() {
        return imageFileName != null && getImageFilePath() != null;
    }

    public String getImageFilePath() {
        return ResourceHelper.getResourceFromFolder("strat_cards/", imageFileName + ".png");
    }

    @Nullable
    public String getLocalizedImageFilePath(SupportedLanguage language) {
        if (imageFileName == null || language.isEnglish() || language == SupportedLanguage.PSEUDO) {
            return null;
        }
        return ResourceHelper.getResourceFromFolder("strat_cards/" + language.tag() + "/", imageFileName + ".png");
    }

    @Deprecated
    public String getImageUrl() {
        return imageURL;
    }

    public String getImageFileUrl() {
        String urlBase =
                "https://cdn.statically.io/gh/AsyncTI4/TI4_map_generator_bot/master/src/main/resources/strat_cards/";
        if (hasImageFile()) {
            return urlBase + imageFileName + ".png";
        } else {
            return urlBase + "sadFace.png";
        }
    }

    public String getEmojiWordRepresentation(SupportedLanguage language) {
        String displayName = localizedName(language);
        return name.equals(displayName)
                ? getEmojiWordRepresentation()
                : localizedTitle(displayName, MessageEmbed.TITLE_MAX_LENGTH);
    }

    private String localizedTitle(String displayName, int limit) {
        String prefix = CardEmojis.getSCFrontFromInteger(initiative) + " **";
        int nameLimit = limit - prefix.length() - 2;
        return prefix + StringUtils.abbreviate(displayName, nameLimit) + "**";
    }

    @Nullable
    public String getEmojiWordRepresentation() {
        if ("monuments4construction".equals(id)) {
            return CardEmojis.SC4Mention();
        }
        if ("monumentstf4".equals(id)) {
            return CardEmojis.TFSC4Mention();
        }
        switch (source) {
            case pok, base, thunders_edge, codex1 -> {
                return switch (initiative) {
                    case 1 -> CardEmojis.SC1Mention();
                    case 2 -> CardEmojis.SC2Mention();
                    case 3 -> CardEmojis.SC3Mention();
                    case 4 -> CardEmojis.SC4Mention();
                    case 5 -> CardEmojis.SC5Mention();
                    case 6 -> CardEmojis.SC6Mention();
                    case 7 -> CardEmojis.SC7Mention();
                    case 8 -> CardEmojis.SC8Mention();
                    default -> null;
                };
            }
            case twilights_fall -> {
                return switch (initiative) {
                    case 1 -> CardEmojis.TFSC1Mention();
                    case 2 -> CardEmojis.TFSC2Mention();
                    case 3 -> CardEmojis.TFSC3Mention();
                    case 4 -> CardEmojis.TFSC4Mention();
                    case 5 -> CardEmojis.TFSC5Mention();
                    case 6 -> CardEmojis.TFSC6Mention();
                    case 7 -> CardEmojis.TFSC7Mention();
                    case 8 -> CardEmojis.TFSC8Mention();
                    default -> null;
                };
            }
            default -> {
                return "**SC" + initiative + "[" + name + "]**";
            }
        }
    }
}
