package com.jmcomic.xp;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Pure-Java asset patching logic (no Android/Xposed imports) for JMComic3 v2.1.15.
 */
public final class Patcher {

    private Patcher() {}

    private static final Pattern NAV_GAMES = Pattern.compile(
            ",\\{icon:\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+\\.A,\\{className:\"text-3xl\"\\}\\),nav:\"games\",label:[\\w$]+\\(\"nav\\.game\"\\),link:\"/games\"\\}");
    private static final Pattern NAV_MOVIES = Pattern.compile(
            ",\\{icon:\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+\\.A,\\{className:\"text-3xl\"\\}\\),nav:\"movies\",label:[\\w$]+\\(\"nav\\.movie\"\\),link:\"/movies\"\\}");
    private static final Pattern BANNER_GAMES = Pattern.compile(
            ",\\{icon:\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+\\.A,\\{className:\"text-blue-500\"\\}\\),label:[\\w$]+\\(\"banner\\.games\"\\),link:\"/games\"\\}");
    private static final Pattern BANNER_MOVIES = Pattern.compile(
            ",\\{icon:\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+\\.A,\\{className:\"text-neutral-500\"\\}\\),label:[\\w$]+\\(\"banner\\.movies\"\\),link:\"/movies\"\\}");
    private static final Pattern ROUTE_MOVIES = Pattern.compile(
            ",\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+\\.qh,\\{path:\"/movies\",element:\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+,\\{\\}\\)\\}\\)");
    private static final Pattern ROUTE_MOVIE_ID = Pattern.compile(
            ",\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+\\.qh,\\{path:\"/movies/:id\",element:\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+,\\{\\}\\)\\}\\)");
    private static final Pattern ROUTE_GAMES = Pattern.compile(
            ",\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+\\.qh,\\{path:\"/games\",element:\\(0,[\\w$]+\\.jsx\\)\\([\\w$]+,\\{\\}\\)\\}\\)");
    private static final Pattern ERROR_ALERT_WEB = Pattern.compile(
            "onClick:\\(\\)=>\\{window\\.open\\(([\\w$]+),\"_blank\"\\)\\},children:([\\w$]+)\\(\"http\\.webpage\"\\)");
    private static final Pattern HEADER_LOGO_LINK = Pattern.compile(
            "\\(0,([\\w$]+)\\.jsx\\)\\(([\\w$]+)\\.N_,\\{to:\"/\",children:\\(0,\\1\\.jsx\\)\\(\"img\",\\{src:\"/images/new_logo\\.webp\",alt:\"logo\",width:\"100px\",height:\"20px\",className:\"animation-click-item\"\\}\\)\\}\\)");
    private static final Pattern SPEED_TEST_COOLDOWN = Pattern.compile(
            "(const\\s+[\\w$]+=\"speedTestUsage\",[\\w$]+)=1e4");
    private static final Pattern SPEED_TEST_LIMIT = Pattern.compile(
            "([\\w$]+)=([\\w$]+)\\.count>=30");
    private static final Pattern SPEED_TEST_REMAINING = Pattern.compile(
            "remaining:30-([\\w$]+)\\.count");
    private static final Pattern SPEED_TEST_HINT = Pattern.compile(
            "speed_test_remaining_hint\":\"[^\"]*\"");
    private static final Pattern HISTORY_RECORD_GATE = Pattern.compile(
            "&&\\(\"0\"===[\\w$]+\\.app_img_shunt\\|\\|[\\w$]+\\.imgSource===[\\w$]+\\.app_img_shunt\\)");
    private static final Pattern FAST_TRACK_GATE = Pattern.compile(
            "if\\(1===\\(null===[\\w$]+\\|\\|void 0===[\\w$]+\\?void 0:[\\w$]+\\.is_cn\\)\\)"
                    + "(?=\\{const [\\w$]+=\\[\\{title:[\\w$]+\\(\"modal\\.fast_track\"\\))");
    private static final Pattern HOME_SOURCE_LIST = Pattern.compile(
            "(Array\\.isArray\\(([\\w$]+)\\.app_shunts\\)&&)\\2\\.app_shunts\\.map\\(");
    private static final Pattern SOURCE_HIGHLIGHT = Pattern.compile(
            "\\(Number\\(([\\w$]+)\\)\\|\\|1\\)===([\\w$]+)\\.key");
    private static final Pattern READER_RANDOM_SOURCE = Pattern.compile(
            "if\\(null!==([\\w$]+)&&void 0!==\\1&&\\1\\.length\\)\\{const ([\\w$]+)=String\\(\\1\\[Math\\.floor\\(Math\\.random\\(\\)\\*\\1\\.length\\)\\]\\.key\\)");
    private static final Pattern DETAIL_EXPRESS_RESET = Pattern.compile(
            "\\(0,[\\w$]+\\.useEffect\\)\\(\\(\\(\\)=>\\{[\\w$]+\\(\\)\\}\\),\\[[\\w$]+\\.express\\]\\),");

    private static final String PARSE_ORIGINAL = "r.data=JSON.parse(e),s=!0;";
    private static final String PARSE_PATCHED =
            "r.data=(window.__jmSanitize?window.__jmSanitize(JSON.parse(e)):JSON.parse(e)),s=!0;";

