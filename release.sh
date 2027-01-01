#!/usr/bin/env bash

set -euo pipefail

fail() {
    printf 'Fehler: %s\n' "$1" >&2
    exit 1
}

if [[ $# -gt 1 ]]; then
    fail 'Aufruf: ./release.sh [MAJOR.MINOR.PATCH]'
fi

command -v git >/dev/null 2>&1 || fail 'Git ist nicht installiert oder nicht im PATH.'
repo_root=$(git rev-parse --show-toplevel 2>/dev/null) || fail 'Bitte das Skript innerhalb eines Git-Repositories starten.'
cd "$repo_root"

branch=$(git symbolic-ref --quiet --short HEAD) || fail 'Ein Release kann nur von einem ausgecheckten Branch erstellt werden.'
remote=$(git config --get "branch.${branch}.pushRemote" || true)
if [[ -z "$remote" ]]; then
    remote=$(git config --get remote.pushDefault || true)
fi
if [[ -z "$remote" ]]; then
    remote=$(git config --get "branch.${branch}.remote" || true)
fi
if [[ -z "$remote" ]]; then
    remotes_output=$(git remote)
    if [[ -z "$remotes_output" ]]; then
        fail 'Kein Git-Remote konfiguriert; ein Push-Ziel wird benötigt.'
    elif [[ "$remotes_output" != *$'\n'* ]]; then
        remote=$remotes_output
    else
        fail 'Das Push-Ziel ist nicht eindeutig. Konfiguriere branch.<name>.pushRemote oder remote.pushDefault.'
    fi
fi
[[ "$remote" != '.' ]] || fail 'Der konfigurierte Push-Remote ist nur lokal; ein Release-Remote wird benötigt.'

push_urls_output=$(git remote get-url --push --all "$remote" 2>/dev/null) \
    || fail "Das konfigurierte Push-Ziel '$remote' existiert nicht."
if [[ -z "$push_urls_output" || "$push_urls_output" == *$'\n'* ]]; then
    fail "Das Push-Ziel '$remote' muss genau eine Push-URL besitzen."
fi
push_url=$push_urls_output

remote_tags=$(git ls-remote --tags --refs "$push_url") \
    || fail "Release-Tags auf dem Push-Ziel '$remote' konnten nicht abgefragt werden."

is_valid_release_tag() {
    local tag=$1
    [[ "$tag" =~ ^v(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]] || return 1
    local major=${BASH_REMATCH[1]}
    local minor=${BASH_REMATCH[2]}
    local patch=${BASH_REMATCH[3]}
    (( ${#major} <= 3 && ${#minor} <= 3 && ${#patch} <= 5 )) || return 1
    (( 10#$major <= 255 && 10#$minor <= 255 && 10#$patch <= 65535 ))
}

version_is_greater() {
    local left=$1 right=$2
    local left_major left_minor left_patch right_major right_minor right_patch
    IFS=. read -r left_major left_minor left_patch <<< "${left#v}"
    IFS=. read -r right_major right_minor right_patch <<< "${right#v}"
    local -a left_parts=("$left_major" "$left_minor" "$left_patch")
    local -a right_parts=("$right_major" "$right_minor" "$right_patch")
    local index
    for index in 0 1 2; do
        if (( 10#${left_parts[index]} > 10#${right_parts[index]} )); then
            return 0
        fi
        if (( 10#${left_parts[index]} < 10#${right_parts[index]} )); then
            return 1
        fi
    done
    return 1
}

latest_tag=''
while IFS=$'\t' read -r _ ref; do
    [[ -n "${ref:-}" ]] || continue
    tag=${ref#refs/tags/}
    if is_valid_release_tag "$tag" && { [[ -z "$latest_tag" ]] || version_is_greater "$tag" "$latest_tag"; }; then
        latest_tag=$tag
    fi
done <<< "$remote_tags"

if [[ -n "$latest_tag" ]]; then
    printf 'Letzte vorhandene Release-Versionsnummer auf %s: %s\n' "$remote" "$latest_tag"
else
    printf 'Auf dem Push-Ziel %s gibt es noch keine gültige Release-Versionsnummer.\n' "$remote"
fi

if [[ -n "$(git status --porcelain --untracked-files=all)" ]]; then
    fail 'Der Arbeitsbaum enthält nicht committete Änderungen. Bitte committe oder sichere sie vor dem Release.'
fi

version=${1:-}
if [[ -z "$version" ]]; then
    read -r -p 'Neue Versionsnummer eingeben (MAJOR.MINOR.PATCH): ' version \
        || fail 'Keine Versionsnummer eingegeben.'
fi
version=${version#v}
tag="v$version"
is_valid_release_tag "$tag" \
    || fail 'Ungültige Version. Erlaubt ist vMAJOR.MINOR.PATCH ohne führende Nullen; für MSI gelten 255.255.65535 als Höchstwerte.'

remote_contains_tag=false
while IFS=$'\t' read -r _ ref; do
    if [[ "${ref:-}" == "refs/tags/$tag" ]]; then
        remote_contains_tag=true
        break
    fi
done <<< "$remote_tags"
[[ "$remote_contains_tag" != true ]] \
    || fail "Der Release-Tag '$tag' existiert bereits auf dem Push-Ziel und wird nicht überschrieben."

head_commit=$(git rev-parse HEAD)
reuse_local_tag=false
if git show-ref --verify --quiet "refs/tags/$tag"; then
    local_tag_type=$(git cat-file -t "refs/tags/$tag")
    local_tag_commit=$(git rev-parse --verify "refs/tags/$tag^{commit}" 2>/dev/null || true)
    if [[ "$local_tag_type" == tag && "$local_tag_commit" == "$head_commit" ]]; then
        reuse_local_tag=true
        printf 'Der annotierte lokale Tag %s zeigt bereits auf HEAD und wird für einen erneuten Push verwendet.\n' "$tag"
    else
        fail "Der lokale Tag '$tag' existiert bereits und wird nicht überschrieben."
    fi
fi

printf 'Release-Tag: %s\nPush-Ziel: %s\nCommit: %s\n' "$tag" "$remote" "$head_commit"
read -r -p "Diesen Tag jetzt nach '$remote' pushen? [j/N] " confirmation \
    || confirmation=''
confirmation=$(printf '%s' "$confirmation" | tr '[:upper:]' '[:lower:]')
case "$confirmation" in
    j|ja|y|yes) ;;
    *) printf 'Abgebrochen; es wurde nichts gepusht.\n'; exit 0 ;;
esac

if [[ "$reuse_local_tag" != true ]]; then
    git tag -a "$tag" -m "Release $tag"
fi

if ! git push "$remote" "refs/tags/$tag"; then
    printf 'Push fehlgeschlagen. Der lokale Tag %s bleibt erhalten. Nach Behebung des Fehlers kannst du ./release.sh %s erneut ausführen und den Push bestätigen.\n' \
        "$tag" "$version" >&2
    exit 1
fi

printf 'Release-Tag %s wurde nach %s gepusht; GitHub Actions startet den Build und die Veröffentlichung.\n' \
    "$tag" "$remote"
