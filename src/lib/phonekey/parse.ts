export type Protocol = "WIREGUARD" | "XRAY" | "SSTP";

export interface VpnProfile {
  id: string;
  name: string;
  protocol: Protocol;
  rawConfig: string;
  endpoint: string | null;
  address: string | null;
  createdAt: number;
  updatedAt: number;
}

export interface WireGuardFields {
  privateKey: string;
  address: string;
  dns: string;
  mtu: string;
  listenPort: string;
  publicKey: string;
  presharedKey: string;
  endpoint: string;
  allowedIps: string;
  keepalive: string;
}

export const EMPTY_FIELDS: WireGuardFields = {
  privateKey: "",
  address: "",
  dns: "",
  mtu: "",
  listenPort: "",
  publicKey: "",
  presharedKey: "",
  endpoint: "",
  allowedIps: "0.0.0.0/0, ::/0",
  keepalive: "25",
};

export const MAX_BYTES = 1_000_000;
const MIN_MTU = 576;
const MAX_MTU = 65535;

function ipv4(value: string): boolean {
  const parts = value.split(".");
  return parts.length === 4 && parts.every(part => /^(?:0|[1-9][0-9]{0,2})$/.test(part) && Number(part) <= 255);
}

// Literal-only validation, without hostname resolution.
function ipv6(value: string): boolean {
  if (!value.includes(":") || value.includes("%")) return false;
  let text = value;
  if (text.includes(".")) {
    const last = text.lastIndexOf(":");
    if (!ipv4(text.slice(last + 1))) return false;
    text = text.slice(0, last) + ":0:0";
  }
  const sides = text.split("::");
  if (sides.length > 2) return false;
  const groups = sides.flatMap(part => part === "" ? [] : part.split(":"));
  if (!groups.every(part => /^[0-9a-fA-F]{1,4}$/.test(part))) return false;
  return sides.length === 2 ? groups.length < 8 : groups.length === 8;
}
function ip(value: string): boolean { return ipv4(value) || ipv6(value); }
function unsigned(value: string, min: number, max: number): boolean {
  return /^[0-9]+$/.test(value) && Number.isSafeInteger(Number(value)) && Number(value) >= min && Number(value) <= max;
}
function cidr(value: string): boolean {
  const parts = value.split("/");
  if (parts.length !== 2) return false;
  const max = ipv4(parts[0]) ? 32 : ipv6(parts[0]) ? 128 : -1;
  return max !== -1 && unsigned(parts[1], 0, max);
}
function validList(values: string[], valid: (value: string) => boolean): boolean {
  return values.length > 0 && values.every(value => value.split(",").every(item => valid(item.trim())));
}
function values(section: Section, key: string): string[] {
  return section.entries.filter(([name]) => name.toLowerCase() === key.toLowerCase()).map(([, value]) => value);
}

export const EXAMPLE_WIREGUARD = `[Interface]
# Example only. 203.0.113.1 is documentation space, not a PhoneKey server.
PrivateKey = yAnz5TF+lXXJte14tji3zlMNq+hd2rYUIgJBgB3fBmk=
Address = 10.0.0.2/32
DNS = 1.1.1.1

[Peer]
PublicKey = HIgo9xNzJMWLKASShiTqIybxZ0U3wGLiUeJ1PKf8ykw=
AllowedIPs = 0.0.0.0/0, ::/0
Endpoint = 203.0.113.1:51820
PersistentKeepalive = 25
`;

const QUICK_DIRECTIVES = ["PreUp", "PostUp", "PreDown", "PostDown", "Table", "SaveConfig"];
export function stripQuickDirectives(text: string): { text: string; removed: string[] } {
  const removed = new Set<string>();
  const lines = text.split(/\r?\n/).filter(line => {
    const active = line.split("#", 1)[0].trim();
    const key = active.split("=", 1)[0].trim();
    const directive = QUICK_DIRECTIVES.find(name => name.toLowerCase() === key.toLowerCase());
    if (active.includes("=") && directive) {
      removed.add(directive);
      return false;
    }
    return true;
  });
  return { text: lines.join("\n"), removed: [...removed] };
}
export function quickDirectiveNotice(removed: string[]): string {
  return removed.length ? ` Removed unsupported wg-quick options: ${removed.join(", ")}. They are not stored or executed.` : "";
}

const PROTOCOL_LABEL: Record<Protocol, string> = {
  WIREGUARD: "WireGuard",
  XRAY: "Xray",
  SSTP: "SSTP",
};

