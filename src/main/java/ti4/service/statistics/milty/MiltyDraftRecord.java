package ti4.service.statistics.milty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public record MiltyDraftRecord(List<List<String>> slices, Map<String, Pick> picksByUserId, String templateAlias) {

    private static final int FIELD_COUNT = 5;
    private static final String UNPICKED = "null";

    public record Pick(String faction, int sliceIndex, int seat) {}

    public static Optional<MiltyDraftRecord> parse(String raw) {
        if (StringUtils.isBlank(raw)) return Optional.empty();
        String[] fields = raw.split("\\|", -1);
        if (fields.length != FIELD_COUNT) return Optional.empty();

        List<List<String>> slices = parseSlices(fields[0]);
        List<String> userIds = splitNonBlank(fields[2], ",");
        List<String> picks = splitNonBlank(fields[3], ";");
        if (slices.isEmpty() || userIds.isEmpty() || picks.size() != userIds.size()) return Optional.empty();

        Map<String, Pick> picksByUserId = new LinkedHashMap<>();
        Set<Integer> takenSlices = new HashSet<>();
        Set<Integer> takenSeats = new HashSet<>();
        for (int i = 0; i < userIds.size(); i++) {
            Pick pick = parsePick(picks.get(i), slices.size(), userIds.size());
            if (pick == null || !takenSlices.add(pick.sliceIndex()) || !takenSeats.add(pick.seat())) {
                return Optional.empty();
            }
            picksByUserId.put(userIds.get(i), pick);
        }
        String template = UNPICKED.equals(fields[4]) || fields[4].isBlank() ? null : fields[4];
        return Optional.of(new MiltyDraftRecord(slices, picksByUserId, template));
    }

    public boolean isRandomSetup() {
        return slices.size() <= picksByUserId.size();
    }

    private static List<List<String>> parseSlices(String field) {
        List<List<String>> slices = new ArrayList<>();
        for (String slice : splitNonBlank(field, ";")) {
            List<String> tiles = splitNonBlank(slice, ",");
            if (tiles.isEmpty()) return List.of();
            slices.add(tiles);
        }
        return slices;
    }

    private static Pick parsePick(String raw, int sliceCount, int playerCount) {
        String[] parts = raw.split(",", -1);
        if (parts.length != 3 || Arrays.asList(parts).contains(UNPICKED)) return null;
        if (parts[1].length() != 1) return null;
        int sliceIndex = parts[1].charAt(0) - 'A';
        if (sliceIndex < 0 || sliceIndex >= sliceCount) return null;
        if (!StringUtils.isNumeric(parts[2]) || parts[2].length() > 2) return null;
        int seat = Integer.parseInt(parts[2]);
        if (seat < 1 || seat > playerCount) return null;
        return new Pick(parts[0], sliceIndex, seat);
    }

    private static List<String> splitNonBlank(String value, String separator) {
        return Arrays.stream(value.split(separator))
                .map(String::strip)
                .filter(part -> !part.isEmpty())
                .toList();
    }
}
