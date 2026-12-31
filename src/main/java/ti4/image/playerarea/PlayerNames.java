package ti4.image.playerarea;

import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ImageLabels;
import ti4.model.ColorModel;
import ti4.model.Mapper;
import ti4.service.user.AFKService;

final class PlayerNames {

    private PlayerNames() {}

    static String factionDisplayName(Player player, SupportedLanguage language) {
        StringBuilder text = new StringBuilder();
        if (player.getDisplayName() != null && !"null".equalsIgnoreCase(player.getDisplayName())) {
            text.append("[").append(player.getDisplayName()).append("]");
        } else if (player.getFactionModel() == null) {
            text.append("[").append(StringUtils.capitalize(player.getFaction())).append("]");
        } else {
            String english = player.getFactionModel().getShortName();
            text.append("[")
                    .append(ImageLabels.factionShortName(player, english, language))
                    .append("]");
        }

        ColorModel colorModel = Mapper.getColor(player.getColor());
        if (colorModel != null && !text.isEmpty())
            text.append(" (").append(player.getColorDisplayName()).append(")");
        return text.toString();
    }

    static String discordName(Game game, Player player, String userID) {
        String afk = AFKService.userIsAFK(userID) ? " " + ImageLabels.afkAside(Lang.of(game)) : "";
        try {
            User user = JdaService.jda.getUserById(userID);
            Member member = game.getGuild().getMember(user);
            if (member == null) {
                member = JdaService.guildPrimary.getMember(user);
            }

            if (member != null) return member.getEffectiveName() + afk;
            return user.getEffectiveName() + afk;
        } catch (Exception _) {
        }
        return player.getUserName() + afk;
    }
}
