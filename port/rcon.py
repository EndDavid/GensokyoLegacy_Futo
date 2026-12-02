"""Minimal RCON client: send commands to a running dev server without a player.

Used to reproduce in-game failures headlessly (summon, block interaction, ...). The server has to be
started with `enable-rcon=true` and `rcon.password` set in `run/server.properties`.
"""
import socket
import struct
import sys
import time

HOST, PORT, PASSWORD = '127.0.0.1', 25575, 'testpass'


class Rcon:
    def __init__(self):
        self.sock = socket.create_connection((HOST, PORT), timeout=10)
        self.rid = 0
        self._send(3, PASSWORD)
        if self._read()[0] == -1:
            raise SystemExit('rcon auth failed')

    def _send(self, kind, body):
        self.rid += 1
        payload = struct.pack('<ii', self.rid, kind) + body.encode('utf-8') + b'\x00\x00'
        self.sock.sendall(struct.pack('<i', len(payload)) + payload)
        return self.rid

    def _read(self):
        raw_len = self._recv(4)
        length = struct.unpack('<i', raw_len)[0]
        data = self._recv(length)
        rid, kind = struct.unpack('<ii', data[:8])
        return rid, data[8:-2].decode('utf-8', 'replace')

    def _recv(self, n):
        buf = b''
        while len(buf) < n:
            chunk = self.sock.recv(n - len(buf))
            if not chunk:
                raise SystemExit('rcon closed')
            buf += chunk
        return buf

    def cmd(self, command):
        self._send(2, command)
        return self._read()[1]

    def close(self):
        self.sock.close()


def main():
    commands = sys.argv[1:]
    if not commands:
        raise SystemExit('usage: rcon.py "<command>" ...')
    client = Rcon()
    for command in commands:
        print('>', command)
        print(client.cmd(command).strip() or '(no output)')
        time.sleep(0.4)
    client.close()


if __name__ == '__main__':
    main()
