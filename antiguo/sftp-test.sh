set -eu
tmp=$(mktemp -d)
trap 'if [ -n "${pid:-}" ];then kill "$pid" || true;fi; rm -rf "$tmp"' EXIT
mkdir "$tmp/box" "$tmp/bin"
cp build/obra-box/site.json "$tmp/box/"
printf '#!/bin/bash\nexec /usr/lib/ssh/sftp-server -d "%s"\n' "$tmp" >"$tmp/server"
printf '#!/bin/bash\nexec /usr/bin/sftp -D "%s/server" "$@"\n' "$tmp" >"$tmp/bin/sftp"
chmod +x "$tmp/bin/sftp" "$tmp/server"
export PATH="$tmp/bin:$PATH"
python remoto.py estado
python remoto.py puente 1
test -s "$tmp/box/plan.json"
echo PASS
