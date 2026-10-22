package dev.jarlens.report;

import dev.jarlens.JarLens;
import dev.jarlens.model.AnalysisReport;

/**
 * Self-contained interactive HTML report: summary cards, a drill-down treemap,
 * sortable tables and a duplicate-class explorer. No external assets — the JSON
 * report is embedded as the data payload and everything renders with vanilla JS.
 */
public final class HtmlReport {

    private HtmlReport() {}

    public static String render(AnalysisReport r) {
        String data = JsonReport.render(r);
        return PAGE
                .replace("%%VERSION%%", JarLens.VERSION)
                .replace("%%DATA%%", data);
    }

    private static final String PAGE = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>JarLens report</title>
            <style>
            :root{
              --bg:#0b0e14; --panel:#11151d; --panel2:#151b26; --border:#232c3d;
              --text:#e8ebf2; --muted:#8b93a7; --accent:#5eead4; --accent2:#a78bfa;
              --warn:#fbbf24; --bad:#f87171; --good:#34d399;
              --radius:14px;
            }
            *{box-sizing:border-box}
            body{margin:0;background:var(--bg);color:var(--text);
              font-family:ui-sans-serif,system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif;
              line-height:1.55}
            .wrap{max-width:1180px;margin:0 auto;padding:32px 20px 64px}
            header.hero{margin-bottom:28px}
            .eyebrow{display:inline-flex;align-items:center;gap:8px;font-size:12px;letter-spacing:.14em;
              text-transform:uppercase;color:var(--accent);font-weight:700;margin-bottom:10px}
            .eyebrow .dot{width:8px;height:8px;border-radius:50%;background:var(--accent);
              box-shadow:0 0 12px var(--accent)}
            h1{font-size:clamp(28px,4vw,44px);margin:0 0 6px;letter-spacing:-.02em}
            h1 .file{color:var(--accent)}
            .sub{color:var(--muted);font-size:15px;margin:0}
            .cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:14px;margin:26px 0}
            .card{background:linear-gradient(180deg,var(--panel2),var(--panel));
              border:1px solid var(--border);border-radius:var(--radius);padding:16px 18px}
            .card .k{font-size:12px;color:var(--muted);text-transform:uppercase;letter-spacing:.08em}
            .card .v{font-size:26px;font-weight:750;margin-top:4px;letter-spacing:-.01em}
            .card .v small{font-size:13px;color:var(--muted);font-weight:500}
            .card.warn .v{color:var(--warn)} .card.bad .v{color:var(--bad)} .card.good .v{color:var(--good)}
            section.panel{background:var(--panel);border:1px solid var(--border);border-radius:var(--radius);
              padding:22px;margin:22px 0}
            section.panel h2{margin:0 0 4px;font-size:20px;letter-spacing:-.01em}
            section.panel p.hint{margin:0 0 14px;color:var(--muted);font-size:13.5px}
            #crumb{display:flex;flex-wrap:wrap;gap:6px;align-items:center;margin-bottom:12px;font-size:13px}
            #crumb button{background:none;border:1px solid var(--border);color:var(--text);border-radius:8px;
              padding:4px 10px;cursor:pointer;font-size:13px}
            #crumb button:hover{border-color:var(--accent);color:var(--accent)}
            #crumb .sep{color:var(--muted)}
            #treemap{position:relative;height:480px;border-radius:10px;overflow:hidden;
              background:#0d1119;border:1px solid var(--border)}
            .tm-node{position:absolute;overflow:hidden;border:1px solid rgba(0,0,0,.45);border-radius:4px;
              cursor:pointer;transition:filter .12s ease}
            .tm-node:hover{filter:brightness(1.25);z-index:5}
            .tm-label{padding:6px 8px;font-size:11.5px;line-height:1.35;color:#fff;
              text-shadow:0 1px 3px rgba(0,0,0,.7);pointer-events:none;word-break:break-all}
            .tm-label b{display:block;font-size:12px}
            #tooltip{position:fixed;pointer-events:none;background:#0d1119f2;border:1px solid var(--border);
              border-radius:10px;padding:10px 12px;font-size:12.5px;display:none;z-index:50;max-width:320px;
              box-shadow:0 8px 30px rgba(0,0,0,.5)}
            #tooltip .t{font-weight:700;margin-bottom:2px;word-break:break-all}
            #tooltip .m{color:var(--muted)}
            table{width:100%;border-collapse:collapse;font-size:13.5px}
            thead th{position:sticky;top:0;background:var(--panel2);text-align:left;padding:10px 12px;
              color:var(--muted);font-size:12px;text-transform:uppercase;letter-spacing:.06em;
              cursor:pointer;user-select:none;white-space:nowrap;border-bottom:1px solid var(--border)}
            thead th:hover{color:var(--accent)}
            thead th .arr{color:var(--accent)}
            tbody td{padding:9px 12px;border-bottom:1px solid #1a2130;vertical-align:top}
            tbody tr:hover td{background:#ffffff08}
            td.num,th.num{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}
            td.mono{font-family:ui-monospace,SFMono-Regular,Menlo,Consolas,monospace;font-size:12.5px;
              word-break:break-all}
            .badge{display:inline-block;padding:2px 10px;border-radius:999px;font-size:11.5px;font-weight:700;
              letter-spacing:.04em}
            .badge.ok{background:#34d39922;color:var(--good);border:1px solid #34d39955}
            .badge.diff{background:#f8717122;color:var(--bad);border:1px solid #f8717155}
            .badge.n{background:#a78bfa22;color:var(--accent2);border:1px solid #a78bfa55}
            tr.duprow{cursor:pointer}
            tr.detail td{background:#0d1119;border-bottom:1px solid var(--border)}
            .occ{width:100%;font-size:12.5px}
            .occ td{padding:6px 10px}
            .search{width:100%;max-width:340px;background:#0d1119;border:1px solid var(--border);
              border-radius:10px;color:var(--text);padding:10px 14px;font-size:14px;margin-bottom:12px}
            .search:focus{outline:none;border-color:var(--accent)}
            footer{margin-top:36px;color:var(--muted);font-size:13px;display:flex;
              justify-content:space-between;flex-wrap:wrap;gap:8px}
            footer a{color:var(--accent);text-decoration:none}
            @media (max-width:640px){ #treemap{height:360px} .wrap{padding:20px 14px 48px} }
            </style>
            </head>
            <body>
            <div class="wrap">
              <header class="hero">
                <div class="eyebrow"><span class="dot"></span>JarLens %%VERSION%% &middot; jar x-ray</div>
                <h1>Where did the megabytes go in <span class="file" id="fileName"></span>?</h1>
                <p class="sub" id="genLine"></p>
              </header>

              <div class="cards" id="cards"></div>

              <section class="panel">
                <h2>Package treemap</h2>
                <p class="hint">Area = uncompressed size. Click a block to drill into a package; hover for details.</p>
                <div id="crumb"></div>
                <div id="treemap"></div>
              </section>

              <section class="panel">
                <h2>Duplicate classes <span class="badge n" id="dupCount"></span></h2>
                <p class="hint">Same class found in more than one archive unit. <b>DIFFERS</b> means the copies are
                not byte-identical &mdash; a shading or version-conflict smell. Click a row for details.</p>
                <input class="search" id="dupSearch" type="search" placeholder="Filter classes&hellip;">
                <table>
                  <thead><tr>
                    <th data-k="cls">Class</th><th class="num" data-k="copies">Copies</th>
                    <th class="num" data-k="wasted">Wasted</th><th data-k="identical">Bytes</th>
                  </tr></thead>
                  <tbody id="dupBody"></tbody>
                </table>
              </section>

              <section class="panel">
                <h2>Packages by size</h2>
                <p class="hint">Click a column header to sort.</p>
                <table>
                  <thead><tr>
                    <th data-t="pkg" data-k="qname">Package</th><th class="num" data-t="pkg" data-k="size">Size</th>
                    <th class="num" data-t="pkg" data-k="share">Share</th><th class="num" data-t="pkg" data-k="classes">Classes</th>
                    <th class="num" data-t="pkg" data-k="resources">Resources</th>
                  </tr></thead>
                  <tbody id="pkgBody"></tbody>
                </table>
              </section>

              <section class="panel">
                <h2>Nested archives</h2>
                <p class="hint">Jars, wars and ears bundled inside the analyzed archive.</p>
                <table>
                  <thead><tr>
                    <th data-t="nest" data-k="path">Archive</th><th class="num" data-t="nest" data-k="size">Size</th>
                    <th class="num" data-t="nest" data-k="entries">Entries</th><th class="num" data-t="nest" data-k="classes">Classes</th>
                  </tr></thead>
                  <tbody id="nestBody"></tbody>
                </table>
              </section>

              <section class="panel">
                <h2>Largest entries</h2>
                <p class="hint">Biggest single entries in the archive.</p>
                <table>
                  <thead><tr>
                    <th data-t="big" data-k="path">Entry</th><th class="num" data-t="big" data-k="size">Size</th>
                    <th data-t="big" data-k="kind">Kind</th>
                  </tr></thead>
                  <tbody id="bigBody"></tbody>
                </table>
              </section>

              <footer>
                <span id="footLeft"></span>
                <span>Generated by <a href="https://github.com/judd69/jarlens">JarLens</a> &mdash; zero-dependency Java jar analysis</span>
              </footer>
            </div>
            <div id="tooltip"></div>
            <script>
            window.JARLENS_DATA = %%DATA%%;
            </script>
            <script>
            (function(){
              "use strict";
              const D = window.JARLENS_DATA;
              const $ = s => document.querySelector(s);

              function fmt(n){
                if(n==null||n<0) return "n/a";
                if(n<1024) return n+" B";
                const u=["KB","MB","GB","TB"]; let v=n, i=-1;
                do{ v/=1024; i++; }while(v>=1024 && i<u.length-1);
                return v.toFixed(1)+" "+u[i];
              }
              const num = n => (n==null||n<0) ? "n/a" : n.toLocaleString("en-US");
              const pct = (n,t) => t>0 ? (100*n/t).toFixed(1)+"%" : "\\u2014";
              const esc = s => String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;");

              /* header + cards */
              $("#fileName").textContent = D.input;
              const gen = new Date(D.generatedAt);
              $("#genLine").textContent = "Analyzed "+gen.toLocaleString()+" \\u00b7 "+fmt(D.fileSize)+" on disk \\u00b7 "+
                fmt(D.totals.uncompressedBytes)+" uncompressed";
              const cards = [
                ["Total size", fmt(D.totals.uncompressedBytes), ""],
                ["Classes", num(D.totals.classes), ""],
                ["Packages", num(D.totals.packages), ""],
                ["Nested jars", num(D.totals.nestedArchives), D.totals.nestedArchives? "warn":""],
                ["Duplicates", num(D.totals.duplicateClasses)+"<br><small>wasting "+fmt(D.totals.duplicateWastedBytes)+"</small>",
                  D.totals.duplicateClasses? "bad":"good"],
              ];
              $("#cards").innerHTML = cards.map(c =>
                '<div class="card '+c[2]+'"><div class="k">'+c[0]+'</div><div class="v">'+c[1]+'</div></div>').join("");
              $("#footLeft").textContent = D.totals.entries.toLocaleString("en-US")+" entries \\u00b7 "+
                "compressed "+fmt(D.totals.compressedBytes);

              /* treemap */
              const tm = $("#treemap"), tip = $("#tooltip"), crumbEl = $("#crumb");
              let path = [];
              function nodeAt(){
                let n = D.packageTree;
                for(const q of path){ n = n.children.find(c=>c.qname===q); }
                return n;
              }
              function colorFor(qname, depth){
                let h=0; for(let i=0;i<qname.length;i++) h=((h*31)+qname.charCodeAt(i))>>>0;
                return "hsl("+(h%360)+",58%,"+(30+Math.min(depth,5)*4)+"%)";
              }
              function squarify(items,x,y,w,h){
                const out=[];
                const total=items.reduce((s,i)=>s+i.value,0);
                if(!(total>0)||w<=0||h<=0) return out;
                const k=(w*h)/total;
                const nodes=items.map(it=>({it:it,a:it.value*k})).filter(n=>n.a>0)
                                 .sort((a,b)=>b.a-a.a);
                let cx=x,cy=y,cw=w,ch=h,row=[],rowA=0;
                let horizontal=cw>=ch, side=horizontal?cw:ch, prev=Infinity;
                const worst=()=>{
                  let mx=0,mn=Infinity;
                  for(const n of row){ if(n.a>mx)mx=n.a; if(n.a<mn)mn=n.a; }
                  const s2=side*side, r2=rowA*rowA;
                  return Math.max(s2*mx/r2, r2/(s2*mn));
                };
                const layout=()=>{
                  if(!row.length) return;
                  const t=rowA/side;
                  if(horizontal){
                    let rx=cx;
                    for(const n of row){ const rw=n.a/t;
                      out.push({it:n.it,x:rx,y:cy,w:rw,h:t}); rx+=rw; }
                    cy+=t; ch-=t;
                  }else{
                    let ry=cy;
                    for(const n of row){ const rh=n.a/t;
                      out.push({it:n.it,x:cx,y:ry,w:t,h:rh}); ry+=rh; }
                    cx+=t; cw-=t;
                  }
                  row=[]; rowA=0; prev=Infinity;
                  horizontal=cw>=ch; side=horizontal?cw:ch;
                };
                for(const n of nodes){
                  row.push(n); rowA+=n.a;
                  const cur=worst();
                  if(cur>prev && row.length>1){
                    row.pop(); rowA-=n.a; layout();
                    row.push(n); rowA+=n.a; prev=worst();
                  }else prev=cur;
                }
                layout();
                return out;
              }
              function drawCrumb(){
                const parts=['<button data-i="-1">all</button>'];
                path.forEach((q,i)=>{
                  const short=q.split(".").pop();
                  parts.push('<span class="sep">/</span><button data-i="'+i+'">'+esc(short)+"</button>");
                });
                crumbEl.innerHTML=parts.join("");
                crumbEl.querySelectorAll("button").forEach(b=>b.addEventListener("click",()=>{
                  const i=parseInt(b.dataset.i,10);
                  path = i<0 ? [] : path.slice(0,i+1);
                  drawMap();
                }));
              }
              function drawMap(){
                drawCrumb();
                const node=nodeAt(), total=D.totals.uncompressedBytes;
                const W=tm.clientWidth, H=tm.clientHeight;
                tm.innerHTML="";
                const kids=node.children.filter(c=>c.size>0)
                                        .map(c=>({value:c.size,node:c}));
                for(const r of squarify(kids,0,0,W,H)){
                  if(r.w<2||r.h<2) continue;
                  const d=document.createElement("div");
                  d.className="tm-node";
                  d.style.cssText="left:"+r.x+"px;top:"+r.y+"px;width:"+r.w+"px;height:"+r.h+
                    "px;background:"+colorFor(r.it.node.qname,path.length);
                  const short=r.it.node.qname.split(".").pop();
                  if(r.w>52&&r.h>34) d.innerHTML='<div class="tm-label"><b>'+esc(short)+"</b>"+fmt(r.it.node.size)+"</div>";
                  else if(r.w>24&&r.h>20) d.innerHTML='<div class="tm-label">'+esc(short)+"</div>";
                  d.addEventListener("mousemove",ev=>{
                    tip.style.display="block";
                    tip.style.left=Math.min(ev.clientX+14,window.innerWidth-340)+"px";
                    tip.style.top=(ev.clientY+14)+"px";
                    tip.innerHTML='<div class="t">'+esc(r.it.node.qname)+"</div>"+
                      '<div>'+fmt(r.it.node.size)+" \\u00b7 "+pct(r.it.node.size,total)+" of total</div>"+
                      '<div class="m">'+num(r.it.node.classes)+" classes \\u00b7 "+num(r.it.node.resources)+" resources</div>";
                  });
                  d.addEventListener("mouseleave",()=>{ tip.style.display="none"; });
                  if(r.it.node.children.length){
                    d.addEventListener("click",()=>{ path.push(r.it.node.qname); drawMap(); });
                  }
                  tm.appendChild(d);
                }
                if(!kids.length) tm.innerHTML='<div style="padding:24px;color:var(--muted)">No package data here.</div>';
              }
              window.addEventListener("resize",drawMap);
              drawMap();

              /* sortable tables */
              function sortable(theadSel, tbody, columns, rows, rowHtml){
                const ths=document.querySelectorAll(theadSel+" th");
                let key=null, dir=1;
                function paint(){
                  const rs=rows.slice();
                  if(key){
                    const c=columns.find(c=>c.k===key);
                    rs.sort((a,b)=>{
                      const av=a[key], bv=b[key];
                      const cmp=c.n ? (av-bv) : String(av).localeCompare(String(bv));
                      return cmp*dir;
                    });
                  }
                  tbody.innerHTML=rs.map(rowHtml).join("");
                  ths.forEach(th=>{
                    const base=th.textContent.replace(/ [\\u25b2\\u25bc]/g,"");
                    th.innerHTML=esc(base)+(th.dataset.k===key?(' <span class="arr">'+(dir>0?"\\u25b2":"\\u25bc")+"</span>"):"");
                  });
                  afterPaint();
                }
                let afterPaint=()=>{};
                ths.forEach(th=>th.addEventListener("click",()=>{
                  const k=th.dataset.k;
                  if(key===k) dir*=-1; else { key=k; dir=1; }
                  paint();
                }));
                return { paint, onPaint:f=>{afterPaint=f;} };
              }

              /* packages */
              const pkgRows=D.packages.slice(0,200).map(p=>({qname:p.package,size:p.size,
                share:p.size/D.totals.uncompressedBytes,classes:p.classes,resources:p.resources}));
              const pkgT=sortable('th[data-t="pkg"]',$('#pkgBody'),
                [{k:"qname"},{k:"size",n:1},{k:"share",n:1},{k:"classes",n:1},{k:"resources",n:1}],
                pkgRows,
                r=>'<tr><td class="mono">'+esc(r.qname)+'</td><td class="num">'+fmt(r.size)+
                   '</td><td class="num">'+(100*r.share).toFixed(1)+'%</td><td class="num">'+num(r.classes)+
                   "</td><td class='num'>"+num(r.resources)+"</td></tr>");
              pkgT.paint();

              /* nested archives */
              const nestRows=D.nestedArchives.map(n=>({path:n.path,size:n.size,entries:n.entries,classes:n.classes}));
              const nestT=sortable('th[data-t="nest"]',$('#nestBody'),
                [{k:"path"},{k:"size",n:1},{k:"entries",n:1},{k:"classes",n:1}],
                nestRows,
                r=>'<tr><td class="mono">'+esc(r.path)+'</td><td class="num">'+fmt(r.size)+
                   '</td><td class="num">'+num(r.entries)+'</td><td class="num">'+num(r.classes)+"</td></tr>");
              nestT.paint();

              /* largest entries */
              const bigRows=D.largestEntries.map(e=>({path:e.path,size:e.size,kind:e.kind}));
              const bigT=sortable('th[data-t="big"]',$('#bigBody'),
                [{k:"path"},{k:"size",n:1},{k:"kind"}],
                bigRows,
                r=>'<tr><td class="mono">'+esc(r.path)+'</td><td class="num">'+fmt(r.size)+
                   '</td><td><span class="badge n">'+esc(r.kind)+"</span></td></tr>");
              bigT.paint();

              /* duplicates */
              $("#dupCount").textContent=D.duplicates.length+" found";
              let dupFilter="";
              $("#dupSearch").addEventListener("input",e=>{ dupFilter=e.target.value.toLowerCase(); dupT.paint(); });
              const dupHead=document.querySelectorAll('thead th[data-k]:not([data-t])');
              let dKey=null,dDir=1;
              const dupT={};
              function dupRows(){
                return D.duplicates
                  .filter(d=>!dupFilter||d.class.toLowerCase().includes(dupFilter))
                  .map(d=>({cls:d.class,copies:d.copies,wasted:d.wastedBytes,identical:d.identicalBytes,raw:d}));
              }
              dupT.paint=function(){
                const rows=dupRows();
                if(dKey) rows.sort((a,b)=>{
                  const cmp=(dKey==="cls")?a.cls.localeCompare(b.cls):(a[dKey]-b[dKey]);
                  return cmp*dDir;
                });
                const tb=$("#dupBody");
                tb.innerHTML=rows.map((r,i)=>{
                  const badge=r.identical?'<span class="badge ok">IDENTICAL</span>':'<span class="badge diff">DIFFERS</span>';
                  return '<tr class="duprow" data-i="'+i+'"><td class="mono">'+esc(r.cls)+
                    '</td><td class="num">'+r.copies+'</td><td class="num">'+fmt(r.wasted)+"</td><td>"+badge+"</td></tr>"+
                    '<tr class="detail" data-i="'+i+'" style="display:none"><td colspan="4">'+
                    '<table class="occ"><tbody>'+
                    r.raw.occurrences.map(o=>'<tr><td class="mono">'+esc(o.archive)+'</td><td class="num">'+
                      fmt(o.size)+'</td><td class="mono">sha256:'+esc(o.sha256.substring(0,12))+"\\u2026</td></tr>").join("")+
                    "</tbody></table></td></tr>";
                }).join("") || '<tr><td colspan="4" style="color:var(--muted)">No duplicate classes. Clean jar.</td></tr>';
                dupHead.forEach(th=>{
                  const base=th.textContent.replace(/ [\\u25b2\\u25bc]/g,"");
                  th.innerHTML=esc(base)+(th.dataset.k===dKey?(' <span class="arr">'+(dDir>0?"\\u25b2":"\\u25bc")+"</span>"):"");
                });
                tb.querySelectorAll("tr.duprow").forEach(tr=>tr.addEventListener("click",()=>{
                  const det=tb.querySelector('tr.detail[data-i="'+tr.dataset.i+'"]');
                  det.style.display=det.style.display==="none"?"":"none";
                }));
              };
              dupHead.forEach(th=>th.addEventListener("click",()=>{
                const k=th.dataset.k;
                if(dKey===k) dDir*=-1; else { dKey=k; dDir=1; }
                dupT.paint();
              }));
              dupT.paint();
            })();
            </script>
            </body>
            </html>
            """;
}
