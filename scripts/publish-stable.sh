#!/usr/bin/env bash
# Seuls l'APK signé et les notes destinées aux utilisateurs quittent le dépôt privé.
set -euo pipefail
tag=${GITHUB_REF_NAME:?}
[[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]
apk="potiwotah-${tag#v}.apk"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
umask 077
printf '%s\n' "${DISTRIBUTION_SSH_KEY:?}" > "$work/key"
unset DISTRIBUTION_SSH_KEY
echo 'github.com ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl' > "$work/hosts"
export GIT_SSH_COMMAND="ssh -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes -o UserKnownHostsFile=$work/hosts -i $work/key"
git clone --depth 1 --branch main git@github.com:AurelBec/potiwotah-releases.git "$work/site"
cp app/build/outputs/apk/release/app-release.apk "$work/site/$apk"
if [[ -s "docs/releases/$tag.md" ]]; then
  cp "docs/releases/$tag.md" "$work/site/notes.md"
else
  echo "Potiwotah $tag pour Android. Ouvre l’APK sans désinstaller l’application pour conserver ton historique." > "$work/site/notes.md"
fi
cd "$work/site"
if grep -Fi 'github.com/AurelBec/potiwotah/' notes.md; then
  echo 'Lien privé dans les notes de version.' >&2
  exit 1
fi
git config user.name Potiwotah
git config user.email AurelBec@users.noreply.github.com
# Branche transitoire, supprimée par le workflow public après publication.
git switch -c "incoming/$tag"
git add -- "$apk" notes.md
git commit -m "Potiwotah $tag"
git push origin "HEAD:refs/heads/incoming/$tag"
url="https://github.com/AurelBec/potiwotah-releases/releases/download/$tag/$apk"
for i in {1..36}; do
  if curl -fsSL --max-time 45 "$url" -o "$work/published.apk"; then
    break
  fi
  sleep 10
done
cmp "$apk" "$work/published.apk"
# La suppression de la branche confirme la réussite du workflow public, même en cas de relance.
for i in {1..18}; do
  pending=$(git ls-remote origin "refs/heads/incoming/$tag")
  [[ -z "$pending" ]] && break
  sleep 5
done
[[ -z "$pending" ]] || { echo "Vérifier le workflow public pour $tag" >&2; exit 1; }
cp notes.md "$work/notes"
git switch main
git pull --ff-only origin main
python3 - "$tag" "$work/notes" "${VERSION_CODE:?}" <<'PY'
import datetime, json, pathlib, sys
tag, notes, code = sys.argv[1:]
path = pathlib.Path("versions.json")
versions = json.loads(path.read_text())
if not any(v["tag"] == tag for v in versions):
    versions.append(dict(tag=tag, date=datetime.date.today().isoformat(),
                         notes=pathlib.Path(notes).read_text().strip(), versionCode=int(code)))
    versions.sort(key=lambda v: v["versionCode"], reverse=True)
    path.write_text(json.dumps(versions, ensure_ascii=False, indent=2))
PY
if ! git diff --quiet -- versions.json; then
  git commit -m "Ajouter $tag aux aventures des potichas" -- versions.json
  git push origin main
fi
