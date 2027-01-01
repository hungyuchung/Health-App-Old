"""
把 slides.html 做成「單一檔案」的離線簡報：圖片、字型全部內嵌，
並加上播放器（換頁、編輯、儲存、講者備註、全螢幕、列印）。

用法（在專案根目錄）：
    pip install pillow fonttools brotli
    python docs/slides/build_offline.py
輸出：docs/slides/早安康_期末報告_離線版.html
"""
import base64
import io
import re
from pathlib import Path

from fontTools import subset
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
SRC = HERE / "slides.html"
OUT = HERE / "早安康_期末報告_離線版.html"
FONT = ROOT / "app/src/main/res/font/jf_openhuninn.ttf"

# 每頁的講者備註（按 N 顯示），內容同 docs/demo-script.md
NOTES = [
    "大家好，我的專題是「早安康 Morning Care」，一句話介紹：準時吃藥，換一張早安圖。",
    "長輩慢性病一天要吃好幾次藥，常忘記、也記不得吃了沒；子女不在身邊只能一直打電話問。但長輩每天一定會在 LINE 傳早安圖，所以我把「按時吃藥」變成「做早安圖的花朵」。",
    "同一個 App，一開始選「我是長輩」或「我是家人」。長輩不用帳號密碼，只要把 6 位數號碼給家人；藥品由家人設定，長輩只要在時間到時按一個大按鈕。",
    "核心是提醒與回報；再加上回診行事曆、遠端調整長輩畫面；AI 拍藥袋；最後是亮點早安圖。（30 秒，時間不夠可一句帶過）",
    "按鈕至少 60dp、黏土風讓長輩一看就知道可以按、粉圓字體、文字都能唸出來。字太小時，家人可以遠端把長輩手機的字放大。",
    "按時吃藥 +1、一天吃完 +2、連續 7 天 +5；晚吃不給花但永遠不扣花。花可以做早安圖、解鎖背景；背景是程式畫的，雲端只存參數。",
    "左長輩、右家人、中間 Firebase：匿名登入、Firestore 即時同步、Security Rules、AI Logic 呼叫 Gemini。重點：鬧鐘排在長輩手機本機，沒網路也會準時響。",
    "家人新增藥品 → 同步到長輩手機排鬧鐘 → 響鈴 → 按吃好了 → 家人即時看到；超過 30 分鐘沒吃，家人會收到通知。（可略）",
    "課程內容對照：Compose、ViewModel、Intent、通知與 BroadcastReceiver、AlarmManager／WorkManager、Firebase、檔案分享，還有老師教的 AdMob。",
    "AI 分兩層：ML Kit 在手機上辨識文字，Gemini 整理成欄位。防止亂編：輸入 Brunch 這種不是藥的字，AI 回報認不出來就不寫。沒網路改用內建規則；沒有 API 金鑰外洩問題。",
    "要求 AI 用 JSON 回答並回報 recognized；程式看到 false 就拒絕，請家人確認藥名。",
    "setAlarmClock 最準時；打卡紀錄 ID 固定「日期_時間_藥」，按兩次也只記一筆。（可略）",
    "不放橫幅、不放插頁，家人端沒有廣告。只有長輩自己選擇看獎勵廣告換花，看前先說明怎麼關；每天有上限，不取代吃藥動機。使用官方測試 ID。（展示用上限 10 次，正式版建議 2 次）",
    "Demo 約 4 分鐘：先把吃藥時間設在 2 分鐘後，等鬧鐘的時間示範拍藥袋 AI。鬧鐘沒響就先做早安圖；網路出問題就播預錄影片。",
    "挑 2 個講：LINE 分享空白圖（預覽被回收 → 另外隱形畫一張）；AI 幫 Brunch 編藥效（加 recognized 判斷）。",
    "下一步：邀請長輩試用（問卷已設計）、家人送花。心得：＿＿＿",
    "謝謝聆聽，歡迎老師與同學提問。",
]


def data_uri(data: bytes, mime: str) -> str:
    return f"data:{mime};base64,{base64.b64encode(data).decode()}"


def image_uri(path: Path, max_w: int, max_ratio: float | None) -> str:
    im = Image.open(path).convert("RGB")
    if max_ratio and im.height > im.width * max_ratio:  # 手機長截圖：只保留上方會顯示的部分
        im = im.crop((0, 0, im.width, int(im.width * max_ratio)))
    if im.width > max_w:
        im = im.resize((max_w, round(im.height * max_w / im.width)), Image.LANCZOS)
    buf = io.BytesIO()
    im.save(buf, "JPEG", quality=86, optimize=True)
    return data_uri(buf.getvalue(), "image/jpeg")


