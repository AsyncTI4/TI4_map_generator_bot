package ti4.service.megagame;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.Player;
import ti4.logging.BotLogger;
import ti4.model.FactionModel;

@UtilityClass
public class MegagameFactionRoles {

    private static final String ROLE_KEY = "megagameFactionRole_";
    private static final int MIN_KEY_LENGTH = 3;

    public static String ping(Game game, List<Player> players) {
        return players.stream().map(player -> mention(game, player)).collect(Collectors.joining(", "));
    }

    private static String mention(Game game, Player player) {
        Role role = roleOf(game, player);
        return role == null ? player.getRepresentation(false, true, true) : role.getAsMention();
    }

    @Nullable
    public static Role roleOf(Game game, Player player) {
        String roleId = game.getStoredValue(ROLE_KEY + player.getFaction());
        if (roleId.isEmpty()) {
            return null;
        }
        Guild guild = game.getGuild();
        return guild == null ? null : guild.getRoleById(roleId);
    }

    public static String bindAll(Game game, String prefix, boolean dryRun) {
        Guild guild = game.getGuild();
        if (guild == null) {
            return "Could not find the server of this game.";
        }
        Map<String, String> roleNames = new LinkedHashMap<>();
        guild.getRoles().forEach(role -> roleNames.put(role.getId(), role.getName()));
        Map<String, List<String>> factionNames = new LinkedHashMap<>();
        game.getRealPlayers().forEach(player -> factionNames.put(player.getFaction(), namesOf(player)));
        Map<String, String> matches = match(factionNames, roleNames, prefix);

        List<String> lines = new ArrayList<>();
        if (dryRun) {
            lines.add("**Dry run, nothing was changed.**");
        }
        List<String> unmatched = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            String roleId = matches.get(player.getFaction());
            if (roleId == null) {
                unmatched.add(player.getFaction());
            } else {
                lines.add(bind(game, player, guild.getRoleById(roleId), dryRun));
            }
        }
        if (!unmatched.isEmpty()) {
            lines.add("No unique `" + prefix + "` role found for: " + String.join(", ", unmatched)
                    + ". Bind them with the `faction` and `role` options.");
        }
        return String.join("\n", lines);
    }

    public static String bind(Game game, Player player, Role role, boolean dryRun) {
        if (role.isPublicRole() || role.isManaged()) {
            return player.getFaction() + ": `" + role.getName() + "` cannot be used as a faction role.";
        }
        Set<String> team = teamOf(player);
        List<Member> missing = team.stream()
                .map(userId -> role.getGuild().getMemberById(userId))
                .filter(Objects::nonNull)
                .filter(member -> !member.getRoles().contains(role))
                .toList();
        List<String> outsiders = role.getGuild().getMembersWithRoles(role).stream()
                .filter(member -> !team.contains(member.getId()))
                .map(Member::getEffectiveName)
                .toList();
        boolean canManage = canManage(role);
        if (!dryRun) {
            game.setStoredValue(ROLE_KEY + player.getFaction(), role.getId());
            if (canManage) {
                missing.forEach(member -> addRole(member, role));
            }
        }

        String line = player.getFaction() + " → " + role.getName();
        if (!missing.isEmpty()) {
            if (!canManage) {
                line += " ⚠️ bot cannot give this role to " + missing.size()
                        + " team members: it needs Manage Roles and a role above it";
            } else {
                line += (dryRun ? " (would give the role to " : " (role given to ") + missing.size() + " team members)";
            }
        }
        if (!canPing(role)) {
            line += " ⚠️ role cannot be pinged: make it mentionable";
        }
        if (!outsiders.isEmpty()) {
            line += " ⚠️ also held by non-team members, who will get this faction's pings: "
                    + String.join(", ", outsiders);
        }
        return line;
    }

    public static void giveRoleToTeamMate(Game game, Player seat, String userId) {
        Role role = roleOf(game, seat);
        if (role == null || !canManage(role)) {
            return;
        }
        Member member = role.getGuild().getMemberById(userId);
        if (member != null && !member.getRoles().contains(role)) {
            addRole(member, role);
        }
    }

    public static void takeRoleFromFormerTeamMate(Game game, Player seat, String userId) {
        Role role = roleOf(game, seat);
        if (role == null || teamOf(seat).contains(userId) || !canManage(role)) {
            return;
        }
        Member member = role.getGuild().getMemberById(userId);
        if (member != null && member.getRoles().contains(role)) {
            role.getGuild().removeRoleFromMember(member, role).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static void addRole(Member member, Role role) {
        role.getGuild().addRoleToMember(member, role).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static boolean canManage(Role role) {
        Member self = role.getGuild().getSelfMember();
        return self.hasPermission(Permission.MANAGE_ROLES) && self.canInteract(role);
    }

    private static boolean canPing(Role role) {
        return role.isMentionable()
                || role.getGuild().getSelfMember().hasPermission(Permission.MESSAGE_MENTION_EVERYONE);
    }

    private static Set<String> teamOf(Player player) {
        Set<String> team = new LinkedHashSet<>();
        if (player.getUserID() != null) {
            team.add(player.getUserID());
        }
        team.addAll(player.getTeamMateIDs());
        return team;
    }

    private static List<String> namesOf(Player player) {
        FactionModel model = player.getFactionModel();
        if (model == null) {
            return List.of(player.getFaction());
        }
        return Stream.of(player.getFaction(), model.getShortName(), model.getFactionName())
                .filter(Objects::nonNull)
                .toList();
    }

    static Map<String, String> match(
            Map<String, List<String>> namesByFaction, Map<String, String> roleNameById, String prefix) {
        String prefixKey = key(prefix);
        Map<String, String> roleKeyById = new LinkedHashMap<>();
        roleNameById.forEach((id, name) -> {
            String roleKey = key(name);
            if (roleKey.startsWith(prefixKey) && roleKey.length() - prefixKey.length() >= MIN_KEY_LENGTH) {
                roleKeyById.put(id, roleKey.substring(prefixKey.length()));
            }
        });

        Map<String, Claim> claims = new LinkedHashMap<>();
        namesByFaction.forEach((faction, names) -> {
            Claim claim = claimFor(names, roleKeyById);
            if (claim != null) {
                claims.put(faction, claim);
            }
        });

        Map<String, String> matches = new LinkedHashMap<>();
        claims.forEach((faction, claim) -> {
            if (winsRole(claim, faction, claims)) {
                matches.put(faction, claim.roleId());
            }
        });
        return matches;
    }

    @Nullable
    private static Claim claimFor(List<String> names, Map<String, String> roleKeyById) {
        List<String> factionKeys = names.stream()
                .map(MegagameFactionRoles::factionKey)
                .filter(factionKey -> factionKey.length() >= MIN_KEY_LENGTH)
                .distinct()
                .toList();
        List<String> exact = new ArrayList<>();
        List<String> loose = new ArrayList<>();
        roleKeyById.forEach((id, roleKey) -> {
            if (factionKeys.contains(roleKey)) {
                exact.add(id);
            } else if (factionKeys.stream()
                    .anyMatch(factionKey -> factionKey.contains(roleKey) || roleKey.startsWith(factionKey))) {
                loose.add(id);
            }
        });
        if (exact.size() == 1) {
            return new Claim(exact.getFirst(), true);
        }
        if (exact.isEmpty() && loose.size() == 1) {
            return new Claim(loose.getFirst(), false);
        }
        return null;
    }

    private static boolean winsRole(Claim claim, String faction, Map<String, Claim> claims) {
        List<Map.Entry<String, Claim>> rivals = claims.entrySet().stream()
                .filter(entry -> !entry.getKey().equals(faction))
                .filter(entry -> entry.getValue().roleId().equals(claim.roleId()))
                .toList();
        if (rivals.isEmpty()) {
            return true;
        }
        return claim.exact()
                && rivals.stream().noneMatch(entry -> entry.getValue().exact());
    }

    private static String factionKey(String name) {
        return key(name.replaceFirst("(?i)^the\\s+", ""));
    }

    private static String key(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    private record Claim(String roleId, boolean exact) {}
}
