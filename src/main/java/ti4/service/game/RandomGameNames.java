package ti4.service.game;

import java.util.List;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.helpers.RandomHelper;
import ti4.i18n.SupportedLanguage;

@UtilityClass
public class RandomGameNames {

    // spotless:off
    // if these words are changed, please replace them in place, to avoid disrupting the generation algorithm
    // i.e. avoid deleting a word and putting a new word at the end, instead put the new word where the old word was
    private static final List<String> ENGLISH_WORDS = List.of(
        "Relativity", "Photon", "Crystalline", "Exoplanet", "Lunar", "Ecosystem", "Metastable", "Halogen",
        "Fluorescence", "Helium", "Tachyon", "Jetpack", "Pluto", "Interstellar", "Cryptography", "Blueprint",
        "Fission", "Disruptor", "Monolith", "Domino", "Doppelganger", "Freefall", "Zeta", "Hypocube",
        "Levitation", "Chemical", "Biohazard", "Frequency", "Equinox", "Extrapolate", "Nanocarbon", "Cygnus",
        "Labyrinth", "Zenith", "Acidic", "Oxygen", "Primordial", "Havoc", "Neutrino", "Vorpal",
        "Solstice", "Qubit", "Cephalopod", "Vertebrate", "Magnetron", "Obelisk", "Yggdrasil", "Jargon",
        "Compass", "Machination", "Incorporeal", "Electron", "Maglev", "Radiant", "Cosmology", "Tensor",
        "Cryosleep", "Incandescent", "Eigenvector", "Atomizer", "Retina", "Dragonfly", "Nanotube",  "Mnemonic",
        "Muon", "Convex", "Nulldrive", "Failsafe", "Equilibrium", "Abyss", "Hydra", "Friction",
        "Equatorial", "Incursion", "Solenoid", "Illusion", "Inhibitor", "Sundial", "Microchip", "Krypton",
        "Gravitational", "Entropy", "Taurus", "Hyperion", "Deuterium", "Voltage", "Viscosity", "Logarithm",
        "Centrifuge", "Mercury", "Ioniser", "Parabola", "Starlight", "Hydrocarbon", "Precursor", "Scorpius",
        "Covalent", "Paradox", "Chromosome", "Incognita", "Polarity", "Wintermute", "Imprint", "Overclock",
        "Thermodynamics", "Zephyr", "Quadrant", "Cortex", "Luminance", "Irradiated", "Polymer", "Fluctuation",
        "Cryogenics", "Pegasus", "Ferrocore", "Quaternary", "Ultrasonic", "Quasar", "Kinetic", "Chimera",
        "Turbine", "Transduction", "Isotope", "Quicksilver", "Jovian", "Lateral", "Lithium", "Neurotoxin",
        "Osmosis", "Thunderchild", "Piezoelectric", "Ablation", "Gigawatt", "Leviathan", "Moonstone", "Emerald",
        "Toxicology", "Immaterial", "Disintegration", "Harmonics", "Android", "Constellation", "Parallax", "Cyborg",
        "Tesseract", "Jupiter", "Volatile", "Moebius", "Uranium", "Phoenix", "Hardwired", "Uninhabitable",
        "Phosphorus", "Horizon", "Oscillation", "Waveform", "Banshee", "Dissonance", "Omicron", "Xenobiology",
        "Continuum", "Spacetime", "Eclipse", "Ultimatum", "Junkyard", "Inertia", "Hovercraft", "Symbiotic",
        "Cellular", "Celestial", "Instability", "Decontamination", "Valence", "Diffusion", "Fractal", "Radioactive",
        "Caduceus", "Quotient", "Atmosphere", "Apparatus", "Infosphere", "Juggernaut", "Pendulum", "Spectral",
        "Harbinger", "Venus", "Lambda", "Alkaline", "Voyage", "Ozone", "Iota", "Synapse",
        "Datastream", "Redshift", "Cerebral", "Fungi", "Wetware", "Dendrite", "Ziggurat", "Vermilion",
        "Neptune", "Pathology", "Orthogonal", "Yesteryear", "Dinosaur", "Andromeda", "Catalyst", "Fabricator",
        "Portal", "Molecular", "Encryption", "Hydrogen", "Theta", "Angstrom", "Epoch", "Digital",
        "Sentinel", "Synchronisation", "Coriolis", "Comet", "Resonance", "Topography", "Gargoyle", "Forcefield",
        "Citadel", "Hologram", "Circuitry", "Gemini", "Cyberspace", "Graphite", "Synthetic", "Trajectory",
        "Nitrogen", "Odyssey", "Bioluminescence", "Lagrange", "Lightspeed", "Helix", "Photosynthesis", "Interface",
        "Nanite", "Glacier", "Astrolabe", "Ultraviolet", "Enthalpy", "Observatory", "Solar", "Vacuum",
        "Infrared", "Kaleidoscope", "Magnetosphere", "Gyroscope", "Diamond", "Optic", "Enzyme", "Causality");
    // extra words: "Waypoint", "Faraday", "Perihelion", "Penumbra", "Barycentric", "Helical", "Stoichiometry", "Mechatronic", "Cognitive", "Newtonian"
    // avoid words that are similar to names of TI4 components (or parts thereof) e.g. "Quantum"
    // also avoid words that are similar to existing words or the list e.g. "Cyberspace" -> Nullspace", "Subspace", "Hyperspace"

