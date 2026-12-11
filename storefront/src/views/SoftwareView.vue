<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { listAllSoftware, type SoftwareDetail, type SoftwareVersion } from '@/api/software'
import SoftwareDownload from '@/components/SoftwareDownload.vue'
import { useUserStore } from '@/store/user'
import MembershipPlans from '@/components/software/MembershipPlans.vue'
import { detectDownloadSystem, formatSoftwareReleaseDate, maxLabelCompatibility, matchSoftwarePackage, packageKey, type DownloadSystem } from '@/utils/softwarePackage'
import CoatingLabel from '@/components/software/CoatingLabel.vue'
import SoftwarePreview from '@/components/software/SoftwarePreview.vue'
import { coatingExamples, softwareApplications, softwareExperiences } from '@/data/softwareIntroduction'

const user = useUserStore()
const software = ref<SoftwareDetail | null>(null)
const loading = ref(true)
const downloadError = ref(false)
const versions = computed(() => software.value?.versions ?? [])
const system = ref<DownloadSystem>({ platform: '', arch: '' })
const manualPackage = ref('')
const pendingDownload = ref('')
const packageMenuOpen = ref(false)
const recommendedPackage = computed(() => matchSoftwarePackage(versions.value, system.value))
const selectedPackage = computed(() => manualPackage.value ? versions.value.find(v => packageKey(v) === manualPackage.value) : recommendedPackage.value)
function choosePackage(version: SoftwareVersion) {
  manualPackage.value = packageKey(version)
  packageMenuOpen.value = false
}
function rememberDownload(version: SoftwareVersion) { pendingDownload.value = packageKey(version) }
async function detectSystem() {
  system.value = detectDownloadSystem(navigator.userAgent)
  const agent = navigator as Navigator & { userAgentData?: { getHighEntropyValues: (hints: string[]) => Promise<{ architecture?: string; bitness?: string; platform?: string }> } }
  try {
    const hints = await agent.userAgentData?.getHighEntropyValues(['architecture', 'bitness', 'platform'])
    if (hints && system.value.platform) {
      if (hints.architecture === 'arm') system.value.arch = 'arm64'
      else if (hints.architecture === 'x86' && hints.bitness) system.value.arch = hints.bitness === '64' ? 'x64' : 'x86'
    }
  } catch { /* 不支持客户端提示时使用已识别的系统信息。 */ }
}
const platformLabel = (value: string) => ({ windows: 'Windows', macos: 'macOS', linux: 'Linux' }[value.toLowerCase()] || value)
const formatSize = (size: number) => size ? `${(size / 1024 / 1024).toFixed(1)} MB` : ''
async function loadDownloads() {
  loading.value = true
  downloadError.value = false
  try {
    const items = await listAllSoftware()
    software.value = items?.find(item => item.type === 1 && /maxlabel/i.test(item.title)) ?? null
    if (user.isLogin && pendingDownload.value) {
      const requested = versions.value.find(v => packageKey(v) === pendingDownload.value)
      pendingDownload.value = ''
      if (requested?.downloadUrl) window.location.assign(requested.downloadUrl)
    }
  } catch { downloadError.value = true }
  finally { loading.value = false }
}
onMounted(() => { void detectSystem(); void loadDownloads() })
watch(() => user.isLogin, () => { software.value = null; void loadDownloads() })
const featureProduct = { name: '水性工业涂料', color: 'RAL7035', batch: 'TL-001', swatch: '#B4C0D8' }
</script>

