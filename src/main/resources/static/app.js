'use strict';
const byId = id => document.getElementById(id);
const form=byId('filters'), modal=byId('modal'), panel=byId('panel');
const paths={
  grid:'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  bookmark:'M6 4q0-1 1-1h10q1 0 1 1v17l-6-4-6 4z',
  terminal:'M4 4h16q2 0 2 2v12q0 2-2 2H4q-2 0-2-2V6q0-2 2-2z M6 9l3 3-3 3m6 0h5',
  search:'M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 1 1 15 0 M16 16l5 5',
  lock:'M12 2l8 3v6q0 7-8 11-8-4-8-11V5z M9 11l2 2 4-4',
  verified:'M9 3l3-1 3 1 2.5.3L19 6l2 2 .3 3 1 2.5-2 3-.8 2.5-3 1-2.5 2-3-1-3 .3L6 19l-3-1-1-3 .5-3L2 9l2-2 1-2.5z M8.7 12l2.4 2.4 4.7-5',
  down:'M6 9l6 6 6-6', arrow:'M4 12h16m-6-6 6 6-6 6', close:'M6 6l12 12M6 18 18 6',
  docs:'M5 4q0-2 2-2h7l5 5v13q0 2-2 2H7q-2 0-2-2z M14 2v6h5 M9 12h6m-6 4h6',
  logs:'M3 6h18M3 12h4l3-5 4 10 3-5h4M3 19h18',
  data:'M3 6a9 3.5 0 1 1 18 0 9 3.5 0 1 1-18 0 M3 6v12a9 3.5 0 0 0 18 0V6M3 12a9 3.5 0 0 0 18 0',
  tasks:'M3 6l2 2 4-4 M12 6h9M3 13l2 2 4-4M12 13h9M3 20h18',
  mail:'M4 5h16q2 0 2 2v10q0 2-2 2H4q-2 0-2-2V7q0-2 2-2zM3 7l9 6 9-6',
  registry:'M3 7l9-5 9 5v10l-9 5-9-5z M3 7l9 5 9-5m-9 5v10',
  compare:'M8 3v18m8-18v18M4 7h8v10H4z M12 7h8v10h-8',
  check:'M5 12l5 5L20 6', write:'M4 16L16 4q2-2 4 0t0 4L8 20l-5 1z M14 6l4 4',
  unknown:'M9 8a3.3 3.3 0 1 1 5 3q-2 1-2 3m0 4h.01 M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
  download:'M12 3v12m-5-5 5 5 5-5 M4 16v5h16v-5'
};
const icon=k=>`<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[k]}"/></svg>`;
document.querySelectorAll('i[data-icon]').forEach(i=>i.outerHTML=icon(i.dataset.icon));
const esc=s=>String(s??'').replace(/[<>"'&]/g,k=>({'<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;','&':'&amp;'}[k]));
const label=m=>m.source==='DEMO'?'Профиль '+m.profileId:m.source==='LOCAL'?m.profileId:m.name;
const client=m=>({vscode:'VS Code','claude-code':'Claude Code',codex:'Codex',desktop:'Desktop',unknown:'Клиент не указан'}[m.client]||m.client);
const auth=m=>({OAUTH:'OAuth',TOKEN:'Токен',NONE:'Без авторизации',UNKNOWN:'Нет данных'}[m.auth]);
const verification=m=>({
  VERIFIED:m.source==='DEMO'?'Проверено в демо':'Проверено',
  NOT_VERIFIED:'Нет подтверждения',
  VERIFICATION_FAILED:'Проверка не пройдена'
}[m.verificationStatus]||'Нет подтверждения');
const verificationBadge=m=>`<span class="pill ${esc(m.verificationStatus)}">${esc(verification(m))}</span>`;
function publisherSources(m){
  const claims=m.publisherClaims||[];
  if(!claims.length)return '';
  const links=claims.map(c=>{
    const url=new URL(c.citation);
    const line=url.hash.slice(1).replaceAll('L','').replace('-','–');
    const text=c.kind==='MCP_TOOL'?c.tool:c.kind==='HTTP_UNAUTHENTICATED'?'HTTP без встроенной авторизации':'Обновление индекса через CLI';
    return `<a class="link" href="${esc(c.citation)}" target="_blank" rel="noopener noreferrer">${esc(text)} <small>стр. ${esc(line)} ↗</small></a>`;
  });
  const sha=new URL(claims[0].citation).pathname.split('/')[4];
  return `<section class="publisher"><h3>По данным автора</h3>
    <p>GitHub · ${esc(m.registry.githubRepository)} · README · ${esc(sha.slice(0,7))}</p>
    <div>${links.join('')}</div>
    <p>Ссылки ведут к описанию этой версии. Они не подтверждают права процесса на изменение файлов.</p></section>`;
}
const evidence=m=>m.verified?(m.source==='DEMO'?'Учебная проверка':'Проверено'):({MISMATCH:'Зафиксировано расхождение',PUBLISHER_DOCS:'По документации',TESTED:'Нет действующего подтверждения',UNKNOWN:'Нет данных'}[m.evidence]);
const secretLabel=m=>({REQUIRED:'Секрет обязателен',DECLARED:'Указан секрет'}[m.registry?.secret]||'Нет сведений');
const declaredInputs=m=>[m.registry?.headers?'HTTP-заголовки':'',m.registry?.environmentVariables?'Переменные окружения':''].filter(Boolean).join(', ')||'Нет сведений';
const explanation=m=>({VERIFICATION_FAILED:'При проверке обнаружено расхождение. Настройка заблокирована.',READ_ONLY_MATCH:'Все заявленные операции доступны на чтение.',WRITE_ACCESS_REQUIRED:'Нужно право записи. Фильтр «Только чтение» исключает этот профиль.',INSUFFICIENT_EVIDENCE:'Данных о правах недостаточно. Профиль не проходит фильтр «Только чтение».',EVIDENCE_EXPIRED:'Срок проверки истёк. Нужна повторная проверка.'}[m.reason]);
const access=m=>`<span class="pill ${esc(m.access)}">${icon(({READ_ONLY:'lock',WRITE:'write',UNKNOWN:'unknown'})[m.access])}${({READ_ONLY:'Только чтение',WRITE:'Есть запись',UNKNOWN:'Права неизвестны'})[m.access]}</span>`;
const detailsUrl=m=>'/servers/'+encodeURIComponent(m.serverId)+'#'+encodeURIComponent(m.profileId);
let rows=[], next=null, savedMode=false, viewRequest=0, dialogRequest=0, notice;
const incoming=new URLSearchParams(location.search);
const defaultGroup=document.body.dataset.defaultGroup||'profile';
let group=incoming.get('group')||defaultGroup;
let serverId=incoming.get('serverId'),profileId=incoming.get('profileId');
function resultsUrl(server){
  const p=params();
  p.delete('profileId');
  if(server)p.set('serverId',server);else p.delete('serverId');
  p.set('group',server?'profile':'server');
  return '/?'+p;
}
const selected=new Set();
let saved=new Map();
try{saved=new Map(JSON.parse(localStorage.getItem('mcphere.bookmarks')||'[]'));}catch{}
const updateCount=()=>byId('saved-count').textContent=saved.size;
updateCount();
function notify(msg){
  clearTimeout(notice);
  byId('toast').textContent=msg;byId('toast').hidden=false;
  notice=setTimeout(()=>byId('toast').hidden=true,2400);
}
async function request(path){
  const res=await fetch('/api/v1'+path,{cache:'no-store'});
  const cursor=new URL(path,location.origin).searchParams.get('cursor');
  if(res.status===400 && cursor && cursor!=='start')
    throw new Error('Не удалось продолжить поиск. Повторите запрос с первой страницы.');
  if(!res.ok) throw new Error(res.status===404?'Профиль недоступен. Обновите результаты.':'Не удалось получить данные. Проверьте параметры запроса.');
  return res.json();
}
function renderCard(m){
  const id=esc(m.profileId), on=selected.has(m.profileId), pinned=saved.has(m.profileId);
  const type=['docs','logs','data','tasks','mail'].includes(m.category)?m.category:'registry';
  return `<article class="card ${on?'selected':''}" data-id="${id}">
    <div class="card-top">
      <span class="tile ${type}">${icon(type)}</span>
      <div><h3><a href="${detailsUrl(m)}" data-action="show">${esc(m.title)}</a></h3>
      <small>${esc(label(m))} · ${esc(m.version)}</small></div>
      <button class="icon" aria-label="${pinned?'Удалить из сохранённых':'Сохранить'} · ${esc(label(m))}" aria-pressed="${pinned}" data-action="save">${icon('bookmark')}</button>
    </div>
    <p>${esc(m.description)}</p>
    <div class="pills">${access(m)}${verificationBadge(m)}<span class="pill">${esc(m.transport)}</span>
    ${m.client!=='unknown'?`<span class="pill">${esc(client(m))}</span>`:''}
    ${m.registry?.headers||m.registry?.environmentVariables?`<span class="pill">${m.registry.secret==='UNSPECIFIED'?declaredInputs(m):secretLabel(m)}</span>`:''}
    ${m.registry?.packageRegistry?`<span class="pill">${esc(m.registry.packageRegistry)}</span>`:''}
    ${m.registry?.githubRepository?'<span class="pill">GitHub</span>':''}
    ${m.status==='DEPRECATED'?'<span class="pill WRITE">Устарел</span>':''}</div>
    ${!savedMode&&m.profileCount>1?`<a class="link versions" href="${esc(resultsUrl(m.serverId))}">Все подходящие профили · ${m.profileCount} ${icon('arrow')}</a>`:''}
    <div class="card-end"><button data-action="select" aria-pressed="${on}">${icon(on?'check':'compare')}${on?'Выбрано':'Сравнить'}</button>
    <button class="link" data-action="show">Подробнее ${icon('arrow')}</button></div>
  </article>`;
}
function draw(){
  byId('results').innerHTML=rows.length?rows.map(renderCard).join(''):
    `<div class="empty"><h3>${savedMode?'Нет сохранённых профилей':'Подходящих профилей нет'}</h3>
    <p>${savedMode?'Нажмите на закладку в карточке, чтобы вернуться к ней позже.':'Измените запрос или снимите один из фильтров.'}</p>
    <button class="outline" data-action="reset">${savedMode?'Открыть каталог':'Сбросить фильтры'}</button></div>`;
  byId('demo').hidden=savedMode||!rows.some(m=>m.source==='DEMO');
  byId('more').hidden=savedMode||next===null;
  byId('export').hidden=!savedMode||!rows.length;
  byId('compare-bar').hidden=!selected.size;
  byId('compare').disabled=selected.size<2;
  byId('selected').textContent=`Выбрано ${selected.size} из 3`;
}
function params(){
  const data=new URLSearchParams(new FormData(form));
  for(const [k,v] of [...data]) if(!v.trim()) data.delete(k);
  if(serverId)data.set('serverId',serverId);
  if(profileId)data.set('profileId',profileId);
  return data;
}
function setMode(isSaved){
  savedMode=isSaved;
  byId('browse').hidden=isSaved;
  for(const key of ['saved','all']){
    if((key==='saved')===isSaved) byId(key).setAttribute('aria-current','page');
    else byId(key).removeAttribute('aria-current');
  }
  byId('heading').textContent=isSaved?'Сохранённые профили':group==='server'?'Серверы':'Профили подключения';
  byId('view-switch').hidden=isSaved||!!serverId||!!profileId;
  byId('by-server').setAttribute('aria-pressed',String(group==='server'));
  byId('by-profile').setAttribute('aria-pressed',String(group==='profile'));
  byId('back-to-servers').hidden=isSaved||(!serverId&&!profileId);
  byId('back-to-servers').href=resultsUrl(null);
}
function failed(error){
  byId('results').innerHTML=`<div class="empty"><p>${esc(error.message)}</p><button class="outline" data-action="reset">Вернуться к каталогу</button></div>`;
  byId('total').textContent='–';byId('more').hidden=true;
}
async function find(append=false,initial=null,keepLink=false){
  const token=++viewRequest;
  setMode(false);
  const p=params();
  byId('clear-filters').hidden=!p.size;
  if(group!==defaultGroup)p.set('group',group);
  if(!keepLink) history.replaceState(null,'','/'+(p.size?'?'+p:''));
  p.set('group',group);
  if(incoming.has('limit')) p.set('limit',incoming.get('limit'));
  if(append && typeof next==='number') p.set('offset',next);
  else p.set('cursor',append?next:'start');
  try{
    const data=initial||await request('/servers?'+p);
    if(token!==viewRequest)return;
    const page=data.matches.map(m=>({...m,profileCount:data.profileCounts?.[m.serverId]??1}));
    rows=append?rows.concat(page):page;
    next=data.nextCursor??data.nextOffset??null;
    byId('total').textContent=data.total;
    draw();
  }catch(e){if(token===viewRequest)failed(e);}
}
function reset(){form.reset();if(serverId||profileId)group=defaultGroup;serverId=profileId=null;find();}
byId('by-server').onclick=()=>{group='server';find();};
byId('by-profile').onclick=()=>{group='profile';find();};
form.onsubmit=e=>{e.preventDefault();find();};
form.onchange=e=>{if(e.target.type!=='search')find();};
byId('search').onsearch=()=>{if(!byId('search').value)find();};
byId('all').onclick=()=>find();
byId('clear-filters').onclick=reset;
byId('more').onclick=()=>find(true);
byId('clear').onclick=()=>{selected.clear();draw();};
async function currentPins(){
  const servers=[...new Set(saved.values())].filter(k=>/^[0-9a-f-]{36}$/.test(k));
  const data=await Promise.all(servers.map(id=>request('/servers/'+id).catch(e=>{
      if(e.message.startsWith('Профиль недоступен'))return {profiles:[]}; throw e;
    })));
  const current=data.flatMap(s=>s.profiles).filter(m=>saved.get(m.profileId)===m.serverId);
  const missing=[...saved].filter(([id,server])=>data.some(s=>s.truncated&&s.serverId===server)
    && !current.some(m=>m.profileId===id));
  for(const [id,server] of missing){
    const row=await exactProfile(server,id);
    if(row)current.push(row);
  }
  return current;
}
byId('saved').onclick=async()=>{
  const token=++viewRequest;
  setMode(true);history.replaceState(null,'','/#saved');
  try{
    const fresh=await currentPins();
    if(token!==viewRequest)return;
    rows=fresh;
    byId('total').textContent=rows.length;draw();
  }catch(e){if(token===viewRequest)failed(e);}
};
byId('export').onclick=async()=>{
  const token=++viewRequest;
  try{
    const fresh=await currentPins();
    if(token!==viewRequest)return;
    rows=fresh;
    byId('total').textContent=rows.length;
    draw();
    if(!rows.length)return notify('Нет доступных профилей для выгрузки');
  }catch{notify('Не удалось проверить актуальность подборки');return;}
  const pins=rows.map(({serverId,profileId,version,updatedAt,reference})=>({serverId,profileId,version,updatedAt,reference}));
  const link=document.createElement('a');
  link.href=URL.createObjectURL(new Blob([JSON.stringify({formatVersion:1,pins},null,2)],{type:'application/json'}));
  link.download='mcphere-bookmarks.json';link.click();setTimeout(()=>URL.revokeObjectURL(link.href),1000);
};
byId('results').onclick=e=>{
  const button=e.target.closest('[data-action]');if(!button)return;
  if(button.dataset.action==='reset'){reset();return;}
  if(e.ctrlKey||e.metaKey||e.shiftKey)return;
  e.preventDefault();
  const id=button.closest('article').dataset.id,m=rows.find(p=>p.profileId===id);
  if(button.dataset.action==='show'){detail(m.serverId,m.profileId);return;}
  if(button.dataset.action==='save'){
    if(saved.has(id))saved.delete(id);
    else if(saved.size<50)saved.set(id,m.serverId);
    else return notify('В подборке можно сохранить до 50 профилей');
    try{localStorage.setItem('mcphere.bookmarks',JSON.stringify([...saved]));}
    catch{notify('Закладки доступны только до закрытия страницы');}
    if(savedMode){rows=rows.filter(m=>saved.has(m.profileId));byId('total').textContent=rows.length;}
    updateCount();
  }else if(selected.has(id))selected.delete(id);
  else if(selected.size<3)selected.add(id);
  else return notify('Можно сравнить до трёх профилей');
  draw();
  byId('results').querySelector(`article[data-id="${CSS.escape(id)}"] [data-action="${button.dataset.action}"]`)?.focus({preventScroll:true});
};
function openPanel(title,wide=false){
  byId('modal-title').textContent=title;
  modal.classList.toggle('wide',wide);
  panel.innerHTML='<p>Загружаем данные…</p>';
  if(!modal.open)modal.showModal();
  modal.scrollTop=0;
  return ++dialogRequest;
}
byId('close').onclick=()=>modal.close();
modal.onclose=()=>{
  dialogRequest++;
  if(location.pathname.startsWith('/servers/'))history.replaceState(null,'','/'+location.search);
};
modal.onclick=e=>{if(e.target===modal){const r=modal.getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)modal.close();}};
function copyButton(text){
  byId('copy').onclick=async()=>{
    try{await navigator.clipboard.writeText(text);byId('copy').textContent='Скопировано';}
    catch{byId('copy').textContent='Выделите текст вручную';}
  };
}
async function exactProfile(serverId,profileId){
  const data=await request('/servers?'+new URLSearchParams({serverId,profileId}));
  return data.matches[0];
}
function connection(m,token){
  const select=byId('setup-client'), output=byId('setup-output');
  const steps={
    DEPRECATED:'Выберите действующий профиль.',
    UNSUPPORTED_CLIENT:'Выберите VS Code, Claude Code или Codex.',
    UNSUPPORTED_PROFILE:'Выберите профиль, проверенный в VS Code, Claude Code или Codex.',
    UNSUPPORTED_TRANSPORT:'Выберите профиль с транспортом HTTP.',
    VERIFICATION_FAILED:'До подключения устраните расхождение и повторите проверку.',
    NOT_VERIFIED:'Для этой версии и среды нужна проверка прав.',
    EVIDENCE_EXPIRED:'Срок проверки истёк. Проверьте права заново.',
    MANUAL_CONFIGURATION:'Настройте подключение вручную по инструкции автора.',
    FORMAT_ONLY:'Изменён только формат. Проверьте права в выбранном клиенте перед подключением.',
    VERIFIED_TEMPLATE:'Добавьте запись сервера в файл, сохранив остальные настройки.'
  };
  const labels={OAUTH:'OAuth',TOKEN:'токен',CHECK_AUTH:'уточнить способ входа',HEADERS:'заголовки',
    ENVIRONMENT:'переменные окружения',CHECK_SECRET:'уточнить требования к секрету'};
  if([...select.options].some(o=>o.value===m.client))select.value=m.client;
  let sequence=0;
  async function load(copy=false){
    const current=++sequence;
    const params=new URLSearchParams({client:select.value,updatedAt:m.updatedAt});
    output.textContent='Проверяем профиль…';
    try{
      const setup=await request('/profiles/'+encodeURIComponent(m.profileId)+'/setup?'+params);
      if(token!==dialogRequest||current!==sequence)return;
      if(setup.reason==='REFRESH_REQUIRED'){
        panel.innerHTML='<p>Профиль изменился. Обновите карточку и проверьте разрешения ещё раз.</p><button class="outline" id="refresh-profile">Обновить карточку</button>';
        byId('refresh-profile').onclick=()=>detail(m.serverId,m.profileId);
        return;
      }
      const inputs=setup.manualInputs.map(k=>labels[k]||k).join(', ');
      output.innerHTML='<p>'+esc(steps[setup.reason]||setup.nextStep)+'</p>'+
        (inputs?'<p>Проверьте вручную — '+esc(inputs)+'. Не передавайте секреты в каталог.</p>':'');
      if(setup.mode!=='PREVIEW')return;
      const config=setup.toml??JSON.stringify(setup.configuration,null,2);
      const format=setup.toml?'TOML':'JSON';
      output.insertAdjacentHTML('beforeend',`<p>${esc(setup.file)} · ${esc(setup.transport)}</p>
        <pre>${esc(config)}</pre><button id="copy" class="outline">Скопировать ${format}</button>`);
      const button=byId('copy');
      button.onclick=()=>load(true);
      if(copy){
        try{await navigator.clipboard.writeText(config);button.textContent='Скопировано';}
        catch{button.textContent='Выделите текст вручную';}
      }
    }catch(error){if(token===dialogRequest&&current===sequence)output.textContent=error.message;}
  }
  select.onchange=()=>load();
  load();
}
async function detail(serverId,id){
  const token=openPanel('Карточка сервера');
  try{
    const card=await request('/servers/'+encodeURIComponent(serverId));
    let m=id?card.profiles.find(p=>p.profileId===id):card.profiles[0];
    if(!m&&id&&card.truncated)m=await exactProfile(serverId,id);
    if(!m)throw new Error('Профиль недоступен.');
    if(token!==dialogRequest)return;
    const demo=m.source==='DEMO';
    byId('modal-title').textContent=m.title+' · '+label(m);
    const fields=[
      ['Сервер',m.name+' · '+m.version],['Клиент',client(m)+(m.clientVersion!=='unknown'?' '+m.clientVersion:'')],
      ['Транспорт',m.transport],['Авторизация',auth(m)],['Адрес или пакет',m.target],
      ['Инструменты',m.tools.join(', ')||'Нет данных'],['Разрешения',m.requires.join(', ')||'Нет данных'],
      ['Источник',({LOCAL:'Локальный импорт',DEMO:'Учебный пример',REGISTRY:'MCP Registry'})[m.source]],
      ['Основание',evidence(m)+' · '+m.checkedAt],['Актуально до',m.validUntil||'Нет данных']
    ];
    if(m.registry){
      if(m.registry.githubRepository)fields.push(['GitHub по данным автора',m.registry.githubRepository]);
      if(m.registry.packageRegistry)fields.push(['Реестр пакета',m.registry.packageRegistry]);
      fields.push(['Параметры подключения',declaredInputs(m)],['Секрет по данным автора',secretLabel(m)]);
    }
    const canReview=m.source==='REGISTRY'&&m.status==='ACTIVE'&&m.transport!=='UNKNOWN';
    panel.innerHTML=`<p>${esc(m.description)}</p><div class="pills">${access(m)}${verificationBadge(m)}</div>
      <p class="note">${esc(explanation(m))}</p>
      ${publisherSources(m)}
      <dl>${fields.map(([k,v])=>`<dt>${k}</dt><dd>${esc(v)}</dd>`).join('')}</dl>
      ${demo?'':'<a class="link" rel="noopener noreferrer" target="_blank" href="'+esc(m.reference)+'">Открыть источник ↗</a>'}
      ${canReview?`<h3>Проверка прав</h3>
      <p>Проверьте инструменты и разрешения этой версии в своей среде. Черновик содержит данные реестра и не подтверждает права. Не добавляйте ключи или токены.</p>
      <a class="outline" download="review-draft.json" href="/api/v1/profiles/${encodeURIComponent(m.profileId)}/review-draft?updatedAt=${encodeURIComponent(m.updatedAt)}">Скачать черновик проверки</a>`:''}
      <h3>Подключение</h3>
      ${demo?'<p>Это учебный профиль. Адрес example.invalid не работает в сети.</p>':''}
      <label for="setup-client">Формат для клиента</label>
      <select id="setup-client"><option value="vscode">VS Code (.vscode/mcp.json)</option>
        <option value="claude-code">Claude Code (.mcp.json)</option>
        <option value="codex">Codex (.codex/config.toml)</option></select>
      <div id="setup-output" aria-live="polite"></div>
      <div class="row"><a class="outline" href="${detailsUrl(m)}">Ссылка на карточку</a>
      ${card.profiles.length===2?'<button id="pair" class="outline">Сравнить оба профиля</button>':''}</div>`;
    connection(m,token);
    if(byId('pair'))byId('pair').onclick=()=>compare(card.profiles.map(p=>p.profileId));
  }catch(e){if(token===dialogRequest)panel.textContent=e.message;}
}
async function compare(ids){
  const token=openPanel('Сравнение профилей',true);
  try{
    const data=await request('/compare?profiles='+encodeURIComponent(ids.join(',')));
    if(token!==dialogRequest)return;
    const parts=[['Версия',m=>m.version],['Клиент',client],['Транспорт',m=>m.transport],['Авторизация',auth],
      ['Инструменты',m=>m.tools.join(', ')||'Нет данных'],['Права',m=>m.requires.join(', ')||'Нет данных'],
      ['Новые права',(m,i)=>i===0?'Базовый профиль':!m.requires.length||!data.profiles[0].requires.length?'Нет данных':data.additionalPermissions[m.profileId].join(', ')||'Нет'],
      ['Проверка',verification],['Только чтение',explanation],['Основание',evidence],['Дата',m=>m.checkedAt],['Адрес или пакет',m=>m.target]];
    if(data.profiles.some(m=>m.registry))parts.push(['GitHub по данным автора',m=>m.registry?.githubRepository||'Нет сведений'],
      ['Реестр пакета',m=>m.registry?.packageRegistry||'Нет сведений'],['Параметры подключения',declaredInputs],['Секрет по данным автора',secretLabel]);
    panel.innerHTML=`<p>Новые права показаны относительно первого профиля.</p>
      <div class="scroller"><table><thead><tr><th>Параметр</th>${data.profiles.map(m=>`<th>${esc(m.title)}<br>${esc(label(m))}</th>`).join('')}</tr></thead>
      <tbody>${parts.map(([k,f])=>`<tr><th>${k}</th>${data.profiles.map((m,i)=>`<td>${esc(f(m,i))}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
  }catch(e){if(token===dialogRequest)panel.textContent=e.message;}
}
byId('compare').onclick=()=>compare([...selected]);
byId('connect').onclick=()=>{
  openPanel('Подключить MCPHere');
  const config=JSON.stringify({servers:{mcphere:{type:'http',url:location.origin+'/mcp'}}},null,2);
  panel.innerHTML=`<p>Подключите сам каталог к VS Code. Сохраните этот фрагмент в .vscode/mcp.json или добавьте запись mcphere в существующий раздел servers.</p>
  <pre>${esc(config)}</pre><button id="copy" class="outline">Скопировать JSON</button>
  <h3>Проверка подключения</h3><p>Запустите подключение в клиенте и проверьте список инструментов.</p>
  <pre>search_servers
get_server
compare_profiles
get_setup</pre>
  <p class="note">Доступно только чтение каталога. Подключение не предоставляет доступ к найденным серверам.</p>`;
  copyButton(config);
};
for(const [k,v] of incoming){
  const field=form.elements.namedItem(k);
  if(!field)continue;
  const value=['q','verified'].includes(k)?v:v.trim().toLowerCase();
  if(k==='access'&&['write','unknown'].includes(value)){
    // An API link may specify a permission the read-only checkbox cannot represent.
    const select=document.createElement('select');
    select.name='access';
    select.setAttribute('aria-label','Права');
    for(const [key,text] of [['','Все права'],['read-only','Только чтение'],['write','Есть запись'],['unknown','Права неизвестны']])
      select.add(new Option(text,key));
    const label=field.closest('label');
    label.className='select';
    label.replaceChildren(select);
    label.insertAdjacentHTML('beforeend',icon('down'));
    select.value=value;
  }else if(field.type==='checkbox')field.checked=field.value===value;
  else{
    if(k==='client'&&value&&![...field.options].some(o=>o.value===value))field.add(new Option(value,value));
    field.value=value;
  }
}
if(location.hash==='#saved')byId('saved').click();
else{
  const initial=document.body.dataset.initial;
  find(false,initial?JSON.parse(initial):null,true);
  if(location.pathname.startsWith('/servers/'))detail(location.pathname.split('/')[2],location.hash.slice(1));
}
