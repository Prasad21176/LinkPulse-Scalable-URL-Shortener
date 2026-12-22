import React, { useState, useEffect } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

const PAGE_SIZE=12;
const fmt=n=>Number(n||0).toLocaleString();
const dateText=value=>value?new Date(value).toLocaleDateString(undefined,{month:'short',day:'numeric',year:'numeric'}):'Never';
const shortUrl=code=>window.location.origin+'/r/'+code;

async function api(path,key,options={}){
  const res=await fetch('/api'+path,{...options,cache:'no-store',headers:{'X-Admin-Key':key,'Content-Type':'application/json',...options.headers}});
  const data=await res.json().catch(()=>({}));
  if(!res.ok){const err=new Error(data.message||('Request failed ('+res.status+')'));err.status=res.status;throw err;}
  return data;
}

function Chart({data=[],days}){
  const max=Math.max(1,...data.map(x=>x.clicks));
  const total=data.reduce((sum,x)=>sum+x.clicks,0);
  return <div className="chart">
    <div className="chart-heading"><div><strong>{fmt(total)}</strong><span> clicks in the last {days} days</span></div><span className="chart-unit">UTC · daily</span></div>
    <div className="plot">
      <div className="axis"><span>{fmt(max)}</span><span>{fmt(Math.round(max/2))}</span><span>0</span></div>
      <div className="bars">{data.map((item,i)=><div className="bar-group" key={item.day} title={item.day+' · '+item.clicks+' clicks'}>
        <div className="bar-space"><div className={'bar '+(item.clicks?'':'zero')} style={{height:item.clicks?Math.max(3,item.clicks/max*100)+'%':'2px'}} aria-label={item.clicks+' clicks'}/></div>
        <span>{(days<=7||i%5===0||i===data.length-1)?new Date(item.day+'T00:00:00Z').toLocaleDateString(undefined,{day:'numeric',month:'short',timeZone:'UTC'}):''}</span>
      </div>)}</div>
    </div>
  </div>
}
function Referrers({items=[]}){
  const max=Math.max(1,...items.map(x=>x.clicks));
  return items.length?<div className="referrers">{items.map(item=><div key={item.host} className="ref-row">
    <div><span title={item.host}>{item.host}</span><strong>{fmt(item.clicks)}</strong></div><div className="ref-track"><i style={{width:item.clicks/max*100+'%'}}/></div>
  </div>)}</div>:<div className="empty small">No visits recorded for this period.</div>;
}
function Metric({label,value,caption,mark}){
  return <div className="metric"><div className="metric-label">{label}<span>{mark}</span></div><strong>{value==null?'—':fmt(value)}</strong><small>{caption}</small></div>;
}
function App(){
  const [key,setKey]=useState(()=>sessionStorage.getItem('linkpulse-key')||'local-dev-key');
  const [draftKey,setDraftKey]=useState('');
  const [keyOpen,setKeyOpen]=useState(false);
  const [days,setDays]=useState(7);
  const [page,setPage]=useState(0);
  const [dashboard,setDashboard]=useState(null);
  const [active,setActive]=useState(null);
  const [detail,setDetail]=useState(null);
  const [detailError,setDetailError]=useState('');
  const [error,setError]=useState('');
  const [updated,setUpdated]=useState(null);
  const [revision,setRevision]=useState(0);
  const [url,setUrl]=useState('');
  const [alias,setAlias]=useState('');
  const [expiry,setExpiry]=useState('');
  const [busy,setBusy]=useState(false);
  const [createError,setCreateError]=useState('');
  const [created,setCreated]=useState(null);
  const [toast,setToast]=useState('');
  const [copied,setCopied]=useState(null);
  const [query,setQuery]=useState('');
  useEffect(()=>{
    let current=true, pending=false;
    async function refresh(){
      if(pending)return;pending=true;
      try{
        const data=await api('/dashboard?days='+days+'&page='+page+'&size='+PAGE_SIZE,key);
        if(current){setDashboard(data);setError('');setUpdated(new Date());}
      }catch(e){if(current){setError(e.message);if(e.status===401){setDashboard(null);setKeyOpen(true);}}}
      finally {pending=false;}
    }
    refresh();const timer=setInterval(refresh,5000);
    return ()=>{current=false;clearInterval(timer);};
  },[key,days,page,revision]);
  useEffect(()=>{
    if(!active){setDetail(null);setDetailError('');return;}
    let valid=true,pending=false;setDetail(null);setDetailError('');
    const refresh=async()=>{
      if(pending)return;pending=true;
      try{const d=await api('/links/'+encodeURIComponent(active.code)+'/analytics?days='+days,key);if(valid){setDetail(d);setDetailError('');}}
      catch(e){if(valid)setDetailError(e.message);}
      finally{pending=false;}
    };
    refresh();const timer=setInterval(refresh,5000);
    return()=>{valid=false;clearInterval(timer);};
  },[key,active,days]);
  useEffect(()=>{if(!toast)return;const id=setTimeout(()=>setToast(''),3200);return()=>clearTimeout(id)},[toast]);
  useEffect(()=>{if(!copied)return;const id=setTimeout(()=>setCopied(null),2200);return()=>clearTimeout(id)},[copied]);
  const copy=async(code)=>{
    try{await navigator.clipboard.writeText(shortUrl(code));setCopied(code);setToast('Short link copied to clipboard.');}
    catch{setToast('Copy unavailable. Select the short URL and copy it manually.');}
  };
  const submit=async e=>{
    e.preventDefault();setBusy(true);setCreateError('');setCreated(null);
    try{
      const payload={destination:url.trim()};
      if(alias.trim())payload.alias=alias.trim();
      if(expiry)payload.expiresAt=new Date(expiry).toISOString();
      const result=await api('/links',key,{method:'POST',body:JSON.stringify(payload)});
      setCreated(result);setUrl('');setAlias('');setExpiry('');setPage(0);setQuery('');setRevision(v=>v+1);
    }catch(e){setCreateError(e.message);if(e.status===401)setKeyOpen(true);}
    finally{setBusy(false)}
  };
  const selectKey=e=>{
    e.preventDefault();
    if(!draftKey.trim())return;
    sessionStorage.setItem('linkpulse-key',draftKey.trim());setKey(draftKey.trim());setDraftKey('');setKeyOpen(false);
    setDashboard(null);setActive(null);setRevision(v=>v+1);
  };
  const rows=(dashboard?.links||[]).filter(l=>(l.code+' '+l.destination).toLowerCase().includes(query.toLowerCase()));
  const pages=Math.max(1,Math.ceil((dashboard?.totalLinks||0)/PAGE_SIZE));
  return <div className="app">
    <aside className="sidebar">
      <a href="#overview" className="brand"><span className="brand-mark">LP</span><span>LinkPulse<small>LINK MANAGEMENT</small></span></a>
      <nav><a href="#overview" className="nav-active"><span>▥</span> Overview</a><a href="#create"><span>＋</span> Create link</a><a href="#links"><span>↗</span> Your links</a><a href="#analytics"><span>▤</span> Analytics</a></nav>
      <div className="sidebar-bottom"><div className="workspace-dot"/><div><strong>Local workspace</strong><small>Single-admin dashboard</small></div></div>
      <button className="key-button" onClick={()=>{setDraftKey('');setKeyOpen(true)}}>Change access key <span>↗</span></button>
    </aside>
    <main id="overview">
      <header className="topline"><div className="breadcrumb">Workspace <span>/</span> Overview</div><div className={'connection '+(error?'offline':'')}><i/>{error?'Disconnected':updated?'Live · 5s refresh':'Connecting'}</div></header>
      <div className="hero"><div><h1>Link overview</h1><p>Create short links and understand every recorded visit.</p></div><a className="primary jump" href="#create">＋ New short link</a></div>
      {error&&<div className="alert" role="alert">{error}. Check the backend and your access key. <button onClick={()=>setRevision(v=>v+1)}>Retry</button></div>}
      <section className="metrics">
        <Metric label="Total links" value={dashboard?.totalLinks} caption="All short links created" mark="↗"/>
        <Metric label="Total clicks" value={dashboard?.totalClicks} caption="All recorded redirects" mark="↪"/>
        <Metric label="Clicks today" value={dashboard?.todayClicks} caption="Since 00:00 UTC" mark="◷"/>
      </section>
      <div className="upper-grid">
        <section className="panel create" id="create">
          <div className="panel-head"><div><h2>Create short link</h2><p>Turn a long URL into a shareable link.</p></div><span className="panel-symbol">↗</span></div>
          <form onSubmit={submit}>
            <label htmlFor="url">Destination URL <span className="required">*</span></label>
            <input id="url" required type="url" maxLength={2048} placeholder="https://example.com/your-long-url" value={url} onChange={e=>setUrl(e.target.value)}/>
            <div className="form-grid">
              <div><label htmlFor="alias">Custom alias <span>Optional</span></label><input id="alias" placeholder="my-link" minLength={3} maxLength={32} pattern="[A-Za-z0-9_\-]+" value={alias} onChange={e=>setAlias(e.target.value)}/></div>
              <div><label htmlFor="expire">Expires at <span>Optional</span></label><input id="expire" type="datetime-local" value={expiry} onChange={e=>setExpiry(e.target.value)}/></div>
            </div>
            {createError&&<p className="form-error" role="alert">{createError}</p>}
            <button className="primary full" disabled={busy} type="submit">{busy?'Creating…':'Shorten URL'} <span>↗</span></button>
          </form>
          {created&&<div className="created" aria-live="polite"><small>✓ Your short link is ready</small><div><a href={shortUrl(created.code)} target="_blank" rel="noreferrer">{shortUrl(created.code)}</a><button className="outline" onClick={()=>copy(created.code)}>{copied===created.code?'Copied':'Copy'}</button></div></div>}
        </section>
        <section className="panel" id="analytics">
          <div className="panel-head"><div><h2>Click activity</h2><p>Recorded redirects across all links.</p></div><div className="segmented">{[7,14,30].map(d=><button key={d} className={days===d?'selected':''} onClick={()=>setDays(d)}>{d}d</button>)}</div></div>
          {dashboard?<Chart data={dashboard.analytics.daily} days={days}/>:<div className="empty">Loading analytics…</div>}
        </section>
      </div>
      <div className="lower-grid">
        <section className="panel links-panel" id="links">
          <div className="panel-head"><div><h2>Your links <span className="count">{fmt(dashboard?.totalLinks)}</span></h2><p>Manage and track the links you create.</p></div><input className="search" aria-label="Filter current page" placeholder="Filter links…" value={query} onChange={e=>setQuery(e.target.value)}/></div>
          <div className="table-wrap"><table><thead><tr><th>Short link / Destination</th><th>Clicks</th><th>Status</th><th>Actions</th></tr></thead><tbody>
            {rows.map(l=>{const expired=!!l.expiresAt&&new Date(l.expiresAt)<=new Date();return <tr key={l.code}><td><a className="short-link" href={shortUrl(l.code)} target="_blank" rel="noreferrer">/r/{l.code} ↗</a><span className="destination" title={l.destination}>{l.destination}</span></td><td className="numeric">{fmt(l.clicks)}</td><td><span className={'status '+(expired?'expired':'')} title={'Expires: '+dateText(l.expiresAt)}>{expired?'Expired':'Active'}</span></td><td><div className="actions"><button className="outline" onClick={()=>copy(l.code)}>{copied===l.code?'Copied':'Copy'}</button><button className="outline" onClick={()=>setActive(l)}>Stats</button></div></td></tr>})}
          </tbody></table>{rows.length===0&&<div className="empty">{query?'No matching links on this page.':dashboard?'No links yet. Create your first short URL above.':'Loading links…'}</div>}</div>
          <div className="pagination"><small>{dashboard?.totalLinks?(page*PAGE_SIZE+1)+'–'+Math.min((page+1)*PAGE_SIZE,dashboard.totalLinks)+' of '+fmt(dashboard.totalLinks):'0 links'}</small><div><button className="outline" disabled={page===0} onClick={()=>setPage(p=>p-1)}>‹ Previous</button><button className="outline" disabled={page+1>=pages} onClick={()=>setPage(p=>p+1)}>Next ›</button></div></div>
        </section>
        <section className="panel ref-panel"><div className="panel-head"><div><h2>Top referrers</h2><p>Last {days} days · hostname only</p></div></div><Referrers items={dashboard?.analytics.referrers}/></section>
      </div>
      <footer><span>LinkPulse · Java / Spring Boot / React</span><span>{updated?'Updated '+updated.toLocaleTimeString():'Waiting for backend'}</span></footer>
    </main>
    {keyOpen&&<div className="backdrop" onClick={()=>setKeyOpen(false)}><section className="modal" role="dialog" aria-modal="true" aria-labelledby="key-title" onClick={e=>e.stopPropagation()}><button className="close" aria-label="Close" onClick={()=>setKeyOpen(false)}>×</button><h2 id="key-title">Dashboard access</h2><p>Enter the ADMIN_KEY from your backend or Docker environment. The local demo key is <code>local-dev-key</code>.</p><form onSubmit={selectKey}><label htmlFor="key">Access key</label><input id="key" type="password" required autoFocus value={draftKey} onChange={e=>setDraftKey(e.target.value)}/><button className="primary full">Connect</button></form></section></div>}
    {active&&<div className="backdrop" onClick={()=>setActive(null)}><section className="modal detail-modal" role="dialog" aria-modal="true" aria-labelledby="detail-title" onClick={e=>e.stopPropagation()}><button className="close" aria-label="Close" onClick={()=>setActive(null)}>×</button><h2 id="detail-title">Link analytics</h2><a className="short-link" href={shortUrl(active.code)} target="_blank" rel="noreferrer">/r/{active.code} ↗</a><p className="detail-url">{active.destination}</p><div className="detail-meta"><span>Created {dateText(active.createdAt)}</span><span>Expires {dateText(active.expiresAt)}</span></div>{detailError?<div className="alert">{detailError}</div>:detail?<><div className="detail-total"><span>All-time clicks</span><b>{fmt(detail.totalClicks)}</b></div><Chart data={detail.daily} days={days}/><h3>Top referrers · {days} days</h3><Referrers items={detail.referrers}/></>:<div className="empty">Loading analytics…</div>}</section></div>}
    {toast&&<div className="toast" role="status">{toast}</div>}
  </div>
}
createRoot(document.getElementById('root')).render(<App/>);
