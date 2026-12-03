package ti4.discord.interactions.buttons.ids;

import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;

public final class EnvoyRiderIds {

    private static final String MARKER = "envoy~";

    private EnvoyRiderIds() {}

    public static String format(String leaderId) {
        return MARKER + leaderId;
    }

    public static String riderName(String reference) {
        if (reference == null || !reference.startsWith(MARKER)) {
            return reference;
        }
        LeaderModel leader = Mapper.getLeader(reference.substring(MARKER.length()));
        FactionModel faction = leader == null ? null : Mapper.getFaction(leader.getFaction());
        return faction == null ? reference : faction.getShortName() + " Envoy";
    }
}
