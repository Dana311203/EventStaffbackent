from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json

assignments = []


class EventStaffHandler(BaseHTTPRequestHandler):
    def _send_json(self, status, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path != "/assignments":
            self._send_json(404, {"error": "not found"})
            return
        self._send_json(200, assignments)

    def do_POST(self):
        if self.path != "/assignments":
            self._send_json(404, {"error": "not found"})
            return

        length = int(self.headers.get("Content-Length", "0"))
        try:
            payload = json.loads(self.rfile.read(length).decode("utf-8"))
            assignments.append(payload)
            self._send_json(200, payload)
        except Exception as error:
            self._send_json(400, {"error": str(error)})

    def log_message(self, format, *args):
        print("%s - %s" % (self.address_string(), format % args), flush=True)


if __name__ == "__main__":
    server = ThreadingHTTPServer(("0.0.0.0", 8080), EventStaffHandler)
    print("EventStaff sync server listening on http://0.0.0.0:8080", flush=True)
    server.serve_forever()
