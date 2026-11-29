import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const SUPABASE_URL="https://qloumbptrwwgxttazmtn.supabase.co";
const SUPABASE_PUBLISHABLE_KEY="sb_publishable_qt2nHHKFXBqbC63-sgAAHg_aVx_zqs6";
const supabase=createClient(SUPABASE_URL,SUPABASE_PUBLISHABLE_KEY,{auth:{persistSession:true,autoRefreshToken:true,detectSessionInUrl:true}});
const $=id=>document.getElementById(id);
const state={user:null,role:null,listings:[],sources:[],runs:[]};
const esc=v=>String(v??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
function notice(message,error=false){$("notice").textContent=message;$("notice").classList.remove("hidden");$("notice").classList.toggle("error",error);}
function showSignedIn(on){$("login").classList.toggle("hidden",on);$("app").classList.toggle("hidden",!on);$("signout").classList.toggle("hidden",!on);}
async function guard(){
 const {data:{session}}=await supabase.auth.getSession();
 if(!session){showSignedIn(false);$("connection").textContent="Signed out";return;}
 state.user=session.user;
 const {data:membership,error}=await supabase.from("hco_admin_members").select("role,display_name,active").eq("user_id",session.user.id).maybeSingle();
 if(error||!membership?.active){await supabase.auth.signOut();showSignedIn(false);$("login-error").textContent="This account is not provisioned for HCO administration.";return;}
 state.role=membership.role;showSignedIn(true);$("connection").textContent="Secure · "+membership.role;$("ingest").classList.toggle("hidden",!["owner","admin"].includes(state.role));$("identity").textContent=membership.display_name||session.user.email;
 await loadAll();
}
async function loadAll(){
 $("refresh").disabled=true;
 try{
  const [listings,sources,runs]=await Promise.all([
   supabase.from("hco_global_listings").select("id,company,role,location,work_type,employment_type,salary_text,apply_url,description,posted_at,expires_at,quality_score,quality_flags,moderation_status,source_id,created_at").order("created_at",{ascending:false}).limit(250),
   supabase.from("hco_job_sources").select("*").order("display_name"),
   supabase.from("hco_source_runs").select("id,source_id,started_at,finished_at,status,fetched_count,inserted_count,updated_count,rejected_count,error_summary").order("started_at",{ascending:false}).limit(100)
  ]);
  for(const x of [listings,sources,runs])if(x.error)throw x.error;
  state.listings=listings.data||[];state.sources=sources.data||[];state.runs=runs.data||[];
  renderStats();renderListings();renderSources();renderRuns();
  $("connection").textContent="Connected · "+state.role;
 }catch(e){notice(e.message||"Could not load admin data.",true);}
 finally{$("refresh").disabled=false;}
}
function renderStats(){
 const count=s=>state.listings.filter(x=>x.moderation_status===s).length;
 $("stat-approved").textContent=count("approved");$("stat-pending").textContent=count("pending");
 $("stat-rejected").textContent=count("rejected")+count("duplicate");$("stat-sources").textContent=state.sources.filter(x=>x.enabled).length;
}
function renderListings(){
 const status=$("status-filter").value,q=$("listing-search").value.trim().toLowerCase();
 const rows=state.listings.filter(x=>(status==="all"||x.moderation_status===status)&&(!q||[x.company,x.role,x.location].some(v=>(v||"").toLowerCase().includes(q))));
 $("listing-count").textContent=rows.length+" shown";
 $("listings").innerHTML=rows.length?rows.map(x=>`<article class="listing">
  <div class="listing-top"><div><h3>${esc(x.role)} · ${esc(x.company)}</h3><div class="meta"><span>${esc(x.location)}</span><span>${esc(x.work_type)}</span><span>Quality ${x.quality_score}/100</span><span>${esc(x.moderation_status)}</span></div></div><span class="flag">${(x.quality_flags||[]).length} flags</span></div>
  <p>${esc((x.description||"No description supplied.").slice(0,360))}</p><div class="meta"><span>${esc(x.salary_text||"Salary undisclosed")}</span><span>Expires: ${esc(x.expires_at||"Not provided")}</span></div>
  <div class="meta"><a href="${esc(x.apply_url)}" target="_blank" rel="noopener noreferrer">Open original listing ↗</a></div>
  <div class="actions">${["owner","admin","reviewer"].includes(state.role)?(x.moderation_status!=="approved"?`<button class="approve" data-action="approve" data-id="${x.id}">Approve & publish</button>`:"")+(x.moderation_status!=="rejected"?`<button class="reject" data-action="reject" data-id="${x.id}">Reject</button>`:"")+ `<button class="neutral" data-action="duplicate" data-id="${x.id}">Mark duplicate</button><button class="neutral" data-action="expire" data-id="${x.id}">Expire</button>`:"<span class='muted'>Read-only role</span>"}</div>
 </article>`).join(""):'<div class="empty">No listings match this filter.</div>';
}
function renderSources(){
 $("sources").innerHTML=state.sources.map(s=>`<div class="source"><div><strong>${esc(s.display_name)}</strong><small>${esc(s.source_type)} · ${esc(s.trust_level)} · checked ${esc(s.last_checked_at||"never")}</small><small>${esc(s.last_error||"No recent source error")}</small></div><label><input type="checkbox" data-source="${s.id}" ${s.enabled?"checked":""} ${["owner","admin"].includes(state.role)?"":"disabled"} aria-label="Enable ${esc(s.display_name)}"></label></div>`).join("");
}
function renderRuns(){
 const src=new Map(state.sources.map(s=>[s.id,s.display_name]));
 $("runs").innerHTML=state.runs.length?`<table><thead><tr><th>Source</th><th>Started</th><th>Status</th><th>Fetched</th><th>New</th><th>Updated</th><th>Rejected</th></tr></thead><tbody>${state.runs.map(r=>`<tr><td>${esc(src.get(r.source_id)||"Unknown")}</td><td>${esc(new Date(r.started_at).toLocaleString())}</td><td>${esc(r.status)}</td><td>${r.fetched_count}</td><td>${r.inserted_count}</td><td>${r.updated_count}</td><td>${r.rejected_count}</td></tr>`).join("")}</tbody></table>`:'<div class="empty">No ingestion runs have been recorded yet.</div>';
}
async function moderate(id,action){
 const row=state.listings.find(x=>x.id===id);if(!row)return;
 const reason=action==="approve"?"Passed manual quality review":action==="duplicate"?"Duplicate listing":"Admin moderation";
 const status={approve:"approved",reject:"rejected",duplicate:"duplicate",expire:"expired"}[action];
 const {error}=await supabase.from("hco_global_listings").update({moderation_status:status,reviewed_by:state.user.id,reviewed_at:new Date().toISOString()}).eq("id",id);
 if(error){notice(error.message,true);return;}
 const eventAction={approve:"approve",reject:"reject",duplicate:"mark_duplicate",expire:"expire"}[action];
 const event=await supabase.from("hco_moderation_events").insert({listing_id:id,actor_id:state.user.id,action:eventAction,reason});
 if(event.error){notice("Listing updated; audit event failed: "+event.error.message,true);return;}
 notice("Listing "+status+".");await loadAll();
}
$("login-form").addEventListener("submit",async e=>{e.preventDefault();$("login-error").textContent="";const {error}=await supabase.auth.signInWithPassword({email:$("email").value,password:$("password").value});if(error){$("login-error").textContent=error.message;return;}await guard();});
$("signout").addEventListener("click",async()=>{await supabase.auth.signOut();state.user=null;state.role=null;showSignedIn(false);$("connection").textContent="Signed out";});
$("refresh").addEventListener("click",loadAll);
$("status-filter").addEventListener("change",renderListings);$("listing-search").addEventListener("input",renderListings);
$("listings").addEventListener("click",e=>{const b=e.target.closest("button[data-action]");if(b)moderate(b.dataset.id,b.dataset.action);});
$("sources").addEventListener("change",async e=>{const c=e.target.closest("input[data-source]");if(!c)return;const {error}=await supabase.from("hco_job_sources").update({enabled:c.checked,updated_at:new Date().toISOString()}).eq("id",c.dataset.source);if(error){notice(error.message,true);c.checked=!c.checked;}else{notice("Source setting updated.");await loadAll();}});
document.querySelectorAll(".tab").forEach(b=>b.addEventListener("click",()=>{document.querySelectorAll(".tab").forEach(x=>x.classList.toggle("active",x===b));["listings","sources","runs","governance"].forEach(t=>$("panel-"+t).classList.toggle("hidden",t!==b.dataset.tab));}));
supabase.auth.onAuthStateChange(()=>{setTimeout(()=>guard(),0);});
guard();

$("ingest").addEventListener("click",async()=>{
 const button=$("ingest");button.disabled=true;button.textContent="Syncing public sources…";
 try{
  const {data,error}=await supabase.functions.invoke("hco-ingest-jobs",{body:{}});
  if(error)throw error;
  const summary=(data?.sources||[]).map(x=>x.source+": "+x.status+" · "+x.inserted+" new / "+x.updated+" updated").join(" | ");
  notice(summary||"Feed sync completed; no enabled supported public sources returned.");
  await loadAll();
 }catch(e){notice(e.message||"Public feed sync failed.",true);}
 finally{button.disabled=false;button.textContent="↻ Run public feed sync";}
});