def font_uri(text: str) -> str:
    # 常用字（Big5 常用字 A440–C67E＋符號 A140–A3BF）＋簡報裡出現的字，之後編輯新增的字也多半有
    chars = set(text)
    for hi in range(0xA1, 0xC7):
        for lo in list(range(0x40, 0x7F)) + list(range(0xA1, 0xFF)):
            try:
                chars.add(bytes([hi, lo]).decode("big5"))
            except UnicodeDecodeError:
                pass
    chars.update(chr(c) for c in range(0x20, 0x7F))
    opts = subset.Options()
    opts.flavor = "woff2"
    opts.layout_features = ["*"]
    font = subset.load_font(str(FONT), opts)
    sub = subset.Subsetter(opts)
    sub.populate(text="".join(chars))
    sub.subset(font)
    buf = io.BytesIO()
    subset.save_font(font, buf, opts)
    return data_uri(buf.getvalue(), "font/woff2")


PLAYER_CSS = """
/* ===== 離線播放器 ===== */
html,body{margin:0;height:100%;background:#2b2623;overflow:hidden}
#stage{position:absolute;left:0;top:0;width:1280px;height:720px;transform-origin:0 0}
#stage .slide{position:absolute;left:0;top:0;margin:0;visibility:hidden}
#stage .slide.active{visibility:visible}
.slide aside{display:none}
.editing [contenteditable]{outline:2px dashed rgba(154,78,8,.45);outline-offset:2px}
#bar{position:fixed;left:50%;bottom:14px;transform:translateX(-50%);display:flex;gap:8px;align-items:center;
  background:rgba(255,253,248,.92);border:1px solid #E3D3C0;border-radius:999px;padding:6px 10px;
  font:14px 'Microsoft JhengHei','PingFang TC',sans-serif;color:#3B2F2A;box-shadow:0 6px 20px rgba(0,0,0,.25);
  z-index:10;opacity:.3;transition:opacity .2s}
#bar:hover,#bar.on{opacity:1}
#bar button{font:inherit;border:1px solid #E0CDB8;background:#fff;border-radius:999px;padding:4px 12px;cursor:pointer;color:#3B2F2A}
#bar button.act{background:#2F4A3A;color:#fff;border-color:#2F4A3A}
#notes{position:fixed;left:16px;right:16px;bottom:64px;max-height:30vh;overflow:auto;background:rgba(255,253,248,.97);
  border:1px solid #E3D3C0;border-radius:14px;padding:12px 16px;font:19px/1.65 'Microsoft JhengHei','PingFang TC',sans-serif;
  color:#3B2F2A;display:none;z-index:10}
@media print{
  html,body{overflow:visible;height:auto;background:none}
  #bar,#notes{display:none!important}
  #stage{position:static;transform:none!important;width:auto;height:auto}
  #stage .slide{position:relative;visibility:visible}
}
"""