    private static final List<String> RUSSIAN_WORDS = List.of(
        "Относительность", "Фотон", "Кристалл", "Экзопланета", "Луна", "Экосистема", "Метастабильность", "Галоген",
        "Флуоресценция", "Гелий", "Тахион", "Джетпак", "Плутон", "Межзвездье", "Криптография", "Чертёж",
        "Расщепление", "Дизраптор", "Монолит", "Домино", "Двойник", "Невесомость", "Дзета", "Гиперкуб",
        "Левитация", "Химикат", "Биоугроза", "Частота", "Равноденствие", "Экстраполяция", "Наноуглерод", "Лебедь",
        "Лабиринт", "Зенит", "Кислота", "Кислород", "Первозданность", "Хаос", "Нейтрино", "Бармаглот",
        "Солнцестояние", "Кубит", "Осьминог", "Позвоночное", "Магнетрон", "Обелиск", "Иггдрасиль", "Жаргон",
        "Компас", "Махинация", "Бесплотность", "Электрон", "Маглев", "Сияние", "Космология", "Тензор",
        "Криосон", "Накаливание", "Вектор", "Распылитель", "Сетчатка", "Стрекоза", "Нанотрубка", "Мнемоника",
        "Мюон", "Выпуклость", "Нульпривод", "Предохранитель", "Равновесие", "Бездна", "Гидра", "Трение",
        "Экватор", "Набег", "Соленоид", "Иллюзия", "Ингибитор", "Гномон", "Микрочип", "Криптон",
        "Гравитация", "Энтропия", "Телец", "Гиперион", "Дейтерий", "Напряжение", "Вязкость", "Логарифм",
        "Центрифуга", "Меркурий", "Ионизатор", "Парабола", "Звездосвет", "Углеводород", "Предтеча", "Скорпион",
        "Ковалентность", "Парадокс", "Хромосома", "Инкогнито", "Полярность", "Уинтермьют", "Отпечаток", "Разгон",
        "Термодинамика", "Зефир", "Квадрант", "Кортекс", "Яркость", "Облучение", "Полимер", "Флуктуация",
        "Криогеника", "Пегас", "Ферроядро", "Четверичность", "Ультразвук", "Квазар", "Кинетика", "Химера",
        "Турбина", "Трансдукция", "Изотоп", "Ртуть", "Юпитерианец", "Латераль", "Литий", "Нейротоксин",
        "Осмос", "Громовержец", "Пьезоэлектрик", "Абляция", "Гигаватт", "Левиафан", "Селенит", "Изумруд",
        "Токсикология", "Нематериальность", "Дезинтеграция", "Гармоника", "Андроид", "Созвездие", "Параллакс", "Киборг",
        "Тессеракт", "Юпитер", "Летучесть", "Мёбиус", "Уран", "Феникс", "Микросхема", "Необитаемость",
        "Фосфор", "Горизонт", "Осцилляция", "Волна", "Банши", "Диссонанс", "Омикрон", "Ксенобиология",
        "Континуум", "Хронотоп", "Затмение", "Ультиматум", "Свалка", "Инерция", "Аэроход", "Симбиоз",
        "Клетка", "Небосвод", "Нестабильность", "Дезактивация", "Валентность", "Диффузия", "Фрактал", "Радиация",
        "Кадуцей", "Коэффициент", "Атмосфера", "Аппарат", "Инфосфера", "Джаггернаут", "Маятник", "Спектр",
        "Предвестник", "Венера", "Лямбда", "Щёлочь", "Путешествие", "Озон", "Йота", "Синапс",
        "Инфопоток", "Смещение", "Мозг", "Грибница", "Биокомпьютер", "Дендрит", "Зиккурат", "Киноварь",
        "Нептун", "Патология", "Ортогональ", "Минувшее", "Динозавр", "Андромеда", "Катализатор", "Фабрикатор",
        "Портал", "Молекула", "Шифрование", "Водород", "Тета", "Ангстрем", "Эпоха", "Цифра",
        "Страж", "Синхронизация", "Кориолис", "Комета", "Резонанс", "Топография", "Горгулья", "Энергощит",
        "Цитадель", "Голограмма", "Электросхема", "Близнецы", "Киберпространство", "Графит", "Синтетика", "Траектория",
        "Азот", "Одиссея", "Биолюминесценция", "Лагранж", "Сверхскорость", "Спираль", "Фотосинтез", "Интерфейс",
        "Нанит", "Ледник", "Астролябия", "Ультрафиолет", "Энтальпия", "Обсерватория", "Солнце", "Вакуум",
        "Тепловизор", "Калейдоскоп", "Магнитосфера", "Гироскоп", "Алмаз", "Оптика", "Фермент", "Причинность");
    // spotless:on

    public static String generate(SupportedLanguage language) {
        List<String> words = language == SupportedLanguage.RU ? RUSSIAN_WORDS : ENGLISH_WORDS;
        return RandomHelper.current()
                .ints(0, words.size())
                .distinct()
                .limit(3)
                .mapToObj(words::get)
                .collect(Collectors.joining("-"));
    }
}
