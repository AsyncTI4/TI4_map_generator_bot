package ti4.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.model.Source.ComponentSource;
import ti4.testUtils.BaseTi4Test;

class AgendaModelTest extends BaseTi4Test {
    private AgendaModel agendaModel = new AgendaModel();

    @BeforeEach
    void setup() {
        agendaModel = new AgendaModel();
    }

    // Works on a copy: Mapper's models are shared by every test in the run, and changing the real Ixthian Artifact's
    // alias here made DataOverlayTest reject the Russian "artifact" overlay whenever this test ran first.
    @Test
    void testIsValid() {
        AgendaModel ixthian = copyOf(Mapper.getAgenda("artifact"));
        assertTrue(ixthian.isValid());

        ixthian.setAlias("testAlias");
        assertTrue(ixthian.isValid());

        ixthian.setName("testName");
        assertTrue(ixthian.isValid());

        ixthian.setCategory("agenda");
        ixthian.setCategoryDescription("testFaction");
        assertTrue(ixthian.isValid());

        ixthian.setType("testType");
        assertTrue(ixthian.isValid());

        ixthian.setText1("testText1");
        assertTrue(ixthian.isValid());

        ixthian.setSource(ComponentSource.testsource);
        assertTrue(ixthian.isValid());
    }

    @Test
    void testValidateCategory() {
        agendaModel.setCategory("faction");
        agendaModel.setCategoryDescription("testFaction");
        assertFalse(agendaModel.isValid());

        agendaModel.setCategory("event");
        agendaModel.setCategoryDescription("immediate");
        assertFalse(agendaModel.isValid());

        agendaModel.setCategory("event");
        agendaModel.setCategoryDescription("permanent");
        assertFalse(agendaModel.isValid());

        agendaModel.setCategory("event");
        agendaModel.setCategoryDescription("temporary");
        assertFalse(agendaModel.isValid());

        agendaModel.setCategory("testCategory");
        assertFalse(agendaModel.isValid());
    }

    @Test
    void testSearchTags() {
        List<String> searchTags = new ArrayList<>();
        searchTags.add("testTag1");
        searchTags.add("testTag2");
        agendaModel.setSearchTags(searchTags);
        assertEquals(searchTags, agendaModel.getSearchTags());
    }

    private static AgendaModel copyOf(AgendaModel original) {
        AgendaModel copy = new AgendaModel();
        copy.setAlias(original.getAlias());
        copy.setName(original.getName());
        copy.setType(original.getType());
        copy.setTarget(original.getTarget());
        copy.setText1(original.getText1());
        copy.setText2(original.getText2());
        copy.setNotes(original.getNotes());
        copy.setForEmoji(original.getForEmoji());
        copy.setAgainstEmoji(original.getAgainstEmoji());
        copy.setMapText(original.getMapText());
        copy.setImageURL(original.getImageURL());
        copy.setSource(original.getSource());
        copy.setSearchTags(new ArrayList<>(original.getSearchTags()));
        return copy;
    }
}
