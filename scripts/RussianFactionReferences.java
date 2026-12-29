// From the project root: jbang scripts/RussianFactionReferences.java [path/to/data/i18n/ru]
// Use the Russian overlays including homebrew_discordant_stars.json from #6501.
//DEPS com.fasterxml.jackson.core:jackson-databind:2.19.2
//DEPS com.github.usefulness:webp-imageio:0.11.0
// The pipe-delimited summaries follow factionTech order. Separate ability bullets with " / ".
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

public class RussianFactionReferences {
    static final Path ROOT = Path.of("src/main/resources");
    static final Path CARDS = ROOT.resolve("quick_reference");
    static final ObjectMapper JSON = new ObjectMapper();
    static final Map<String, JsonNode> tech = models("technologies", "pok", "te_techs", "ds");
    static final Map<String, JsonNode> breakthroughs = models("breakthroughs", "te_breakthroughs");
    static final Map<String, String> names = new HashMap<>();
    static final Map<String, String> files = Map.of("dihmohn", "dimohn", "lanefir", "lanfir");
    static final Map<String, String> icons =
            Map.of("R", "Warfare", "B", "Propulsion", "G", "Biotic", "Y", "Cybernetic");
    static final List<String> unitOrder = List.of("ws", "fs", "dn", "cv", "cr", "dd", "ff", "inf", "mech", "sd", "pds");
    static final List<String> units = List.of(
            "warsun",
            "flagship",
            "dreadnought",
            "carrier",
            "cruiser",
            "destroyer",
            "fighter",
            "infantry",
            "mech",
            "spacedock",
            "pds");
    static final Color INK = new Color(0x112334), DARK = new Color(0x0c1c2e), PALE = new Color(0xdfe9ef);
    static final int W = 1560, H = 1000;
    final BufferedImage card = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    final Graphics2D g = card.createGraphics();
    final JsonNode faction;
    final String alias;
    final String[] copy;
    final Color accent;
    final Color highlight;

    static JsonNode read(Path path) {
        try {
            return JSON.readTree(path.toFile());
        } catch (IOException e) {
            throw new IllegalStateException(path.toString(), e);
        }
    }

    static Map<String, JsonNode> models(String type, String... sets) {
        Map<String, JsonNode> models = new TreeMap<>();
        for (String set : sets) {
            for (JsonNode model : read(ROOT.resolve("data/" + type + "/" + set + ".json"))) {
                models.put(model.get("alias").asText(), model);
            }
        }
        return models;
    }

    public static void main(String[] args) throws IOException {
        Path ru = args.length == 0 ? ROOT.resolve("data/i18n/ru") : Path.of(args[0]);
        for (String type : List.of("factions", "technologies", "planets", "units", "breakthroughs")) {
            for (String source : List.of("component-names", "homebrew_discordant_stars")) {
                read(ru.resolve(type + "/" + source + ".json"))
                        .properties()
                        .forEach(entry -> names.put(
                                type + "/" + entry.getKey(),
                                entry.getValue().path("name").asText()));
            }
        }
        Map<String, String[]> summaries = new HashMap<>();
        var lines = Files.readAllLines(Path.of("scripts/faction-reference-ru.psv"));
        for (String line : lines.subList(1, lines.size())) {
            String[] row = line.split("\\|", -1);
            if (row.length != 12 || summaries.put(row[0], row) != null) throw new IllegalArgumentException(row[0]);
        }
        Files.createDirectories(CARDS.resolve("ru"));
        var factions = models("factions", "base", "pok", "keleres", "te_factions", "ds");
        for (var entry : factions.entrySet()) {
            String id = entry.getKey();
            String key = id.startsWith("keleres") ? "keleres" : id;
            var reference =
                    new RussianFactionReferences(entry.getValue(), Objects.requireNonNull(summaries.get(key), id));
            reference.render();
        }
        System.out.println("Rendered " + factions.size() + " cards");
    }

    static String name(String type, String id) {
        String key = type + "/" + id;
        String s = names.get(key);
        if (s == null || s.isBlank()) throw new IllegalArgumentException(key);
        return s;
    }

