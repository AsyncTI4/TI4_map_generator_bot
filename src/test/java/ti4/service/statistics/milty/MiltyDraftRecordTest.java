package ti4.service.statistics.milty;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.model.MapTemplateModel;
import ti4.model.MapTemplateModel.MapTemplateTile;
import ti4.service.statistics.milty.MiltyDraftRecord.Pick;

class MiltyDraftRecordTest {

    private static final String SLICES = "19,20,21,22,23;41,24,27,28,29;42,30,31,32,33";

    @Test
    void aFinishedDraftGivesEachPlayerTheirSliceAndSeat() {
        MiltyDraftRecord record = MiltyDraftRecord.parse(SLICES + "|sol,hacan,xxcha|u1,u2|sol,B,2;hacan,C,1|6pStandard")
                .orElseThrow();

        assertThat(record.slices()).hasSize(3);
        assertThat(record.slices().get(1)).containsExactly("41", "24", "27", "28", "29");
        assertThat(record.picksByUserId())
                .containsEntry("u1", new Pick("sol", 1, 2))
                .containsEntry("u2", new Pick("hacan", 2, 1));
        assertThat(record.templateAlias()).isEqualTo("6pStandard");
        assertThat(record.isRandomSetup()).isFalse();
    }

    @Test
    void unusableSavesAreRejected() {
        // What a never-used or emptied manager writes, a legacy 6-field save, and a draft still in progress.
        assertThat(MiltyDraftRecord.parse("null")).isEmpty();
        assertThat(MiltyDraftRecord.parse("||||null")).isEmpty();
        assertThat(MiltyDraftRecord.parse(SLICES + "|sol|u1|sol,A,1|msgs|6pStandard"))
                .isEmpty();
        assertThat(MiltyDraftRecord.parse(SLICES + "|sol,hacan|u1,u2|sol,A,1;hacan,null,2|null"))
                .isEmpty();
        // Two players on the same seat, and a slice letter past the last slice.
        assertThat(MiltyDraftRecord.parse(SLICES + "|sol,hacan|u1,u2|sol,A,1;hacan,B,1|null"))
                .isEmpty();
        assertThat(MiltyDraftRecord.parse(SLICES + "|sol|u1|sol,D,1|null")).isEmpty();
    }

    @Test
    void aRandomSetupDealsExactlyOneSlicePerPlayer() {
        MiltyDraftRecord record = MiltyDraftRecord.parse("19,20;41,24|sol,hacan|u1,u2|sol,A,1;hacan,B,2|null")
                .orElseThrow();

        assertThat(record.isRandomSetup()).isTrue();
        assertThat(record.templateAlias()).isNull();
    }

    @Test
    void theFlankingSeatFollowsTheHomesAroundTheTableNotTheSeatNumbers() {
        // Seat 2 sits opposite seat 1 here, so the ring order is 1, 3, 2, 4. With no 5th-tile positions in the
        // template, the flanking seat is the previous one around the table.
        MapTemplateModel template = new MapTemplateModel();
        template.setTemplateTiles(List.of(home(1, "301"), home(2, "307"), home(3, "304"), home(4, "313")));

        assertThat(MiltySeatRing.seatsAroundTheTable(4, template)).containsExactly(1, 3, 2, 4);
        assertThat(MiltySeatRing.flankingSeat(1, 4, template, 3)).isEqualTo(4);
        assertThat(MiltySeatRing.flankingSeat(2, 4, template, 3)).isEqualTo(3);
        // Without a template, seats are taken to sit in number order.
        assertThat(MiltySeatRing.flankingSeat(1, 4, null, 3)).isEqualTo(4);
    }

    private static MapTemplateTile home(int seat, String position) {
        MapTemplateTile tile = new MapTemplateTile();
        tile.setPlayerNumber(seat);
        tile.setHome(true);
        tile.setPos(position);
        return tile;
    }
}
