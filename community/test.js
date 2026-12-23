const assert=require('node:assert/strict'),fs=require('node:fs')
const fn=require('./uniCloud-alipay/cloudfunctions/nocturne/index.js')
const rows=[]
function query(filter){
 return {filter,fields:null,limit(n){this.n=n;return this},orderBy(k,d){assert.equal(d,'desc');(this.keys??=[]).push(k);return this},field(f){this.fields=f;return this},async get(){return {data:rows.filter(r=>filter.some(e=>Object.entries(e).every(([k,v])=>v instanceof RegExp?v.test(r[k]):v instanceof Function?v(r[k]):v===r[k]))).sort((a,b)=>(this.keys||[]).reduce((c,k)=>c||(a[k]>b[k]?-1:a[k]<b[k]?1:0),0)).slice(0,this.n).map(r=>this.fields?Object.fromEntries(Object.keys(this.fields).map(k=>[k,r[k]])):r)}}}
}
const col={where:f=>query(Array.isArray(f)?f:[f]),add:async r=>rows.push(r),doc:id=>({update:async v=>Object.assign(rows.find(r=>r._id===id),v)})}
global.uniCloud={database:()=>({collection:()=>col,command:{or:a=>a,lt:x=>v=>v<x}})}
async function call(b,status=200){const r=await fn.main({httpMethod:'POST',body:JSON.stringify(b)});assert.equal(r.statusCode,status,r.body);return JSON.parse(r.body)}
async function test(){
 const post={action:'submit',title:'和弦练习',artist:'本地测试',style:'抒情',midi:fs.readFileSync('test.mid').toString('base64'),share:true,rights:true,publishNow:true}
 await call({...post,publishNow:undefined},400);await call({...post,share:false},400);await call({...post,rights:false},400);await call({...post,midi:'abcd'},400)
 const {id,status}=await call(post);assert.equal(status,'approved');assert((await call(post)).duplicate);assert.equal(rows.length,1)
 const search={action:'search',q:'和弦'},get={action:'get',id}
 let items=(await call(search)).items
 assert.equal(items.length,1);assert(!items[0].midi);assert.equal((await call({...search,q:'.*'})).items.length,0)
 assert.equal((await call(get)).midi,post.midi)
 await call({action:'report',id});assert(rows[0].reported)
 for(const state of ['pending','hidden']){rows[0].status=state;await call(get,404);await call(post,409);assert.equal((await call(search)).items.length,0)}
 assert.deepEqual((await call({action:'search',q:''})).items,[])
 for(let i=0;i<55;i++)rows.push({_id:i.toString(16).padStart(64,'0'),created:Math.floor(i/3),status:i===27?'pending':'approved',title:'曲谱'+i,artist:i%2?'甲':'乙',midi:'private'})
 for(const q of ['','甲','曲谱']){
  let cursor,ids=[]
  do{
   const r=await call({action:'search',q,cursor})
   assert(r.items.length<=20);assert(r.items.every(x=>!x.midi))
   ids.push(...r.items.map(x=>parseInt(x._id,16)));cursor=r.next
   if(ids.length===20)rows.push({_id:'f'.repeat(64),created:999,status:'approved',title:'新',artist:'新'})
   assert(ids.length<=55)
  }while(cursor)
  assert.deepEqual(ids,Array.from({length:55},(_,i)=>54-i).filter(i=>i!==27&&(q!=='甲'||i%2)))
  rows.length=56
 }
 await call({action:'search',q:'',cursor:{created:'bad'}},400)
 console.log('PASS: cursor pages, descending time, tied timestamps, concurrent insert')
 console.log('PASS: direct opt-in, validation, legacy isolation, duplicate, search, download, report and removal')
}
test().catch(e=>{console.error(e);process.exitCode=1})