    RussianFactionReferences(JsonNode faction, String[] copy) throws IOException {
        this.faction = faction;
        this.copy = copy.clone();
        alias = faction.get("alias").asText();
        if (alias.startsWith("keleres")) {
            String[] heroes = copy[5].split(" / ");
            this.copy[5] = switch (alias) {
                case "keleresa" -> heroes[0];
                case "keleresm" -> heroes[1];
                case "keleresx" -> heroes[2];
                default -> throw new IllegalArgumentException(alias);
            };
        }
        String art = files.getOrDefault(alias, alias);
        BufferedImage original =
                ImageIO.read(CARDS.resolve("TE/" + art + ".png").toFile());
        boolean ds = original.getWidth() == 700;
        if (ds != copy[8].isEmpty()) throw new IllegalArgumentException(alias);
        float[] hsb = new float[3];
        Color sample = new Color(original.getRGB(ds ? 125 : 143, ds ? 183 : 195));
        Color.RGBtoHSB(sample.getRed(), sample.getGreen(), sample.getBlue(), hsb);
        float hue = hsb[1] < .2 ? .56f : hsb[0];
        accent = Color.getHSBColor(hue, .72f, .39f);
        highlight = Color.getHSBColor(hue, .48f, 1f);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        fill(DARK, 0, 0, W, H);
        g.setPaint(new GradientPaint(310, 0, accent, 1210, 125, DARK));
        g.fillRect(310, 0, W - 310, 125);
        int left = ds ? 1 : 19;
        g.drawImage(original, 0, 0, 310, 300, left, 0, left + (ds ? 161 : 165), ds ? 156 : 160, null);
        var emblem = ImageIO.read(ROOT.resolve("factions/" + alias + ".png").toFile());
        g.drawImage(emblem, W - 134, 7, 107, 107, null);
        fill(highlight, 310, 121, W - 310, 4);
        line(name("factions", alias).toUpperCase(Locale.ROOT), 340, 12, 1060, 51, true, Color.WHITE);
        line(copy[1], 342, 76, 1060, 29, false, Color.WHITE);
    }

