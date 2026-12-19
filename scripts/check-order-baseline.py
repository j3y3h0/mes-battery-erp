"""01단계. 두 데모를 새 프로세스로 각각 두 번 실행하고 결과와 포트 반환을 확인한다."""

import os
import re
import socket
import subprocess
import time
from pathlib import Path

ERP = Path(__file__).resolve().parents[1]
EXPECTED = [
    r"ERP DEMO01 RELEASED, CELL-P55 계획 10개",
    r"MES Closed 양품 9개 불량 1개",
    r"ERP 수신 2027-01-02T09:00:00(?:Z|\+00:00) 양품 9개 불량 1개",
    r"ERP CELL-P55 전체 재고 FG-A 9개, SCRAP 1개",
]


def check_ports():
    for port in (5188, 5189):
        with socket.socket() as probe:
            probe.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            probe.bind(("127.0.0.1", port))
            probe.listen()


def check_evidence(output):
    lines = [line for line in output.splitlines() if "[근거: order:DEMO01#" in line]
    if len(lines) != len(EXPECTED):
        raise ValueError(f"DEMO01 근거가 4개여야 합니다. 실제 {len(lines)}개")
    for index, (pattern, line) in enumerate(zip(EXPECTED, lines)):
        if not re.fullmatch(rf"- {pattern} \[근거: order:DEMO01#{index}\]", line):
            raise ValueError(f"DEMO01 근거 #{index} 불일치. 기대한 형식은 {pattern}")


def main():
    for repo in ("mes-battery-erp", "mes-battery-formation", "mes-battery-copilot"):
        sha = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ERP.parent / repo, text=True)
        print(repo, sha.strip(), flush=True)

    for mode in ("memory", "spring"):
        for attempt in (1, 2):
            check_ports()
            print(f"{mode} {attempt}/2 시작", flush=True)
            start = time.monotonic()
            try:
                result = subprocess.run(
                    ["bash", "scripts/order-demo.sh", mode],
                    cwd=ERP,
                    env={**os.environ, "PYTHONOPTIMIZE": "0"},
                    stdout=subprocess.PIPE,
                    encoding="utf-8",
                    check=True,
                )
            finally:
                check_ports()
            check_evidence(result.stdout)
            print(f"{mode} {attempt}/2 통과 ({time.monotonic() - start:.2f}초)", flush=True)


if __name__ == "__main__":
    main()