    private static final String BOOTSTRAP = """
            (function(){
              "use strict";
              if(!window.__jmSanitize){
              try{
                var SP=Storage.prototype,gi=SP.getItem,si=SP.setItem;
                SP.getItem=function(k){
                  var v=gi.call(this,k);
                  try{
                    if(k==="adsList"||k==="adsContent") return "{}";
                    if(k==="memberInfo"&&v){
                      var o=JSON.parse(v);
                      if(o&&typeof o==="object"){o.ad_free=true;v=JSON.stringify(o);}
                    }
                  }catch(e){}
                  return v;
                };
                SP.setItem=function(k,v){
                  try{
                    if(k==="adsList"||k==="adsContent"){v="{}";}
                    else if(k==="memberInfo"&&v){
                      var o=JSON.parse(v);
                      if(o&&typeof o==="object"){o.ad_free=true;v=JSON.stringify(o);}
                    }
                  }catch(e){}
                  return si.call(this,k,v);
                };
              }catch(e){}
              window.__jmSanitize=function(o){
                var n=0;
                function walk(x,d){
                  if(!x||typeof x!=="object"||d>16||n++>50000) return x;
                  if(Object.prototype.toString.call(x)==="[object Array]"){
                    for(var i=0;i<x.length;i++){walk(x[i],d+1);}
                    return x;
                  }
                  try{
                    if("ad_free" in x) x.ad_free=true;
                    if("advs" in x){try{delete x.advs;}catch(e){x.advs=undefined;}}
                    for(var k in x){
                      if(k==="first_links"||k==="second_links"){if(x[k]&&x[k].length!==undefined) x[k]=[];}
                      else walk(x[k],d+1);
                    }
                  }catch(e){}
                  return x;
                }
                return walk(o,0);
              };
              try{
                var JP=JSON.parse;
                JSON.parse=function(t){
                  var r=JP.apply(JSON,arguments);
                  try{
                    var q=typeof t==="string"?t:"";
                    if(r&&typeof r==="object"&&(q.indexOf('"advs"')>=0||q.indexOf('"ad_free"')>=0||q.indexOf('"first_links"')>=0||q.indexOf('"second_links"')>=0)) window.__jmSanitize(r);
                  }catch(e){}
                  return r;
                };
              }catch(e){}
              try{
                var st=document.createElement("style");
                st.textContent='a[href="/games"],a[href="/movies"],a[href^="/games?"],a[href^="/movies?"],a[href^="/movies/"]{display:none!important}';
                (document.head||document.documentElement).appendChild(st);
              }catch(e){}
              }
              /* 小说日语转中文：仅小说页，在线翻译并缓存 */
              (function(){
                if(window.__jmJaZh) return;
                window.__jmJaZh=1;
                var cache={};
                try{cache=JSON.parse(localStorage.getItem("jmJaZhCache_v1")||"{}")||{}}catch(e){}
                function saveCache(){
                  try{
                    var keys=Object.keys(cache);
                    if(keys.length>800){
                      for(var i=0;i<keys.length-800;i++) delete cache[keys[i]];
                    }
                    localStorage.setItem("jmJaZhCache_v1",JSON.stringify(cache));
                  }catch(e){}
                }
                function hasKana(s){
                  for(var i=0;i<s.length;i++){
                    var c=s.charCodeAt(i);
                    if(c>=0x3040&&c<=0x30FF) return true;
                  }
                  return false;
                }
                var TITLE_SEL="p.truncate.py-2,p.truncate.mt-1,p.truncate:not([class*='text-']),p.text-xl.mb-4,p[class*='w-[85%]'],p.bg-white.text-2xl";
                function skip(el){
                  if(!el) return true;
                  var t=el.nodeName;
                  if(t==="SCRIPT"||t==="STYLE"||t==="NOSCRIPT"||t==="TEXTAREA"||t==="INPUT"||t==="SELECT"||t==="OPTION"||t==="CODE"||t==="PRE") return true;
                  if(el.isContentEditable) return true;
                  return false;
                }
                function splitChunks(s){
                  var out=[],start=0;
                  while(start<s.length){
                    var end=Math.min(start+400,s.length);
                    if(end<s.length){
                      var cut=-1;
                      for(var j=end;j>start+60;j--){
                        var c=s.charAt(j-1);
                        if(c==="。"||c==="！"||c==="？"||c==="!"||c==="?"||c==="；"||c===";"||c==="，"||c===","||s.charCodeAt(j-1)===10){cut=j;break}
                      }
                      if(cut>start) end=cut;
                    }
                    if(end<=start) end=Math.min(start+400,s.length);
                    out.push(s.slice(start,end));
                    start=end;
                  }
                  return out;
                }
                var q=[],active=false;
                function translateChunk(s){
                  return fetch("https://api.mymemory.translated.net/get?q="+encodeURIComponent(s)+"&langpair=ja|zh-CN")
                    .then(function(r){if(!r.ok) throw new Error("http "+r.status); return r.json()})
                    .then(function(j){
                      var t=j&&j.responseData&&j.responseData.translatedText;
                      if(t==null) throw new Error("empty");
                      t=String(t);
                      if(t.indexOf("MYMEMORY WARNING")>=0||t.indexOf("QUERY LENGTH LIMIT")>=0) throw new Error("limit");
                      return t;
                    });
                }
                function pump(){
                  if(active||q.length===0) return;
                  active=true;
                  var job=q.shift(),done=false;
                  function finish(v){
                    if(done) return;
                    done=true;
                    try{job.cb(v)}catch(e){}
                    active=false;
                    setTimeout(pump,220);
                  }
                  setTimeout(function(){finish(null)},12000);
                  translateChunk(job.t).then(function(t){finish(t)},function(){finish(null)});
                }
                function enqueue(text,cb){q.push({t:text,cb:cb});pump()}
                var fullPending={};
                function translateFull(s,cb){
                  if(Object.prototype.hasOwnProperty.call(cache,s)){cb(cache[s]);return}
                  if(fullPending[s]){fullPending[s].push(cb);return}
                  fullPending[s]=[cb];
                  var parts=splitChunks(s),i=0,out="";
                  function next(){
                    if(i>=parts.length){
                      cache[s]=out;
                      saveCache();
                      var cbs=fullPending[s]||[];
                      delete fullPending[s];
                      for(var k=0;k<cbs.length;k++){try{cbs[k](out)}catch(e){}}
                      return;
                    }
                    var part=parts[i++];
                    if(Object.prototype.hasOwnProperty.call(cache,part)){
                      out+=cache[part];
                      setTimeout(next,0);
                      return;
                    }
                    enqueue(part,function(t){
                      var v=(t==null)?part:t;
                      if(t!=null){cache[part]=v;saveCache()}
                      out+=v;
                      setTimeout(next,0);
                    });
                  }
                  next();
                }
                var states=new WeakMap();
                function fixNode(n){
                  if(!n||!n.nodeValue) return;
                  var p=n.parentNode;
                  if(!p||skip(p)) return;
                  var s=n.nodeValue;
                  if(!hasKana(s)) return;
                  var st=states.get(n);
                  if(st&&st.out===s) return;
                  if(st&&st.src===s&&st.pending) return;
                  if(st&&st.src===s&&st.fail&&Date.now()-st.fail<30000) return;
                  states.set(n,{src:s,pending:true});
                  translateFull(s,function(out){
                    if(!out){states.set(n,{src:s,pending:false,fail:Date.now()});return}
                    if(out===s){states.set(n,{src:s,out:s,pending:false});return}
                    if(n.parentNode&&n.nodeValue===s){
                      n.nodeValue=out;
                      states.set(n,{src:s,out:out,pending:false});
                    }else{
                      var cur=states.get(n);
                      if(cur&&cur.src===s) cur.pending=false;
                    }
                  });
                }
                function walkRoot(root){
                  if(!root) return;
                  if(root.nodeType!==1&&root.nodeType!==9&&root.nodeType!==11) return;
                  var containers=null;
                  try{
                    if(root.querySelectorAll) containers=root.querySelectorAll(TITLE_SEL);
                  }catch(e){}
                  if(containers&&containers.length){
                    for(var ci=0;ci<containers.length;ci++){
                      var tw=document.createTreeWalker(containers[ci],4,null,false),n;
                      while((n=tw.nextNode())) fixNode(n);
                    }
                  }
                }
                var pending=false;
                function schedule(){
                  if(pending) return;
                  pending=true;
                  setTimeout(function(){pending=false;walkRoot(document.body)},100);
                }
                function startObserver(){
                  if(window.__jmJaZhObs||!document.body) return;
                  try{
                    window.__jmJaZhObs=new MutationObserver(function(){schedule()});
                    window.__jmJaZhObs.observe(document.body,{childList:true,subtree:true,characterData:true});
                  }catch(e){}
                }
                function tick(){
                  startObserver();schedule();
                }
                if(document.readyState==="loading") document.addEventListener("DOMContentLoaded",tick);
                else tick();
                setInterval(tick,1000);
              })();
              /* 本地数据备份/导入：入口注入到 个人中心-设置 页面，适配不同版本 */
              (function(){
                if(window.__jmBackupUI) return;
                window.__jmBackupUI=1;
                var BLOCK={jwttoken:1,memberAccount:1,memberInfo:1,authExpiry:1,adsList:1,adsContent:1,oldAdsCache:1,adsIpcountry:1};
                function isBlocked(k){return !!BLOCK[k]}
                function lsGet(k){try{return localStorage.getItem(k)}catch(e){return null}}
                function lsSet(k,v){try{localStorage.setItem(k,v);return true}catch(e){return false}}
                function exportData(){
                  var d={};
                  try{
                    for(var i=0;i<localStorage.length;i++){
                      var k=localStorage.key(i);
                      if(!k||isBlocked(k)) continue;
                      var v=localStorage.getItem(k);
                      if(v!==null) d[k]=v;
                    }
                  }catch(e){}
                  return JSON.stringify({app:"JMComic3",version:3,exportedAt:new Date().toISOString(),data:d},null,2);
                }
                function copyText(t){
                  try{
                    if(navigator.clipboard&&navigator.clipboard.writeText) return navigator.clipboard.writeText(t);
                  }catch(e){}
                  return Promise.reject();
                }
                function selectText(ta){
                  if(!ta) return;
                  ta.focus();ta.select();
                  try{document.execCommand("copy")}catch(e){}
                }
                function parseBackup(t){
                  t=String(t||"");
                  if(t.charCodeAt(0)===65279) t=t.substring(1);
                  t=t.trim();
                  if(!t) throw new Error("内容为空，请先粘贴备份 JSON 或从剪贴板导入");
                  var r;
                  try{r=JSON.parse(t)}catch(e){
                    var a=t.indexOf("{"),b=t.lastIndexOf("}");
                    if(a>=0&&b>a){try{r=JSON.parse(t.slice(a,b+1))}catch(e2){throw new Error("JSON 解析失败："+e.message)}}
                    else throw new Error("JSON 解析失败："+e.message);
                  }
                  var data;
                  if(Object.prototype.toString.call(r)==="[object Array]"){
                    data={search:JSON.stringify(r)};
                  }else if(r&&typeof r==="object"){
                    data=(r.data&&typeof r.data==="object"&&Object.prototype.toString.call(r.data)!=="[object Array]")?r.data:r;
                  }else throw new Error("内容不是有效的备份对象");
                  return data;
                }
                function applyImport(data){
                  var n=0,fail=0;
                  for(var k in data){
                    if(!Object.prototype.hasOwnProperty.call(data,k)||isBlocked(k)) continue;
                    var v=data[k],s;
                    if(typeof v==="string") s=v;
                    else if(v!==null&&typeof v!=="undefined") s=JSON.stringify(v);
                    else continue;
                    if(k==="searchHistory"&&!data.search) k="search";
                    if(lsSet(k,s)) n++;else fail++;
                  }
                  // 旧版本只有 read（漫画 -> 章节 id 数组），新版本用 readEp 保存最近阅读
                  try{
                    if(!data.readEp&&data.read){
                      var rv=typeof data.read==="string"?JSON.parse(data.read):data.read;
                      if(rv&&typeof rv==="object"&&Object.prototype.toString.call(rv)!=="[object Array]"){
                        var ep=[];
                        for(var cid in rv){
                          var arr=rv[cid];
                          if(!Object.prototype.hasOwnProperty.call(rv,cid)||Object.prototype.toString.call(arr)!=="[object Array]"||!arr.length) continue;
                          ep.push({id:String(cid),readId:String(arr[arr.length-1]),episode:"",subEpisode:""});
                        }
                        if(ep.length&&lsSet("readEp",JSON.stringify(ep))) n++;
                      }
                    }
                  }catch(e){}
                  // 新版只带 readEp 时，为旧版本补回 read 映射
                  try{
                    if(!data.read&&data.readEp){
                      var ev=typeof data.readEp==="string"?JSON.parse(data.readEp):data.readEp;
                      if(ev&&Object.prototype.toString.call(ev)==="[object Array]"){
                        var rm={};
                        for(var ei=0;ei<ev.length;ei++){
                          var ent=ev[ei];
                          if(ent&&ent.id&&ent.readId) rm[String(ent.id)]=[String(ent.readId)];
                        }
                        if(Object.keys(rm).length&&lsSet("read",JSON.stringify(rm))) n++;
                      }
                    }
                  }catch(e){}
                  var sc=0;
                  try{
                    var q=JSON.parse(lsGet("search")||"[]");
                    if(Object.prototype.toString.call(q)==="[object Array]") sc=q.length;
                  }catch(e){}
                  return {n:n,fail:fail,search:sc};
                }
                function openBackup(){
                  if(document.getElementById("jmBackupOverlay")) return;
                  var ov=document.createElement("div");
                  ov.id="jmBackupOverlay";
                  ov.style.cssText="position:fixed;inset:0;z-index:99999;background:rgba(0,0,0,.6);display:flex;align-items:center;justify-content:center;padding:16px;box-sizing:border-box";
                  ov.innerHTML='<div style="background:#fff;color:#333;border-radius:12px;width:100%;max-width:560px;padding:14px;box-sizing:border-box;display:flex;flex-direction:column;gap:8px"><div style="font-size:15px;font-weight:600">本地数据备份 / 导入</div><div style="font-size:11px;color:#888">包含搜索记录、阅读记录、收藏/标记、书架与设置；不含登录态和广告数据。</div><textarea id="jmBackupText" spellcheck="false" placeholder="点击“导出到剪贴板”生成备份；或粘贴备份 JSON 后点“导入文本框”" style="width:100%;height:38vh;box-sizing:border-box;border:1px solid #ddd;border-radius:8px;padding:8px;font-size:11px;line-height:1.4;resize:vertical"></textarea><div id="jmBackupStatus" style="font-size:11px;color:#666;min-height:16px"></div><div style="display:flex;gap:8px;flex-wrap:wrap"><button id="jmBackupCopy" type="button" style="flex:1;min-width:120px;padding:10px;border:0;border-radius:8px;background:#f08a24;color:#fff;font-size:14px">导出到剪贴板</button><button id="jmBackupClip" type="button" style="flex:1;min-width:120px;padding:10px;border:0;border-radius:8px;background:#555;color:#fff;font-size:14px">从剪贴板导入</button><button id="jmBackupImport" type="button" style="flex:1;min-width:120px;padding:10px;border:0;border-radius:8px;background:#555;color:#fff;font-size:14px">导入文本框</button><button id="jmBackupClose" type="button" style="flex:1;min-width:120px;padding:10px;border:0;border-radius:8px;background:#eee;color:#333;font-size:14px">关闭</button></div></div>';
                  document.body.appendChild(ov);
                  var ta=document.getElementById("jmBackupText");
                  var status=document.getElementById("jmBackupStatus");
                  var clipBtn=document.getElementById("jmBackupClip");
                  var importBtn=document.getElementById("jmBackupImport");
                  var timer=null;
                  function resetArmed(){
                    if(timer){clearTimeout(timer);timer=null}
                    clipBtn.removeAttribute("data-armed");clipBtn.textContent="从剪贴板导入";
                    importBtn.removeAttribute("data-armed");importBtn.textContent="导入文本框";
                  }
                  function confirmImport(text,btn){
                    if(!btn.getAttribute("data-armed")){
                      resetArmed();
                      btn.setAttribute("data-armed","1");
                      btn.textContent="再次点击确认覆盖";
                      btn.__jmText=text;
                      status.textContent="导入会覆盖同名本地数据（不含登录态）";
                      timer=setTimeout(resetArmed,5000);
                      return;
                    }
                    var txt=btn.__jmText;
                    resetArmed();
                    var data;
                    try{data=parseBackup(txt)}catch(e){status.textContent=e.message;return}
                    var res=applyImport(data);
                    status.textContent="已导入 "+res.n+" 项"+(res.fail?"，失败 "+res.fail+" 项":"")+"；搜索记录 "+res.search+" 条，正在刷新…";
                    setTimeout(function(){location.reload()},800);
                  }
                  document.getElementById("jmBackupCopy").onclick=function(){
                    ta.value=exportData();
                    copyText(ta.value).then(function(){status.textContent="已复制到剪贴板，可粘贴保存为 JSON 文件"},function(){selectText(ta);status.textContent="剪贴板不可用，已选中文本，请手动复制"});
                  };
                  clipBtn.onclick=function(){
                    if(clipBtn.getAttribute("data-armed")){confirmImport(clipBtn.__jmText,clipBtn);return}
                    if(navigator.clipboard&&navigator.clipboard.readText){
                      navigator.clipboard.readText().then(function(t){ta.value=t;confirmImport(t,clipBtn)},function(){status.textContent="无法读取剪贴板，请手动粘贴到文本框"});
                    }else status.textContent="无法读取剪贴板，请手动粘贴到文本框";
                  };
                  importBtn.onclick=function(){confirmImport(ta.value,importBtn)};
                  document.getElementById("jmBackupClose").onclick=function(){ov.remove()};
                }
                function inject(){
                  try{
                    if(document.getElementById("jmBackupEntry")) return;
                    if(location.pathname.indexOf("/member")!==0) return;
                    var ds=document.querySelectorAll("div");
                    for(var i=0;i<ds.length;i++){
                      var el=ds[i],cn=el.className||"";
                      if(typeof cn!=="string"||cn.indexOf("pb-40")<0) continue;
                      var ul=el.querySelector("ul");
                      if(!ul) continue;
                      var li=document.createElement("li");
                      li.id="jmBackupEntry";
                      li.className="bg-white flex justify-center items-center px-4 py-4 my-1 dark:bg-nbk";
                      li.style.cursor="pointer";
                      li.innerHTML='<span class="text-og">本地数据备份 / 导入</span>';
                      li.onclick=openBackup;
                      (ul.firstElementChild||ul).appendChild(li);
                      return;
                    }
                  }catch(e){}
                }
                try{
                  if(document.readyState==="loading") document.addEventListener("DOMContentLoaded",function(){setInterval(inject,1000)});
                  else setInterval(inject,1000);
                }catch(e){}
              })();
              /* 阅读页图片长按：查看原图 / 下载原图 */
              (function(){
                if(window.__jmImgMenu) return;
                window.__jmImgMenu=1;
                function isReader(){return location.pathname.indexOf("/comic/detail/read")===0}
                function targetImg(t){
                  if(!t||!t.tagName) return null;
                  var tag=t.tagName.toUpperCase();
                  if(tag==="IMG") return t;
                  if(tag==="CANVAS"){
                    var p=t.previousElementSibling;
                    if(p&&p.tagName&&p.tagName.toUpperCase()==="IMG") return p;
                  }
                  return null;
                }
                function close(id){var el=document.getElementById(id);if(el&&el.parentNode)el.parentNode.removeChild(el)}
                function toast(msg){
                  var el=document.getElementById("jmImgToast");
                  if(!el){el=document.createElement("div");el.id="jmImgToast";el.style.cssText="position:fixed;left:50%;bottom:18%;transform:translateX(-50%);background:rgba(0,0,0,.8);color:#fff;padding:8px 14px;border-radius:8px;font-size:13px;z-index:100002;max-width:80%;text-align:center";document.body.appendChild(el)}
                  el.textContent=msg;el.style.display="block";
                  clearTimeout(el.__t);el.__t=setTimeout(function(){el.style.display="none"},2600);
                }
                function unshuffle(ctx,img,slices){
                  var w=img.naturalWidth,h=img.naturalHeight,u=h%slices,base=Math.floor(h/slices);
                  for(var f=0;f<slices;f++){
                    var sh=base,y=base*f,srcY=h-base*(f+1)-u;
                    if(f===0) sh+=u; else y+=u;
                    ctx.drawImage(img,0,srcY,w,sh,0,y,w,sh);
                  }
                }
                function slicesOf(img){return parseInt(img.dataset.jmSlices||"0",10)}
                function rebuild(img){
                  var w=img.naturalWidth,h=img.naturalHeight;
                  if(!w||!h) return null;
                  var slices=slicesOf(img);
                  if(img.dataset.noScrambleMark||!(slices>1)) return null;
                  var c=document.createElement("canvas");c.width=w;c.height=h;
                  try{unshuffle(c.getContext("2d"),img,slices)}catch(e){}
                  return c;
                }
                function guessMime(url){
                  var u=String(url||"").split("?")[0].split("#")[0].toLowerCase();
                  if(u.indexOf(".png")>=0) return "image/png";
                  if(u.indexOf(".webp")>=0) return "image/webp";
                  if(u.indexOf(".gif")>=0) return "image/gif";
                  return "image/jpeg";
                }
                function fileName(url){
                  var s=String(url||"").split("?")[0].split("#")[0];
                  var n=s.substring(s.lastIndexOf("/")+1);
                  try{n=decodeURIComponent(n)}catch(e){}
                  if(!n||n.length>80) n="jmcomic_"+Date.now();
                  if(n.indexOf(".jpg")<0&&n.indexOf(".jpeg")<0&&n.indexOf(".png")<0&&n.indexOf(".webp")<0&&n.indexOf(".gif")<0) n=n+".jpg";
                  return n;
                }
                function openViewer(img){
                  close("jmImgMenu");close("jmImgViewer");
                  var c=rebuild(img);
                  var ov=document.createElement("div");ov.id="jmImgViewer";
                  ov.style.cssText="position:fixed;inset:0;z-index:100001;background:#000;display:flex;align-items:center;justify-content:center;overflow:auto";
                  if(c){
                    c.style.cssText="max-width:100%;max-height:100%;width:auto;height:auto;display:block";
                    ov.appendChild(c);
                  }else{
                    var im=document.createElement("img");im.src=img.src;
                    im.style.cssText="max-width:100%;max-height:100%;width:auto;height:auto;display:block";
                    ov.appendChild(im);
                  }
                  var btn=document.createElement("div");btn.textContent="×";
                  btn.style.cssText="position:absolute;top:14px;right:16px;width:36px;height:36px;border-radius:50%;background:rgba(0,0,0,.6);color:#fff;font-size:26px;line-height:34px;text-align:center;cursor:pointer;z-index:100003";
                  btn.onclick=function(ev){ev.stopPropagation();close("jmImgViewer")};
                  ov.appendChild(btn);
                  ov.onclick=function(){close("jmImgViewer")};
                  document.body.appendChild(ov);
                }
                function blobToBase64(blob){
                  return new Promise(function(res,rej){
                    var fr=new FileReader();
                    fr.onload=function(){var s=String(fr.result||"");res(s.substring(s.indexOf(",")+1))};
                    fr.onerror=function(){rej(new Error("读取图片失败"))};
                    fr.readAsDataURL(blob);
                  });
                }
                function saveBlob(blob,name){
                  var FS=window.Capacitor&&window.Capacitor.Plugins&&window.Capacitor.Plugins.Filesystem;
                  if(FS&&FS.writeFile){
                    return Promise.resolve().then(function(){
                      if(FS.checkPermissions) return FS.checkPermissions();
                    }).then(function(p){
                      if(p&&p.publicStorage&&p.publicStorage!=="granted"&&FS.requestPermissions) return FS.requestPermissions();
                    }).then(function(){return blobToBase64(blob)}).then(function(b64){
                      return FS.writeFile({path:"JMComic/"+name,data:b64,directory:"DOCUMENTS",recursive:true});
                    }).then(function(r){return "已保存到 Documents/JMComic/"+(r&&r.uri?r.uri:name)});
                  }
                  var a=document.createElement("a");a.href=URL.createObjectURL(blob);a.download=name;
                  document.body.appendChild(a);a.click();
                  setTimeout(function(){URL.revokeObjectURL(a.href);a.remove()},1000);
                  return Promise.resolve("已开始下载");
                }
                function rawImageBlob(url){
                  var CH=window.Capacitor&&window.Capacitor.Plugins&&window.Capacitor.Plugins.CapacitorHttp;
                  if(CH&&CH.get){
                    return CH.get({url:url,responseType:"blob"}).then(function(r){
                      if(!r||!r.data||(r.status&&(r.status<200||r.status>=300))) throw new Error("http "+(r&&r.status));
                      var d=r.data;
                      if(typeof d!=="string") throw new Error("no data");
                      var bin=atob(d),arr=new Uint8Array(bin.length);
                      for(var i=0;i<bin.length;i++) arr[i]=bin.charCodeAt(i);
                      return new Blob([arr],{type:guessMime(url)});
                    });
                  }
                  return fetch(url,{mode:"cors"}).then(function(r){
                    if(!r.ok) throw new Error("http "+r.status);
                    return r.blob();
                  });
                }
                function rebuildFromBlob(blob,slices){
                  return new Promise(function(res,rej){
                    var url=URL.createObjectURL(blob),im=new Image();
                    im.onload=function(){
                      try{
                        var c=document.createElement("canvas");
                        c.width=im.naturalWidth;c.height=im.naturalHeight;
                        unshuffle(c.getContext("2d"),im,slices);
                        URL.revokeObjectURL(url);
                        c.toBlob(function(b){b?res(b):rej(new Error("生成图片失败"))},blob.type||"image/jpeg",0.95);
                      }catch(e){URL.revokeObjectURL(url);rej(e)}
                    };
                    im.onerror=function(){URL.revokeObjectURL(url);rej(new Error("图片解码失败"))};
                    im.src=url;
                  });
                }
                function rebuildFromImage(img,slices){
                  return new Promise(function(res,rej){
                    var c=rebuild(img);
                    if(!c){rej(new Error("无法生成图片"));return}
                    try{c.toBlob(function(b){b?res(b):rej(new Error("生成图片失败"))},guessMime(img.src),0.95)}catch(e){rej(e)}
                  });
                }
                function download(img){
                  close("jmImgMenu");
                  toast("正在下载原图…");
                  var slices=slicesOf(img);
                  var scrambled=!(img.dataset.noScrambleMark)&&slices>1;
                  var job;
                  if(scrambled){
                    job=rawImageBlob(img.src).then(function(b){return rebuildFromBlob(b,slices)});
                  }else{
                    job=rawImageBlob(img.src);
                  }
                  job.catch(function(){
                    if(scrambled) return rebuildFromImage(img,slices);
                    return fetch(img.src,{mode:"cors"}).then(function(r){
                      if(!r.ok) throw new Error("http "+r.status);
                      return r.blob();
                    });
                  }).then(function(b){return saveBlob(b,fileName(img.src))})
                    .then(function(m){toast(m)},function(e){toast("下载失败："+((e&&e.message)||e))});
                }
                function showMenu(img){
                  close("jmImgMenu");close("jmImgViewer");
                  try{navigator.vibrate&&navigator.vibrate(20)}catch(e){}
                  var bd=document.createElement("div");bd.id="jmImgMenu";
                  bd.style.cssText="position:fixed;inset:0;z-index:100000;background:rgba(0,0,0,.35);display:flex;align-items:flex-end;justify-content:center";
                  var card=document.createElement("div");
                  card.style.cssText="width:100%;max-width:520px;background:#fff;border-radius:14px 14px 0 0;padding:10px 12px 16px;box-sizing:border-box;display:flex;flex-direction:column;gap:8px";
                  function btn(text,fn,color){
                    var b=document.createElement("button");b.type="button";b.textContent=text;
                    b.style.cssText="padding:14px;border:0;border-radius:10px;font-size:15px;background:"+(color||"#f4f4f4")+";color:"+(color?"#fff":"#222");
                    b.onclick=function(ev){ev.stopPropagation();fn()};card.appendChild(b);
                  }
                  btn("查看原图",function(){openViewer(img)},"#f08a24");
                  btn("下载原图",function(){download(img)},"#555");
                  btn("取消",function(){close("jmImgMenu")});
                  bd.appendChild(card);
                  bd.onclick=function(){close("jmImgMenu")};
                  document.body.appendChild(bd);
                }
                var timer=null,start=null,pressImg=null,opened=0;
                function cancel(){if(timer){clearTimeout(timer);timer=null}start=null;pressImg=null}
                function onDown(ev){
                  if(!isReader()) return;
                  if(ev.pointerType==="mouse"&&ev.button!==0) return;
                  var im=targetImg(ev.target);
                  if(!im) return;
                  cancel();start={x:ev.clientX,y:ev.clientY};pressImg=im;
                  timer=setTimeout(function(){
                    timer=null;start=null;
                    if(!pressImg) return;
                    opened=Date.now();showMenu(pressImg);pressImg=null;
                  },500);
                }
                function onMove(ev){
                  if(!start) return;
                  if(Math.abs(ev.clientX-start.x)>10||Math.abs(ev.clientY-start.y)>10) cancel();
                }
                document.addEventListener("pointerdown",onDown,true);
                document.addEventListener("pointermove",onMove,true);
                document.addEventListener("pointerup",cancel,true);
                document.addEventListener("pointercancel",cancel,true);
                window.addEventListener("scroll",cancel,true);
                document.addEventListener("contextmenu",function(e){if(isReader()&&targetImg(e.target)) e.preventDefault()},true);
                document.addEventListener("click",function(e){
                  if(opened&&Date.now()-opened<600){
                    var t=e.target;
                    if(!(t&&t.closest&&t.closest("#jmImgMenu,#jmImgViewer"))){e.preventDefault();e.stopPropagation()}
                    opened=0;
                  }
                },true);
                try{
                  var st=document.createElement("style");
                  st.textContent="img{-webkit-touch-callout:none;-webkit-user-select:none;user-select:none}";
                  (document.head||document.documentElement).appendChild(st);
                }catch(e){}
              })();
            })();
            """;

