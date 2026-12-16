// Synthetic DOM only. Execute the exact asset without loading any site.
const vm = require('node:vm')
const assert = require('node:assert/strict')
const asset = require('node:fs').readFileSync('androidApp/src/main/assets/hniu-grade-empty.js', 'utf8')
const term = '2026-2027-2'
const first = '2010-2011-1'
const origin = 'https://jw.hniu.cn'
function page(path) {
  const URL = origin + '/jsxsd/kscj/' + path
  return {URL, location: {href: URL, origin}, readyState: 'complete', visibilityState: 'visible'}
}
function fixture() {
  const document = page('cjcx_frm'), doc = page('cjcx_list')
  const style = {visibility: 'visible', display: 'block', opacity: '1'}
  const window = document.defaultView = {document, performance: {timeOrigin: 10}, getComputedStyle: () => style}
  window.top = window
  const child = doc.defaultView = {document: doc, parent: window, performance: {timeOrigin: 20}, getComputedStyle: () => style}
  const id = 'cjcx_list_frm'
  const frame = child.frameElement = {tagName:'IFRAME', id, name:id, ownerDocument:document, isConnected:true,
    hasAttribute:()=>false, contentWindow:child, contentDocument:doc, getClientRects:()=>[1]}
  function events(obj) {
    const listeners = new Map()
    obj.addEventListener = (name, fn) => listeners.set(name,fn)
    obj.removeEventListener = name => listeners.delete(name)
    obj.fire = (name, e={}) => listeners.get(name)?.({isTrusted:true,...e})
    return obj
  }
  events(document)
  events(frame)
  const formDoc = events({location:{origin},readyState:'complete'})
  const query = {tagName:'IFRAME', id:'cjcx_query_frm', contentDocument:formDoc,hasAttribute:()=>false}
  formDoc.defaultView = query.contentWindow = {parent:window,frameElement:query}
  const form = {method:'post',action:origin+'/jsxsd/kscj/cjcx_list',target:id}
  const button = {tagName:'INPUT',type:'submit',id:'btn_query',value:'查询',ownerDocument:formDoc,
    form,getClientRects:()=>[1],closest:()=>button,hasAttribute:()=>false}
  const submit = (trusted=true, cancelled=false) => {
    formDoc.fire('click',{target:button,isTrusted:trusted})
    formDoc.fire('submit',{target:form,submitter:button,defaultPrevented:cancelled})
  }
  const frames = [query,frame]
  const candidates = [frame]
  document.querySelectorAll = s => s === 'iframe,frame' ? frames : candidates
  const cells = []
  const headers = ['开课学期','课程名称','成绩'].map(label=>({tagName:'TH', childNodes:[1], firstChild:{nodeType:3,nodeValue:label},getClientRects:()=>[1]}))
  const table = {matches:s=>s==='table#dataList.layui-table', querySelectorAll:s=>s==='td'?cells:headers}
  const cell = {ownerDocument:doc, closest:()=>table, getAttribute:k=>k==='colspan'?'14':null, childElementCount:0,
    parentElement:{tagName:'TR',cells,ownerDocument:doc}, getClientRects:()=>[1], innerText:'未查询到数据'}
  cells.push(cell)
  const head = {cells:headers}
  table.tHead = {rows:[head]}
  table.tBodies = [{rows:[cell.parentElement]}]
  table.rows = [head,cell.parentElement]
  doc.querySelector = ()=>null
  doc.querySelectorAll = s => s==='[id="dataList"]'?[table]:[]
  const lines = ['查询条件：开课时间【'+term+'】']
  doc.createTreeWalker = () => { throw Error('whole document scan') }
  Object.defineProperty(doc,'body',{get(){throw Error('body access')}})
  const line = {matches:()=>true,childNodes:[1],getClientRects:()=>[1],
    get firstChild(){return {nodeType:3,nodeValue:lines[0]}}}
  table.previousElementSibling = line
  table.parentElement = {firstElementChild:line,lastElementChild:table,
    get children(){return [...lines,table]}}
  Object.defineProperty(frame, 'src', {get(){throw Error('stale src consulted')}})
  return {submit,button,form,formDoc,lines, headers, window, document, frame, frames, child, doc, table, cells, cell, candidates, style, query}
}
const run = (f, expected=term, key='hniu-test-round') => new vm.Script(asset.replace('ROUND_KEY',key).replace('EXPECTED_TERM',expected))
  .runInNewContext({window:f.window,document:f.document,WeakSet,setTimeout:()=>{},clearTimeout:()=>{}})
