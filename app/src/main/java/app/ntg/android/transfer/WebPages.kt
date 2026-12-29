package app.ntg.android.transfer

object WebPages {
    private const val HEAD = """<!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>NTG · enviar lista</title><style>
:root{color-scheme:dark}
body{margin:0;background:#050A18;color:#EAF6FF;font:16px/1.5 system-ui,Segoe UI,Roboto,sans-serif;padding:20px}
h1{font-size:30px;margin:0 0 4px;letter-spacing:2px;font-weight:800;background:linear-gradient(90deg,#22E5FF,#D946EF);-webkit-background-clip:text;background-clip:text;color:transparent}
p.sub{color:#9AA7C7;margin:0 0 20px}
label{display:block;margin:14px 0 6px;color:#9AA7C7;font-size:14px}
input,select{width:100%;box-sizing:border-box;background:#0B1226;border:1px solid #232B47;color:#EAF6FF;border-radius:10px;padding:12px;font-size:16px}
input[type=file]{padding:10px}
button{margin-top:22px;width:100%;background:linear-gradient(90deg,#22E5FF,#D946EF);color:#050A18;border:0;border-radius:12px;padding:14px;font-size:17px;font-weight:700}
.card{background:#0B1226;border:1px solid #232B47;border-radius:16px;padding:18px;max-width:520px;margin:0 auto}
.hide{display:none}
a{color:#22E5FF}
</style></head><body><div class="card">"""

    private const val FOOT = "</div></body></html>"

    fun setupPage(): String = HEAD + """
<h1>NTG</h1>
<p class="sub">Envie a lista do celular para a TV. Escolha o formato e toque em enviar.</p>
<form method="post" action="/config" enctype="multipart/form-data">
<label for="mode">Formato da lista</label>
<select id="mode" name="mode" onchange="var m=this.value;document.getElementById('f_url').className=(m=='m3u_url')?'':'hide';document.getElementById('f_file').className=(m=='m3u_file')?'':'hide';document.getElementById('f_xt').className=(m=='xtream')?'':'hide';">
<option value="m3u_url">URL M3U / M3U8</option>
<option value="m3u_file">Arquivo .m3u do celular</option>
<option value="xtream">Xtream Codes (servidor, usuário, senha)</option>
</select>
<div id="f_url">
<label for="url">URL da lista</label>
<input id="url" name="url" type="url" placeholder="http://servidor/get.php?username=...&type=m3u_plus">
</div>
<div id="f_file" class="hide">
<label for="file">Arquivo .m3u / .m3u8 (até 20 MB)</label>
<input id="file" name="file" type="file" accept=".m3u,.m3u8,audio/x-mpegurl">
</div>
<div id="f_xt" class="hide">
<label for="host">Servidor (http://host:porta)</label>
<input id="host" name="host" type="url" placeholder="http://servidor:80">
<label for="user">Usuário</label>
<input id="user" name="user" autocomplete="username">
<label for="pass">Senha</label>
<input id="pass" name="pass" type="password" autocomplete="current-password">
</div>
<label for="name">Nome da lista (opcional)</label>
<input id="name" name="name" placeholder="Minha lista">
<label for="epg">URL XMLTV do guia (opcional)</label>
<input id="epg" name="epg" type="url" placeholder="http://servidor/xmltv.php">
<button type="submit">Enviar para a TV</button>
</form>
""" + FOOT

    fun donePage(name: String): String = HEAD + """
<h1>Lista recebida!</h1>
<p class="sub">"$name" foi enviada para a TV. Pode voltar para a TV: o catálogo está carregando.</p>
<p><a href="/">Enviar outra lista</a></p>
""" + FOOT

    fun errorPage(msg: String): String = HEAD + """
<h1>Não deu certo</h1>
<p class="sub">$msg</p>
<p><a href="/">Tentar de novo</a></p>
""" + FOOT
}