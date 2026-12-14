#!/usr/bin/env bash
# Homologa backend, compositor e navegador reais com MySQL isolado e dependências externas simuladas.
set -euo pipefail
repo_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
cd "$repo_dir"
: "${KIT_TEST_COMPOSE_PROJECT:?Informe o projeto Compose exclusivo desta homologação}"
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -XX:ActiveProcessorCount=2 -XX:+UseSerialGC"
if [[ -z "${KIT_TEST_DB_HOST:-}" && "${DOCKER_HOST:-}" == tcp://sandbox-docker:* ]]; then
  export KIT_TEST_DB_HOST=sandbox-docker
fi
if [[ "${KIT_TEST_REVIEW_CYCLE:-false}" == true ]]; then
  export KIT_TEST_REFERENCE=true KIT_TEST_REFERENCE_VERSION=3
fi
round_dir="$(mktemp -d "$(git rev-parse --git-path private-kit-XXXXXX)")"
round_dir="$(cd "$round_dir" && pwd)"
if [[ "${KIT_TEST_WITH_VIDEO:-false}" == true ]]; then
  mkdir -p "$round_dir/media"
  ffmpeg -hide_banner -loglevel error -f lavfi -i color=c=purple:s=360x640:d=1 -f lavfi -i sine=frequency=440:duration=1 -vf 'drawtext=text=Homologacao local:fontcolor=white:fontsize=24:x=20:y=h-60' -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest -movflags +faststart "$round_dir/media/ad.mp4"
  ffmpeg -hide_banner -loglevel error -f lavfi -i color=c=blue:s=360x640:d=1 -f lavfi -i sine=frequency=660:duration=1 -vf 'drawtext=text=Homologacao local:fontcolor=white:fontsize=24:x=20:y=h-60' -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest -movflags +faststart "$round_dir/media/hero.mp4"
  export KIT_LOCAL_VIDEO_MEDIA_DIR="$round_dir/media"
  export KIT_LOCAL_VIDEO_FIXTURE="$round_dir/video-fixture.json"
  python3 - "$round_dir" <<'PY'
import hashlib,json,pathlib,sys
root=pathlib.Path(sys.argv[1])
proof=dict(evidenceType='LEARNING_CYCLE_VIDEO_INTEGRATION_V1',mode='PRIVATE_PDE',destinationUrl='https://127.0.0.1:57284/api/pde/kit/private/v1/prototype',paymentEnabled=False,publicationAuthorized=False,campaignAuthorized=False,mediaSpendAuthorized=False,technicalValidationRequired=True,humanApprovalReused=True)
for index,(key,role,name) in enumerate((('campaignVideo','AD','ad'),('heroVideo','LANDING_HERO','hero'))):
    proof[key]=dict(assetId=90055+index,role=role,assetUrl=f'https://127.0.0.1:57284/__kit-test-media/{name}.mp4',durationSeconds=1,sha256=hashlib.sha256((root/'media'/f'{name}.mp4').read_bytes()).hexdigest(),captions='Homologacao local',captionsBurnedIn=True,reviewStatus='APPROVED',reviewedBy='Fixture local, sem aceite humano real',reviewedAt='2026-10-10T00:00:00Z')
(root/'video-fixture.json').write_text(json.dumps(proof))
PY
fi
backend_pid=''
worker_pid=''
tls_pid=''
cleanup() {
  docker compose -p "$KIT_TEST_COMPOSE_PROJECT" -f infra/testing/private-kit/compose.yml logs --no-color mysql >"$round_dir/mysql.log" 2>&1 || true
  if [[ -n "${KIT_TEST_EVIDENCE_DIR:-}" ]]; then mkdir -p "$KIT_TEST_EVIDENCE_DIR"; cp -a "$round_dir/." "$KIT_TEST_EVIDENCE_DIR/"; fi
  if [[ -n "$worker_pid" ]]; then kill "$worker_pid" 2>/dev/null || true; fi
  if [[ -n "$backend_pid" ]]; then kill "$backend_pid" 2>/dev/null || true; fi
  if [[ -n "$tls_pid" ]]; then kill "$tls_pid" 2>/dev/null || true; fi
  docker compose -p "$KIT_TEST_COMPOSE_PROJECT" -f infra/testing/private-kit/compose.yml down --volumes --remove-orphans
}
trap cleanup EXIT
mvn -q -f backend/ads-service/pom.xml spotless:check '-DspotlessFiles=.*(KitPrivate.*|KitPrototypeCapabilities.*|KitArtifactContract.*|LearningCycle(ValueFlow.*|PrototypeRegistrationTest|Service)|PdeAgentValidationGateActivityExecutor(Test)?)[.]java'
mvn -q -f backend/ads-service/pom.xml test-compile dependency:build-classpath -Dmdep.outputFile="$round_dir/backend-classpath" -DincludeScope=test -DskipTests
mvn -q -f lead-portal-payments-service/pom.xml test-compile dependency:build-classpath -Dmdep.outputFile="$round_dir/worker-classpath" -DincludeScope=test -DskipTests
docker compose -p "$KIT_TEST_COMPOSE_PROJECT" -f infra/testing/private-kit/compose.yml up -d --wait
# As aplicações locais usam mocks; agente explícito evita attach dinâmico indisponível na sandbox.
mock_agent() {
  python3 - "$1" <<'PYAGENT'
import pathlib,sys
entries=pathlib.Path(sys.argv[1]).read_text().strip().split(':')
print(next(p for p in entries if pathlib.Path(p).name.startswith('byte-buddy-agent-') and p.endswith('.jar')))
PYAGENT
}
backend_mock_agent="$(mock_agent "$round_dir/backend-classpath")"
worker_mock_agent="$(mock_agent "$round_dir/worker-classpath")"
backend_cp="backend/ads-service/target/test-classes:backend/ads-service/target/classes:$(cat "$round_dir/backend-classpath")"
java -Xmx384m -Dserver.tomcat.threads.max=4 -Dspring.datasource.hikari.maximum-pool-size=2 -Dspring.datasource.hikari.minimum-idle=1 -javaagent:"$backend_mock_agent" -cp "$backend_cp" com.marketinghub.pde.kit.privateprototype.v1.KitPrivateLocalApplication >"$round_dir/backend.log" 2>&1 &
backend_pid=$!
for attempt in {1..60}; do
  if curl --fail --silent http://127.0.0.1:57282/api/pde/kit/private/v1/prototype > /dev/null; then break; fi
  if ! kill -0 "$backend_pid" 2>/dev/null || (( attempt == 60 )); then cat "$round_dir/backend.log"; exit 1; fi
  sleep 1
done
# O servidor abre a porta antes dos ApplicationRunners; aguardar a prova física do armazenamento.
for attempt in {1..60}; do
  if grep -Fq 'PRIVATE_KIT_STORAGE_OK' "$round_dir/backend.log"; then break; fi
  if ! kill -0 "$backend_pid" 2>/dev/null || (( attempt == 60 )); then cat "$round_dir/backend.log"; exit 1; fi
  sleep 1
done
if [[ "${KIT_TEST_STORAGE_ONLY:-false}" == true ]]; then
  # A prova física termina sem abrir navegador ou iniciar o compositor.
  curl --fail --silent http://127.0.0.1:57282/api/pde/kit/private/v1/prototype > /dev/null
  printf 'Persistência MySQL 5.7 aprovada com pacote de 16 MiB.\n'
  exit 0
fi
mkdir -p "$round_dir/tls"
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -keyout "$round_dir/tls/test.key" -out "$round_dir/tls/test.crt" -subj /CN=127.0.0.1 -addext subjectAltName=IP:127.0.0.1 >"$round_dir/tls/generation.log" 2>&1
export NODE_EXTRA_CA_CERTS="$round_dir/tls/test.crt"
pin="$(openssl x509 -in "$round_dir/tls/test.crt" -pubkey -noout | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | openssl base64 -A)"
chromium_path="${PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH:-/usr/bin/chromium}"
printf '#!/usr/bin/env bash\nexec %q --disable-gpu --renderer-process-limit=2 --ignore-certificate-errors-spki-list=%q "$@"\n' "$chromium_path" "$pin" >"$round_dir/tls/chromium-local.sh"
chmod +x "$round_dir/tls/chromium-local.sh"
bash -n "$round_dir/tls/chromium-local.sh"
shellcheck "$round_dir/tls/chromium-local.sh"
export PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH="$round_dir/tls/chromium-local.sh"
LOCAL_TLS_DIRECTORY="$round_dir/tls" LOCAL_TLS_UPSTREAM_PORT=57282 LOCAL_TLS_LISTEN_PORT=57284 node infra/testing/vega-integrity-cycle/local-tls.mjs >"$round_dir/tls/server.log" 2>&1 &
tls_pid=$!
for attempt in {1..30}; do
  if curl --cacert "$round_dir/tls/test.crt" --fail --silent https://127.0.0.1:57284/api/pde/kit/private/v1/prototype > /dev/null; then break; fi
  if ! kill -0 "$tls_pid" 2>/dev/null || (( attempt == 30 )); then cat "$round_dir/tls/server.log"; exit 1; fi
  sleep 1
done
worker_cp="lead-portal-payments-service/target/test-classes:lead-portal-payments-service/target/classes:$(cat "$round_dir/worker-classpath")"
java -Xmx256m -javaagent:"$worker_mock_agent" -Djava.awt.headless=true -cp "$worker_cp" com.marketinghub.payments.service.kit.privateprototype.v1.PrivateKitLocalApplication "$round_dir/compositions" >"$round_dir/worker.log" 2>&1 &
worker_pid=$!
for attempt in {1..30}; do
  if grep -Fq 'Started PrivateKitLocalApplication' "$round_dir/worker.log"; then break; fi
  if ! kill -0 "$worker_pid" 2>/dev/null || (( attempt == 30 )); then cat "$round_dir/worker.log"; exit 1; fi
  sleep 1
done
cat >"$round_dir/input.json" <<'JSON'
{"mode":"TECHNICAL","sourceReference":"experiment:9007","productId":8007,"productSlug":"kit-local-nails","profileCode":"nails-v1","cycleId":7007,"prototypeVersion":"v1","captureSessionId":"kit-local-round","sourceUrl":"https://127.0.0.1:57284/api/pde/kit/private/v1/prototype"}
JSON
python3 - "$round_dir/input.json" "$round_dir/other-product.json" <<'PY'
import json,sys
value=json.load(open(sys.argv[1]))
value.update(mode='TECHNICAL',productId=8018,cycleId=7018,sourceReference='experiment:9018',productSlug='kit-local-barber',profileCode='barber-v1',prototypeVersion='barber-candidate-v1',captureSessionId='kit-local-other-product')
with open(sys.argv[2],'w') as output:json.dump(value,output)
PY
if [[ "${KIT_TEST_WITH_VIDEO:-false}" == true ]]; then
  python3 - "$round_dir/input.json" "$round_dir/other-product.json" <<'PY'
import json,pathlib,sys,urllib.request,uuid
for name in sys.argv[1:]:
    path=pathlib.Path(name);value=json.loads(path.read_text())
    payload=dict(requestKey=str(uuid.uuid4()),productId=value['productId'],cycleId=value['cycleId'],prototypeVersion=value['prototypeVersion'],scenarioCode='ADHERENT',deviceProfile='DESKTOP_1440')
    request=urllib.request.Request('http://127.0.0.1:57282/api/pde/kit/private/v1/internal/sessions',data=json.dumps(payload).encode(),headers={'Content-Type':'application/json','X-PDE-Internal-Token':'kit-local-internal-only'})
    with urllib.request.urlopen(request) as response:created=json.load(response)
    value['videoIntegration']=created['session']['videoIntegration']
    assert value['videoIntegration'] is not None
    path.write_text(json.dumps(value))
PY
fi
if [[ "${KIT_TEST_REVIEW_CYCLE:-false}" == true ]]; then
  export PDE_INTERNAL_API_TOKEN=kit-local-internal-only
  node customer-agent-worker/src/main/resources/browser/private-kit-harness.mjs "$round_dir/input.json" "$round_dir/report.json" "$round_dir/captures"
  node infra/testing/private-kit/beauty-coverage.mjs "$round_dir/beauty-coverage"
  node infra/testing/private-kit/review-cycle-local.mjs "$round_dir"
  kill "$worker_pid"
  wait "$worker_pid" || true
  worker_pid=''
  node infra/testing/private-kit/controls.mjs "$round_dir/controls.json"
  KIT_SCENARIO_LOCAL=true KIT_REVIEW_ONLY=true KIT_SCENARIO_INPUT_KEYS=KIT_FIRST,KIT_SECOND KIT_FIRST="$round_dir/review-1.json" KIT_SECOND="$round_dir/review-2.json" KIT_SCENARIO_RESULTS="$round_dir/scenario-results" mvn -q -f customer-agent-worker/pom.xml '-DargLine=-Xmx256m' -Dtest=PrivateKitScenarioIntegrationTest test >"$round_dir/review-scenarios.log" 2>&1
  exit 0
fi
if [[ "${KIT_TEST_BEAUTY_ONLY:-false}" != true ]]; then
PDE_INTERNAL_API_TOKEN=kit-local-internal-only node customer-agent-worker/src/main/resources/browser/private-kit-harness.mjs "$round_dir/input.json" "$round_dir/report.json" "$round_dir/captures"
PDE_INTERNAL_API_TOKEN=kit-local-internal-only node customer-agent-worker/src/main/resources/browser/private-kit-harness.mjs "$round_dir/other-product.json" "$round_dir/other-product-report.json" "$round_dir/other-product-captures"
KIT_SCENARIO_LOCAL=true KIT_LOCAL_INPUT="$round_dir/input.json" KIT_OTHER_LOCAL_INPUT="$round_dir/other-product.json" KIT_SCENARIO_RESULTS="$round_dir/scenario-results" mvn -q -f customer-agent-worker/pom.xml '-DargLine=-Xmx256m' -Dtest=PrivateKitScenarioIntegrationTest test >"$round_dir/scenario-integration-tests.log" 2>&1
python3 - "$round_dir" <<'PY'
import json,pathlib,shutil,sys
root=pathlib.Path(sys.argv[1])
for context,report in (('input.json','report.json'),('other-product.json','other-product-report.json')):
    source=json.loads((root/context).read_text());proof=json.loads((root/report).read_text())
    assert proof['productId']==source['productId'] and proof['sourceReference']==source['sourceReference']
    proof['cycleId']=source['cycleId']
    flow=root/'flows'/source['profileCode'];flow.mkdir(parents=True)
    (flow/'TECHNICAL.json').write_text(json.dumps(proof))
    for scenario in ('ADHERENT','RECOVERY','SAFETY'):
        shutil.copyfile(root/'scenario-results'/source['profileCode']/(scenario+'.json'),flow/(scenario+'.json'))
PY
for profile in nails-v1 barber-v1; do
  flow_dir="$round_dir/flows/$profile"
  VEGA_GATE_FLOW_ARTIFACTS="$flow_dir" PDE_OPERATIONAL_REPORT_FILE="" mvn -q -f meta-ad-approver-worker/pom.xml '-DargLine=-Xmx256m' -Dtest=CommercialBpmCycleIntegrationTest test >"$flow_dir/temis-tests.log" 2>&1
  VEGA_GATE_FLOW_ARTIFACTS="$flow_dir" mvn -q -f backend/ads-service/pom.xml '-DargLine=-Xmx256m' -Dtest=VegaCycleGateFlowIntegrationTest test >"$flow_dir/gate-tests.log" 2>&1
done
fi
PDE_INTERNAL_API_TOKEN=kit-local-internal-only node infra/testing/private-kit/beauty-coverage.mjs "$round_dir/beauty-coverage"
cat >"$round_dir/beauty-input.json" <<'JSON'
{"mode":"TECHNICAL","sourceReference":"experiment:9037","productId":8037,"productSlug":"kit-local-beauty","profileCode":"beauty-v1","specialtyCode":"hair-v1","cycleId":7037,"prototypeVersion":"beauty-candidate-v1","captureSessionId":"kit-local-beauty-round","sourceUrl":"https://127.0.0.1:57284/api/pde/kit/private/v1/prototype"}
JSON
if [[ "${KIT_TEST_REFERENCE:-false}" == true ]]; then
  python3 - "$round_dir/beauty-input.json" <<'PYREFERENCE'
import json,os,pathlib,sys
path=pathlib.Path(sys.argv[1]);value=json.loads(path.read_text())
version=os.environ.get('KIT_TEST_REFERENCE_VERSION','2')
value.update(profileCode=f'beauty-v{version}',specialtyCode=f'nails-v{version}')
path.write_text(json.dumps(value))
PYREFERENCE
fi
PDE_INTERNAL_API_TOKEN=kit-local-internal-only node customer-agent-worker/src/main/resources/browser/private-kit-harness.mjs "$round_dir/beauty-input.json" "$round_dir/beauty-report.json" "$round_dir/beauty-captures"
# A matriz técnica já materializou as mesmas fixtures. Revisores devem reutilizar os ZIPs,
# sem manter o compositor e seu heap durante as capturas executadas pelo processo Maven.
if [[ "${KIT_TEST_REFERENCE:-false}" == true ]]; then
  kill "$worker_pid"
  wait "$worker_pid" || true
  worker_pid=''
fi
KIT_SCENARIO_LOCAL=true KIT_SCENARIO_INPUT_KEYS=KIT_BEAUTY_LOCAL_INPUT KIT_BEAUTY_LOCAL_INPUT="$round_dir/beauty-input.json" KIT_SCENARIO_RESULTS="$round_dir/beauty-scenario-results" mvn -q -f customer-agent-worker/pom.xml '-DargLine=-Xmx256m' -Dtest=PrivateKitScenarioIntegrationTest test >"$round_dir/beauty-scenarios.log" 2>&1
python3 - "$round_dir" <<'PYBEAUTY'
import json,pathlib,shutil,sys
root=pathlib.Path(sys.argv[1]);flow=root/'beauty-gate';flow.mkdir()
proof=json.loads((root/'beauty-report.json').read_text());proof['cycleId']=7037
assert proof['decision']=='APPROVED' and len(proof['scenarios'])==9
(flow/'TECHNICAL.json').write_text(json.dumps(proof))
for scenario in ('ADHERENT','RECOVERY','SAFETY'):
    shutil.copyfile(root/'beauty-scenario-results'/proof['profileCode']/(scenario+'.json'),flow/(scenario+'.json'))
PYBEAUTY
VEGA_GATE_FLOW_ARTIFACTS="$round_dir/beauty-gate" PDE_OPERATIONAL_REPORT_FILE="" mvn -q -f meta-ad-approver-worker/pom.xml '-DargLine=-Xmx256m' -Dtest=CommercialBpmCycleIntegrationTest test >"$round_dir/beauty-temis.log" 2>&1
VEGA_GATE_FLOW_ARTIFACTS="$round_dir/beauty-gate" mvn -q -f backend/ads-service/pom.xml '-DargLine=-Xmx256m' -Dtest=VegaCycleGateFlowIntegrationTest test >"$round_dir/beauty-gate.log" 2>&1
if [[ "${KIT_TEST_BEAUTY_ONLY:-false}" == true ]]; then
  printf '%s\n' 'Cobertura multiperfil, matriz técnica e três callbacks independentes até Têmis/gate aprovados sem modelo pago.'
  exit 0
fi
if [[ -n "$worker_pid" ]]; then
  kill "$worker_pid"
  wait "$worker_pid" || true
  worker_pid=''
fi
PDE_INTERNAL_API_TOKEN=kit-local-internal-only node infra/testing/private-kit/controls.mjs "$round_dir/controls.json"
KIT_LOCAL_REPORT="$round_dir/report.json" mvn -q -f backend/ads-service/pom.xml '-DargLine=-Xmx256m' -Dtest=KitPrivateProofContractTest test >"$round_dir/backend-proof-tests.log" 2>&1
KIT_LOCAL_REPORT="$round_dir/report.json" mvn -q -f customer-agent-worker/pom.xml '-DargLine=-Xmx256m' -Dtest=PrivateKitHarnessContractTest test >"$round_dir/worker-proof-tests.log" 2>&1
python3 - "$round_dir/report.json" "$round_dir/other-product-report.json" <<'PY'
import json,sys
report=json.load(open(sys.argv[1]));other=json.load(open(sys.argv[2]))
assert report['decision']=='APPROVED' and len(report['scenarios'])==9 and report['providerCalls']==0
assert other['decision']=='APPROVED' and other['profileCode']=='barber-v1' and len(other['scenarios'])==9
print('Kit privado: caminhos históricos preservados, seis especialidades em duas identidades, matrizes e nove callbacks de Psique até Têmis/gate com modelos simulados, sem chamada paga ou envio externo.')
PY
