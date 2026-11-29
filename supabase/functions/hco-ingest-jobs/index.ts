import { createClient } from "npm:@supabase/supabase-js@2";
const cors = {"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, apikey, content-type, x-client-info","Access-Control-Allow-Methods":"POST, OPTIONS"};
const json=(body:unknown,status=200)=>new Response(JSON.stringify(body),{status,headers:{...cors,"Content-Type":"application/json"}});
const txt=(v:unknown)=>String(v??"").trim();
const iso=(v:unknown)=>{const d=new Date(v as any);return Number.isNaN(d.getTime())?null:d.toISOString();};
function normalize(x:any){
 const role=txt(x.role),company=txt(x.company),url=txt(x.apply_url);
 if(!role||!company||!/^https:\/\//i.test(url))return null;
 const description=txt(x.description).slice(0,18000),flags:string[]=[];
 if(description.length<100)flags.push("short_description");
 if(/confidential|undisclosed/i.test(company))flags.push("company_unclear");
 if(/pay to apply|registration fee|processing fee|telegram only|whatsapp only|unpaid training fee|deposit required|buy our course/i.test(description))flags.push("possible_scam_language");
 let score=Math.max(0,100-flags.length*14-(!txt(x.location)?5:0)-(!iso(x.posted_at)?5:0));
 return {external_id:txt(x.external_id)||url,company,role,location:txt(x.location)||"Not specified",work_type:txt(x.work_type)||"unspecified",employment_type:txt(x.employment_type)||"unspecified",salary_text:txt(x.salary_text),apply_url:url,description,posted_at:iso(x.posted_at),expires_at:iso(x.expires_at),quality_score:score,quality_flags:flags,moderation_status:"pending"};
}
async function fetchJson(url:string){
 const r=await fetch(url,{headers:{"User-Agent":"HCO-JobQualityBot/4.0 (+public-feed-ingestion)"},signal:AbortSignal.timeout(20000)});
 if(!r.ok)throw new Error("Feed returned HTTP "+r.status);return await r.json();
}
async function pull(key:string):Promise<any[]>{
 if(key==="jobicy"){const d=await fetchJson("https://jobicy.com/api/jobs?count=100");return(d.jobs??[]).map((x:any)=>({external_id:x.id,company:x.companyName,role:x.jobTitle,location:x.jobGeo,work_type:x.jobType,salary_text:x.annualSalaryMin,apply_url:x.url,description:x.jobDescription||x.jobExcerpt,posted_at:x.pubDate}));}
 if(key==="remotive"){const d=await fetchJson("https://remotive.com/api/remote-jobs?limit=100");return(d.jobs??[]).map((x:any)=>({external_id:x.id,company:x.company_name,role:x.title,location:x.candidate_required_location||"Remote",work_type:"remote",salary_text:x.salary,apply_url:x.url,description:x.description,posted_at:x.publication_date}));}
 if(key==="remoteok"){const d=await fetchJson("https://remoteok.com/api");return(Array.isArray(d)?d.slice(1):[]).map((x:any)=>({external_id:x.id,company:x.company,role:x.position,location:x.location||"Remote",work_type:"remote",salary_text:x.salary,apply_url:x.url||x.apply_url,description:x.description,posted_at:x.date}));}
 return [];
}
Deno.serve(async(req:Request)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="POST")return json({error:"POST required"},405);
 const jwt=(req.headers.get("Authorization")||"").replace(/^Bearer\s+/i,"");
 if(!jwt)return json({error:"Sign in with an HCO admin account."},401);
 const url=Deno.env.get("SUPABASE_URL")||"",service=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")||"",publicKey=Deno.env.get("SUPABASE_ANON_KEY")||Deno.env.get("SUPABASE_PUBLISHABLE_KEY")||"";
 if(!url||!service||!publicKey)return json({error:"Server configuration incomplete."},500);
 const admin=createClient(url,service,{auth:{persistSession:false,autoRefreshToken:false}});
 const verifier=createClient(url,publicKey,{auth:{persistSession:false,autoRefreshToken:false}});
 const {data:userData,error:userError}=await verifier.auth.getUser(jwt);
 if(userError||!userData.user)return json({error:"Session is invalid or expired."},401);
 const {data:member,error:memberError}=await admin.from("hco_admin_members").select("role,active").eq("user_id",userData.user.id).maybeSingle();
 if(memberError||!member?.active||!["owner","admin"].includes(member.role))return json({error:"HCO owner/admin access required to run ingestion."},403);
 const {data:sources,error:sourceError}=await admin.from("hco_job_sources").select("id,source_key").eq("enabled",true).in("source_key",["jobicy","remotive","remoteok"]);
 if(sourceError)return json({error:sourceError.message},500);
 const report:any[]=[];
 for(const source of sources??[]){
  const {data:run}=await admin.from("hco_source_runs").insert({source_id:source.id,status:"running"}).select("id").single();
  let fetched=0,inserted=0,updated=0,rejected=0,errorSummary="";
  try{
   const raw=await pull(source.source_key);fetched=raw.length;
   for(const item of raw){
    const n=normalize(item);if(!n){rejected++;continue;}
    const hash=await crypto.subtle.digest("SHA-256",new TextEncoder().encode([n.company.toLowerCase(),n.role.toLowerCase(),n.apply_url].join("|")));
    const content_hash=Array.from(new Uint8Array(hash)).map(b=>b.toString(16).padStart(2,"0")).join("");
    const row={...n,source_id:source.id,content_hash,last_seen_at:new Date().toISOString(),updated_at:new Date().toISOString()};
    const {data:old}=await admin.from("hco_global_listings").select("id").eq("source_id",source.id).eq("external_id",n.external_id).maybeSingle();
    if(old){const update={...row} as any;delete update.moderation_status;const {error}=await admin.from("hco_global_listings").update(update).eq("id",old.id);if(error)throw error;updated++;}
    else{const {error}=await admin.from("hco_global_listings").insert(row);if(error)throw error;inserted++;}
   }
   await admin.from("hco_job_sources").update({last_checked_at:new Date().toISOString(),last_success_at:new Date().toISOString(),last_error:"",updated_at:new Date().toISOString()}).eq("id",source.id);
  }catch(e){errorSummary=String((e as any)?.message||e).slice(0,500);await admin.from("hco_job_sources").update({last_checked_at:new Date().toISOString(),last_error:errorSummary,updated_at:new Date().toISOString()}).eq("id",source.id);}
  const status=errorSummary?(fetched?"partial":"failed"):"success";
  if(run?.id)await admin.from("hco_source_runs").update({finished_at:new Date().toISOString(),status,fetched_count:fetched,inserted_count:inserted,updated_count:updated,rejected_count:rejected,error_summary:errorSummary}).eq("id",run.id);
  report.push({source:source.source_key,status,fetched,inserted,updated,rejected,error:errorSummary});
 }
 return json({ok:true,actor:userData.user.id,sources:report});
});