    /**
     * Returns the patched asset bytes, or null when nothing was changed / asset not targeted.
     */
    public static byte[] patch(String path, byte[] data) {
        if (path == null || data == null) return null;
        boolean html = path.equals("index.html") || path.endsWith("/index.html");
        boolean js = path.endsWith(".js") && path.contains("static/js/");
        if (!html && !js) return null;

        String s = new String(data, StandardCharsets.UTF_8);
        String p = s;
        if (js) p = patchJs(p);
        if (html) p = patchHtml(p);
        if (p == null || p.equals(s)) return null;
        return p.getBytes(StandardCharsets.UTF_8);
    }


    private static final String ROUTE_BUTTON_ANCHOR =
            "(0,C.jsxs)(C.Fragment,{children:[(0,C.jsx)(\"div\",{className:\"flex justify-center items-center mx-auto mt-24 overflow-hidden\"";
    private static final String ROUTE_TEST_ANCHOR =
            "Object.prototype.hasOwnProperty.call(x,e[1]);const a=(0,G.SU)(500);";
    private static final String ROUTE_TEST_EFFECT =
            "(0,a.useEffect)((()=>{if(!t.hostReady||!t.setting||!f||!f.length)return;let __jmAlive=!0;" +
            "f.forEach((e=>{Promise.resolve((0,G.Gk)(e[0],e[1])).then((r=>{if(!__jmAlive)return;" +
            "p((n=>{const o=Object.assign({},n);o[e[1]]=r?r.latency:null;return o}))})).catch((()=>{" +
            "if(!__jmAlive)return;p((n=>{const o=Object.assign({},n);o[e[1]]=null;return o}))}))}));" +
            "return()=>{__jmAlive=!1}}),[t.hostReady,t.setting,v,__jmTick])";
    private static final String ROUTE_RENDER_ANCHOR =
            "return()=>clearTimeout(e)}),[t.hostReady,t.setting]),(0,C.jsx)(C.Fragment,{children:(0,C.jsx)(\"div\",{className:\"w-full h-full bg-[#545454] absolute left-0 top-0 z-50 pb-20\"";

