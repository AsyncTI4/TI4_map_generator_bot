# Website Integration

This document describes how the TI4 Map Generator Bot integrates with the AsyncTI4 website UI.

## Image Asset Pipeline

Game assets (faction banners, planet images, system tiles, etc.) are automatically uploaded to a CloudFront-backed S3 bucket and served to the website.

### How It Works

```
Local PNG/JPG Files (src/main/resources)
    ↓
GitHub Actions (on push to master)
    ↓
Convert to WebP + Upload to S3
    ↓
CloudFront CDN (images.asyncti4.com)
    ↓
Website UI
```

### Automated Process

When changes are pushed to the `master` branch:

1. GitHub Actions scans the S3 bucket to see what images already exist
2. Only NEW images are converted from PNG/JPG to WebP format
3. Converted images are uploaded to `bot-images-asyncti4.com` S3 bucket
4. Images are immediately available via CloudFront at `https://images.asyncti4.com/`

**Workflow**: `.github/workflows/convert-and-upload-images.yml`
**Script**: `scripts/convert_and_upload_to_s3.py`

### Adding New Images

1. Add PNG/JPG files to `src/main/resources/` in the appropriate subdirectory
2. Create a pull request (images won't be uploaded yet)
3. After merging to master, images are automatically converted and uploaded
4. Website can access them at `https://images.asyncti4.com/{path}/{filename}.webp`

### Unicode Faction Emoji

The image workflow compares `scripts/twemoji-webp-files.txt` with its existing S3
listing. A complete version skips the Twemoji download and conversion. For a
missing or incomplete version, the uploader verifies the pinned archive and
stages its 72×72 PNGs. Normal runs convert and upload only the missing files.
An explicit `--check-size` or `--check-hash` run stages the PNGs for comparison.

The site uses `/emojis/twemoji/17.0.3/{codepoints}.webp` for Unicode faction emoji.
When updating Twemoji, update the version and archive checksum in the uploader,
and refresh the manifest from the archive's `assets/72x72` filenames with `.webp`
extensions. Keep the CDN path versioned so older web builds continue to load
their icons.

[Twemoji graphics](https://github.com/jdecked/twemoji/tree/v17.0.3) by Twitter,
Inc. and other contributors are licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The pipeline converts
the original PNGs to WebP.

### Manual Upload

For testing or one-off uploads:

```bash
pip install -r scripts/requirements.txt
python scripts/convert_and_upload_to_s3.py
```

### Infrastructure

AWS infrastructure is managed via Terraform in the `aws-resources` repository. The setup uses OIDC for keyless authentication via the `GithubActionsRole` IAM role.

## Translated Game Data

`scripts/generate_data.py all` also writes `translationsRu.ts`: the Russian component names and
rules text from `src/main/resources/data/i18n/ru`, plus the tiles that have Russian art in
`src/main/resources/tiles/ru`. The site falls back to English for anything missing from it.
Each language folder under `data/i18n` gets its own file.

The web data of a game names its language in `language`. Score breakdown entries carry
`scoringOpportunities` and `supportColor`, so the site can write their descriptions in any language.
