const express = require("express");
const helmet = require("helmet");
const bcrypt = require("bcryptjs");
const crypto = require("crypto");
const fs = require("fs");
const path = require("path");
const { status: javaStatus, statusBedrock } = require("minecraft-server-util");
const rateLimit = require("express-rate-limit");
const multer = require("multer");

const app = express(), PORT = process.env.PORT || 3000;
const DATA_DIR = path.join(__dirname, "data"), DB_FILE = path.join(DATA_DIR, "db.json");
const SECRET = process.env.SESSION_SECRET || (process.env.NODE_ENV === "production" ? null : "local-only-change-this-secret");
if (!SECRET) throw new Error("Set SESSION_SECRET in production.");
fs.mkdirSync(DATA_DIR, { recursive: true });
function load() { try { const x=JSON.parse(fs.readFileSync(DB_FILE,"utf8")); return {admin:x.admin||null,servers:Array.isArray(x.servers)?x.servers:[],news:Array.isArray(x.news)?x.news:[]}; } catch { return {admin:null,servers:[],news:[]}; } }
let db=load();
function save(){const tmp=DB_FILE+".tmp";fs.writeFileSync(tmp,JSON.stringify(db,null,2),{mode:0o600});fs.renameSync(tmp,DB_FILE);}
app.set("trust proxy",1);
app.use(helmet({contentSecurityPolicy:false}));
app.use(express.json({limit:"25kb"}));
app.use((req,res,next)=>{req.cookies={};(req.headers.cookie||"").split(";").forEach(p=>{const i=p.indexOf("=");if(i>0)req.cookies[p.slice(0,i).trim()]=decodeURIComponent(p.slice(i+1).trim());});next();});
app.use(express.static(path.join(__dirname,"public")));
function token(user){const b=Buffer.from(JSON.stringify({user,exp:Date.now()+604800000})).toString("base64url");return b+"."+crypto.createHmac("sha256",SECRET).update(b).digest("base64url");}
function session(t){try{const [b,s]=t.split(".");const e=crypto.createHmac("sha256",SECRET).update(b).digest();const a=Buffer.from(s,"base64url");if(a.length!==e.length||!crypto.timingSafeEqual(a,e))return null;const p=JSON.parse(Buffer.from(b,"base64url"));return p.exp>Date.now()?p:null;}catch{return null;}}
function auth(req,res,next){const p=session(req.cookies.dc_admin||"");if(!p||!db.admin||p.user!==db.admin.username)return res.status(401).json({error:"ابتدا وارد حساب مدیر شوید."});next();}
const limiter=rateLimit({windowMs:900000,limit:8,standardHeaders:true,legacyHeaders:false});
const uploadDir=path.join(DATA_DIR,"uploads");fs.mkdirSync(uploadDir,{recursive:true});
const upload=multer({storage:multer.diskStorage({destination:uploadDir,filename:(req,file,cb)=>cb(null,crypto.randomUUID()+path.extname(file.originalname).toLowerCase())}),limits:{fileSize:3*1024*1024},fileFilter:(req,file,cb)=>cb(null,["image/jpeg","image/png","image/webp","image/gif"].includes(file.mimetype))});
function cleanHtml(v){
  const allowed=["p","br","strong","b","em","i","ul","ol","li","h3","blockquote"];
  return String(v||"").slice(0,12000).replace(/<\/?([a-z0-9]+)(?:\s[^>]*)?>/gi,(tag,name)=>{
    name=name.toLowerCase();
    if(!allowed.includes(name))return "";
    return tag.startsWith("</")?("</"+name+">"):("<"+name+">");
  });
}
app.get("/uploads/:file",(q,r)=>{if(!/^[a-f0-9-]+\.(jpg|jpeg|png|webp|gif)$/i.test(q.params.file))return r.sendStatus(404);r.sendFile(path.join(uploadDir,q.params.file));});
const txt=(v,n=100)=>typeof v==="string"?v.trim().slice(0,n):"";
function normalize(x,id){const edition=x.edition==="bedrock"?"bedrock":"java",host=txt(x.host,253),port=Number(x.port||(edition==="java"?25565:19132)),name=txt(x.name,50);if(!/^[a-zA-Z0-9.-]+$/.test(host)||!host||host.startsWith(".")||host.endsWith("."))throw Error("آدرس سرور معتبر نیست.");if(!Number.isInteger(port)||port<1||port>65535)throw Error("پورت معتبر نیست.");if(!name)throw Error("نام سرور را وارد کنید.");return{id:id||crypto.randomUUID(),name,edition,host,port,icon:txt(x.icon,8)||"⛏️",version:txt(x.version,30),description:txt(x.description,240)};}
const cache=new Map();
const pingJobs=new Map();
function hasOfflineMarker(...values){
  return values.some(value=>{
    const raw=typeof value==="string"?value:(value&&typeof value.clean==="string"?value.clean:"");
    const plain=raw.replace(/§[0-9a-fk-or]/gi,"").trim();
    return /(?:^|\\s)●\\s*offline\\b/i.test(plain)||/^offline$/i.test(plain);
  });
}
async function ping(s){const c=cache.get(s.id);if(c&&Date.now()-c.at<60000)return c.data;let d;try{if(s.edition==="bedrock"){const r=await statusBedrock(s.host,s.port,{timeout:5000});const version=r.version?.name||r.version||s.version||"نامشخص";const motd=typeof r.motd==="string"?r.motd:(r.motd?.clean||s.description);const online=!hasOfflineMarker(version,motd);d={online,onlinePlayers:online?+(r.players?.online||0):0,maxPlayers:online?+(r.players?.max||0):0,version:online?version:"آفلاین",motd,serverIcon:"",names:[],namesAvailable:false};}else{const r=await javaStatus(s.host,s.port,{timeout:5000,enableSRV:true});const sample=Array.isArray(r.players?.sample)?r.players.sample:[];const rawIcon=typeof r.favicon==="string"?r.favicon:"";const favicon=rawIcon.startsWith("data:image/png;base64,")?rawIcon:(rawIcon?"data:image/png;base64,"+rawIcon:"");const serverIcon=/^data:image\\/png;base64,[A-Za-z0-9+/=]+$/.test(favicon)&&favicon.length<200000?favicon:"";const version=r.version?.name||s.version||"نامشخص";const motd=r.motd?.clean||s.description;const online=!hasOfflineMarker(version,motd);d={online,onlinePlayers:online?+(r.players?.online||0):0,maxPlayers:online?+(r.players?.max||0):0,version:online?version:"آفلاین",motd,serverIcon:online?serverIcon:"",names:online?sample.map(p=>txt(p.name,32)):[],namesAvailable:online&&sample.length>0};}}catch{d={online:false,onlinePlayers:0,maxPlayers:0,version:"آفلاین",motd:s.description,names:[],namesAvailable:false};}cache.set(s.id,{at:Date.now(),data:d});return d;}
const pub=async s=>({...s,status:await ping(s)});
app.get("/api/config",(q,r)=>r.json({setupRequired:!db.admin}));
app.get("/api/news",(q,r)=>r.json({news:db.news.slice().sort((a,b)=>b.createdAt-a.createdAt)}));
app.post("/api/news/upload",auth,upload.single("image"),(q,r)=>{if(!q.file)return r.status(400).json({error:"تصویر معتبر نیست؛ JPG، PNG، WebP یا GIF تا ۳ مگابایت."});r.json({url:"/uploads/"+q.file.filename});});
app.post("/api/news",auth,(q,r)=>{const title=txt(q.body.title,100),content=cleanHtml(q.body.content),image=txt(q.body.image,180);if(!title||!content.replace(/<[^>]*>/g,"").trim())return r.status(400).json({error:"عنوان و متن خبر الزامی است."});const n={id:crypto.randomUUID(),title,content,image,createdAt:Date.now()};db.news.push(n);save();r.status(201).json({news:n});});
app.put("/api/news/:id",auth,(q,r)=>{const n=db.news.find(x=>x.id===q.params.id);if(!n)return r.sendStatus(404);const title=txt(q.body.title,100),content=cleanHtml(q.body.content);if(!title||!content.replace(/<[^>]*>/g,"").trim())return r.status(400).json({error:"عنوان و متن خبر الزامی است."});n.title=title;n.content=content;n.image=txt(q.body.image,180);n.updatedAt=Date.now();save();r.json({news:n});});
app.delete("/api/news/:id",auth,(q,r)=>{const count=db.news.length;db.news=db.news.filter(x=>x.id!==q.params.id);if(count===db.news.length)return r.sendStatus(404);save();r.json({ok:true});});
app.get("/api/me",(q,r)=>{const p=session(q.cookies.dc_admin||"");r.json({loggedIn:!!(p&&db.admin&&p.user===db.admin.username)});});
app.post("/api/setup",limiter,async(q,r)=>{if(db.admin)return r.status(403).json({error:"حساب مدیر قبلاً ساخته شده است."});const u=txt(q.body.username,32),p=typeof q.body.password==="string"?q.body.password:"";if(!/^[a-zA-Z0-9_.-]{3,32}$/.test(u))return r.status(400).json({error:"نام کاربری باید ۳ تا ۳۲ کاراکتر انگلیسی باشد."});if(p.length<8||p.length>128)return r.status(400).json({error:"رمز عبور باید حداقل ۸ کاراکتر باشد."});db.admin={username:u,hash:await bcrypt.hash(p,12)};save();r.cookie("dc_admin",token(u),{httpOnly:true,sameSite:"strict",secure:process.env.NODE_ENV==="production",maxAge:604800000});r.json({ok:true});});
app.post("/api/login",limiter,async(q,r)=>{const u=txt(q.body.username,32),p=typeof q.body.password==="string"?q.body.password:"";if(!db.admin||u!==db.admin.username||!await bcrypt.compare(p,db.admin.hash))return r.status(401).json({error:"نام کاربری یا رمز عبور اشتباه است."});r.cookie("dc_admin",token(u),{httpOnly:true,sameSite:"strict",secure:process.env.NODE_ENV==="production",maxAge:604800000});r.json({ok:true});});
app.post("/api/logout",(q,r)=>{r.clearCookie("dc_admin",{path:"/",sameSite:"strict",secure:process.env.NODE_ENV==="production"});r.json({ok:true});});
function refreshPing(s){if(pingJobs.has(s.id))return;const job=ping(s).catch(()=>null).finally(()=>pingJobs.delete(s.id));pingJobs.set(s.id,job);}
function publicServers(){const now=Date.now();return db.servers.map(s=>{const c=cache.get(s.id);if(!c||now-c.at>=60000)refreshPing(s);const status=c?.data||{online:false,onlinePlayers:0,maxPlayers:0,version:s.version||"در حال بررسی",motd:s.description,serverIcon:"",names:[],namesAvailable:false};return {...s,status};});}
app.get("/api/servers",(q,r)=>r.json({servers:publicServers()}));
app.post("/api/refresh",(q,r)=>{db.servers.forEach(s=>cache.delete(s.id));r.json({servers:publicServers()});});
app.post("/api/servers",auth,(q,r)=>{try{const s=normalize(q.body);db.servers.push(s);save();r.status(201).json({server:s});}catch(e){r.status(400).json({error:e.message});}});
app.put("/api/servers/:id",auth,(q,r)=>{const i=db.servers.findIndex(s=>s.id===q.params.id);if(i<0)return r.sendStatus(404);try{db.servers[i]=normalize(q.body,q.params.id);save();cache.delete(q.params.id);r.json({server:db.servers[i]});}catch(e){r.status(400).json({error:e.message});}});
app.delete("/api/servers/:id",auth,(q,r)=>{const n=db.servers.length;db.servers=db.servers.filter(s=>s.id!==q.params.id);if(n===db.servers.length)return r.sendStatus(404);save();cache.delete(q.params.id);r.json({ok:true});});
app.get("*",(q,r)=>r.sendFile(path.join(__dirname,"public","index.html")));
app.listen(PORT,()=>console.log("Dream City listening on "+PORT));