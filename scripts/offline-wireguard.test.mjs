import test from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdtempSync, readFileSync, statSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { createPrivateKey, createPublicKey } from 'node:crypto'

test('offline pair uses reciprocal keys and host routes', t => {
  const home = mkdtempSync(join(tmpdir(), 'phonekey-'))
  t.after(() => rmSync(home, { recursive: true }))
  const run = ip => spawnSync(process.execPath, ['scripts/offline-wireguard.mjs', ip],
    { env: { ...process.env, HOME: home, USERPROFILE: home } })
  for (const ip of ['8.8.8.8', '192.168.1.999', '10.77.23.1', '192.168.1.1\nDNS = x'])
    assert.equal(run(ip).status, 1)
  assert.equal(run('192.168.1.9').status, 0)
  assert.equal(run('192.168.1.8').status, 1)
  function load(name) {
    const path = join(home, 'PhoneKey-LAN', name + '.conf')
    if (process.platform !== 'win32') assert.equal(statSync(path).mode & 0o077, 0)
    return Object.fromEntries(readFileSync(path, 'utf8').split('\n')
      .filter(line => line.includes(' = ')).map(line => line.split(' = ')))
  }
  const phone = load('phone')
  const computer = load('computer')
  assert.equal(phone.Endpoint, '192.168.1.9:51820')
  assert.equal(computer.ListenPort, '51820')
  assert.ok(phone.PrivateKey !== computer.PrivateKey)
  for (const [local, peer] of [[phone, computer], [computer, phone]]) {
    assert.equal(local.AllowedIPs, peer.Address)
    const key = createPrivateKey({ format: 'der', type: 'pkcs8', key: Buffer.concat([
      Buffer.from('302e020100300506032b656e04220420', 'hex'),
      Buffer.from(local.PrivateKey, 'base64')
    ]) })
    const raw = createPublicKey(key).export({ format: 'der', type: 'spki' }).subarray(-32)
    assert.equal(raw.toString('base64'), peer.PublicKey)
  }
})
