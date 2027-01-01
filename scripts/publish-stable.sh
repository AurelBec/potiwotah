#!/usr/bin/env bash
set -euo pipefail
tag=${GITHUB_REF_NAME:?}
[[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]
apk="potiwotah-${tag#v}.apk"
cp app/build/outputs/apk/release/app-release.apk "$apk"
notes="docs/releases/$tag.md"
if [[ ! -s "$notes" ]]; then
  echo "Notes de version manquantes : $notes" >&2
  exit 1
fi
tools=$(find "$ANDROID_HOME/build-tools" -name apksigner | sort -V | tail -1)
"$tools" verify --print-certs "$apk" > "$RUNNER_TEMP/cert"
grep -F 'certificate SHA-256 digest: bf2c55fa8ad3498a1bedd9b9dd734721f8f610f011be14e214b26af9b6d936d4' "$RUNNER_TEMP/cert"
"$(dirname "$tools")/aapt" dump badging "$apk" > "$RUNNER_TEMP/info"
grep -F "package: name='io.github.aurelbec.potiwotah' versionCode='${VERSION_CODE:?}' versionName='${tag#v}'" "$RUNNER_TEMP/info"
if gh release view "$tag" >/dev/null 2>&1; then
  gh release download "$tag" -p "$apk" -D "$RUNNER_TEMP"
  cmp "$apk" "$RUNNER_TEMP/$apk"
else
  gh release create "$tag" "$apk" --verify-tag --title "Potiwotah $tag" --notes-file "$notes"
fi
gh auth setup-git
git fetch origin main
git switch -C main FETCH_HEAD
python3 - "$tag" "$VERSION_CODE" <<'PY'
import datetime, json, pathlib, sys
tag, code = sys.argv[1:]
path = pathlib.Path("site/versions.json")
versions = json.loads(path.read_text())
if not any(v["tag"] == tag for v in versions):
    versions.append(dict(tag=tag, date=datetime.date.today().isoformat(),
                         notes=pathlib.Path(f"docs/releases/{tag}.md").read_text().strip(), versionCode=int(code)))
    versions.sort(key=lambda v: v["versionCode"], reverse=True)
    path.write_text(json.dumps(versions, ensure_ascii=False, indent=2))
PY
if ! git diff --quiet -- site/versions.json; then
  git -c user.name=Potiwotah -c user.email=AurelBec@users.noreply.github.com commit -m "Ajouter $tag aux aventures des potichas" -- site/versions.json
  git push origin main
fi
