#!/usr/bin/env python3
"""
Unified script to parse JSON files and generate TypeScript files.
"""

import json
import os
from pathlib import Path
from typing import List, Dict, Any, Optional
import argparse

# Configuration for different data types
CONFIGS = {
    "action_cards": {
        "input_folder": "src/main/resources/data/action_cards",
        "output_file": "actionCards.ts",
        "type_import": "ActionCard",
        "export_name": "actionCards",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "attachments": {
        "input_folder": "src/main/resources/data/attachments",
        "output_file": "attachments.ts",
        "type_import": "Attachment",
        "export_name": "attachments",
        "sort_key": "id",
        "is_array_data": True,
        "blacklist": [],
    },
    "tech": {
        "input_folder": "src/main/resources/data/technologies",
        "output_file": "tech.ts",
        "type_import": "Tech",
        "export_name": "techs",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "tokens": {
        "input_folder": "src/main/resources/data/tokens",
        "output_file": "tokens.ts",
        "type_import": "Token",
        "export_name": "tokens",
        "sort_key": "id",
        "is_array_data": True,
        "blacklist": [],
    },
    "units": {
        "input_folder": "src/main/resources/data/units",
        "output_file": "units.ts",
        "type_import": "Unit",
        "export_name": "units",
        "sort_key": "id",
        "is_array_data": True,
        "blacklist": [],
    },
    "planets": {
        "input_folder": "src/main/resources/planets",
        "output_file": "planets.ts",
        "type_import": "Planet",
        "export_name": "planets",
        "sort_key": "id",
        "is_array_data": False,  # planets.py doesn't handle arrays
        "blacklist": ["unitPositions"],
    },
    "relics": {
        "input_folder": "src/main/resources/data/relics",
        "output_file": "relics.ts",
        "type_import": "Relic",
        "export_name": "relics",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "secret_objectives": {
        "input_folder": "src/main/resources/data/secret_objectives",
        "output_file": "secretObjectives.ts",
        "type_import": "SecretObjective",
        "export_name": "secretObjectives",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "public_objectives": {
        "input_folder": "src/main/resources/data/public_objectives",
        "output_file": "publicObjectives.ts",
        "type_import": "PublicObjective",
        "export_name": "publicObjectives",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "promissory_notes": {
        "input_folder": "src/main/resources/data/promissory_notes",
        "output_file": "promissoryNotes.ts",
        "type_import": "PromissoryNote",
        "export_name": "promissoryNotes",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "leaders": {
        "input_folder": "src/main/resources/data/leaders",
        "output_file": "leaders.ts",
        "type_import": "LeaderData",
        "export_name": "leaders",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "colors": {
        "input_folder": "src/main/resources/data/colors",
        "output_file": "colors.ts",
        "type_import": "Color",
        "export_name": "colors",
        "sort_key": "id",
        "is_array_data": True,
        "blacklist": [],
    },
    "agendas": {
        "input_folder": "src/main/resources/data/agendas",
        "output_file": "agendas.ts",
        "type_import": "Agenda",
        "export_name": "agendas",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "galactic_events": {
        "input_folder": "src/main/resources/data/galactic_events",
        "output_file": "galacticEvents.ts",
        "type_import": "GalacticEvent",
        "export_name": "galacticEvents",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "systems": {
        "input_folder": "src/main/resources/systems",
        "output_file": "systems.ts",
        "type_import": "TileData",
        "export_name": "systems",
        "sort_key": "id",
        "is_array_data": False,
        "blacklist": [],
    },
    "abilities": {
        "input_folder": "src/main/resources/data/abilities",
        "output_file": "abilities.ts",
        "type_import": "Ability",
        "export_name": "abilities",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "explores": {
        "input_folder": "src/main/resources/data/explores",
        "output_file": "explorations.ts",
        "type_import": "Exploration",
        "export_name": "explorations",
        "sort_key": "id",
        "is_array_data": True,
        "blacklist": [],
    },
    "breakthroughs": {
        "input_folder": "src/main/resources/data/breakthroughs",
        "output_file": "breakthroughs.ts",
        "type_import": "Breakthrough",
        "export_name": "breakthroughs",
        "sort_key": "alias",
        "is_array_data": True,
        "blacklist": [],
    },
    "strategy_cards": {
        "input_folder": "src/main/resources/data/strategy_cards",
        "output_file": "strategyCards.ts",
        "type_import": "StrategyCardDefinition",
        "export_name": "strategyCards",
        "sort_key": "id",
        "is_array_data": True,
        "blacklist": [],
    },
}


def remove_blacklisted_keys(
    data: Dict[str, Any], blacklist: List[str]
) -> Dict[str, Any]:
    """Remove blacklisted keys from a data dictionary"""
    if not blacklist:
        return data

    cleaned_data = {}
    for key, value in data.items():
        if key not in blacklist:
            cleaned_data[key] = value

    return cleaned_data


def clean_cdn_urls(data: Any) -> Any:
    """Recursively remove CDN URL references and ?raw=true from data"""
    CDN_URL = "https://cdn.statically.io/gh/AsyncTI4/TI4_map_generator_bot/master/src/main/resources"

    if isinstance(data, dict):
        return {key: clean_cdn_urls(value) for key, value in data.items()}
    elif isinstance(data, list):
        return [clean_cdn_urls(item) for item in data]
    elif isinstance(data, str):
        cleaned = data.replace(CDN_URL, "")
        cleaned = cleaned.replace("?raw=true", "")
        return cleaned
    else:
        return data


def aggregate_data(config: Dict[str, Any]) -> List[Dict[str, Any]]:
    """Generic function to aggregate data from JSON files"""
    input_folder = Path(config["input_folder"])

    # Check if the folder exists
    if not input_folder.exists():
        print(f"Error: Folder '{input_folder}' not found!")
        return []

    # List to store all data
    all_data = []

    # Process each JSON file in the folder
    json_files = list(input_folder.glob("*.json"))
    print(f"Found {len(json_files)} JSON files to process...")

    for json_file in json_files:
        try:
            with open(json_file, "r", encoding="utf-8") as f:
                data = json.load(f)

            # Handle arrays if configured to do so
            if config["is_array_data"] and isinstance(data, list):
                # If it's an array, process each item
                for item in data:
                    if isinstance(item, dict):
                        item = remove_blacklisted_keys(item, config["blacklist"])
                    item = clean_cdn_urls(item)
                    all_data.append(item)
            else:
                # If it's a single object or we don't handle arrays
                if isinstance(data, dict):
                    data = remove_blacklisted_keys(data, config["blacklist"])
                data = clean_cdn_urls(data)
                all_data.append(data)

            print(f"Processed: {json_file.name}")

        except json.JSONDecodeError as e:
            print(f"Error parsing {json_file.name}: {e}")
        except Exception as e:
            print(f"Error processing {json_file.name}: {e}")

    return all_data


TRANSLATIONS_FOLDER = "src/main/resources/data/i18n"
TILES_FOLDER = "src/main/resources/tiles"
# Long texts the website doesn't show, left out to keep its download small
FIELDS_NOT_ON_WEBSITE = {
    "action_cards": {"notes"},
    "secret_objectives": {"notes"},
    "factions": {"lore", "quotes"},
    "galactic_events": {"flavorText"},
}


def translation_types() -> List[str]:
    """One data type per translated language, such as translations_ru"""
    return [
        f"translations_{folder.name}"
        for folder in sorted(Path(TRANSLATIONS_FOLDER).glob("*"))
        if folder.is_dir()
    ]


def aggregate_translations(language: str) -> Dict[str, Any]:
    """Collect the translated component fields and the images drawn with translated words"""
    components = {}
    for folder in sorted((Path(TRANSLATIONS_FOLDER) / language).glob("*")):
        entries = {}
        for json_file in sorted(folder.glob("*.json")):
            with open(json_file, "r", encoding="utf-8") as f:
                batch = json.load(f)
            duplicates = entries.keys() & batch.keys()
            if duplicates:
                raise ValueError(f"Duplicate translation IDs in {json_file}: {sorted(duplicates)}")
            entries.update(batch)
        hidden = FIELDS_NOT_ON_WEBSITE.get(folder.name, set())
        components[folder.name] = {
            component: {key: value for key, value in fields.items() if key not in hidden}
            for component, fields in sorted(entries.items())
        }

    tile_images = sorted(
        path.stem for path in (Path(TILES_FOLDER) / language).glob("*.png")
    )
    return {
        "components": components,
        "tileImages": tile_images,
        "tokenImages": translated_images("tokens", language),
        "generalImages": translated_images("general", language),
    }


def translated_images(folder: str, language: str) -> List[str]:
    """List the file names redrawn with translated words, which replace the ones in the parent folder"""
    return sorted(
        path.name for path in (Path(TILES_FOLDER).parent / folder / language).glob("*.png")
    )


def write_translations_file(language: str, output_dir: Path):
    """Write one language's translations to a TypeScript file"""
    output_dir.mkdir(parents=True, exist_ok=True)
    name = f"translations{language.capitalize()}"
    output_file = output_dir / f"{name}.ts"
    translations = aggregate_translations(language)

    with open(output_file, "w", encoding="utf-8") as f:
        f.write("// Auto-generated file - Do not edit manually\n")
        f.write(f"// Generated from {TRANSLATIONS_FOLDER}/{language}/**/*.json files\n\n")
        f.write('import type { GameTranslations } from "./types";\n\n')
        f.write(f"export const {name}: GameTranslations = ")
        f.write(json.dumps(translations, indent=2, ensure_ascii=False))
        f.write(";\n")

    print(f"Wrote {language} translations to '{output_file}'")


def write_typescript_file(
    data: List[Dict[str, Any]], config: Dict[str, Any], output_dir: Path
):
    """Write the aggregated data to a TypeScript file"""
    # Sort data by the configured key
    data.sort(key=lambda x: x.get(config["sort_key"], ""))

    # Create output directory if it doesn't exist
    output_dir.mkdir(parents=True, exist_ok=True)

    output_file = output_dir / config["output_file"]

    try:
        with open(output_file, "w", encoding="utf-8") as f:
            # Write the auto-generated comment
            f.write("// Auto-generated file - Do not edit manually\n")
            f.write(f'// Generated from {config["input_folder"]}/*.json files\n\n')

            # Write the import statement
            f.write(f'import {{ {config["type_import"]} }} from "./types";\n\n')

            # Standard JSON formatting for all data types
            f.write(
                f'export const {config["export_name"]}: {config["type_import"]}[] = '
            )

            # Write the JSON data with proper formatting
            json_str = json.dumps(data, indent=2, ensure_ascii=False)
            f.write(json_str)

            # Add semicolon at the end
            f.write(";\n")

        print(f"\nSuccessfully aggregated {len(data)} items into '{output_file}'")
        print(f"Output file size: {os.path.getsize(output_file)} bytes")

    except Exception as e:
        print(f"Error writing output file: {e}")


def main():
    """Main function"""
    parser = argparse.ArgumentParser(
        description="Generate TypeScript files from JSON data"
    )
    parser.add_argument(
        "data_type",
        choices=list(CONFIGS.keys()) + translation_types() + ["all"],
        help='Type of data to generate (or "all" for all types)',
    )
    parser.add_argument(
        "--list-types", action="store_true", help="List all available data types"
    )
    parser.add_argument(
        "--output-dir",
        type=str,
        default="web_data",
        help="Output directory for generated files (default: web_data)",
    )

    args = parser.parse_args()

    if args.list_types:
        print("Available data types:")
        for data_type, config in CONFIGS.items():
            print(f"  {data_type}: {config['input_folder']} -> {config['output_file']}")
        for data_type in translation_types():
            print(f"  {data_type}")
        return

    output_dir = Path(args.output_dir)
    print(f"Output directory: {output_dir.absolute()}")

    if args.data_type == "all":
        # Process all data types
        for data_type, config in CONFIGS.items():
            print(f"\n{'='*50}")
            print(f"Processing {data_type}...")
            print(f"{'='*50}")

            data = aggregate_data(config)
            if data:
                write_typescript_file(data, config, output_dir)
            else:
                print(f"No data found for {data_type}")

        for data_type in translation_types():
            write_translations_file(data_type.removeprefix("translations_"), output_dir)
    elif args.data_type in translation_types():
        write_translations_file(
            args.data_type.removeprefix("translations_"), output_dir
        )
    else:
        # Process single data type
        config = CONFIGS[args.data_type]
        print(f"Processing {args.data_type}...")
        print(f"Input folder: {config['input_folder']}")
        print(f"Output file: {output_dir / config['output_file']}")
        print("-" * 50)

        data = aggregate_data(config)
        if data:
            write_typescript_file(data, config, output_dir)
        else:
            print("No data found")


if __name__ == "__main__":
    main()
