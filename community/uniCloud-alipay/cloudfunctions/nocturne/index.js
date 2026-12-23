'use strict'
const crypto=require('crypto')
const digest=b=>crypto.createHash('sha256').update(b).digest('hex')
function fail(code,message){throw Object.assign(new Error(message),{publicCode:code})}
function field(v,max){
 if(typeof v!=='string'||!v.trim()||v.length>max||/[\x00-\x1F<>]/.test(v))fail(400,'字段无效')
 return v.trim()
}
// Limit submissions to the format produced by the built-in converter.
function checkMidi(text){
 if(typeof text!=='string'||text.length>174764)fail(413,'曲谱上限 128 KiB')
 const b=Buffer.from(text,'base64')
 const invalid=()=>fail(400,'仅支持夜奏转谱导出的 36 键 MIDI')
 if(b.toString('base64')!==text||b.length<44||b.length>131072||b.subarray(0,18).toString('hex')!=='4d546864000000060000000101e04d54726b'||b.readUInt32BE(18)!==b.length-22||b.subarray(22,32).toString('hex')!=='00ff510307a12000c000'||b.subarray(-4).toString('hex')!=='00ff2f00')invalid()
 let i=32,t=0,notes=0; const active=new Map()
 while(i<b.length-4){
  let d=0,n=0,c
  do{if(++n>4||i>=b.length-4)invalid();c=b[i++];d=128*d+(c&127)}while(c&128)
  t+=d
  const op=b[i++],key=b[i++],v=b[i++]
  if(i>b.length-4||key<48||key>83||v>127||t>1153000)invalid()
  if(op===144&&v>0){active.set(key,(active.get(key)||0)+1);notes++}
  else if(op===128&&v===0&&active.get(key)>0)active.set(key,active.get(key)-1)
  else invalid()
 }
 if(!notes||!t||[...active.values()].some(Boolean))invalid()
 return {id:digest(b),notes,seconds:Math.ceil(t/960)}
}
async function route(body,db){
 const col=db.collection('nocturne_scores')
 if(body.action==='submit'){
  if(body.publishNow!==true)fail(400,'请更新夜奏琴谱后勾选公开分享')
  if(body.share!==true||body.rights!==true)fail(400,'需主动分享并确认授权')
  const title=field(body.title,60),artist=field(body.artist,60),style=field(body.style,12)
  if(!['主旋律','抒情','和弦'].includes(style))fail(400,'模式无效')
  const {id,notes,seconds}=checkMidi(body.midi)
  const existing=(await col.where({_id:id}).field({_id:true,status:true}).limit(1).get()).data[0]
  if(existing){
   if(existing.status==='approved')return {id,status:'approved',duplicate:true}
   fail(409,'这份曲谱已被隐藏或属于旧版未公开记录')
  }
  await col.add({_id:id,title,artist,style,notes,seconds,midi:body.midi,status:'approved',rights:true,created:Date.now()})
  return {id,status:'approved'}
 }
 if(body.action==='search'){
  const q=body.q===''?'':field(body.q,40).replace(/[.*+?^$\x7b\x7d()|[\]\\]/g,'\\$&')
  const re=new RegExp(q,'i')
  let terms=q?[{title:re},{artist:re}]:[{}]
  const cursor=body.cursor
  if(cursor!=null){
   if(!Number.isSafeInteger(cursor.created)||cursor.created<0||typeof cursor.id!=='string'||!/^[a-f0-9]{64}$/.test(cursor.id))fail(400,'分页参数无效')
   terms=terms.flatMap(term=>[
    {...term,created:db.command.lt(cursor.created)},
    {...term,created:cursor.created,_id:db.command.lt(cursor.id)}
   ])
  }
  const filters=terms.map(term=>({...term,status:'approved'}))
  const result=await col.where(filters.length===1?filters[0]:db.command.or(filters))
   .orderBy('created','desc').orderBy('_id','desc')
   .field({_id:true,title:true,artist:true,style:true,notes:true,seconds:true,created:true}).limit(21).get()
  const items=result.data.slice(0,20),last=items[items.length-1]
  return {items,next:result.data.length>20?{created:last.created,id:last._id}:null}
 }
 if(body.action==='get'||body.action==='report'){
  const id=field(body.id,64);if(!/^[a-f0-9]{64}$/.test(id))fail(400,'编号无效')
  const row=(await col.where({_id:id,status:'approved'}).limit(1).get()).data[0]
  if(!row)fail(404,'曲谱不可用')
  if(body.action==='report'){await col.doc(id).update({reported:true});return {reported:true}}
  return {id,midi:row.midi}
 }
 fail(400,'未知操作')
}
exports.main=async(event)=>{
 const reply=(statusCode,data)=>({mpserverlessComposedResponse:true,statusCode,headers:{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store'},body:JSON.stringify(data)})
 try{
  if(event.httpMethod!=='POST')fail(405,'仅支持 POST')
  if(typeof event.body!=='string'||event.body.length>250000)fail(400,'请求体无效')
  let b
  try{b=JSON.parse(event.isBase64Encoded===true?Buffer.from(event.body,'base64').toString('utf8'):event.body)}catch{fail(400,'JSON 无效')}
  if(!b||typeof b!=='object')fail(400,'请求无效')
  return reply(200,await route(b,uniCloud.database()))
 }catch(e){return reply(e.publicCode||500,{error:e.publicCode?e.message:'服务器暂不可用'})}
}