    private static String patchRouteTest(String s) {
        String p = s;
        // 修复旧版本写坏的按钮前缀（旧模块已把补丁直接写回 OTA 文件）
        p = p.replace("children:children:[(0,C.jsx)(\"button\"",
                "(0,C.jsxs)(C.Fragment,{children:[(0,C.jsx)(\"button\"");
        // 真实测速核心：仅对未打过的文件生效
        if (p.contains(ROUTE_TEST_ANCHOR)) {
            p = p.replace(ROUTE_TEST_ANCHOR,
                    "var __jmLat=x[e[1]],a=void 0===__jmLat?\"testing\":(0,G.SU)(__jmLat);");
        }
        p = p.replace("children:d(\"modal.smooth\")",
                "children:\"testing\"===a?d(\"modal.testing_line\"):d(\"modal.\".concat(a))");
        p = p.replace("border-2 border-og rounded-full w-2/5 p-3 mb-5 flex justify-center items-center",
                "border-2 border-og rounded-full w-2/5 p-3 mb-5 flex flex-wrap justify-center items-center");
        p = p.replace("ml-2 text-xs opacity-70",
                "basis-full text-xs opacity-70 mt-1 text-center break-all");
        if (!p.contains("basis-full text-xs opacity-70")) {
            p = p.replace(
                    "(0,C.jsx)(\"span\",{className:\"ml-4\",children:e[1]}),",
                    "(0,C.jsx)(\"span\",{className:\"ml-4\",children:e[1]}),(0,C.jsx)(\"span\",{className:\"basis-full text-xs opacity-70 mt-1 text-center break-all\",children:e[0]}),");
        }
        p = p.replace(".concat(G.Dg[a].dot)",
                ".concat(\"testing\"===a?\"bg-neutral-500\":G.Dg[a].dot)");
        // 手动测速状态：即使文件已被旧版本测速补丁写过，也要继续加
        if (!p.contains("[__jmTick,__jmSetTick]")) {
            p = p.replace("[x,p]=(0,a.useState)({}),",
                    "[x,p]=(0,a.useState)({}),[__jmTick,__jmSetTick]=(0,a.useState)(0),");
        }
        // 手动测速按钮：以文案标记判断是否已存在
        if (!p.contains("speed_test_retest")) {
            p = p.replace(ROUTE_BUTTON_ANCHOR,
                    "(0,C.jsxs)(C.Fragment,{children:[(0,C.jsx)(\"button\",{type:\"button\",className:\"absolute top-4 right-4 z-10 rounded-full bg-og px-4 py-2 text-white text-sm\"," +
                    "onClick:()=>{p({});__jmSetTick((n=>n+1))},children:d(\"speed_test_retest\")}),(0,C.jsx)(\"div\",{className:\"flex justify-center items-center mx-auto mt-24 overflow-hidden\"");
        }
        // 测速 effect：旧版本已插入但没有 tick 依赖时补依赖
        p = p.replace("return()=>{__jmAlive=!1}}),[t.hostReady,t.setting,v])",
                "return()=>{__jmAlive=!1}}),[t.hostReady,t.setting,v,__jmTick])");
        if (!p.contains("__jmAlive")) {
            p = p.replace(ROUTE_RENDER_ANCHOR,
                    "return()=>clearTimeout(e)}),[t.hostReady,t.setting])," +
                    ROUTE_TEST_EFFECT +
                    ",(0,C.jsx)(C.Fragment,{children:(0,C.jsx)(\"div\",{className:\"w-full h-full bg-[#545454] absolute left-0 top-0 z-50 pb-20\"");
        }
        return p;
    }