PLAYER_HTML = """
<div id="notes">（本頁沒有備註）</div>
<div id="bar">
<button id="prev" title="上一頁（←）">◀</button><span id="count"></span><button id="next" title="下一頁（→）">▶</button>
<button id="edit" title="編輯模式（E；Esc 結束）">編輯</button><button id="save" title="下載修改後的檔案（Ctrl+S）">儲存</button>
<button id="note" title="講者備註（N）">備註</button><button id="full" title="全螢幕（F）">全螢幕</button><button id="print" title="列印或另存 PDF">列印</button>
</div>
<script>
(function(){
  const slides=[...document.querySelectorAll('#stage > section')];
  const stage=document.getElementById('stage');
  let i=Math.max(0,Math.min(slides.length-1,(parseInt(location.hash.slice(1))||1)-1)),editing=false,showNotes=false;
  function fit(){const s=Math.min(innerWidth/1280,innerHeight/720);stage.style.transform=`translate(${(innerWidth-1280*s)/2}px,${(innerHeight-720*s)/2}px) scale(${s})`;}
  function show(n){
    i=Math.max(0,Math.min(slides.length-1,n));
    slides.forEach((s,k)=>s.classList.toggle('active',k===i));
    document.getElementById('count').textContent=(i+1)+' / '+slides.length;
    history.replaceState(null,'','#'+(i+1));
    const a=slides[i].querySelector('aside');
    document.getElementById('notes').textContent=a&&a.textContent.trim()?a.textContent.trim():'（本頁沒有備註）';
  }
  // 可編輯的元素：直接含有文字的元素（不含程式碼以外的圖片、裝飾）
  function editables(){
    const out=[];
    slides.forEach(s=>s.querySelectorAll('*').forEach(el=>{
      if(['IMG','SVG','STYLE','SCRIPT','BR'].includes(el.tagName))return;
      const own=[...el.childNodes].some(n=>n.nodeType===3&&n.textContent.trim());
      if(own&&!out.some(p=>p.contains(el)))out.push(el);
    }));
    return out;
  }
  function setEdit(on){
    editing=on;document.body.classList.toggle('editing',on);
    document.getElementById('edit').classList.toggle('act',on);
    document.getElementById('bar').classList.toggle('on',on);
    if(on){editables().forEach(el=>el.setAttribute('contenteditable','true'));
      if(showNotes){const a=slides[i].querySelector('aside');const n=document.getElementById('notes');n.contentEditable='true';n.oninput=()=>{if(a)a.textContent=n.textContent;};}}
    else{document.querySelectorAll('[contenteditable]').forEach(el=>el.removeAttribute('contenteditable'));}
  }
  function save(){
    const was=editing;setEdit(false);
    const clone=document.documentElement.cloneNode(true);
    clone.querySelectorAll('section').forEach(s=>s.classList.remove('active'));
    clone.querySelector('#stage').removeAttribute('style');
    clone.querySelector('#notes').removeAttribute('style');
    const html='<!DOCTYPE html>\\n'+clone.outerHTML;
    const a=document.createElement('a');
    a.href=URL.createObjectURL(new Blob([html],{type:'text/html'}));
    a.download='早安康_期末報告_離線版.html';
    document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),1000);
    if(was)setEdit(true);
  }
  const $=id=>document.getElementById(id);
  $('prev').onclick=()=>show(i-1);$('next').onclick=()=>show(i+1);
  $('edit').onclick=()=>setEdit(!editing);$('save').onclick=save;
  $('note').onclick=()=>{showNotes=!showNotes;$('notes').style.display=showNotes?'block':'none';$('note').classList.toggle('act',showNotes);};
  $('full').onclick=()=>document.fullscreenElement?document.exitFullscreen():document.documentElement.requestFullscreen();
  $('print').onclick=()=>{setEdit(false);print();};
  addEventListener('keydown',e=>{
    if(editing){ if(e.key==='Escape')setEdit(false); else if(e.key==='s'&&(e.ctrlKey||e.metaKey)){e.preventDefault();save();} return; }
    if(e.key==='s'&&(e.ctrlKey||e.metaKey)){e.preventDefault();save();}
    else if(['ArrowRight','PageDown',' ','Enter'].includes(e.key)){e.preventDefault();show(i+1);}
    else if(['ArrowLeft','PageUp','Backspace'].includes(e.key)){e.preventDefault();show(i-1);}
    else if(e.key==='Home')show(0);else if(e.key==='End')show(slides.length-1);
    else if(e.key==='f'||e.key==='F')$('full').click();
    else if(e.key==='n'||e.key==='N')$('note').click();
    else if(e.key==='e'||e.key==='E')setEdit(true);
  });
  stage.addEventListener('click',e=>{if(!editing)show(e.clientX>innerWidth/2?i+1:i-1);});
  addEventListener('resize',fit);fit();show(i);
})();
</script>
"""


def main():
    html = SRC.read_text(encoding="utf-8")

    # 1. 圖片內嵌
    def img(m):
        rel = m.group(1)
        path = (HERE / rel).resolve()
        is_diagram = "screenshots" not in rel
        uri = image_uri(path, 2000 if is_diagram else 560, None if is_diagram else 2.6)
        return f'src="{uri}"'
    html = re.sub(r'src="(\.\./[^"]+\.png)"', img, html)

    # 2. 講者備註：每頁 </section> 前加 <aside>
    parts = html.split("</section>")
    assert len(parts) - 1 == len(NOTES), f"{len(parts) - 1} 頁，但有 {len(NOTES)} 則備註"
    html = "".join(p + (f"  <aside>{NOTES[k]}</aside>\n</section>" if k < len(NOTES) else "")
                   for k, p in enumerate(parts))

    # 3. 字型內嵌（子集）
    text = re.sub(r"<[^>]+>", "", html)
    html = html.replace("src:url(../../app/src/main/res/font/jf_openhuninn.ttf)",
                        f"src:url({font_uri(text)}) format('woff2')")

    # 4. 播放器
    html = html.replace("</style>", PLAYER_CSS + "</style>", 1)
    html = html.replace("<body>", '<body>\n<div id="stage">', 1)
    html = html.replace("</body>", "</div>\n" + PLAYER_HTML + "</body>", 1)
    html = html.replace("<!--\n  期末報告簡報", """<!--
  離線版簡報（單一檔案，圖片與字型都已內嵌，可以直接寄給別人或放隨身碟）
  ・← → / 空白鍵：換頁　F：全螢幕　N：講者備註
  ・E：編輯模式，直接點文字修改（Esc 結束）；按「儲存」或 Ctrl+S 下載修改後的 HTML
  ・「列印」→ 另存為 PDF（邊界：無、勾選「背景圖形」）
  原始版說明：期末報告簡報""", 1)

    OUT.write_text(html, encoding="utf-8")
    print(f"{OUT.name}: {OUT.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