export function isDocumentationEndpoint(endpoint: string | null | undefined): boolean {
  if (!endpoint?.trim()) return false;
  let host = endpoint.trim();
  if (host.startsWith("[")) {
    const end = host.indexOf("]");
    host = end > 1 ? host.slice(1, end) : host;
  } else {
    const colon = host.lastIndexOf(":");
    if (colon > 0) host = host.slice(0, colon);
  }
  host = host.toLowerCase().replace(/\.$/, "");
  if (
    host === "example" ||
    host.endsWith(".example") ||
    host.endsWith(".invalid") ||
    host.endsWith(".test") ||
    host === "example.com" ||
    host.endsWith(".example.com") ||
    host === "example.net" ||
    host.endsWith(".example.net") ||
    host === "example.org" ||
    host.endsWith(".example.org")
  ) {
    return true;
  }
  if (/^2001:0?db8(?::|$)/.test(host)) return true;
  const parts = host.split(".");
  if (parts.length !== 4 || parts.some((part) => !/^\d+$/.test(part) || Number(part) > 255)) return false;
  const [a, b, c] = parts.map(Number);
  return (a === 192 && b === 0 && c === 2) || (a === 198 && b === 51 && c === 100) || (a === 203 && b === 0 && c === 113);
}

const DOCS_ENDPOINT =
  "This endpoint is a documentation address, not a server. PhoneKey will not save or connect it. Use your own WireGuard endpoint.";
const NOT_IMPLEMENTED = "Xray and SSTP are not implemented. Only a WireGuard profile can be saved.";

export function protocolLabel(protocol: Protocol): string {
  return PROTOCOL_LABEL[protocol];
}

export function implemented(protocol: Protocol): boolean {
  return protocol === "WIREGUARD";
}

export function isPlausibleKey(value: string): boolean {
  const trimmed = value.trim();
  if (trimmed.length < 42 || trimmed.length > 44) return false;
  try {
    const binary = atob(trimmed);
    return binary.length === 32;
  } catch {
    return false;
  }
}

export function generateWireGuard(name: string, fields: WireGuardFields): VpnProfile {
  const privateKey = fields.privateKey.trim();
  const address = fields.address.trim();
  const publicKey = fields.publicKey.trim();
  const allowed = fields.allowedIps.trim();
  const endpoint = fields.endpoint.trim();
  if (!name.trim()) throw new Error("Name the profile.");
  if (!isPlausibleKey(privateKey)) throw new Error("Private key must be a 32-byte WireGuard key.");
  if (!address) throw new Error("Address is required, for example 10.0.0.2/32.");
  if (!isPlausibleKey(publicKey)) throw new Error("Peer public key must be a 32-byte WireGuard key.");
  if (!allowed) throw new Error("Allowed IPs are required.");
  if (endpoint && !endpointLooksValid(endpoint)) throw new Error("Endpoint should look like host:51820.");
  if (endpoint && isDocumentationEndpoint(endpoint)) throw new Error(DOCS_ENDPOINT);
  if (fields.presharedKey.trim() && !isPlausibleKey(fields.presharedKey)) {
    throw new Error("Preshared key must be a 32-byte key, or left empty.");
  }
  const lines = ["[Interface]", `PrivateKey = ${privateKey}`, `Address = ${address}`];
  if (fields.dns.trim()) lines.push(`DNS = ${fields.dns.trim()}`);
  if (fields.mtu.trim()) lines.push(`MTU = ${fields.mtu.trim()}`);
  if (fields.listenPort.trim()) lines.push(`ListenPort = ${fields.listenPort.trim()}`);
  lines.push("", "[Peer]", `PublicKey = ${publicKey}`);
  if (fields.presharedKey.trim()) lines.push(`PresharedKey = ${fields.presharedKey.trim()}`);
  lines.push(`AllowedIPs = ${allowed}`);
  if (endpoint) lines.push(`Endpoint = ${endpoint}`);
  if (fields.keepalive.trim()) lines.push(`PersistentKeepalive = ${fields.keepalive.trim()}`);
  return importConfig(lines.join("\n"), name.trim());
}

export function importConfig(text: string, suggestedName?: string | null): VpnProfile {
  const raw = text.trim().replace(/^\uFEFF/, "");
  if (!raw) throw new Error("That file was empty.");
  if (new TextEncoder().encode(raw).length > MAX_BYTES) throw new Error("Config is larger than 1 MB.");
  if (raw.startsWith("{")) {
    throw new Error(NOT_IMPLEMENTED);
  }
  if (/\[Interface\]/i.test(raw)) return importWireGuard(stripQuickDirectives(raw).text, suggestedName);
  if (isSstp(raw)) throw new Error(NOT_IMPLEMENTED);
  throw new Error("Unrecognized config. Paste a WireGuard .conf.");
}