    private static final String OLD_ROUTE_TEST_EFFECT =
            ",(0,i.useEffect)(()=>{if(g)return;let __jmOldAlive=!0;const __jmOldItems=p||[];" +
            "__jmOldSetLat(function(){return{}});" +
            "__jmOldItems.forEach(function(__jmOldItem){const __jmOldHost=__jmOldItem[0]," +
            "__jmOldStart=performance.now(),__jmOldCtrl=new AbortController()," +
            "__jmOldTo=setTimeout(function(){__jmOldCtrl.abort()},6000);" +
            "fetch(\"https://\"+__jmOldHost+\"/\",{mode:\"no-cors\",cache:\"no-store\"," +
            "signal:__jmOldCtrl.signal}).then(function(){clearTimeout(__jmOldTo);" +
            "if(!__jmOldAlive)return;const __jmOldMs=Math.round(performance.now()-__jmOldStart);" +
            "__jmOldSetLat(function(o){const n=Object.assign({},o);n[__jmOldHost]=__jmOldMs;return n})})" +
            ".catch(function(){clearTimeout(__jmOldTo);if(!__jmOldAlive)return;" +
            "__jmOldSetLat(function(o){const n=Object.assign({},o);n[__jmOldHost]=-1;return n})})});" +
            "return function(){__jmOldAlive=!1}},[g,p,__jmOldTick])";

