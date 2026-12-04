/* allblue website: core screens only, Book a demo always in view, site language carried in, sound off by default */
(function(){
  var KEY='allblue-circle-5', DEMO='/#site/demo';
  // 1. carry the website language in, and start with sound off (no voice-over)
  try{
    var q=new URLSearchParams(location.search), lang=q.get('lang');
    var raw=localStorage.getItem(KEY), st=raw?JSON.parse(raw):{state:{},version:0};
    st.state=st.state||{};
    if(!raw){st.state.soundOn=false}
    if(lang&&/^(en|hi|te)$/.test(lang)){st.state.lang=lang;st.state.langChosen=true}
    localStorage.setItem(KEY,JSON.stringify(st));
  }catch(e){}
  // 2. which screens each side may open
  var ALLOW={nri:['/app/care','/app/care/records','/app/care/meds','/app/care/visits','/app/care/emergency'],
             elder:['/app/care','/app/care/meds','/app/care/feed','/app/care/emergency']};
  function role(){try{var r=JSON.parse(localStorage.getItem(KEY)).state.role;return r==='nri'?'nri':'elder'}catch(e){return 'nri'}}
  function norm(p){p=(p||'').split('?')[0].split('#')[0].replace(/\/+$/,'');return p||'/'}
  function gated(href){var p=norm(href);if(p.indexOf('/app/care')!==0)return false;return ALLOW[role()].indexOf(p)<0}
  var T={en:{k:'In the full app',h:'This part is shown on the demo call.',p:'People, the year, bookings and messages are set up around your parents on a short demo call.',b:'Book a demo',c:'Keep exploring',cta:'Book a demo',s:'Full app and journey'},
         hi:{k:'पूरे ऐप में',h:'यह हिस्सा डेमो कॉल पर दिखाया जाता है।',p:'लोग, साल, बुकिंग और मैसेज, एक छोटी डेमो कॉल पर आपके माता-पिता के हिसाब से दिखाए जाते हैं।',b:'डेमो बुक करें',c:'देखते रहें',cta:'डेमो बुक करें',s:'पूरा ऐप और सफ़र'},
         te:{k:'పూర్తి యాప్‌లో',h:'ఈ భాగాన్ని డెమో కాల్‌లో చూపిస్తాం.',p:'వ్యక్తులు, ఏడాది, బుకింగ్‌లు, మెసేజ్‌లు ఒక చిన్న డెమో కాల్‌లో మీ తల్లిదండ్రులకు తగ్గట్టు చూపిస్తాం.',b:'డెమో బుక్ చేయండి',c:'చూస్తూ ఉండండి',cta:'డెమో బుక్ చేయండి',s:'పూర్తి యాప్, ప్రయాణం'}};
  function t(){var l=(document.documentElement.lang||'en').slice(0,2);return T[l]||T.en}
  function modal(){
    if(document.querySelector('.abg-ov'))return;var x=t();
    var o=document.createElement('div');o.className='abg-ov';o.setAttribute('role','dialog');o.setAttribute('aria-modal','true');
    o.innerHTML='<div class="abg-card"><div class="k"></div><h3></h3><p></p><div class="abg-row"><a></a><button type="button"></button></div></div>';
    o.querySelector('.k').textContent=x.k;o.querySelector('h3').textContent=x.h;o.querySelector('p').textContent=x.p;
    var a=o.querySelector('a');a.textContent=x.b+' →';a.href=DEMO;var b=o.querySelector('button');b.textContent=x.c;
    function close(){o.remove()}
    b.onclick=close;o.addEventListener('click',function(e){if(e.target===o)close()});
    document.addEventListener('keydown',function k(e){if(e.key==='Escape'){close();document.removeEventListener('keydown',k)}});
    document.body.appendChild(o);b.focus();
  }
  // block gated links before the app's router sees them
  document.addEventListener('click',function(e){
    var a=e.target.closest&&e.target.closest('a[href]');if(!a)return;
    var h=a.getAttribute('href');if(h&&gated(h)){e.preventDefault();e.stopImmediatePropagation();modal()}
  },true);
  // if the app navigates to a gated screen any other way, step back
  var last=location.pathname;
  function check(){
    if(location.pathname===last)return;last=location.pathname;
    if(gated(location.pathname)){history.replaceState(history.state,'','/app/care');dispatchEvent(new PopStateEvent('popstate',{state:history.state}));modal()}
  }
  ['pushState','replaceState'].forEach(function(m){var o=history[m];history[m]=function(){var r=o.apply(this,arguments);setTimeout(check,0);return r}});
  addEventListener('popstate',function(){setTimeout(check,0)});
  if(gated(location.pathname)){history.replaceState(null,'','/app/care')}
  // hide gated items in the menus, and keep the Book a demo button in view
  function tidy(){
    var links=document.querySelectorAll('a[href^="/app/care"]');
    for(var i=0;i<links.length;i++){var a=links[i];if(!a.closest('nav,aside,[role=dialog],[role=menu],header'))continue;
      var g=gated(a.getAttribute('href'));a.classList.toggle('abg-hide',g)}
    var c=document.querySelector('.abg-cta'),x=t();
    if(!c){c=document.createElement('a');c.className='abg-cta';c.href=DEMO;document.body.appendChild(c)}
    var html=x.cta+' → <small>'+x.s+'</small>';if(c.getAttribute('data-l')!==html){c.innerHTML=html;c.setAttribute('data-l',html)}
  }
  var pend=0;new MutationObserver(function(){if(pend)return;pend=requestAnimationFrame(function(){pend=0;tidy();check()})}).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['lang']});
  document.addEventListener('DOMContentLoaded',tidy);
})();