function importWireGuard(raw: string, suggestedName?: string | null): VpnProfile {
  const sections = parseSections(raw);
  const interfaces = sections.filter((section) => section.name.toLowerCase() === "interface");
  const peers = sections.filter((section) => section.name.toLowerCase() === "peer");
  if (interfaces.length !== 1) throw new Error("WireGuard config requires exactly one [Interface].");
  const iface = interfaces[0];
  if (peers.length === 0) throw new Error("WireGuard config is missing [Peer].");
  const privateKey = iface.value("PrivateKey") ?? "";
  const address = values(iface, "Address").join(", ");
  if (["PrivateKey", "MTU", "ListenPort"].some((key) => hasRepeated(iface, key))) throw new Error("Interface contains a repeated singleton setting.");
  if (!isPlausibleKey(privateKey)) throw new Error("Interface private key is missing or not a WireGuard key.");
  if (!validList(values(iface, "Address"), cidr)) throw new Error("Address must contain IPv4 or IPv6 CIDR literals.");
  if (values(iface, "DNS").length && !validList(values(iface, "DNS"), ip)) throw new Error("DNS must contain IPv4 or IPv6 address literals.");
  const mtu = iface.value("MTU");
  if (mtu !== null && !unsigned(mtu, MIN_MTU, MAX_MTU)) throw new Error(`MTU must be an integer from ${MIN_MTU} to ${MAX_MTU}.`);
  const listenPort = iface.value("ListenPort");
  if (listenPort !== null && !unsigned(listenPort, 0, 65535)) throw new Error("ListenPort must be an integer from 0 to 65535.");
  for (const peer of peers) {
    if (["PublicKey", "PresharedKey", "Endpoint", "PersistentKeepalive"].some((key) => hasRepeated(peer, key))) throw new Error("Peer contains a repeated singleton setting.");
    const publicKey = peer.value("PublicKey") ?? "";
    if (!isPlausibleKey(publicKey)) throw new Error("Peer public key is missing or not a WireGuard key.");
    if (!validList(values(peer, "AllowedIPs"), cidr)) throw new Error("AllowedIPs must contain IPv4 or IPv6 CIDR literals.");
    const endpoint = peer.value("Endpoint");
    if (endpoint && !endpointLooksValid(endpoint)) throw new Error("Endpoint should look like host:51820 or [IPv6]:51820.");
    if (endpoint && isDocumentationEndpoint(endpoint)) throw new Error(DOCS_ENDPOINT);
    const preshared = peer.value("PresharedKey");
    if (preshared && !isPlausibleKey(preshared)) throw new Error("Peer preshared key is not a WireGuard key.");
    const keepalive = peer.value("PersistentKeepalive");
    if (keepalive && keepalive.toLowerCase() !== "off" &&
        (!/^\d+$/.test(keepalive) || Number(keepalive) > 65535)) {
      throw new Error("PersistentKeepalive must be between 0 and 65535 seconds.");
    }
  }
  const endpoint = peers.map((peer) => peer.value("Endpoint")).find((value) => value) ?? null;
  const host = endpoint?.slice(0, endpoint.lastIndexOf(":")).replace(/^\[|\]$/g, "").trim();
  const name = cleanName(suggestedName) ?? (host || "WireGuard");
  return makeProfile({
    name,
    protocol: "WIREGUARD",
    rawConfig: `${raw.trim()}\n`,
    endpoint,
    address,
  });
}

function isSstp(raw: string): boolean {
  const lower = raw.toLowerCase();
  return lower.includes("sstp://") || lower.includes("<sstp") || lower.includes("protocol = sstp") || lower.includes("protocol=sstp");
}

function endpointLooksValid(endpoint: string): boolean {
  const match = /^(?:\[([^\]\s]+)\]|([^:\s/]+)):(\d+)$/.exec(endpoint);
  if (!match) return false;
  const port = Number(match[3]);
  return Number.isInteger(port) && port >= 1 && port <= 65535;
}

function cleanName(value?: string | null): string | null {
  const trimmed = value?.trim();
  return trimmed ? trimmed : null;
}

export function peerPublicKey(configText: string): string | null {
  const peer = parseSections(configText).find((section) => section.name.toLowerCase() === "peer");
  const key = peer?.value("PublicKey")?.trim();
  return key ? key : null;
}

export interface BundleImportReport {
  profiles: VpnProfile[];
  imported: number;
  skipped: number;
  failed: number;
  removedDirectives: string[];
}