    void fill(Color c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    Font font(int size, boolean bold) {
        return new Font("Arial", bold ? Font.BOLD : Font.PLAIN, size);
    }

    void line(String text, int x, int y, int width, int size, boolean bold, Color color) {
        while (g.getFontMetrics(font(size, bold)).stringWidth(text) > width) size--;
        if (size < 17) throw new IllegalArgumentException(alias + " too long: " + text);
        g.setFont(font(size, bold));
        g.setColor(color);
        g.drawString(text, x, y + g.getFontMetrics().getAscent());
    }

    void paragraph(String text, int x, int y, int width, int height, int size) {
        for (; size >= 20; size--) {
            FontMetrics fm = g.getFontMetrics(font(size, false));
            List<String> lines = new ArrayList<>();
            String row = "";
            for (String word : text.split(" ")) {
                String next = row.isEmpty() ? word : row + " " + word;
                if (fm.stringWidth(next) > width) {
                    lines.add(row);
                    next = word;
                }
                row = next;
            }
            lines.add(row);
            if (lines.size() * (size + 4) > height) continue;
            for (String s : lines) {
                line(s, x, y, width, size, false, INK);
                y += size + 4;
            }
            return;
        }
        throw new IllegalArgumentException(alias + " overflow: " + text);
    }

    void icon(String path, int x, int y, int size) throws IOException {
        var icon = ImageIO.read(ROOT.resolve("emojis/" + path + ".png").toFile());
        g.drawImage(icon, x, y, size, size, null);
    }

    void techIcon(String type, int x, int y) throws IOException {
        for (String color : icons.values()) {
            if (color.equalsIgnoreCase(type)) icon("tech/" + color + "Tech", x, y, 28);
        }
    }

    void startingTech() throws IOException {
        String special = switch (copy[0]) {
            case "deepwrought" -> "При подготовке дважды исследуйте технологию.";
            case "keleres" -> "Выберите 2 разные начальные технологии других игроков.";
            case "winnu" -> "Выберите 1 технологию без требований.";
            case "edyn" -> "Выберите 3 технологии разных цветов без требований.";
            case "kjalengard" -> "Выберите 1 нефракционное улучшение отряда.";
            case "sardakk" -> "Нет начальных технологий.";
            case "obsidian" -> "Вы вступаете в игру вместо Небесной Тверди, сохраняя её технологии.";
            default -> "";
        };
        List<String> ids = new ArrayList<>();
        int count = faction.path("startingTechAmount").asInt();
        faction.path(count == 0 ? "startingTech" : "startingTechOptions").forEach(t -> ids.add(t.asText()));
        if ("nekro".equals(alias)) ids.addAll(List.of("vax", "vay"));
        String title = "НАЧАЛЬНЫЕ ТЕХНОЛОГИИ";
        if (count > 0 && special.isEmpty()) title += "  ·  ВЫБЕРИТЕ " + count;
        line(title, 335, 141, 383, 22, true, accent);
        if (!special.isEmpty()) {
            paragraph(special, 335, 183, 377, 122, 27);
            return;
        }
        int y = 179;
        for (String id : ids) {
            techIcon(tech.get(id).path("types").get(0).asText(), 333, y);
            line(name("technologies", id), 368, y, 350, 25, false, INK);
            y += 32;
        }
    }

    void startingFleet() {
        line("НАЧАЛЬНЫЕ ОТРЯДЫ", 760, 141, 404, 22, true, accent);
        Map<String, Integer> counts = new HashMap<>();
        for (String part : faction.get("startingFleet").asText().split(",")) {
            String[] pieces = part.trim().split("\\s+");
            boolean numbered = pieces[0].matches("\\d+");
            String code = pieces[numbered ? 1 : 0];
            if ("ca".equals(code)) code = "cr";
            if (!unitOrder.contains(code)) throw new IllegalArgumentException(code);
            counts.merge(code, numbered ? Integer.parseInt(pieces[0]) : 1, Integer::sum);
        }
        int index = 0;
        int rows = (counts.size() + 1) / 2;
        for (String code : unitOrder) {
            if (!counts.containsKey(code)) continue;
            String label = switch (code) {
                case "fs" -> "Флагман";
                case "mech" -> "Мех";
                default -> name("units", units.get(unitOrder.indexOf(code))).replaceFirst(" I$", "");
            };
            int x = 760 + 207 * (index / rows), y = 179 + 32 * (index % rows);
            g.setColor(accent);
            g.fillRoundRect(x, y + 1, 26, 26, 7, 7);
            line(counts.get(code).toString(), x + 7, y + 1, 22, 21, true, Color.WHITE);
            line(label, x + 34, y, 168, 24, false, INK);
            index++;
        }
    }

    void home() throws IOException {
        line("РОДНАЯ СИСТЕМА", 1200, 141, 320, 22, true, accent);
        int y = 179;
        for (JsonNode planet : faction.get("homePlanets")) {
            String id = planet.asText();
            var data = read(ROOT.resolve("planets/" + id + ".json"));
            line(name("planets", id).replace(" (Келеры)", ""), 1200, y, 243, 25, false, INK);
            icon("res_inf/Resources_" + data.get("resources"), 1450, y - 1, 32);
            icon("res_inf/Influence_" + data.get("influence"), 1489, y - 1, 32);
            y += 39;
        }
    }

    void render() throws IOException {
        fill(PALE, 310, 125, W - 310, 200);
        fill(PALE, 0, 300, 310, 25);
        fill(Color.WHITE, 0, 325, W, 398);
        fill(PALE, 0, 723, W, 210);
        fill(accent, 0, 300, 310, 25);
        fill(Color.WHITE, 735, 144, 2, 155);
        fill(Color.WHITE, 1174, 144, 2, 155);
        startingTech();
        startingFleet();
        home();
        for (int i = 0; i < 3; i++) {
            int x = 34 + 514 * i;
            if (i != 0) {
                fill(PALE, x - 26, 354, 2, 340);
                fill(Color.WHITE, x - 26, 751, 2, 150);
            }
            line(List.of("СПОСОБНОСТИ", "ЛИДЕРЫ", "ТЕХНОЛОГИИ ФРАКЦИИ").get(i), x, 350, 470, 27, true, accent);
            line(List.of("КАРТА ОБЕЩАНИЯ", "ФЛАГМАН", "МЕХ").get(i), x, 747, 460, 25, true, accent);
            paragraph(copy[9 + i], x, 794, 467, 122, 28);
            int y = 405 + i * 103;
            line(
                    List.of(
                                    "nomad".equals(alias) ? "АГЕНТЫ" : "АГЕНТ",
                                    "КОМАНДИР",
                                    "ghemina".equals(alias) ? "ГЕРОИ" : "ГЕРОЙ")
                            .get(i),
                    548,
                    y,
                    455,
                    20,
                    true,
                    accent);
            paragraph(copy[3 + i], 548, y + 26, 461, 75, 27);
        }
        String[] bullets = copy[2].split(" / ");
        int step = 302 / bullets.length;
        for (int i = 0; i < bullets.length; i++) {
            int y = 404 + step * i;
            fill(accent, 35, y + 11, 10, 10);
            paragraph(bullets[i], 60, y, 447, step - 3, 28);
        }
        for (int i = 0; i < 2; i++) {
            String id = faction.get("factionTech").get(i).asText();
            if ("iihq".equals(id)) id = "executiveorder";
            String req = tech.get(id).path("requirements").asText("");
            int y = 405 + i * (copy[8].isEmpty() ? 148 : 103);
            line(name("technologies", id), 1062, y, 455 - req.length() * 29, 23, true, accent);
            for (int k = 0; k < req.length(); k++) {
                techIcon(icons.get(req.substring(k, k + 1)), 1526 - (req.length() - k) * 29, y - 2);
            }
            paragraph(copy[6 + i], 1062, y + 30, 463, copy[8].isEmpty() ? 108 : 71, 26);
        }
        if (!copy[8].isEmpty()) {
            String bt = copy[0] + "bt";
            line("ПРОРЫВ  ·  " + name("breakthroughs", bt), 1062, 611, 366, 21, true, accent);
            JsonNode synergy = breakthroughs.get(bt).get("synergy");
            if (synergy.size() == 2) {
                techIcon(synergy.get(0).asText(), 1440, 609);
                line("↔", 1469, 606, 33, 25, true, accent);
                techIcon(synergy.get(1).asText(), 1498, 609);
            }
            paragraph(copy[8], 1062, 640, 463, 75, 26);
        }
        icon("components/comm", 32, 945, 42);
        line("ПРОДУКЦИЯ   " + faction.get("commodities"), 87, 953, 370, 24, true, Color.WHITE);
        line(copy[8].isEmpty() ? "DISCORDANT STARS" : "ГРОЗОВОЙ РУБЕЖ", 636, 955, 344, 22, true, highlight);
        line("СЛОЖНОСТЬ", 1160, 953, 205, 24, true, Color.WHITE);
        int difficulty = switch (faction.get("complexity").asText()) {
            case "Low" -> 1;
            case "Moderate" -> 2;
            case "High" -> 3;
            default -> throw new IllegalArgumentException(alias);
        };
        Color rating = List.of(new Color(0x73d49e), new Color(0xffcc61), new Color(0xff7376))
                .get(difficulty - 1);
        for (int i = 0; i < 3; i++) fill(i < difficulty ? rating : new Color(0x475867), 1358 + 58 * i, 958, 48, 18);
        g.dispose();
        Path path = CARDS.resolve("ru/" + alias + ".webp");
        if (!ImageIO.write(card, "webp", path.toFile())) throw new IOException("Missing WebP writer");
        if (ImageIO.read(path.toFile()).getWidth() != W) throw new IOException(path.toString());
    }
}