    private static String patchOldRouteTest(String s) {
        // 旧版（2.0.19 等）FirstCover：固定显示“通畅”，没有真实测速
        if (!s.contains("hostServer") || !s.contains("modal.smooth")
                || !s.contains("[g,u]=(0,i.useState)(!0),")) return s;
        String p = s;
        p = p.replace("border-2 border-og rounded-full w-2/5 p-3 mb-5 flex justify-center items-center",
                "border-2 border-og rounded-full w-2/5 p-3 mb-5 flex flex-wrap justify-center items-center");
        p = p.replace("ml-2 text-xs opacity-70",
                "basis-full text-xs opacity-70 mt-1 text-center break-all");
        if (!p.contains("basis-full text-xs opacity-70")) {
            p = p.replace(
                    "(0,N.jsx)(\"span\",{className:\"ml-4\",children:e[1]}),",
                    "(0,N.jsx)(\"span\",{className:\"ml-4\",children:e[1]}),(0,N.jsx)(\"span\",{className:\"basis-full text-xs opacity-70 mt-1 text-center break-all\",children:e[0]}),");
        }
        if (p.contains("__jmOldLat")) return p;
        p = p.replace("[g,u]=(0,i.useState)(!0),",
                "[g,u]=(0,i.useState)(!0),[__jmOldLat,__jmOldSetLat]=(0,i.useState)({})," +
                "[__jmOldTick,__jmOldSetTick]=(0,i.useState)(0),");
        p = p.replace("return()=>clearTimeout(e)}}),[s.hostReady])",
                "return()=>clearTimeout(e)}}),[s.hostReady])" + OLD_ROUTE_TEST_EFFECT);
        p = p.replace(
                "(0,N.jsxs)(N.Fragment,{children:[(0,N.jsx)(\"div\",{className:\"flex justify-center items-center mx-auto mt-24 overflow-hidden\"",
                "(0,N.jsxs)(N.Fragment,{children:[(0,N.jsx)(\"button\",{type:\"button\"," +
                "className:\"absolute top-4 right-4 z-10 rounded-full bg-og px-4 py-2 text-white text-sm\"," +
                "onClick:()=>{__jmOldSetTick(function(n){return n+1})},children:\"重新测速\"})," +
                "(0,N.jsx)(\"div\",{className:\"flex justify-center items-center mx-auto mt-24 overflow-hidden\"");
        p = p.replace(
                "className:\"bg-green-600 w-2 h-2 rounded-full ml-4\"",
                "className:\"w-2 h-2 rounded-full ml-4 \".concat(" +
                "void 0===__jmOldLat[e[0]]?\"bg-neutral-500\":" +
                "__jmOldLat[e[0]]<0?\"bg-red-600\":" +
                "__jmOldLat[e[0]]<=800?\"bg-green-600\":" +
                "__jmOldLat[e[0]]<=2000?\"bg-yellow-500\":\"bg-orange-500\")");
        p = p.replace("children:n(\"modal.smooth\")",
                "children:void 0===__jmOldLat[e[0]]?\"测速中\":" +
                "__jmOldLat[e[0]]<0?\"超时\":__jmOldLat[e[0]]+\"ms\"");
        return p;
    }

