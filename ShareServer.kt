package com.narutoshare.app

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.util.Locale

class ShareServer(context: Context, port: Int) : NanoHTTPD("0.0.0.0", port) {
    private val folder = File(context.getExternalFilesDir(null), "NarutoShare").apply { mkdirs() }

    override fun serve(session: IHTTPSession): Response {
        return try {
            when {
                session.method == Method.GET && (session.uri == "/" || session.uri == "/index.html") ->
                    newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", PAGE)
                session.method == Method.GET && session.uri == "/api/files" -> listFiles()
                session.method == Method.GET && session.uri.startsWith("/download/") -> download(session.uri.removePrefix("/download/"))
                session.method == Method.POST && session.uri == "/upload" -> upload(session)
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
            }
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Transfer error: ${e.message}")
        }
    }

    private fun listFiles(): Response {
        val array = JSONArray()
        folder.listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase(Locale.ROOT) }?.forEach {
            array.put(JSONObject().put("name", it.name).put("size", it.length()))
        }
        return newFixedLengthResponse(Response.Status.OK, "application/json", array.toString())
    }

    private fun upload(session: IHTTPSession): Response {
        val rawName = session.parameters["name"]?.firstOrNull() ?: "received_file"
        val decoded = try { URLDecoder.decode(rawName, "UTF-8") } catch (_: Exception) { rawName }
        val safeName = File(decoded.replace("\\", "/")).name
            .replace(Regex("[^A-Za-z0-9._() -]"), "_").take(150).ifBlank { "received_file" }
        var target = File(folder, safeName)
        var n = 1
        while (target.exists()) {
            val base = safeName.substringBeforeLast(".", safeName)
            val ext = if (safeName.contains(".")) "." + safeName.substringAfterLast(".") else ""
            target = File(folder, "$base ($n)$ext")
            n++
        }
        val length = session.headers["content-length"]?.toLongOrNull() ?: -1L
        if (length < 0) return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Missing content length")
        session.inputStream.use { input ->
            FileOutputStream(target).use { output ->
                val buffer = ByteArray(64 * 1024)
                var remaining = length
                while (remaining > 0) {
                    val count = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    remaining -= count
                }
                if (remaining != 0L) {
                    target.delete()
                    return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Upload was interrupted")
                }
            }
        }
        return newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("name", target.name).toString())
    }

    private fun download(encoded: String): Response {
        val name = try { URLDecoder.decode(encoded, "UTF-8") } catch (_: Exception) { encoded }
        val file = File(folder, File(name).name)
        if (!file.exists() || !file.isFile) return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
        val response = newChunkedResponse(Response.Status.OK, mime(file.name), file.inputStream())
        response.addHeader("Content-Disposition", "attachment; filename*=UTF-8''" + java.net.URLEncoder.encode(file.name, "UTF-8").replace("+", "%20"))
        return response
    }

    private fun mime(name: String): String {
        val ext = name.substringAfterLast(".", "").lowercase(Locale.ROOT)
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"; "png" -> "image/png"; "gif" -> "image/gif"; "webp" -> "image/webp"
            "mp4" -> "video/mp4"; "mp3" -> "audio/mpeg"; "pdf" -> "application/pdf"; "txt" -> "text/plain"
            "zip" -> "application/zip"; "apk" -> "application/vnd.android.package-archive"
            else -> "application/octet-stream"
        }
    }

    companion object {
        private val PAGE = """
<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="theme-color" content="#171923"><title>Naruto Share</title>
<style>
*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at top,#51301f,#171923 55%);color:#fff;font-family:system-ui,Arial;padding:18px}
main{max-width:720px;margin:auto}.hero{text-align:center;padding:18px 8px}.logo{font-size:48px}
h1{margin:0;color:#ff8738;letter-spacing:2px}.sub{color:#e4b18e;font-size:11px;letter-spacing:2px}
.card{background:#242938;border:1px solid #ffffff20;border-radius:16px;padding:17px;margin:14px 0}
h2{font-size:16px;color:#ffc36b;margin:0 0 12px}.pick{display:block;text-align:center;padding:24px;border:2px dashed #ff8738;border-radius:12px;background:#ff873810}
input[type=file]{width:100%;margin:12px 0;color:#ddd}button{border:0;border-radius:10px;padding:12px 16px;background:#f36b25;color:white;font-weight:800;width:100%;margin-top:8px}
.item{display:flex;gap:10px;align-items:center;justify-content:space-between;border-top:1px solid #ffffff18;padding:12px 0;font-size:13px;overflow-wrap:anywhere}
a{color:#ffc36b;text-decoration:none;font-weight:700}.muted{color:#aeb5c5;font-size:12px}.progress{height:7px;background:#151923;border-radius:9px;margin-top:8px;overflow:hidden}.bar{height:100%;background:#ff8738;width:0}
</style></head><body><main><div class="hero"><div class="logo">🍥</div><h1>NARUTO SHARE</h1><div class="sub">NINJA SPEED • LOCAL FILE TRANSFER</div></div>
<div class="card"><h2>📤 SEND FILES TO THIS DEVICE</h2><div class="muted">Choose one or more files. Keep this page open until upload finishes.</div>
<label class="pick">🥷 Choose files<input id="files" type="file" multiple></label><button onclick="uploadFiles()">UPLOAD SELECTED FILES</button><div id="progress"></div><div id="msg" class="muted"></div></div>
<div class="card"><h2>📥 FILES AVAILABLE TO DOWNLOAD</h2><div id="list" class="muted">Loading files…</div><button onclick="loadFiles()" style="background:#394156">↻ REFRESH FILE LIST</button></div>
<div class="muted" style="text-align:center;padding:15px">Files are stored in this host device's app storage. Connect only with people on a trusted private network.</div>
</main><script>
async function loadFiles(){let box=document.getElementById('list');try{let r=await fetch('/api/files'),items=await r.json();box.innerHTML='';if(!items.length){box.textContent='No files shared yet.';return}items.forEach(f=>{let d=document.createElement('div');d.className='item';let name=document.createElement('span');name.textContent=f.name+' · '+(f.size/1048576).toFixed(2)+' MB';let a=document.createElement('a');a.textContent='DOWNLOAD';a.href='/download/'+encodeURIComponent(f.name);d.append(name,a);box.append(d)})}catch(e){box.textContent='Cannot load file list.'}}
async function uploadFiles(){let input=document.getElementById('files'),files=[...input.files],msg=document.getElementById('msg'),p=document.getElementById('progress');if(!files.length){msg.textContent='Choose files first.';return}for(let i=0;i<files.length;i++){let f=files[i],row=document.createElement('div');row.className='muted';row.textContent='Uploading '+f.name+'…';let prog=document.createElement('div');prog.className='progress';let bar=document.createElement('div');bar.className='bar';prog.append(bar);p.append(row,prog);try{let response=await fetch('/upload?name='+encodeURIComponent(f.name),{method:'POST',headers:{'Content-Type':'application/octet-stream'},body:f});if(!response.ok)throw Error(await response.text());bar.style.width='100%';row.textContent='✓ Uploaded '+f.name}catch(e){row.textContent='✕ Failed '+f.name+': '+e.message}}msg.textContent='Upload queue finished.';input.value='';loadFiles()}
loadFiles();
</script></body></html>
        """.trimIndent()
    }
}