/** Compare the complete normalized config, not a shared provider server key. */
export function configIdentity(configText: string): string {
  return parseSections(stripQuickDirectives(configText).text).map((section) =>
    `[${section.name.toLowerCase()}]\n` + section.entries.map(([key, value]) => `${key.toLowerCase()}=${value.trim()}`).join("\n"),
  ).join("\n");
}

export function importProfileBundle(text: string, existingConfigs: Iterable<string>): BundleImportReport {
  if (new TextEncoder().encode(text).length > MAX_BYTES) {
    throw new Error("Config is larger than 1 MB.");
  }
  let root: { phonekey?: unknown; profiles?: unknown };
  try {
    root = JSON.parse(text) as { phonekey?: unknown; profiles?: unknown };
  } catch {
    throw new Error("That file is not a PhoneKey profile export.");
  }
  if (!root || root.phonekey !== 1 || !Array.isArray(root.profiles)) {
    throw new Error("That file is not a PhoneKey profile export.");
  }
  const seen = new Set(
    [...existingConfigs].map(configIdentity).filter((key) => key.length > 0),
  );
  const profiles: VpnProfile[] = [];
  const removed = new Set<string>();
  let skipped = 0;
  let failed = 0;
  for (const item of root.profiles) {
    if (!item || typeof item !== "object") {
      failed += 1;
      continue;
    }
    const record = item as { rawConfig?: unknown; name?: unknown };
    if (typeof record.rawConfig !== "string" || !record.rawConfig.trim()) {
      failed += 1;
      continue;
    }
    const suggested = typeof record.name === "string" ? record.name : null;
    try {
      const profile = importConfig(record.rawConfig, suggested);
      const key = configIdentity(profile.rawConfig);
      if (seen.has(key)) {
        skipped += 1;
        continue;
      }
      seen.add(key);
      stripQuickDirectives(record.rawConfig).removed.forEach(name => removed.add(name));
      profiles.push(profile);
    } catch {
      failed += 1;
    }
  }
  if (profiles.length === 0 && skipped === 0) {
    throw new Error("Nothing in that file could be imported.");
  }
  return { profiles, imported: profiles.length, skipped, failed, removedDirectives: [...removed] };
}

function makeProfile(input: Omit<VpnProfile, "id" | "createdAt" | "updatedAt">): VpnProfile {
  const now = Date.now();
  return { ...input, id: crypto.randomUUID(), createdAt: now, updatedAt: now };
}

interface Section {
  name: string;
  entries: Array<[string, string]>;
  value(key: string): string | null;
}

function hasRepeated(section: Section, key: string): boolean {
  return section.entries.filter(([name]) => name.toLowerCase() === key.toLowerCase()).length > 1;
}

function parseSections(text: string): Section[] {
  const sections: Section[] = [];
  let currentName: string | null = null;
  let entries: Array<[string, string]> = [];
  const flush = () => {
    if (!currentName) return;
    const saved = entries;
    sections.push({
      name: currentName,
      entries: saved,
      value(key: string) {
        return saved.find(([entry]) => entry.toLowerCase() === key.toLowerCase())?.[1] ?? null;
      },
    });
    entries = [];
  };
  for (const line of text.split(/\r?\n/)) {
    const trimmed = line.split("#", 1)[0].trim();
    if (!trimmed || trimmed.startsWith("#") || trimmed.startsWith(";")) continue;
    if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
      flush();
      currentName = trimmed.slice(1, -1).trim();
      continue;
    }
    const eq = trimmed.indexOf("=");
    if (eq <= 0 || !currentName) continue;
    entries.push([trimmed.slice(0, eq).trim(), trimmed.slice(eq + 1).trim()]);
  }
  flush();
  return sections;
}

export function formatBytes(value: number): string {
  const units = ["B", "KB", "MB", "GB"];
  let amount = Math.max(0, value);
  let index = 0;
  while (amount >= 1024 && index < units.length - 1) {
    amount /= 1024;
    index += 1;
  }
  if (index === 0) return `${Math.round(amount)} ${units[index]}`;
  return `${amount.toFixed(1)} ${units[index]}`;
}

export function formatRate(bps: number): string {
  const value = Math.max(0, bps);
  if (value < 1024) return `${value.toFixed(0)} B/s`;
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB/s`;
  return `${(value / (1024 * 1024)).toFixed(1)} MB/s`;
}

export function formatDuration(sinceEpochMs: number | null, now: number): string {
  if (sinceEpochMs == null) return "00:00";
  const seconds = Math.max(0, Math.floor((now - sinceEpochMs) / 1000));
  const h = Math.floor(seconds / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = seconds % 60;
  const pad = (n: number) => String(n).padStart(2, "0");
  return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${pad(m)}:${pad(s)}`;
}
