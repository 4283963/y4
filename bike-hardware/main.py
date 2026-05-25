import random
import time
import requests
import json
import threading
from http.server import HTTPServer, BaseHTTPRequestHandler
from typing import Dict, List, Any, Optional
from dataclasses import dataclass, field, asdict

BACKEND_URL = "http://localhost:8080/api/docks"
HARDWARE_LISTEN_HOST = "0.0.0.0"
HARDWARE_LISTEN_PORT = 8081
REPORT_INTERVAL = 10
DOCK_COUNT = 10
LOW_BATTERY_THRESHOLD = 20
STUCK_LOCK_PROBABILITY = 0.02
BATTERY_DRAIN_RATE = 0.5


@dataclass
class Dock:
    dock_id: str
    battery: float
    lock_open: bool
    stuck: bool = False

    def to_dict(self) -> Dict[str, Any]:
        return {
            "dockId": self.dock_id,
            "battery": self.battery,
            "lockOpen": self.lock_open,
            "stuck": self.stuck,
        }


class ForceUnlockHandler(BaseHTTPRequestHandler):
    simulator: Optional['BikeHardwareSimulator'] = None

    def do_POST(self):
        if self.path == "/force-unlock":
            try:
                content_length = int(self.headers.get("Content-Length", 0))
                body = self.rfile.read(content_length)
                payload = json.loads(body.decode("utf-8"))
                dock_id = payload.get("dockId")

                if not dock_id:
                    self.send_error(400, "dockId is required")
                    return

                if self.simulator is None:
                    self.send_error(500, "simulator not initialized")
                    return

                dock = self.simulator.force_unlock(dock_id)
                if dock:
                    self.send_response(200)
                    self.send_header("Content-Type", "application/json")
                    self.end_headers()
                    response = {
                        "status": "ok",
                        "dockId": dock_id,
                        "stuck": dock.stuck,
                        "lockOpen": dock.lock_open,
                        "message": f"{dock_id} 车锁连续触发三次强力解锁",
                    }
                    self.wfile.write(json.dumps(response, ensure_ascii=False).encode("utf-8"))
                else:
                    self.send_error(404, f"Dock {dock_id} not found")
            except Exception as e:
                self.send_error(500, str(e))
        else:
            self.send_error(404, "Not Found")

    def log_message(self, format, *args):
        print(f"[HTTP] {args[0]}")


class BikeHardwareSimulator:
    def __init__(self, dock_count: int = DOCK_COUNT):
        self.docks: List[Dock] = []
        self._lock = threading.Lock()
        for i in range(1, dock_count + 1):
            dock_id = f"DOCK-{i:03d}"
            battery = random.uniform(60, 100)
            lock_open = random.choice([True, False])
            self.docks.append(Dock(dock_id=dock_id, battery=battery, lock_open=lock_open))
        print(f"[HARDWARE] 初始化 {dock_count} 个车桩模拟端")
        for d in self.docks:
            status = "开锁" if d.lock_open else "关锁"
            print(f"  {d.dock_id}: 电量={d.battery:.1f}%, {status}")

    def update_state(self):
        with self._lock:
            for dock in self.docks:
                dock.battery = max(0.0, dock.battery - random.uniform(0, BATTERY_DRAIN_RATE * 2))
                if dock.stuck:
                    if random.random() < 0.3:
                        dock.stuck = False
                        dock.lock_open = random.choice([True, False])
                        print(f"[HARDWARE] {dock.dock_id}: 车锁恢复正常")
                else:
                    if random.random() < STUCK_LOCK_PROBABILITY:
                        dock.stuck = True
                        print(f"[HARDWARE] {dock.dock_id}: 车锁卡住了!")
                    elif not dock.stuck:
                        if random.random() < 0.08:
                            dock.lock_open = not dock.lock_open

    def force_unlock(self, dock_id: str) -> Optional[Dock]:
        with self._lock:
            for dock in self.docks:
                if dock.dock_id == dock_id:
                    print(f"\n{'='*60}")
                    print(f"[HARDWARE] ⚡⚡⚡ 收到后端强力解锁指令: {dock_id}")
                    print(f"[HARDWARE] 🔧 {dock_id} 车锁连续触发三次强力解锁")
                    print(f"[HARDWARE]    第 1 次: 脉冲电流 5A, 持续 200ms")
                    print(f"[HARDWARE]    第 2 次: 脉冲电流 5A, 持续 200ms")
                    print(f"[HARDWARE]    第 3 次: 脉冲电流 5A, 持续 200ms")
                    dock.stuck = False
                    dock.lock_open = True
                    print(f"[HARDWARE] ✅ {dock_id} 车锁已弹开 (开锁状态)")
                    print(f"{'='*60}\n")
                    return dock
        return None

    def report_status(self):
        with self._lock:
            payload = {
                "timestamp": int(time.time() * 1000),
                "docks": [d.to_dict() for d in self.docks],
            }
        try:
            resp = requests.post(BACKEND_URL + "/report", json=payload, timeout=5)
            if resp.status_code == 200:
                low_bats = [d.dock_id for d in self.docks if d.battery < LOW_BATTERY_THRESHOLD]
                stucks = [d.dock_id for d in self.docks if d.stuck]
                summary = f"[HARDWARE] 上报成功 ({len(self.docks)} 个车桩)"
                if low_bats:
                    summary += f" | 低电量: {', '.join(low_bats)}"
                if stucks:
                    summary += f" | 卡锁: {', '.join(stucks)}"
                print(summary)
            else:
                print(f"[HARDWARE] 上报失败: HTTP {resp.status_code}")
        except requests.exceptions.ConnectionError:
            print(f"[HARDWARE] 无法连接后端 {BACKEND_URL}，稍后重试...")
        except Exception as e:
            print(f"[HARDWARE] 上报异常: {e}")

    def run(self):
        print(f"[HARDWARE] HTTP 指令服务监听: http://{HARDWARE_LISTEN_HOST}:{HARDWARE_LISTEN_PORT}")
        print(f"[HARDWARE] 开始运行，每 {REPORT_INTERVAL} 秒上报一次到 {BACKEND_URL}")
        print("[HARDWARE] 按 Ctrl+C 停止\n")
        try:
            while True:
                self.update_state()
                self.report_status()
                time.sleep(REPORT_INTERVAL)
        except KeyboardInterrupt:
            print("\n[HARDWARE] 模拟端已停止")


def start_http_server(simulator: BikeHardwareSimulator):
    ForceUnlockHandler.simulator = simulator
    server = HTTPServer((HARDWARE_LISTEN_HOST, HARDWARE_LISTEN_PORT), ForceUnlockHandler)
    server.serve_forever()


if __name__ == "__main__":
    sim = BikeHardwareSimulator()
    http_thread = threading.Thread(target=start_http_server, args=(sim,), daemon=True)
    http_thread.start()
    sim.run()
