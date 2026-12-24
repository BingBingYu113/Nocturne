const assert = require('node:assert/strict')
const catalog = require('../config/identityv-packages.json')

assert.equal(catalog.game, '第五人格')
assert.equal(catalog.packages.length, 8)

const source = require('node:fs').readFileSync(require.resolve('../android/src/GameChannel.java'), 'utf8')
const ids = new Set()
const packageNames = new Set()
for (const entry of catalog.packages) {
  assert.match(entry.id, /^[a-z][a-z0-9_]*$/)
  assert.ok(entry.label.length > 0)
  assert.match(entry.packageName, /^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/)
  assert.ok(!ids.has(entry.id), `duplicate id: ${entry.id}`)
  assert.ok(!packageNames.has(entry.packageName), `duplicate package: ${entry.packageName}`)
  assert.ok(source.includes(entry.id.toUpperCase() + '("' + entry.packageName + '","' + entry.label + '")'), entry.id)
  ids.add(entry.id)
  packageNames.add(entry.packageName)
}

const byPackageName = new Map(catalog.packages.map(entry => [entry.packageName, entry]))
assert.equal(byPackageName.get('com.netease.dwrg.vivo').label, 'vivo 渠道服')
assert.equal(byPackageName.get('com.tencent.tmgp.dwrg').label, '应用宝渠道服')
assert.equal(byPackageName.has('com.netease.dwrg.unknown'), false)

console.log(`PASS: ${catalog.packages.length} unique package mappings and exact-match lookup`)