<template>
  <div class="software-page">
    <section
      class="software-hero"
      aria-labelledby="software-title"
    >
      <div class="software-container launch-hero-layout">
        <div class="launch-hero-copy">
          <span class="launch-status"><i /> MaxLabel 现已上线</span>
          <p class="software-eyebrow">标签设计 · 数据绑定 · 打印输出</p>
          <h1 id="software-title">把每一个想法，<span>变成一张好标签。</span></h1>
          <p class="hero-description">从直观排版到数据绑定，将文字、条码与图片组合成清晰的标签。设计好，预览后，再打印。</p>
          <div class="launch-actions">
            <div class="launch-direct-download">
              <SoftwareDownload v-if="selectedPackage" class="software-download-button launch-primary-download" :href="selectedPackage.downloadUrl" :label="`下载 ${platformLabel(selectedPackage.platform)} ${selectedPackage.arch}`" :login-label="`下载 ${platformLabel(selectedPackage.platform)} ${selectedPackage.arch}`" @login-requested="rememberDownload(selectedPackage)" />
              <button v-else class="software-download-button launch-primary-download" type="button" :disabled="loading || !versions.length" @click="packageMenuOpen = !packageMenuOpen">{{ loading ? '加载安装包…' : versions.length ? '选择安装包' : '暂无可用安装包' }} <span aria-hidden="true">↓</span></button>
              <div v-if="versions.length" class="launch-package-picker" @keydown.esc="packageMenuOpen = false">
                <button type="button" class="launch-package-toggle" :aria-expanded="packageMenuOpen" aria-controls="launch-package-options" @click="packageMenuOpen = !packageMenuOpen">其他安装包 <span aria-hidden="true">⌄</span></button>
                <div v-if="packageMenuOpen" id="launch-package-options" class="launch-package-options">
                  <button v-for="version in versions" :key="packageKey(version)" type="button" :aria-pressed="selectedPackage && packageKey(selectedPackage) === packageKey(version)" @click="choosePackage(version)"><b>{{ platformLabel(version.platform) }} · {{ version.arch }}</b><span v-if="maxLabelCompatibility(version.platform, version.arch)" class="launch-compatibility">{{ maxLabelCompatibility(version.platform, version.arch) }}</span><span>{{ version.version }}<template v-if="version.fileSize"> · {{ formatSize(version.fileSize) }}</template></span></button>
                </div>
              </div>
            </div><a class="launch-secondary launch-plan-link" href="#software-plans">查看套餐与功能对比 →</a></div>
          <p class="launch-availability"><template v-if="selectedPackage">{{ manualPackage ? '已选择' : '已匹配当前系统' }}：{{ platformLabel(selectedPackage.platform) }} {{ selectedPackage.arch }} · 版本 {{ selectedPackage.version }}<br><strong v-if="maxLabelCompatibility(selectedPackage.platform, selectedPackage.arch)" class="launch-compatibility">{{ maxLabelCompatibility(selectedPackage.platform, selectedPackage.arch) }}<br></strong></template><template v-else-if="!loading && versions.length">未找到可自动匹配的安装包，请选择适用的系统与架构。<br></template>注册 / 登录后即可下载软件，可选购专业版套餐</p>
        </div>
        <div class="launch-hero-media"><div class="launch-window-bar"><span /><span /><span /><b>MaxLabel · 标签工作台</b></div><SoftwarePreview class="hero-preview" /><div class="launch-preview-caption"><span>从空白画布，到标签成品</span><small>软件界面与标签内容示意</small></div></div>
      </div>
    </section>
    <div class="software-container software-content">
      <section
        class="software-intro"
        aria-labelledby="intro-title"
      >
        <h2 id="intro-title">
          简单，从第一张标签开始
        </h2>
        <p class="section-description">
          少一些繁琐，多一些直观。
        </p>
        <div class="experience-list">
          <div
            v-for="item in softwareExperiences"
            :key="item.title"
            class="experience-item"
          >
            <div class="experience-icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true"
              ><path :d="item.path" /></svg>
            </div>
            <div><h3>{{ item.title }}</h3><p>{{ item.description }}</p></div>
          </div>
        </div>
      </section>
      <section
        class="design-experience"
        aria-labelledby="design-title"
      >
        <div class="experience-media">
          <SoftwarePreview class="experience-editor" />
          <img
            class="experience-photo"
            src="/assets/software/paint.webp"
            alt="涂料生产企业的白色产品桶与蓝色桶盖"
            width="1448"
            height="1086"
            loading="lazy"
          >
          <CoatingLabel
            class="feature-label"
            :product="featureProduct"
            detailed
          />
          <span class="development-badge">标签应用示意</span>
        </div>
        <div class="design-copy">
          <p class="feature-eyebrow">
            设计体验
          </p>
          <h2 id="design-title">
            把想法，放到标签上
          </h2>
          <p class="section-description">
            在画布上组织文字、条码与图形，调整尺寸与位置，让每一项信息各就其位。
          </p>
          <ul><li>看得见的尺寸与位置</li><li>清楚的内容层级</li><li>可重复使用的标签版式</li></ul>
        </div>
      </section>
      <section
        class="software-data"
        aria-labelledby="data-title"
      >
        <h2 id="data-title">
          一份数据，多张不同的标签
        </h2>
        <p class="section-description">
          将产品、色号与批次对应起来，为批量打印做好准备。
        </p>
        <div class="data-demonstration">
          <div class="data-source">
            <div class="data-table-wrap">
              <table>
                <caption class="visually-hidden">
                  涂料企业产品数据示例，与右侧三张标签一一对应
                </caption>
                <thead>
                  <tr>
                    <th scope="col">
                      产品
                    </th><th scope="col">
                      色号
                    </th><th scope="col">
                      批次
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="product in coatingExamples"
                    :key="product.batch"
                  >
                    <td>{{ product.name }}</td><td>{{ product.color }}</td><td>{{ product.batch }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
            <p class="example-note">
              数据绑定示意
            </p>
          </div>
          <div
            class="data-connector"
            aria-hidden="true"
          >
            <svg
              viewBox="0 0 70 150"
              fill="none"
            ><path
              d="M2 75h15q15 0 15-15V25q0-10 12-10h20M2 75h62M2 75h15q15 0 15 15v35q0 10 12 10h20"
              stroke="currentColor"
              stroke-width="1.5"
            /><path
              d="m59 11 6 4-6 4m0 52 6 4-6 4m0 52 6 4-6 4"
              stroke="currentColor"
              stroke-width="1.5"
            /><circle
              cx="2"
              cy="75"
              r="2"
              fill="currentColor"
            /></svg>
          </div>
          <div class="data-labels">
            <CoatingLabel
              v-for="product in coatingExamples"
              :key="product.batch"
              :product="product"
            />
          </div>
        </div>
      </section>
      <section
        class="software-applications"
        aria-labelledby="applications-title"
      >
        <h2 id="applications-title">
          小小标签，也值得认真设计
        </h2>
        <p class="section-description">
          从生产包装到商品陈列与仓储，让信息表达更清楚。
        </p>
        <div class="application-grid">
          <figure
            v-for="item in softwareApplications"
            :key="item.title"
            class="application-example"
          >
            <img
              :src="item.image"
              :alt="item.alt"
              width="1448"
              height="1086"
              loading="lazy"
            >
            <figcaption><h3>{{ item.title }}</h3><p>{{ item.description }}</p></figcaption>
          </figure>
        </div>
      </section>
      <section id="software-plans" class="software-inline-plans" aria-label="软件套餐与功能对比"><MembershipPlans embedded /></section>
      <section id="software-downloads" class="launch-downloads" aria-labelledby="download-title">
        <div class="launch-download-copy"><span class="feature-eyebrow">开始使用 MaxLabel</span><h2 id="download-title">下一张标签，<br>从这里开始。</h2><p>选择与操作系统、处理器架构对应的版本，下载后按安装程序提示完成设置。</p></div>
        <div class="launch-download-packages" aria-live="polite">
          <div class="launch-account-plans"><b>{{ user.isLogin ? '为您的工作选择合适的版本' : '注册账号，开始使用 MaxLabel' }}</b><p>标准版用于日常编辑与打印；专业版解锁数据库、批量数据与打印记录。</p><a href="#software-plans">购买套餐 / 对比权益 →</a></div>
          <p v-if="loading" role="status">正在获取最新发布版本…</p>
          <div v-else-if="downloadError" role="alert"><p>下载信息加载失败，请重试。</p><button type="button" class="launch-retry" @click="loadDownloads">重新加载</button></div>
          <template v-else-if="versions.length">
            <article v-for="(version, index) in versions" :key="version.platform + version.arch + index" class="launch-download-package">
              <div><h3>{{ platformLabel(version.platform) }} <span>{{ version.arch }}</span></h3><p v-if="maxLabelCompatibility(version.platform, version.arch)" class="launch-compatibility">{{ maxLabelCompatibility(version.platform, version.arch) }}</p><p>版本 {{ version.version }}<template v-if="version.fileSize"> · {{ formatSize(version.fileSize) }}</template><template v-if="version.releaseTime"> · {{ formatSoftwareReleaseDate(version.releaseTime) }}</template></p></div>
              <SoftwareDownload class="software-download-button" :href="version.downloadUrl" label="下载安装" @login-requested="rememberDownload(version)" :aria-label="`下载 MaxLabel ${version.platform} ${version.arch} ${version.version}`" />
            </article>
            <p class="launch-download-note">安装前请核对系统与架构，版本信息以当前发布的安装包为准。</p>
          </template>
          <p v-else>暂未获取到 MaxLabel 安装包，请稍后重试或前往下载中心查看。</p>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped src="@/styles/software-introduction.css"></style>
