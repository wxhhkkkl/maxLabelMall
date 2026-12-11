import { formatDate, toMillis } from '@/utils/time'
import type { SoftwareVersion } from '@/api/software'
export interface DownloadSystem { platform: string; arch: string }
export function detectDownloadSystem(agent: string): DownloadSystem {
  const ua = agent.toLowerCase()
  if (/android|iphone|ipad|ipod/.test(ua)) return { platform: '', arch: '' }
  const platform = /windows/.test(ua) ? 'windows' : /macintosh|mac os/.test(ua) ? 'macos' : /linux/.test(ua) ? 'linux' : ''
  const arch = /aarch64|arm64/.test(ua) ? 'arm64' : /wow64|win64|x64|x86_64|amd64/.test(ua) ? 'x64' : /i[3-6]86|win32|x86/.test(ua) ? 'x86' : ''
  return { platform, arch }
}
export function packageKey(v: SoftwareVersion): string { return `${v.platform}/${v.arch}/${v.version}/${v.fileName}` }
const normalizePlatform = (v: string) => ({ win: 'windows', win32: 'windows', mac: 'macos', darwin: 'macos' }[v.toLowerCase()] || v.toLowerCase())
const normalizeArch = (v: string) => ({ amd64: 'x64', x86_64: 'x64', aarch64: 'arm64', ia32: 'x86', i386: 'x86' }[v.toLowerCase()] || v.toLowerCase())
export function matchSoftwarePackage(versions: SoftwareVersion[], system: DownloadSystem): SoftwareVersion | undefined {
  const candidates = versions.filter(v => normalizePlatform(v.platform) === normalizePlatform(system.platform))
  return candidates.find(v => system.arch && normalizeArch(v.arch) === system.arch)
    ?? candidates.find(v => /universal|all/i.test(v.arch))
    ?? (candidates.length === 1 && !system.arch ? candidates[0] : undefined)
}

/** 后端可返回毫秒时间戳或日期字符串。 */
export function formatSoftwareReleaseDate(value?: string | number): string {
  return toMillis(value) === undefined ? '' : formatDate(value)
}

export function maxLabelCompatibility(platform: string, arch: string): string {
  if (normalizePlatform(platform) !== 'windows') return ''
  return normalizeArch(arch) === 'x86' ? '适用于 Windows 7' : normalizeArch(arch) === 'x64' ? '适用于 Windows 10 及以上' : ''
}