function replace(f) {
  const fresh = fixture()
  fresh.child.parent = f.window
  fresh.child.frameElement = f.frame
  f.frame.contentDocument = fresh.doc
  f.frame.contentWindow = fresh.child
  f.frame.fire("load")
  Object.assign(f, Object.fromEntries(['doc','child','cells','cell','lines','headers','table','style'].map(k=>[k,fresh[k]])))
}
const f = fixture()
assert.equal(run(f),null)
for (const selected of [term,first]) {
  assert.equal(run(f,''),'armed')
  assert.equal(run(f,selected),null)
  f.query.filter = selected
  assert.equal(run(f,selected),null)
  f.submit()
  replace(f)
  f.lines[0] = '查询条件：开课时间【'+selected+'】'
  assert.equal(run(f,selected),'10:20')
  assert.equal(run(f,selected===term?first:term),null)
}
const invalid = [
  f=>f.lines.pop(), f=>f.lines.push(f.lines[0]), f=>f.headers.pop(),
  f=>f.lines[0]='查询条件：开课时间【2010-2011-1】', f=>f.headers.push(f.headers[0]),
  f=>f.document.URL+='?x', f=>f.document.location.origin='http://jw.hniu.cn',
  f=>f.doc.URL=f.doc.location.href=origin+'/login', f=>f.doc.location.origin='https://other.invalid',
  f=>f.doc.location.href+='/', f=>f.doc.readyState='loading', f=>f.doc.visibilityState='hidden',
  f=>f.frame.contentDocument=null, f=>f.frame.name='other', f=>f.frame.id='other',
  f=>f.child.parent={}, f=>f.child.document={}, f=>f.candidates.push(f.frame),
  f=>f.frames.push({}), f=>f.doc.querySelector=()=>({}), f=>f.table.matches=()=>false,
  f=>f.cell.getAttribute=()=>'15', f=>f.cell.innerText='加载中', f=>f.cells.push({}),
  f=>f.table.tBodies[0].rows.push({}),
  f=>f.style.visibility='hidden', f=>f.window.top={}, f=>f.frame.isConnected=false,
  f=>Object.defineProperty(f.frame,'contentDocument',{get(){throw Error('unavailable')}})
]
for (const change of invalid) {
  const sample = fixture()
  assert.equal(run(sample,''),'armed')
  sample.submit()
  replace(sample)
  change(sample)
  assert.equal(run(sample),null,String(change))
}
console.log('HNIU synthetic DOM PASS (2 new documents and old-document rejection, '+invalid.length+' rejected)')

const denied = [
  x=>{}, // reload alone
  x=>{x.button.value='导出';x.submit()},
  x=>x.submit(false), x=>x.submit(true,true),
  x=>{x.form.target='other';x.submit()},
  x=>{x.form.action=origin+'/other';x.submit()},
  x=>{x.form.method='get';x.submit()},
  x=>{x.submit();x.submit()},
  x=>{x.submit();replace(x)},
  x=>{x.document.fire('visibilitychange');x.submit()},
  x=>x.formDoc.fire('click',{target:x.button}),
  x=>x.formDoc.fire('submit',{target:x.form,submitter:x.button}),
]
for (const change of denied) {
  const x=fixture()
  assert.equal(run(x,''),'armed')
  change(x)
  replace(x)
  assert.equal(run(x),null,String(change))
}
console.log('HNIU query association PASS ('+denied.length+' rejected)')

const cancelled = fixture()
assert.equal(run(cancelled,''), 'armed')
assert.equal(run(cancelled,'','new-key'), 'armed')
const cancelKey = Symbol.for('nexio.hniu.grade.cancel')
cancelled.document[cancelKey]('hniu-test-round')
cancelled.submit()
replace(cancelled)
assert.equal(run(cancelled,term,'new-key'), '10:20')
cancelled.document[cancelKey]('new-key')
assert.equal(run(cancelled,term,'new-key'),null)
assert.equal(cancelled.document[cancelKey],undefined)

const nonempty = fixture()
assert.equal(run(nonempty,''),'armed')
nonempty.submit()
replace(nonempty)
let reads = 0
Object.defineProperty(nonempty.headers[0],'firstChild',{get(){ reads++; return null }})
nonempty.cells.push({})
assert.equal(run(nonempty),null)
assert.equal(reads,0)
console.log('HNIU listener cleanup and empty-first read PASS')
