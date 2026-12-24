#!/bin/bash
# 빌드 후 동작 시험과 화면 점검을 함께 실행. 결과와 캡처는 .out 폴더에만 남김
cd "$(dirname "$0")"; export OUT="${OUT:-$PWD/.out}"; mkdir -p "$OUT"
(cd ../src && cat data.js fig.js core.js sets.js plates.js view.js stats.js extra.js act.js) > "$OUT/all.js"
node --check "$OUT/all.js" || exit 1
python ../src/build.py || exit 1
timeout 85 node run.mjs test > "$OUT"/o.t &
timeout 85 node run.mjs shots a0.json > "$OUT"/o.0 &
timeout 85 node run.mjs shots a1.json > "$OUT"/o.1 &
timeout 85 node run.mjs shots a2.json > "$OUT"/o.2 &
timeout 85 node run.mjs shots s4.json > "$OUT"/o.4 &
timeout 85 node run.mjs shots s6.json > "$OUT"/o.5 &
timeout 85 node run.mjs shots s8.json > "$OUT"/o.6 &
timeout 85 node run.mjs shots s7.json > "$OUT"/o.7 &
timeout 85 node run.mjs shots a3.json > "$OUT"/o.8 &
timeout 85 node run.mjs shots a4.json > "$OUT"/o.9 &
wait
cd "$OUT" && cat o.t o.0 o.1 o.2 o.4 o.5 o.6 o.7 o.8 o.9 | sed 's/","/\n/g' | cut -c1-420
