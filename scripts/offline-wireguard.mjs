import { generateKeyPairSync } from 'node:crypto'
import { mkdirSync, writeFileSync } from 'node:fs'
import { isIPv4 } from 'node:net'
import { homedir } from 'node:os'
import { join } from 'node:path'

const host = process.argv[2]
if (process.argv.length !== 3 || !isIPv4(host) ||
    !/^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(host) ||
    ['10.77.23.1', '10.77.23.2'].includes(host)) {
  console.error('Supply the computer’s private LAN IPv4 address, e.g. node scripts/offline-wireguard.mjs 192.168.1.20')
  process.exit(1)
}

function keys() {
  const { privateKey } = generateKeyPairSync('x25519')
  const { d, x } = privateKey.export({ format: 'jwk' })
  const encode = value => Buffer.from(value, 'base64url').toString('base64')
  return { secret: encode(d), public: encode(x) }
}

const computer = keys()
const phone = keys()
const dir = join(homedir(), 'PhoneKey-LAN')
try {
  mkdirSync(dir, { mode: 0o700 })
} catch (error) {
  if (error.code !== 'EEXIST') throw error
  console.error('Refusing to overwrite existing profiles in', dir)
  process.exit(1)
}
function save(name, config) {
  writeFileSync(join(dir, name), config, { flag: 'wx', mode: 0o600 })
}

save('computer.conf', `[Interface]
PrivateKey = ${computer.secret}
Address = 10.77.23.1/32
ListenPort = 51820

[Peer]
PublicKey = ${phone.public}
AllowedIPs = 10.77.23.2/32
`)
save('phone.conf', `[Interface]
PrivateKey = ${phone.secret}
Address = 10.77.23.2/32

[Peer]
PublicKey = ${computer.public}
Endpoint = ${host}:51820
AllowedIPs = 10.77.23.1/32
PersistentKeepalive = 25
`)
console.log('Private profiles saved in', dir)
console.log('Activate computer.conf in WireGuard, then import phone.conf in PhoneKey. Only traffic to 10.77.23.1 uses this tunnel.')
