#!/bin/sh
# pojie-gui 一键安装（DSH / dsh-go 通用，Android proot 可用）
#
#   sh install.sh                 安装插件到当前 profile
#   sh install.sh --profile web   指定 profile（默认 web）
#   sh install.sh --dry           只预演，不改文件
#   sh install.sh --uninstall     卸载插件注册
set -e

DSH_ROOT="${DSH_HOME:-$HOME/.dsh}"
HERE=$(cd "$(dirname "$0")" && pwd)
PROFILE=web
DRY=0
UNINSTALL=0

while [ $# -gt 0 ]; do
  case "$1" in
    --profile) [ -n "$2" ] || { echo '✖ --profile 后面要跟名字'; exit 1; }; PROFILE=$2; shift 2 ;;
    --profile=*) PROFILE=${1#--profile=}; shift ;;
    --dry) DRY=1; shift ;;
    --uninstall) UNINSTALL=1; shift ;;
    -h|--help) sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "✖ 不认识的参数: $1" >&2; exit 1 ;;
  esac
done

PROFILE_DIR="$DSH_ROOT/profiles/$PROFILE"
PATCH_SRC="$HERE/cordis.patch.yml"
PATCH_DST="$PROFILE_DIR/cordis.patch.yml"

say() { printf '%s\n' "$*"; }

say ""
say "════════════════════════════════"
say " 破甲 PoJie 安装"
say "════════════════════════════════"
say "DSH_HOME : $DSH_ROOT"
say "profile  : $PROFILE"
say "来源     : $HERE"

if [ ! -d "$DSH_ROOT" ]; then
  echo "✖ DSH_HOME 不存在: $DSH_ROOT（先启动一次 dsh-go / DSH）" >&2
  exit 1
fi

if [ "$DRY" = "1" ]; then
  say "[dry] 会写入: $PATCH_DST"
  say "[dry] 注册包名: pojie-gui"
  say "[dry] 不会修改任何文件"
  exit 0
fi

mkdir -p "$PROFILE_DIR"
# 备份 profile patch
if [ -f "$PATCH_DST" ]; then
  cp "$PATCH_DST" "$PATCH_DST.pojie.bak" 2>/dev/null || true
fi

if [ "$UNINSTALL" = "1" ]; then
  if command -v node >/dev/null 2>&1; then
    node - "$PATCH_DST" <<'NODE'
const fs=require('fs');const p=process.argv[2];
try{let t=fs.readFileSync(p,'utf8');
t=t.split('\n').filter(l=>!/insert:|id: pojie-gui|name: pojie-gui|pojie-gui/.test(l)).join('\n');
fs.writeFileSync(p,t);console.log('已移除 pojie-gui 注册');}catch(e){console.log('无需卸载:',e.message)}
NODE
  else
    echo '✖ 卸载需要 node' >&2; exit 1
  fi
  say "完成。重启 App 生效。"
  exit 0
fi

# 把插件 patch 的内容追加进 profile patch（若尚未注册）
if grep -q "name: pojie-gui" "$PATCH_DST" 2>/dev/null; then
  say "已安装，跳过注册。"
else
  printf '\n# pojie-gui (added by install.sh)\n' >> "$PATCH_DST"
  cat "$PATCH_SRC" >> "$PATCH_DST"
  say "已注册 pojie-gui。"
fi

# 软链到 profile 的 node_modules（DSH 按名字解析插件）
MODULES="$PROFILE_DIR/node_modules"
mkdir -p "$MODULES"
if [ ! -e "$MODULES/pojie-gui" ]; then
  ln -s "$HERE" "$MODULES/pojie-gui" 2>/dev/null || cp -r "$HERE" "$MODULES/pojie-gui"
  say "已链接插件目录。"
else
  say "插件目录已存在，跳过链接。"
fi

say ""
say "════════════════════════════════"
say " 装好了"
say "════════════════════════════════"
say "最后一步：重启 DSH / dsh-go App 让插件生效。"
