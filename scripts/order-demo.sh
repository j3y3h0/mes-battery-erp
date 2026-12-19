#!/usr/bin/env bash
# 세 저장소를 같은 상위 폴더에 둔다. 전용 프로세스만 종료한다.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
mes="$root/mes-battery-formation"
cd "$root/mes-battery-erp"
export NO_PROXY=127.0.0.1,localhost
export no_proxy="$NO_PROXY"
erp=http://127.0.0.1:5188
shop=http://127.0.0.1:5189
for port in 5188 5189; do
  python3 -c 'import socket,sys; s=socket.socket(); s.setsockopt(socket.SOL_SOCKET,socket.SO_REUSEADDR,1); s.bind(("127.0.0.1",int(sys.argv[1])))' "$port"
done
pids=()
cleanup() {
  for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
  wait || true
}
trap cleanup EXIT
ready() {
  for attempt in {1..180}; do
    kill -0 "$1" || return 1
    if curl -fs "$2" >/dev/null; then return 0; fi
    sleep 1
  done
  return 1
}
dotnet build "$mes/tools/OrderDemo" -v:q
case "${1:-memory}" in
 memory)
   dotnet build "$mes/src/backend/Mes.Erp.Mock" -v:q
   dotnet "$mes/src/backend/Mes.Erp.Mock/bin/Debug/net8.0/Mes.Erp.Mock.dll" --urls "$erp" &
   ;;
 spring)
   (cd backend && bash gradlew bootJar)
   java -jar backend/build/libs/mes-battery-erp-backend-*[0-9A-Z].jar --spring.profiles.active=local --server.address=127.0.0.1 \
     --server.port=5188 '--spring.datasource.url=jdbc:h2:mem:demo;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1' \
     --spring.jpa.show-sql=false &
   ;;
 *) exit 2 ;;
esac
pids+=("$!")
ready "${pids[0]}" "$erp/erp/v1/work-orders?cursor=0"
order='{"erpOrderNo":"DEMO01","itemCode":"CELL-P55","quantity":10,"dueDate":"2027-01-03","lineCode":"F1","status":"RELEASED"}'
if [[ ${1:-memory} == spring ]]; then
  token=$(curl -fsS "$erp/api/auth/login" --json '{"username":"planner","password":"planner123"}' | python3 -c 'import json,sys; print(json.load(sys.stdin)["data"]["accessToken"])')
  curl -fsS "$erp/api/production-orders" -H "Authorization: Bearer $token" --json "$order"
else
  curl -fsS "$erp/erp/v1/_admin/work-orders" --json "$order"
fi
dotnet "$mes/tools/OrderDemo/bin/Debug/net8.0/OrderDemo.dll" --ErpUrl "$erp" &
pids+=("$!")
ready "${pids[1]}" "$shop/api/v1/work-orders/WO-DEMO01"
cd "$root/mes-battery-copilot"
COPILOT_MES_READ_TOKEN=local-demo COPILOT_ERP_URL="$erp" COPILOT_MES_URL="$shop" uv run python - <<'PY'
import asyncio
from copilot.config import Settings
from copilot.tools.orders import clients, HttpReader, OrderTool
from copilot.tools.base import ToolContext, ToolRegistry
from copilot.agent.loop import Agent
from copilot.clock import SystemClock
from copilot.llm.demo import DemoRulesLLM
async def run():
    erp, mes = clients(Settings(_env_file=None))
    async with erp, mes:
        registry = ToolRegistry()
        registry.register(OrderTool(HttpReader(erp), HttpReader(mes)))
        result = await Agent(DemoRulesLLM(), registry, SystemClock()).run(
            "생산오더 DEMO01 실적과 재고", ToolContext("demo", ("supervisor",)))
        print(result.answer)
        assert len(result.evidence)==4
        assert result.answer.count("양품 9개 불량 1개")==2
        assert "FG-A 9개" in result.answer and "SCRAP 1개" in result.answer
asyncio.run(run())
PY
