set -eo pipefail
source env.sh
bash test08.sh
bash ring-test.sh
timeout 180 bash lab.sh ring |grep PASS
bash panel-test.sh
