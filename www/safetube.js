(function(){
if(window.__st)return;window.__st=1;
try{if(window.SafeTube&&SafeTube.limitReached()){location.href='https://localhost/#break';return}}catch(e){}
var sel=['ytm-reel-shelf-renderer','ytd-reel-shelf-renderer','ytm-shorts-lockup-view-model','ytm-shorts-lockup-view-model-v2','ytm-reel-item-renderer','ytd-reel-item-renderer','ytm-pivot-bar-item-renderer:has(a[href*="/shorts"])','ytd-guide-entry-renderer:has(a[title="Shorts"])','ytd-mini-guide-entry-renderer:has(a[title="Shorts"])','ytm-rich-section-renderer:has(ytm-shorts-lockup-view-model)','ytm-rich-item-renderer:has(a[href*="/shorts/"])','ytm-video-with-context-renderer:has(a[href*="/shorts/"])','ytm-compact-video-renderer:has(a[href*="/shorts/"])','ytd-video-renderer:has(a[href*="/shorts/"])','ytd-rich-item-renderer:has(a[href*="/shorts/"])','ytd-rich-section-renderer:has(ytd-reel-shelf-renderer)','grid-shelf-view-model:has(a[href*="/shorts/"])'];
var s=document.createElement('style');
s.textContent=sel.map(function(x){return x+'{display:none!important}'}).join('\n')+'\n#st-gear{position:fixed;right:12px;bottom:76px;width:46px;height:46px;border-radius:50%;background:#1b1f3b;color:#fff;font-size:22px;text-align:center;line-height:46px;text-decoration:none;z-index:2147483647;opacity:.85}';
(document.head||document.documentElement).appendChild(s);
var C='ytm-rich-item-renderer,ytm-video-with-context-renderer,ytm-compact-video-renderer,ytm-reel-shelf-renderer,ytm-rich-section-renderer,ytd-rich-item-renderer,ytd-video-renderer,ytd-reel-shelf-renderer,ytm-shorts-lockup-view-model,ytm-shorts-lockup-view-model-v2';
function sweep(){try{
document.querySelectorAll('a[href*="/shorts/"]').forEach(function(a){var c=a.closest(C)||a;c.style.display='none'});
document.querySelectorAll('ytm-pivot-bar-item-renderer,yt-chip-cloud-chip-renderer,ytm-chip-cloud-chip-renderer').forEach(function(e){if(e.textContent.trim().toLowerCase()==='shorts')e.style.display='none'});
var m=location.pathname.match(/^\/shorts\/([\w-]{5,})/);if(m)location.replace('/watch?v='+m[1]);
if(document.body&&!document.getElementById('st-gear')){var a=document.createElement('a');a.id='st-gear';a.href='https://localhost/#settings';a.textContent='⚙';document.body.appendChild(a)}
}catch(e){}}
sweep();setInterval(sweep,700);
setInterval(function(){try{var v=document.querySelector('video');if(v&&!v.paused&&window.SafeTube){SafeTube.addWatched(10);if(SafeTube.limitReached()){v.pause();location.href='https://localhost/#break'}}}catch(e){}},10000);
})();