    private static String patchSkipSplash(String s) {
        String p = s;
        // v2.1.15：线路选完从 2 直接到 6（主页），跳过 3 秒广告和年龄确认
        p = p.replace(
                "2===le&&(0,C.jsx)(X,{config:K,setConfig:B,adFreeStatus:Be,onNext:Je})",
                "2===le&&(0,C.jsx)(X,{config:K,setConfig:B,adFreeStatus:Be,onNext:()=>{try{sessionStorage.setItem(\"state\",\"true\")}catch(e){}oe(6)}})");
        // v2.0.19：线路选完从 2 直接到 5（主页）
        p = p.replace(
                "2===_&&(0,N.jsx)(H,{config:m,setConfig:x,ads:h,onNext:oe})",
                "2===_&&(0,N.jsx)(H,{config:m,setConfig:x,ads:h,onNext:()=>{try{sessionStorage.setItem(\"state\",\"true\")}catch(e){}A(5)}})");
        return p;
    }

    private static String patchErrorAlert(String s) {
        return ERROR_ALERT_WEB.matcher(s).replaceAll(
                "onClick:()=>{try{sessionStorage.removeItem(\"state\")}catch(e){}" +
                "window.location.href=\"/\"},children:\"切换路线\"");
    }

    private static String patchHeaderLogoButton(String s) {
        // 顶栏左上角禁漫天堂 logo → 切换线路（回到线路选择页）
        return HEADER_LOGO_LINK.matcher(s).replaceAll(
                "(0,$1.jsx)(\"a\",{href:\"/\",onClick:()=>{try{sessionStorage.removeItem(\"state\")}" +
                "catch(e){}window.location.href=\"/\"},children:(0,$1.jsx)(\"img\",{src:\"/images/new_logo.webp\"," +
                "alt:\"logo\",width:\"100px\",height:\"20px\",className:\"animation-click-item\"})})");
    }

