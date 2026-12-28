package ti4.image.card;

import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.StringHelper;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.ImageUploads;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.turn.TurnMessages;

public final class BannerGenerator {

    private BannerGenerator() {}

    public static void drawFactionBanner(Player player) {
        SupportedLanguage language = Lang.of(player);
        String name = factionName(player, language);
        int turn = player.getInRoundTurnCount();
        String description = language.isEnglish()
                ? player.getFlexibleDisplayName() + "'s " + StringHelper.ordinal(turn) + " turn"
                : TurnMessages.turnStartHeader(player, turn, player.getGame().getRound())
                        .with("player", name)
                        .build(language);
        FileUpload upload = ImageUploads.createFileUpload(
                        BannerImages.faction(player, name, language),
                        player.getFaction() + player.getColor() + "banner")
                .setDescription(description);
        MessageHelper.sendFileUploadToChannel(player.getCorrectChannel(), upload);
    }

    private static String factionName(Player player, SupportedLanguage language) {
        if (language.isEnglish()) return player.bannerName();
        String alias = player.getFaction();
        String field = switch (alias) {
            case "keleresa", "keleresm", "keleresx" -> "shortName";
            default -> "name";
        };
        return Mapper.getLocalizedText().field(ModelType.FACTION, alias, field, player.bannerName(), language);
    }

    public static void drawAgendaBanner(int number, Game game) {
        FileUpload upload =
                ImageUploads.createFileUpload(BannerImages.agenda(number, Lang.of(game)), "agenda" + number + "banner");
        MessageHelper.sendFileUploadToChannel(game.getActionsChannel(), upload);
    }

    public static void drawPhaseBanner(String phase, int round, TextChannel channel) {
        drawPhaseBanner(phase, round, channel, null);
    }

    public static void drawPhaseBanner(String phase, int round, TextChannel channel, String altPhaseName) {
        String label = altPhaseName == null ? phase : altPhaseName;
        SupportedLanguage language = Lang.forChannel(channel);
        String description = Msg.of("image.banner.description")
                .with("phase", label)
                .with("round", round)
                .build(language);
        FileUpload upload = ImageUploads.createFileUpload(
                        BannerImages.phase(phase, round, label, language), phase + round + "banner")
                .setDescription(description);
        MessageHelper.sendFileUploadToChannel(channel, upload);
    }
}
