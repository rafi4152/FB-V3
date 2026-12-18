#!/data/data/com.termux/files/usr/bin/bash
set -e

REPO_NAME="${2:-FB-V3}"
GH_USER="${1:-}"

if [ -z "$GH_USER" ]; then
    GH_USER=$(grep -hoE 'https://[^:@/]+:[^@/]+@github\.com' ~/.git-credentials 2>/dev/null | head -n 1 | sed -E 's|https://([^:]+):.*|\1|' || true)
fi
if [ -z "$GH_USER" ]; then
    GH_USER=$(git config --global user.name 2>/dev/null || true)
fi
if [ -z "$GH_USER" ]; then
    read -r -p "Enter GitHub Username: " GH_USER
fi

TOKEN=$(grep -hoE 'gh[po]_[A-Za-z0-9_]+|github_pat_[A-Za-z0-9_]+' ~/.git-credentials ~/.netrc ~/.bashrc ~/.zshrc ~/.profile 2>/dev/null | head -n 1 || true)
REPO_SLUG="${GH_USER}/${REPO_NAME}"

echo "🛡️ Pushing FB V3.5 Pro (ICU Verified) to https://github.com/${REPO_SLUG} ..."

rm -rf .git
git init
git config user.name "FB-V3-Builder"
git config user.email "builder@users.noreply.github.com"
git branch -M main
git add .
git commit -m "FB V3.5 Pro (ICU Verified): Coherent GoLogin Anti-Detect, Forced 90FPS Choreographer Animations, 3-Page Via Swipe, Clean Cookie Studio, 30s Motivation + System Notif, Clean MD5 Media Bypass & f Logo"

if [ -n "$TOKEN" ]; then
    git remote add origin "https://${GH_USER}:${TOKEN}@github.com/${REPO_SLUG}.git"
else
    git remote add origin "https://github.com/${REPO_SLUG}.git"
fi

for try in 1 2 3; do
  echo "🚀 Force-Pushing (Attempt $try/3)..."
  if git push -u origin main -f; then
    echo "========================================================"
    echo "✅ SUCCESS! FB V3.5 Pro pushed cleanly to ${REPO_SLUG}!"
    echo "📦 Actions:  https://github.com/${REPO_SLUG}/actions"
    echo "🏆 Releases: https://github.com/${REPO_SLUG}/releases"
    echo "========================================================"
    break
  fi
  sleep 4
done