    private static String patchVolumeKeys(String s) {
        // 让阅读器收不到音量键事件，避免翻页；原生侧再由 MainHook 交回系统音量键处理
        return s.replace("window.addEventListener(\"volumeKeyPressed\",",
                "window.addEventListener(\"jmVolumeKeyPressedDisabled\",");
    }

    private static String patchSpeedTest(String s) {
        // 个人中心-网络测速：去掉 10 秒冷却与每日 30 次限制
        String p = s;
        p = SPEED_TEST_COOLDOWN.matcher(p).replaceAll("$1=0");
        p = SPEED_TEST_LIMIT.matcher(p).replaceAll("$1=!1");
        p = SPEED_TEST_REMAINING.matcher(p).replaceAll("remaining:\"∞\"");
        p = SPEED_TEST_HINT.matcher(p).replaceAll(
                "speed_test_remaining_hint\":\"今日可無限次測速（無時間限制）\"");
        return p;
    }

    private static String patchHistoryRecord(String s) {
        // v2.1.15 阅读器只有在图片源匹配时才上报 comic_read；去掉门控，保持旧版行为
        return HISTORY_RECORD_GATE.matcher(s).replaceAll("&&!0");
    }

    private static String patchFastTrack(String s) {
        // 切换图源列表始终包含「快速通道」，不再受 is_cn 限制
        String p = FAST_TRACK_GATE.matcher(s).replaceAll("if(!0)");
        // 首页闪电图标弹窗的图源列表也补上「快速通道」
        p = HOME_SOURCE_LIST.matcher(p).replaceAll(
                "$1[{title:\"快速通道\",key:0},...$2.app_shunts].map(");
        // key 0 也能正确高亮
        p = SOURCE_HIGHLIGHT.matcher(p).replaceAll("Number(void 0===$1?\"1\":$1)===$2.key");
        // 阅读器初始化时若已选快速通道（express=on），不再随机覆盖图源
        p = READER_RANDOM_SOURCE.matcher(p).replaceAll(
                "if(null!==$1&&void 0!==$1&&$1.length&&\"on\"!==t.express){const $2=String($1[Math.floor(Math.random()*$1.length)].key)");
        // 新版详情页挂载时会把快速通道重置为普通图源，移除该重置以支持首页选择
        p = DETAIL_EXPRESS_RESET.matcher(p).replaceAll("");
        return p;
    }

    private static String patchScrambleMarker(String s) {
        // 在图片解扰函数中记录当前图片的分片数，供长按菜单生成完整原图
        if (s.contains("jmSlices=")) return s;
        String anchor = "}(window.btoa(t),window.btoa(r));!function(e,t){";
        int idx = s.indexOf(anchor);
        if (idx < 0) return s;
        String before = s.substring(Math.max(0, idx - 700), idx);
        String varName = before.contains("else{var o=") ? "o"
                : before.contains("else{var a=") ? "a" : null;
        if (varName == null) return s;
        return s.substring(0, idx) + "}(window.btoa(t),window.btoa(r));try{e.dataset.jmSlices=String(" + varName + ")}catch(_){}!function(e,t){"
                + s.substring(idx + anchor.length());
    }

    static String patchJs(String s) {
        String p = s;
        p = patchRouteTest(p);
        p = patchOldRouteTest(p);
        p = patchSkipSplash(p);
        p = patchErrorAlert(p);
        p = patchHeaderLogoButton(p);
        p = patchVolumeKeys(p);
        p = patchSpeedTest(p);
        p = patchHistoryRecord(p);
        p = patchFastTrack(p);
        p = patchScrambleMarker(p);
        p = NAV_GAMES.matcher(p).replaceAll("");
        p = NAV_MOVIES.matcher(p).replaceAll("");
        p = BANNER_GAMES.matcher(p).replaceAll("");
        p = BANNER_MOVIES.matcher(p).replaceAll("");
        p = p.replace(PARSE_ORIGINAL, PARSE_PATCHED);
        p = ROUTE_MOVIES.matcher(p).replaceAll("");
        p = ROUTE_MOVIE_ID.matcher(p).replaceAll("");
        p = ROUTE_GAMES.matcher(p).replaceAll("");
        return p;
    }

    static String patchHtml(String s) {
        // 旧版注入的脚本可被新版替换，保证模块更新后能热更新 BOOTSTRAP
        String marker = "window.__jmSanitize";
        int at = s.indexOf(marker);
        if (at < 0) {
            marker = "window.__jmImgMenu";
            at = s.indexOf(marker);
        }
        if (at >= 0) {
            int start = s.lastIndexOf("<script>", at);
            int end = s.indexOf("</script>", at);
            if (start >= 0 && end > start) {
                s = s.substring(0, start) + s.substring(end + "</script>".length());
            }
        }
        String tag = "<script>" + BOOTSTRAP + "</script>";
        int i = s.indexOf("</head>");
        if (i >= 0) {
            return s.substring(0, i) + tag + s.substring(i);
        }
        return tag + s;
    }
}
