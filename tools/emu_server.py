import http.server
import io
import os
import socketserver
import urllib.parse

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "emu_fixture")
os.makedirs(ROOT, exist_ok=True)
PORT = 8000
HLS_VARIANT = "https://test-streams.mux.dev/x36xhzz/url_6/193039199_mp4_h264_aac_hq_7.m3u8"
MP4 = "https://test-streams.mux.dev/x36xhzz/url_6/url_846/193039199_mp4_h264_aac_hq_7.ts"
MASTER = (
    "#EXTM3U\n"
    "#EXT-X-STREAM-INF:BANDWIDTH=836280,RESOLUTION=848x480\n"
    f"{HLS_VARIANT}\n"
).encode()

MOVIES = [
    ("Transformacao de Natal 4K [DV][HDR]", "UHD| 4K ⭐", "8.1"),
    ("Dossie Fauci 4K", "UHD| 4K ⭐", "7.4"),
    ("Untold - Mr. T: Eu Tenho Pena do Tolo 4K [DV][HDR]", "UHD| 4K ⭐", "7.9"),
    ("Star Wars: O Mandaloriano e Grogu", "Aventura", "8.7"),
    ("Corrida Contra o Tempo (2026)", "Acao", "7.2"),
    ("Dupla Explosiva (2017)", "Comedia", "6.9"),
    ("13 Minutos de Tormenta (2021)", "Drama", "6.4"),
    ("Mestre Bhagat Singh (2026)", "Drama", "7.8"),
    ("Natal em Maple Valley", "ESPECIAL DE NATAL ⭐", "6.8"),
    ("Um Natal no Rancho (2021)", "ESPECIAL DE NATAL ⭐", "6.2"),
    ("Muito Alem dos Limites", "Crime", "7.1"),
    ("Homens Perigosos", "Aventura", "6.6"),
    ("La Captura (2026)", "UHD| 4K ⭐", "7.0"),
    ("Risos Soltos", "Comedia", "6.1"),
    ("Planeta Azul", "Documentario", "8.4"),
    ("Galaxia Perdida", "Ficcao Cientifica", "7.3"),
]
SERIES = [
    ("Ted Lasso", "SÉRIES | ♦ APPLE", 3),
    ("A Grande Familia", "Netflix", 2),
    ("Novela Da Tarde", "Novelas", 2),
    ("Dorama Do Amor", "SÉRIES | ♦ PRIME", 2),
    ("Anime Da Meia Noite", "Crunchyroll", 2),
    ("Misterio Da Casa", "SÉRIES | ♦ 37", 2),
]
CHANNELS = [
    ("(00) |US| NFL Network", "PPV | NFL", "nfl.us"),
    ("(02) 15:00 Miami", "PPV | NFL", ""),
    ("(03) 15:00 Dallas", "PPV | AMAZON PRIME ⚽", ""),
    ("Globo 4K", "UHD| 4K ⭐", "globo.br"),
    ("Globo SP FHD", "CANAIS | ABERTOS", "globo.sp"),
    ("A Fazenda 2026 Cam 1", "A FAZENDA 2026 ⭐", ""),
    ("[24H] A Grande Familia 13", "CANAIS 24H |", ""),
    ("SporTV FHD", "CANAIS | FHD", "sportv"),
    ("UFC 300 Main Card", "ESPN | UFC", ""),
    ("Netflix Ao Vivo", "CANAIS | NETFLIX", ""),
]

PALETTE = [
    (23, 58, 122), (122, 32, 48), (28, 84, 66), (96, 62, 20),
    (58, 32, 96), (20, 72, 96), (112, 44, 72), (44, 62, 32),
]


def poster(idx):
    w, h = 300, 450
    base = PALETTE[idx % len(PALETTE)]
    img = Image.new("RGB", (w, h), base)
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / h
        col = tuple(int(c * (0.55 + 0.75 * t)) for c in base)
        d.line([(0, y), (w, y)], fill=col)
    d.ellipse([w // 2 - 70, 110, w // 2 + 70, 250], outline=(255, 255, 255), width=3)
    d.polygon([(w // 2 - 22, 150), (w // 2 - 22, 210), (w // 2 + 34, 180)], fill=(255, 255, 255))
    buf = io.BytesIO()
    img.save(buf, "JPEG", quality=82)
    return buf.getvalue()


def build_list():
    out = ["#EXTM3U"]
    n = 0
    for name, group, tvg in CHANNELS:
        n += 1
        out.append(
            f'#EXTINF:-1 tvg-id="{tvg}" tvg-logo="http://10.0.2.2:{PORT}/img/{n}.jpg?v=2" group-title="{group}",{name}'
        )
        out.append(f"http://10.0.2.2:{PORT}/live/u/p/{n}.m3u8")
    for i, (name, group, rating) in enumerate(MOVIES):
        n += 1
        out.append(
            f'#EXTINF:-1 tvg-logo="http://10.0.2.2:{PORT}/img/{n}.jpg?v=2" group-title="{group}",{name}'
        )
        out.append(f"http://10.0.2.2:{PORT}/movie/u/p/{n}.mp4")
    for name, group, eps in SERIES:
        for e in range(1, eps + 1):
            n += 1
            out.append(
                f'#EXTINF:-1 tvg-logo="http://10.0.2.2:{PORT}/img/{n}.jpg?v=2" group-title="{group}",{name} S01E{e:02d}'
            )
            out.append(f"http://10.0.2.2:{PORT}/series/u/p/{n}.mp4")
    text = "\n".join(out) + "\n"
    with open(os.path.join(ROOT, "list.m3u"), "w", encoding="utf-8") as f:
        f.write(text)
    return n


TOTAL = build_list()


class Handler(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def do_GET(self):
        path = urllib.parse.urlparse(self.path).path
        if path == "/list.m3u":
            body = open(os.path.join(ROOT, "list.m3u"), "rb").read()
            self.send_response(200)
            self.send_header("Content-Type", "audio/x-mpegurl")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        if path.startswith("/img/"):
            idx = int(path.rsplit("/", 1)[1].split(".")[0])
            body = poster(idx)
            self.send_response(200)
            self.send_header("Content-Type", "image/jpeg")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        if path.startswith("/live/") and path.endswith(".m3u8"):
            self.send_response(200)
            self.send_header("Content-Type", "application/vnd.apple.mpegurl")
            self.send_header("Content-Length", str(len(MASTER)))
            self.end_headers()
            self.wfile.write(MASTER)
            return
        if path.startswith(("/movie/", "/series/")):
            self.send_response(302)
            self.send_header("Location", MP4)
            self.end_headers()
            return
        self.send_response(404)
        self.end_headers()


if __name__ == "__main__":
    socketserver.TCPServer.allow_reuse_address = True
    with socketserver.ThreadingTCPServer(("0.0.0.0", PORT), Handler) as httpd:
        print(f"fixture pronto: {TOTAL} itens em http://0.0.0.0:{PORT}/list.m3u", flush=True)
        httpd.serve_forever()