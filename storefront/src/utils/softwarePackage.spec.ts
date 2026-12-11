import { describe, expect, it } from 'vitest'
import { detectDownloadSystem, formatSoftwareReleaseDate, matchSoftwarePackage } from './softwarePackage'
const v = (platform: string, arch: string) => ({ platform, arch, version: '1', fileName: 'app', fileSize: 1 })
describe('安装包系统匹配', () => {
  it('识别 Windows x64、Linux ARM 和移动设备', () => {
    expect(detectDownloadSystem('Mozilla/5.0 (Windows NT 10.0; Win64; x64)')).toEqual({ platform: 'windows', arch: 'x64' })
    expect(detectDownloadSystem('Mozilla/5.0 (X11; Linux aarch64)')).toEqual({ platform: 'linux', arch: 'arm64' })
    expect(detectDownloadSystem('Mozilla/5.0 (Linux; Android 14; arm64)')).toEqual({ platform: '', arch: '' })
  })
  it('不把不匹配系统或架构的安装包当作自动推荐', () => {
    expect(matchSoftwarePackage([v('macos', 'arm64')], { platform: 'windows', arch: 'x64' })).toBeUndefined()
    expect(matchSoftwarePackage([v('windows', 'x86')], { platform: 'windows', arch: 'arm64' })).toBeUndefined()
    expect(matchSoftwarePackage([v('macos', 'x64'), v('macos', 'arm64')], { platform: 'macos', arch: '' })).toBeUndefined()
  })
  it('兼容平台架构别名和通用包', () => {
    expect(matchSoftwarePackage([v('darwin', 'universal')], { platform: 'macos', arch: 'arm64' })?.arch).toBe('universal')
    expect(matchSoftwarePackage([v('windows', 'amd64')], { platform: 'windows', arch: 'x64' })?.arch).toBe('amd64')
  })
})

it('发布日期兼容真实接口的数字时间戳与日期字符串', () => {
  expect(formatSoftwareReleaseDate(1796952397000)).toMatch(/^2026-12-1[01]$/)
  expect(formatSoftwareReleaseDate('2026-12-11 10:00:00')).toBe('2026-12-11')
  expect(formatSoftwareReleaseDate('invalid')).toBe('')
  expect(formatSoftwareReleaseDate()).toBe('')
})
