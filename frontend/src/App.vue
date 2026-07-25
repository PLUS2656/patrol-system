<script setup>
import {
  getDashboard,
  getTask,
  createTask as createTaskApi,
  updateTaskStatus,
  deleteTask,
  reviewAlert,
  deleteAlert,
  login as loginApi,
  register as registerApi,
  getMe,
  logout as logoutApi,
  getImages,
  uploadImage,
  deleteImage,
  getMapData,
  createMapPlot,
  updateMapPlot,
  deleteMapPlot,
  createMapAlert,
  deleteMapAlert,
  getProjects,
  createProject,
  deleteProject,
  downloadTaskReport
} from './api'
import { computed, onMounted, ref } from 'vue'
const emptyDashboard = {
  weather: { temp: '--', text: '暂无项目数据', flyable: false },
  stats: [
    { label: '建档茶园', value: '0', unit: '块', delta: '暂无项目', icon: '田' },
    { label: '巡查任务', value: '0', unit: '次', delta: '暂无项目', icon: '巡' },
    { label: '疑似异常', value: '0', unit: '处', delta: '0 处待复核', icon: '!' },
    { label: '采集影像', value: '0', unit: '份', delta: '暂无项目', icon: '影' }
  ],
  tasks: [],
  alerts: []
}

const nav = [
  ['overview', '总览'],
  ['map', '茶园地图'],
  ['tasks', '巡查任务'],
  ['images', '影像中心'],
  ['alerts', '异常复核'],
  ['reports', '数据报告']
]

const page = ref('overview')
const data = ref(emptyDashboard)
const connected = ref(false)
const selectedAlert = ref(null)
const toast = ref('')
const showTask = ref(false)
const filter = ref('全部')
const taskName = ref('河谷低洼区复查')
const taskForm = ref({
  name: '例行无人机巡查',
  plotId: '',
  plannedTime: new Date(Date.now() + 86400000).toISOString().slice(0, 16),
  flightHeight: 60
})
const user = ref(null)
const authMode = ref('login')
const authForm = ref({ username: '', password: '', displayName: '' })
const authError = ref('')
const images = ref([])
const fileInput = ref(null)
const uploading = ref(false)
const uploadTaskId = ref('')
const taskFilter = ref('全部任务')
const selectedTask = ref(null)
const taskDetailLoading = ref(false)
const mapData = ref({ plots: [], alerts: [] })
const mapMode = ref('select')
const draftPoints = ref([])
const selectedPlot = ref(null)
const selectedMapAlert = ref(null)
const plotForm = ref({ name: '新茶园地块', areaMu: 0 })
const alertForm = ref({ name: '待复核异常', type: '现场异常' })
const pendingAlertPoint = ref(null)
const draggingVertex = ref(null)
const currentProject = ref(null)
const projects = ref([])
const showProjectMenu = ref(false)
const showProjectModal = ref(false)
const projectForm = ref({ name: '', location: '' })
const mapEditing = ref(false)
const mapZoom = ref(1)
const mapFullscreen = ref(false)

const title = computed(() => nav.find(n => n[0] === page.value)?.[1] || '总览')
const filteredAlerts = computed(() =>
  filter.value === '全部'
    ? data.value.alerts
    : data.value.alerts.filter(a => a.type === filter.value)
)
const filteredTasks = computed(() =>
  taskFilter.value === '全部任务'
    ? data.value.tasks
    : data.value.tasks.filter(task => task.status === taskFilter.value)
)

function selectDefaultUploadTask() {
  if (!data.value.tasks.some(task => String(task.id) === String(uploadTaskId.value))) {
    uploadTaskId.value = data.value.tasks[0]?.id || ''
  }
}

async function loadMapData() {
  if (!currentProject.value) {
    projects.value = await getProjects()
    const savedId = Number(localStorage.getItem('tea_eye_project'))
    currentProject.value = projects.value.find(project => project.id === savedId) || projects.value[0] || null
  }
  if (!currentProject.value) {
    mapData.value = { plots: [], alerts: [] }
    return
  }
  const selectedPlotId = selectedPlot.value?.id
  mapData.value = await getMapData(currentProject.value.id)
  selectedPlot.value = mapData.value.plots.find(plot => plot.id === selectedPlotId)
    || mapData.value.plots[0]
    || null
}

async function loadProjectData() {
  if (!currentProject.value) {
    data.value = emptyDashboard
    images.value = []
    mapData.value = { plots: [], alerts: [] }
    selectedAlert.value = null
    selectedPlot.value = null
    return
  }
  const [dashboard, projectImages, projectMap] = await Promise.all([
    getDashboard(currentProject.value.id),
    getImages(currentProject.value.id),
    getMapData(currentProject.value.id)
  ])
  data.value = dashboard
  images.value = projectImages
  mapData.value = projectMap
  selectedAlert.value = dashboard.alerts[0] || null
  selectedPlot.value = projectMap.plots[0] || null
  taskForm.value.plotId = projectMap.plots[0]?.id || ''
  selectDefaultUploadTask()
}

async function switchProject(project) {
  currentProject.value = project
  localStorage.setItem('tea_eye_project', project.id)
  showProjectMenu.value = false
  selectedPlot.value = null
  await loadProjectData()
  notify(`已切换到：${project.name}`)
}

function enterMapEdit() {
  mapEditing.value = true
  mapMode.value = 'select'
  mapZoom.value = 1
}

function exitMapEdit() {
  mapEditing.value = false
  mapMode.value = 'select'
  draftPoints.value = []
  pendingAlertPoint.value = null
}

function adjustZoom(delta) {
  mapZoom.value = Math.max(0.75, Math.min(2.5, Number((mapZoom.value + delta).toFixed(2))))
}

function prepareTaskForm() {
  taskForm.value = {
    name: '例行无人机巡查',
    plotId: mapData.value.plots[0]?.id || '',
    plannedTime: new Date(Date.now() + 86400000).toISOString().slice(0, 16),
    flightHeight: 60
  }
  showTask.value = true
}

async function submitProject() {
  try {
    const created = await createProject(projectForm.value)
    projects.value.push(created)
    projectForm.value = { name: '', location: '' }
    showProjectModal.value = false
    await switchProject(created)
  } catch (error) {
    notify(`项目创建失败：${error.message}`)
  }
}

async function removeProject(project) {
  if (!window.confirm(`确定删除项目“${project.name}”吗？\n\n只有不含地块的空项目可以删除。`)) return
  try {
    await deleteProject(project.id)
    projects.value = projects.value.filter(item => item.id !== project.id)
    if (currentProject.value?.id === project.id) {
      currentProject.value = projects.value[0] || null
      if (currentProject.value) localStorage.setItem('tea_eye_project', currentProject.value.id)
      else localStorage.removeItem('tea_eye_project')
      await loadProjectData()
    }
    showProjectMenu.value = false
    notify('项目已删除')
  } catch (error) {
    notify(`项目删除失败：${error.message}`)
  }
}

onMounted(async () => {
  window.addEventListener('tea-eye-session-expired', () => {
    user.value = null
    connected.value = false
    authError.value = '登录已失效，请重新登录'
  })
  if (localStorage.getItem('tea_eye_token')) {
    try { user.value = await getMe() } catch (_) { localStorage.removeItem('tea_eye_token') }
  }
  if (!user.value) return
  try {
    projects.value = await getProjects()
    const savedId = Number(localStorage.getItem('tea_eye_project'))
    currentProject.value = projects.value.find(p => p.id === savedId) || projects.value[0] || null
    await loadProjectData()
    connected.value = true
  } catch (error) {
    connected.value = false
    notify(`数据加载失败：${error.message}`)
    console.error(error)
  }
})

async function submitAuth() {
  authError.value = ''
  try {
    const result = authMode.value === 'login'
      ? await loginApi(authForm.value)
      : await registerApi(authForm.value)
    localStorage.setItem('tea_eye_token', result.token)
    user.value = result
    projects.value = await getProjects()
    currentProject.value = projects.value[0] || null
    await loadProjectData()
    connected.value = true
  } catch (e) {
    authError.value = e.message
  }
}

function mapPosition(event) {
  const rect = event.currentTarget.getBoundingClientRect()
  return {
    x: Math.max(0, Math.min(100, Number((((event.clientX - rect.left) / rect.width) * 100).toFixed(3)))),
    y: Math.max(0, Math.min(100, Number((((event.clientY - rect.top) / rect.height) * 100).toFixed(3))))
  }
}

function handleMapClick(event) {
  if (event.target.closest('.map-shape,.map-alert-marker,.vertex-handle')) return
  const point = mapPosition(event)
  if (mapMode.value === 'draw') draftPoints.value.push(point)
  if (mapMode.value === 'alert') pendingAlertPoint.value = point
}

function beginVertexDrag(event, plot, index) {
  event.preventDefault()
  selectedPlot.value = plot
  draggingVertex.value = { plot, index }
  event.currentTarget.setPointerCapture(event.pointerId)
}

function moveVertex(event) {
  if (!draggingVertex.value) return
  const canvas = event.currentTarget.closest('.editable-map')
  const rect = canvas.getBoundingClientRect()
  const point = {
    x: Math.max(0, Math.min(100, Number((((event.clientX - rect.left) / rect.width) * 100).toFixed(3)))),
    y: Math.max(0, Math.min(100, Number((((event.clientY - rect.top) / rect.height) * 100).toFixed(3))))
  }
  draggingVertex.value.plot.points[draggingVertex.value.index] = point
}

async function finishVertexDrag() {
  if (!draggingVertex.value) return
  const plot = draggingVertex.value.plot
  draggingVertex.value = null
  try {
    const updated = await updateMapPlot(plot.id, {
      projectId: currentProject.value.id,
      name: plot.name,
      areaMu: plot.areaMu || 0,
      points: plot.points
    })
    Object.assign(plot, updated)
    notify('地块边界已保存')
  } catch (e) {
    notify(`边界保存失败：${e.message}`)
    await loadMapData()
  }
}

async function saveDraftPlot() {
  if (draftPoints.value.length < 3) return notify('至少点击 3 个边界点')
  try {
    const created = await createMapPlot({
      projectId: currentProject.value.id,
      ...plotForm.value,
      points: draftPoints.value
    })
    mapData.value.plots.push(created)
    selectedPlot.value = created
    draftPoints.value = []
    mapMode.value = 'select'
    notify('茶园地块已保存')
  } catch (e) {
    notify(`地块保存失败：${e.message}`)
  }
}

async function savePlotInfo() {
  if (!selectedPlot.value) return
  try {
    const updated = await updateMapPlot(selectedPlot.value.id, {
      projectId: currentProject.value.id,
      name: selectedPlot.value.name,
      areaMu: selectedPlot.value.areaMu || 0,
      points: selectedPlot.value.points
    })
    Object.assign(selectedPlot.value, updated)
    notify('地块名称已保存')
  } catch (e) {
    notify(`保存失败：${e.message}`)
  }
}

async function removePlot() {
  if (!selectedPlot.value || !window.confirm(`确定删除地块“${selectedPlot.value.name}”吗？`)) return
  try {
    await deleteMapPlot(selectedPlot.value.id)
    mapData.value.plots = mapData.value.plots.filter(p => p.id !== selectedPlot.value.id)
    selectedPlot.value = mapData.value.plots[0] || null
    notify('地块已删除')
  } catch (e) {
    notify(`删除失败：${e.message}`)
  }
}

async function saveMapAlert() {
  if (!pendingAlertPoint.value || !selectedPlot.value) return
  try {
    const created = await createMapAlert({
      projectId: currentProject.value.id,
      plotId: selectedPlot.value.id,
      ...alertForm.value,
      ...pendingAlertPoint.value
    })
    mapData.value.alerts.unshift(created)
    selectedMapAlert.value = created
    pendingAlertPoint.value = null
    mapMode.value = 'select'
    data.value = await getDashboard(currentProject.value.id)
    selectedAlert.value = data.value.alerts[0] || null
    notify('异常点已保存')
  } catch (e) {
    notify(`异常点保存失败：${e.message}`)
  }
}

async function removeMapAlert(alert) {
  if (!window.confirm(`确定删除异常点“${alert.name}”吗？`)) return
  try {
    await deleteMapAlert(alert.id)
    mapData.value.alerts = mapData.value.alerts.filter(a => a.id !== alert.id)
    if (selectedMapAlert.value?.id === alert.id) selectedMapAlert.value = null
    notify('异常点已删除')
  } catch (e) {
    notify(`删除失败：${e.message}`)
  }
}

async function doLogout() {
  try { await logoutApi() } catch (_) {}
  localStorage.removeItem('tea_eye_token')
  user.value = null
}

async function handleFiles(event) {
  const files = [...event.target.files]
  if (!files.length) return
  const taskId = uploadTaskId.value
  if (!taskId) return notify('请先创建一个巡查任务')
  uploading.value = true
  try {
    for (const file of files) {
      images.value.unshift(await uploadImage(file, taskId))
    }
    notify(`成功上传 ${files.length} 个文件`)
    data.value = await getDashboard(currentProject.value.id)
    selectDefaultUploadTask()
  } catch (e) {
    notify(e.message)
  } finally {
    uploading.value = false
    event.target.value = ''
  }
}

async function openTask(task) {
  taskDetailLoading.value = true
  selectedTask.value = task
  try {
    selectedTask.value = await getTask(task.id)
  } catch (e) {
    notify(`任务详情加载失败：${e.message}`)
  } finally {
    taskDetailLoading.value = false
  }
}

async function changeTaskStatus(status) {
  if (!selectedTask.value) return
  try {
    const updated = await updateTaskStatus(selectedTask.value.id, status)
    selectedTask.value = updated
    const index = data.value.tasks.findIndex(task => task.id === updated.id)
    if (index !== -1) data.value.tasks[index] = updated
    notify(`任务已更新为“${updated.status}”`)
  } catch (e) {
    notify(`状态更新失败：${e.message}`)
  }
}

async function removeTask(task) {
  if (!window.confirm(`确定删除巡查任务“${task.name}”吗？\n\n有关联影像或异常记录的任务不会被删除。`)) return
  try {
    await deleteTask(task.id)
    data.value.tasks = data.value.tasks.filter(item => item.id !== task.id)
    if (selectedTask.value?.id === task.id) selectedTask.value = null
    selectDefaultUploadTask()
    data.value = await getDashboard(currentProject.value.id)
    notify('巡查任务已删除')
  } catch (error) {
    notify(`任务删除失败：${error.message}`)
  }
}

async function removeFormalAlert(alert) {
  if (!window.confirm(`确定删除异常记录“${alert.type}”吗？\n\n删除后将无法继续复核该记录。`)) return
  try {
    await deleteAlert(alert.id)
    data.value = await getDashboard(currentProject.value.id)
    selectedAlert.value = data.value.alerts[0] || null
    notify('异常记录已删除')
  } catch (error) {
    notify(`异常记录删除失败：${error.message}`)
  }
}

async function removeImage(image) {
  if (!window.confirm(`确定删除“${image.name}”吗？删除后无法恢复。`)) return
  try {
    await deleteImage(image.id)
    images.value = images.value.filter(item => item.id !== image.id)
    data.value = await getDashboard(currentProject.value.id)
    selectDefaultUploadTask()
    notify('影像已删除')
  } catch (e) {
    notify(`删除失败：${e.message}`)
  }
}

async function exportRecords() {
  try {
    const blob = await downloadTaskReport(currentProject.value.id)
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = `${currentProject.value.name}-巡查任务.csv`
    a.click()
    URL.revokeObjectURL(a.href)
  } catch (e) {
    notify(e.message)
  }
}

function notify(message) {
  toast.value = message
  window.setTimeout(() => toast.value = '', 2400)
}

async function createTask() {
  try {
    const task = await createTaskApi({
      name: taskForm.value.name,
      projectId: currentProject.value.id,
      plotId: Number(taskForm.value.plotId),
      plannedTime: taskForm.value.plannedTime,
      flightHeight: Number(taskForm.value.flightHeight)
    })
    data.value.tasks.unshift(task)
    uploadTaskId.value = task.id
    showTask.value = false
    notify('巡查任务已创建')
  } catch (error) {
    notify(`任务创建失败：${error.message}`)
    console.error(error)
  }
}

async function resolveAlert(result) {
  if (!selectedAlert.value) return
  try {
    const updated = await reviewAlert(selectedAlert.value.id, {
      result,
      note: '网页人工复核',
      reviewerName: user.value.displayName
    })

    const index = data.value.alerts.findIndex(
      alert => alert.id === updated.id
    )

    if (index !== -1) {
      data.value.alerts[index] = updated
    }

    selectedAlert.value = updated
    notify(`已记录：${result}`)
  } catch (error) {
    notify('复核结果保存失败')
    console.error(error)
  }
}
</script>

<template>
  <!-- 未登录状态 -->
  <div v-if="!user" class="auth-page">
    <section class="auth-panel">
      <img src="/src/assets/logo1.png" alt="山东科技大学" class="auth-logo">
      <span class="kicker">TEA GARDEN INSIGHT</span>
      <h1>{{ authMode === 'login' ? '欢迎登录茶眼智巡' : '创建用户账号' }}</h1>
      <p>茶香青语 青春赋农实践团·智巡系统</p>

      <form @submit.prevent="submitAuth">
        <label v-if="authMode === 'register'">
          姓名
          <input v-model="authForm.displayName">
        </label>

        <label>
          用户名
          <input
            v-model="authForm.username"
            required
            minlength="3"
            placeholder="请输入用户名"
          >
        </label>

        <label>
          密码
          <input
            v-model="authForm.password"
            required
            minlength="6"
            type="password"
            placeholder="至少 6 位"
          >
        </label>

        <div v-if="authError" class="auth-error">{{ authError }}</div>

        <button class="primary" type="submit">
          {{ authMode === 'login' ? '登录系统' : '注册并进入' }}
        </button>
      </form>

      <button
        class="auth-switch"
        @click="authMode = authMode === 'login' ? 'register' : 'login'; authError = ''"
      >
        {{ authMode === 'login' ? '没有账号？立即注册' : '已有账号？返回登录' }}
      </button>
    </section>

    <aside class="auth-scene">
      <div>
        <span>科技助农 · 数字茶园</span>
        <h2>茶眼智巡系统</h2>
        <p>山东科技大学</p>
      </div>
    </aside>
  </div>

<!-- 已登录主界面 -->
  <div v-else class="shell">
    <!-- 侧边栏 -->
    <aside>
      <div class="brand">
        <img src="/src/assets/logo.png" alt="logo" class="brand-mark" />
        <div>
          <b>茶眼智巡系统</b>
          <small>茶香青语·青春赋农社会实践团</small>
        </div>
      </div>

      <div class="project-wrap">
        <button class="project" @click="showProjectMenu = !showProjectMenu">
          <span class="project-dot"></span>
          <div>
            <small>当前项目</small>
            <strong>{{ currentProject?.name || '请选择项目' }}</strong>
          </div>
          <span>⌄</span>
        </button>

        <div v-if="showProjectMenu" class="project-menu">
          <div v-for="project in projects" :key="project.id" class="project-menu-row">
            <button
              class="project-select"
              :class="{ active: currentProject?.id === project.id }"
              @click="switchProject(project)"
            >
              <b>{{ project.name }}</b>
              <small>{{ project.location }}</small>
            </button>
            <button
              class="project-delete"
              :aria-label="`删除项目 ${project.name}`"
              title="删除空项目"
              @click.stop="removeProject(project)"
            >删除</button>
          </div>
          <button class="new-project" @click="showProjectModal = true; showProjectMenu = false">
            ＋ 新建项目
          </button>
        </div>
      </div>

      <nav aria-label="主导航">
        <button
          v-for="item in nav"
          :key="item[0]"
          :class="{ active: page === item[0] }"
          @click="page = item[0]"
        >
          <span>{{ item[2] }}</span>
          {{ item[1] }}
          <i v-if="item[0] === 'alerts' && data.alerts.filter(a => !a.result).length">
            {{ data.alerts.filter(a => !a.result).length }}
          </i>
        </button>
      </nav>

      <div class="side-note">
        <span>飞行安全</span>
        <b>今日适宜飞行</b>
        <small>已完成设备与空域检查</small>
        <div class="meter"><i></i></div>
      </div>

      <div class="profile">
        <span>{{ user.displayName.slice(0, 1) }}</span>
        <div>
          <b>{{ user.displayName }}</b>
          <small>项目成员</small>
        </div>
        <button title="退出登录" @click="doLogout">退出</button>
      </div>
    </aside>

    <!-- 主内容区 -->
    <main>
      <!-- 顶栏 -->
      <header>
        <div>
          <div class="crumb">
            {{ currentProject?.location || '尚未选择项目' }} / {{ title }}
          </div>
          <h1>{{ page === 'overview' ? '欢迎进入' : title }}</h1>
        </div>

        <div class="header-actions">
          <span class="weather">☁ {{ data.weather.temp }}°　{{ data.weather.text }}</span>
          <button class="icon-button" aria-label="消息">♢<i></i></button>
          <button
            class="primary"
            :disabled="!mapData.plots.length"
            @click="prepareTaskForm"
          >
            ＋ 新建巡查
          </button>
        </div>
      </header>

      <!-- 总览 -->
      <template v-if="page === 'overview'">
        <section class="hero">
          <div>
            <span class="eyebrow">DIGITAL TEA GARDEN</span>
            <h2>
              {{ currentProject?.name || '数字茶园' }}
              <br>
              <em>无人机助农巡查平台</em>
            </h2>
            <p>当前有 {{ data.alerts.filter(a => !a.result).length }} 处异常等待人工复核。</p>
            <div>
              <button class="primary" @click="page = 'map'">进入茶园地图 →</button>
              <button class="ghost" @click="page = 'reports'">查看项目报告</button>
            </div>
          </div>

          <div class="flight-card">
            <div class="rings">
              <span>
                {{ data.tasks[0]?.progress || 0 }}
                <small>%</small>
              </span>
            </div>
            <div>
              <small>最近任务</small>
              <b>{{ data.tasks[0]?.name || '尚未创建巡查任务' }}</b>
              <p>
                {{ data.tasks[0]
                  ? `${data.tasks[0].plot} · ${data.tasks[0].status}`
                  : '请先创建地块和巡查任务'
                }}
              </p>
            </div>
          </div>
        </section>

        <section class="stats">
          <article v-for="stat in data.stats" :key="stat.label">
            <div class="stat-icon">{{ stat.icon }}</div>
            <div>
              <span>{{ stat.label }}</span>
              <strong>
                {{ stat.value }}
                <small>{{ stat.unit }}</small>
              </strong>
              <p>{{ stat.delta }}</p>
            </div>
          </article>
        </section>

        <section class="grid">
          <article class="panel map-panel">
            <div class="panel-head">
              <div>
                <span class="kicker">FIELD OVERVIEW</span>
                <h3>茶园巡查地图</h3>
              </div>
              <button @click="page = 'map'">查看全图 ↗</button>
            </div>

            <div class="map">
              <div class="contour c1"></div>
              <div class="contour c2"></div>
              <div class="plot p1"><span>东坡 01</span></div>
              <div class="plot p2"><span>西岭 02</span></div>
              <div class="plot p3"><span>河谷 03</span></div>

              <button
                v-for="alert in data.alerts"
                :key="alert.id"
                class="pin"
                :class="alert.level"
                :style="{ left: alert.x + '%', top: alert.y + '%' }"
                @click="selectedAlert = alert"
              >
                !
              </button>

              <div class="map-legend">
                <span><i class="normal"></i>正常</span>
                <span><i class="watch"></i>关注</span>
                <span><i class="danger"></i>异常</span>
              </div>
            </div>
          </article>

          <article class="panel alerts-panel">
            <div class="panel-head">
              <div>
                <span class="kicker">TO REVIEW</span>
                <h3>异常待复核</h3>
              </div>
              <span class="count">{{ data.alerts.filter(a => !a.result).length }}</span>
            </div>

            <button
              v-for="alert in data.alerts"
              :key="alert.id"
              class="alert-row"
              @click="selectedAlert = alert; page = 'alerts'"
            >
              <span class="severity" :class="alert.level"></span>
              <div>
                <b>{{ alert.type }}</b>
                <small>{{ alert.plot }} · {{ alert.time }}</small>
              </div>
              <span>›</span>
            </button>

            <button class="text-button" @click="page = 'alerts'">查看全部异常 →</button>
          </article>
        </section>

        <section class="panel task-panel">
          <div class="panel-head">
            <div>
              <span class="kicker">RECENT MISSIONS</span>
              <h3>近期巡查任务</h3>
            </div>
            <button @click="page = 'tasks'">全部任务</button>
          </div>

          <div class="task-table">
            <div v-for="task in data.tasks" :key="task.id" class="task-row">
              <span class="task-orb">↗</span>
              <div>
                <b>{{ task.name }}</b>
                <small>{{ task.plot }}</small>
              </div>
              <span>{{ task.date }}</span>
              <div class="progress">
                <i :style="{ width: task.progress + '%' }"></i>
              </div>
              <span class="status" :class="task.status">{{ task.status }}</span>
              <button>•••</button>
            </div>
          </div>
        </section>
      </template>

      <!-- 页面：茶园地图 -->
      <template v-else-if="page === 'map'">
        <section class="map-toolbar panel">
          <div v-if="mapEditing" class="edit-tools">
            <button
              class="chip"
              :class="{ active: mapMode === 'select' }"
              @click="mapMode = 'select'; draftPoints = []; pendingAlertPoint = null"
            >
              选择编辑
            </button>
            <button
              class="chip"
              :class="{ active: mapMode === 'draw' }"
              @click="mapMode = 'draw'; draftPoints = []; pendingAlertPoint = null"
            >
              ＋ 绘制地块
            </button>
            <button
              class="chip"
              :class="{ active: mapMode === 'alert' }"
              @click="mapMode = 'alert'; pendingAlertPoint = null"
            >
              ！标注异常
            </button>
            <button class="ghost" @click="exitMapEdit">完成编辑</button>
          </div>

          <div v-else>
            <b>{{ currentProject?.name }}</b>
            <small> · {{ mapData.plots.length }} 个地块，{{ mapData.alerts.length }} 个地图标注</small>
          </div>

          <div class="map-view-actions">
            <button @click="adjustZoom(-0.25)">－</button>
            <span>{{ Math.round(mapZoom * 100) }}%</span>
            <button @click="adjustZoom(0.25)">＋</button>
            <button @click="mapZoom = 1">复位</button>
            <button @click="mapFullscreen = !mapFullscreen">
              {{ mapFullscreen ? '退出全屏' : '全屏查看' }}
            </button>
            <button v-if="!mapEditing" class="primary" @click="enterMapEdit">编辑地图</button>
          </div>
        </section>

        <section
          class="map-editor-layout"
          :class="{ 'view-only': !mapEditing, 'is-fullscreen': mapFullscreen }"
        >
          <div
            class="editable-map panel"
            :class="'mode-' + (mapEditing ? mapMode : 'view')"
            @click="mapEditing && handleMapClick($event)"
            @pointermove="mapEditing && moveVertex($event)"
            @pointerup="mapEditing && finishVertexDrag()"
            @pointercancel="mapEditing && finishVertexDrag()"
          >
            <div class="map-grid"></div>
            <div class="terrain-ring ring-one"></div>
            <div class="terrain-ring ring-two"></div>

            <svg
              class="shape-layer"
              :style="{ transform: 'scale(' + mapZoom + ')' }"
              viewBox="0 0 100 100"
              preserveAspectRatio="none"
            >
              <g
                v-for="plot in mapData.plots"
                :key="plot.id"
                class="map-shape"
                @click.stop="selectedPlot = plot; selectedMapAlert = null"
              >
                <polygon
                  v-if="plot.points.length"
                  :points="plot.points.map(p => p.x + ',' + p.y).join(' ')"
                  :class="{ selected: mapEditing && selectedPlot?.id === plot.id }"
                  vector-effect="non-scaling-stroke"
                />
                <text
                  v-if="plot.points.length"
                  :x="plot.points.reduce((s, p) => s + Number(p.x), 0) / plot.points.length"
                  :y="plot.points.reduce((s, p) => s + Number(p.y), 0) / plot.points.length"
                  text-anchor="middle"
                >
                  {{ plot.name }}
                </text>
              </g>

              <polyline
                v-if="draftPoints.length"
                class="draft-polygon"
                :points="draftPoints.map(p => p.x + ',' + p.y).join(' ')"
                vector-effect="non-scaling-stroke"
              />
            </svg>

            <template v-if="mapEditing && mapMode === 'select' && selectedPlot">
              <button
                v-for="(point, index) in selectedPlot.points"
                :key="index"
                class="vertex-handle"
                :style="{
                  left: (50 + (point.x - 50) * mapZoom) + '%',
                  top: (50 + (point.y - 50) * mapZoom) + '%'
                }"
                @pointerdown.stop="beginVertexDrag($event, selectedPlot, index)"
                :aria-label="'拖拽第 ' + (index + 1) + ' 个边界点'"
              ></button>
            </template>

            <span
              v-for="(point, index) in draftPoints"
              :key="'draft' + index"
              class="draft-point"
              :style="{
                left: (50 + (point.x - 50) * mapZoom) + '%',
                top: (50 + (point.y - 50) * mapZoom) + '%'
              }"
            >
              {{ index + 1 }}
            </span>

            <button
              v-for="alert in mapData.alerts"
              :key="'alert' + alert.id"
              class="map-alert-marker"
              :class="{ selected: selectedMapAlert?.id === alert.id }"
              :style="{
                left: (50 + (Number(alert.x) - 50) * mapZoom) + '%',
                top: (50 + (Number(alert.y) - 50) * mapZoom) + '%'
              }"
              @click.stop="selectedMapAlert = alert; selectedPlot = mapData.plots.find(p => p.id === alert.plotId) || null"
              :title="alert.name"
            >
              !
            </button>

            <span
              v-if="pendingAlertPoint"
              class="pending-alert"
              :style="{ left: pendingAlertPoint.x + '%', top: pendingAlertPoint.y + '%' }"
            >
              ＋
            </span>

            <div class="map-scale">模拟底图 · 现场航拍后可继续校准边界</div>

            <div v-if="mapFullscreen" class="fullscreen-controls">
              <button @click.stop="adjustZoom(-0.25)">－</button>
              <span>{{ Math.round(mapZoom * 100) }}%</span>
              <button @click.stop="adjustZoom(0.25)">＋</button>
              <button @click.stop="mapFullscreen = false">退出全屏</button>
            </div>
          </div>

          <aside v-if="mapEditing" class="editor-panel panel">
            <template v-if="mapMode === 'draw'">
              <span class="kicker">NEW PLOT</span>
              <h3>新建茶园地块</h3>

              <label>
                地块名称
                <input v-model="plotForm.name" placeholder="例如：东坡 01 号">
              </label>

              <label>
                预估面积（亩）
                <input v-model.number="plotForm.areaMu" min="0" step="0.1" type="number">
              </label>

              <p>当前已放置 {{ draftPoints.length }} 个边界点。</p>

              <div class="editor-actions">
                <button class="ghost" :disabled="!draftPoints.length" @click="draftPoints.pop()">
                  撤销一点
                </button>
                <button class="primary" :disabled="draftPoints.length < 3" @click="saveDraftPlot">
                  保存地块
                </button>
              </div>
            </template>

            <template v-else-if="mapMode === 'alert'">
              <span class="kicker">NEW ALERT POINT</span>
              <h3>标注异常点</h3>

              <p>
                {{ pendingAlertPoint
                  ? '坐标 ' + pendingAlertPoint.x.toFixed(1) + '%, ' + pendingAlertPoint.y.toFixed(1) + '%'
                  : '请先点击地图中的异常位置。'
                }}
              </p>

              <label>
                异常点名称
                <input v-model="alertForm.name" placeholder="例如：北侧积水点">
              </label>

              <label>
                异常类型
                <select v-model="alertForm.type">
                  <option>现场异常</option>
                  <option>疑似积水</option>
                  <option>长势偏弱</option>
                  <option>设施异常</option>
                  <option>病虫害疑点</option>
                </select>
              </label>

              <label>
                关联地块
                <select v-model="selectedPlot">
                  <option v-for="plot in mapData.plots" :key="plot.id" :value="plot">
                    {{ plot.name }}
                  </option>
                </select>
              </label>

              <button
                class="primary wide"
                :disabled="!pendingAlertPoint || !selectedPlot"
                @click="saveMapAlert"
              >
                保存异常点
              </button>
            </template>

            <template v-else-if="selectedMapAlert">
              <span class="kicker">ALERT POINT</span>
              <h3>{{ selectedMapAlert.name }}</h3>

              <dl>
                <dt>异常类型</dt>
                <dd>{{ selectedMapAlert.type }}</dd>
                <dt>关联地块</dt>
                <dd>{{ mapData.plots.find(p => p.id === selectedMapAlert.plotId)?.name || '未关联' }}</dd>
                <dt>地图坐标</dt>
                <dd>
                  {{ Number(selectedMapAlert.x).toFixed(1) }}%,
                  {{ Number(selectedMapAlert.y).toFixed(1) }}%
                </dd>
              </dl>

              <button class="danger-button wide" @click="removeMapAlert(selectedMapAlert)">
                删除异常点
              </button>
            </template>

            <template v-else-if="selectedPlot">
              <span class="kicker">PLOT DETAILS</span>
              <h3>地块信息</h3>

              <label>
                地块名称
                <input v-model="selectedPlot.name">
              </label>

              <label>
                预估面积（亩）
                <input v-model.number="selectedPlot.areaMu" min="0" step="0.1" type="number">
              </label>

              <p>边界共 {{ selectedPlot.points.length }} 个顶点，可直接拖拽地图上的圆点调整。</p>

              <button class="primary wide" @click="savePlotInfo">保存修改</button>
              <button class="danger-button wide" @click="removePlot">删除地块</button>
            </template>

            <template v-else>
              <span class="kicker">MAP EDITOR</span>
              <h3>尚未选择地块</h3>
              <p>选择"绘制地块"创建现场分区，或点击已有地块进行编辑。</p>
            </template>
          </aside>
        </section>
      </template>

      <!-- 页面：巡查任务 -->
      <template v-else-if="page === 'tasks'">
        <section class="page-tools">
          <div>
            <button
              v-for="status in ['全部任务', '待执行', '采集中', '已完成']"
              :key="status"
              class="chip"
              :class="{ active: taskFilter === status }"
              @click="taskFilter = status"
            >
              {{ status }}
            </button>
          </div>
          <button
            class="primary"
            :disabled="!mapData.plots.length"
            @click="prepareTaskForm"
          >
            ＋ 新建巡查
          </button>
        </section>

        <section v-if="filteredTasks.length" class="cards">
          <article v-for="task in filteredTasks" :key="task.id" class="mission-card">
            <div class="mission-top">
              <span class="status" :class="task.status">{{ task.status }}</span>
              <small>{{ task.date }}</small>
            </div>

            <h3>{{ task.name }}</h3>
            <p>⌖ {{ task.plot }}</p>

            <div class="mission-meta">
              <span><b>{{ task.progress }}%</b>任务进度</span>
              <span><b>{{ task.imageCount }}</b>采集影像</span>
              <span><b>{{ task.alertCount }}</b>异常点</span>
            </div>

            <div class="progress">
              <i :style="{ width: task.progress + '%' }"></i>
            </div>

            <div class="mission-actions">
              <button class="ghost" @click="openTask(task)">查看任务 →</button>
              <button class="danger-button" @click="removeTask(task)">删除任务</button>
            </div>
          </article>
        </section>

        <section v-else class="empty-state panel">
          <b>当前分类没有任务</b>
          <p>切换其他状态，或创建一项新的巡查任务。</p>
        </section>
      </template>

      <!-- 页面：影像中心 -->
      <template v-else-if="page === 'images'">
        <section class="upload panel">
          <input
            ref="fileInput"
            class="file-input"
            type="file"
            accept="image/jpeg,image/png,image/webp,video/mp4"
            multiple
            @change="handleFiles"
          >
          <span class="upload-icon">⇧</span>
          <h3>上传本次巡查影像</h3>
          <p>支持 JPG、PNG、WebP 与 MP4,单文件不超过 30MB</p>

          <label class="upload-task">
            关联巡查任务
            <select v-model="uploadTaskId" :disabled="!data.tasks.length">
              <option value="" disabled>
                {{ data.tasks.length ? '请选择任务' : '请先创建巡查任务' }}
              </option>
              <option v-for="task in data.tasks" :key="task.id" :value="task.id">
                {{ task.name }} · {{ task.status }}
              </option>
            </select>
          </label>

          <button
            class="primary"
            :disabled="uploading || !uploadTaskId"
            @click="fileInput.click()"
          >
            {{ uploading ? '正在上传…' : '选择文件' }}
          </button>
        </section>

        <section v-if="images.length" class="gallery">
          <article v-for="image in images" :key="image.id">
            <div class="media-frame">
              <img
                v-if="image.type === 'IMAGE'"
                class="uploaded-photo"
                :src="image.url"
                :alt="image.name"
              >
              <video v-else class="uploaded-photo" :src="image.url" controls></video>
              <button class="image-delete" title="删除影像" @click="removeImage(image)">
                删除
              </button>
            </div>
            <b>{{ image.name }}</b>
            <small>{{ (image.size / 1024 / 1024).toFixed(2) }} MB · 任务 #{{ image.taskId }}</small>
          </article>
        </section>

        <section v-else class="empty-state panel">
          <b>还没有上传影像</b>
          <p>先创建巡查任务，再上传无人机照片或视频。</p>
        </section>
      </template>

      <!-- ========== 页面：异常复核 ========== -->
      <template v-else-if="page === 'alerts'">
        <section v-if="selectedAlert" class="review-layout">
          <div class="panel review-list">
            <div class="panel-head">
              <div>
                <span class="kicker">{{ data.alerts.length }} FOUND</span>
                <h3>异常记录</h3>
              </div>
            </div>

            <div class="filters">
              <button
                v-for="f in ['全部', '疑似积水', '长势偏弱', '设施异常']"
                :key="f"
                :class="{ active: filter === f }"
                @click="filter = f"
              >
                {{ f }}
              </button>
            </div>

            <button
              v-for="alert in filteredAlerts"
              :key="alert.id"
              class="alert-row"
              :class="{ selected: selectedAlert?.id === alert.id }"
              @click="selectedAlert = alert"
            >
              <span class="severity" :class="alert.level"></span>
              <div>
                <b>{{ alert.type }}</b>
                <small>{{ alert.plot }} · {{ alert.time }}</small>
              </div>
            </button>
          </div>

          <div class="panel review-detail">
            <div class="evidence">
              <span>无人机影像证据</span>
              <div class="scan-line"></div>
              <i>AI 辅助标记 · 需人工复核</i>
            </div>

            <span class="kicker">REVIEW RECORD #{{ selectedAlert.id }}</span>
            <h2>{{ selectedAlert.type }}</h2>
            <p>{{ selectedAlert.image }}。此结果仅用于辅助巡查，不构成病虫害诊断或施药依据。</p>

            <dl>
              <dt>地块位置</dt>
              <dd>{{ selectedAlert.plot }}</dd>
              <dt>风险等级</dt>
              <dd>{{ selectedAlert.level === 'high' ? '优先处理' : '一般关注' }}</dd>
              <dt>复核状态</dt>
              <dd>{{ selectedAlert.result || '待人工复核' }}</dd>
            </dl>

            <h4>现场复核结论</h4>
            <div class="decision">
              <button @click="resolveAlert('确认异常')">✓ 确认异常</button>
              <button @click="resolveAlert('误报')">× 标记误报</button>
              <button @click="resolveAlert('持续观察')">○ 持续观察</button>
            </div>
            <button class="danger-button task-delete-button" @click="removeFormalAlert(selectedAlert)">
              删除异常记录
            </button>
          </div>
        </section>

        <section v-else class="empty-state panel">
          <b>当前项目暂无正式异常记录</b>
          <p>完成巡查并形成异常记录后，可在这里进行人工复核。</p>
        </section>
      </template>

      <!-- ========== 页面：数据报告 ========== -->
      <template v-else-if="page === 'reports'">
        <section class="report panel">
          <div class="report-cover">
            <span>茶香青语·茶眼智巡系统</span>
            <h2>
              {{ currentProject?.name }}
              <br>
              无人机巡查分析报告
            </h2>
            <p>{{ currentProject?.location }} · MySQL 实时数据</p>
            <div class="report-score">
              <b>{{ data.alerts.filter(a => !a.result).length ? '待复核' : '良好' }}</b>
              <small>茶园综合状态</small>
            </div>
          </div>

          <div class="report-content">
            <h3>本期巡查摘要</h3>
            <p>
              当前已建档 {{ data.stats[0].value }} 个地块，保存 {{ data.tasks.length }}
              项巡查任务和 {{ images.length }} 份真实影像。
            </p>

            <div class="report-grid">
              <span><b>{{ data.tasks.length }}</b>巡查任务</span>
              <span><b>{{ images.length }}</b>影像记录</span>
              <span><b>{{ data.alerts.length }}</b>异常线索</span>
            </div>

            <h3>数据用途</h3>
            <p>
              导出文件包括任务编号、任务名称、关联地块、计划时间、飞行高度、状态、进度和影像数量，
              可作为实践成果佐证。
            </p>

            <div class="report-actions">
              <button class="primary" @click="exportRecords">导出任务 CSV</button>
              <button class="ghost" @click="window.print()">打印当前报告</button>
            </div>
          </div>
        </section>
      </template>

      <!-- 页脚 -->
      <footer>
        <span>
          <i :class="{ online: connected }"></i>
          {{ connected ? '服务已连接' : '演示数据模式' }}
        </span>
        <span>影像分析仅作辅助参考，请结合现场复核</span>
      </footer>
    </main>

    <!-- 弹窗：新建巡查任务 -->
    <div v-if="showTask" class="modal-mask" @click.self="showTask = false">
      <form class="modal" @submit.prevent="createTask">
        <button type="button" class="close" @click="showTask = false">×</button>
        <span class="kicker">NEW MISSION</span>
        <h2>创建巡查任务</h2>

        <label>
          任务名称
          <input v-model="taskForm.name" required>
        </label>

        <label>
          选择地块
          <select v-model="taskForm.plotId" required>
            <option disabled value="">请选择当前项目地块</option>
            <option v-for="plot in mapData.plots" :key="plot.id" :value="plot.id">
              {{ plot.name }}
            </option>
          </select>
        </label>

        <div class="form-row">
          <label>
            计划时间
            <input v-model="taskForm.plannedTime" type="datetime-local" required>
          </label>
          <label>
            飞行高度（米）
            <input v-model.number="taskForm.flightHeight" type="number" min="10" max="500" required>
          </label>
        </div>

        <label class="check">
          <input type="checkbox" required>
          已确认设备状态、天气与 UOM 适飞空域
        </label>

        <button class="primary" type="submit">创建任务</button>
      </form>
    </div>

    <!-- 弹窗：新建项目 -->
    <div v-if="showProjectModal" class="modal-mask" @click.self="showProjectModal = false">
      <form class="modal" @submit.prevent="submitProject">
        <button type="button" class="close" @click="showProjectModal = false">×</button>
        <span class="kicker">NEW PROJECT</span>
        <h2>新建实践项目</h2>

        <label>
          项目名称
          <input v-model="projectForm.name">
        </label>

        <label>
          项目地点
          <input v-model="projectForm.location" required placeholder="省 / 市 / 区县 / 村">
        </label>

        <p class="form-hint">新项目拥有独立的茶园地图和地块数据。</p>

        <button class="primary" type="submit">创建并切换</button>
      </form>
    </div>

    <!-- 弹窗：任务详情 -->
    <div v-if="selectedTask" class="modal-mask" @click.self="selectedTask = null">
      <section class="modal task-detail">
        <button type="button" class="close" @click="selectedTask = null">×</button>
        <span class="kicker">MISSION #{{ selectedTask.id }}</span>
        <h2>{{ selectedTask.name }}</h2>

        <p v-if="taskDetailLoading">正在读取任务详情…</p>

        <template v-else>
          <div class="detail-status">
            <span class="status" :class="selectedTask.status">{{ selectedTask.status }}</span>
            <span>{{ selectedTask.date }}</span>
          </div>

          <dl>
            <div>
              <dt>关联地块</dt>
              <dd>{{ selectedTask.plot }}</dd>
            </div>
            <div>
              <dt>任务进度</dt>
              <dd>{{ selectedTask.progress }}%</dd>
            </div>
            <div>
              <dt>采集影像</dt>
              <dd>{{ selectedTask.imageCount }} 份</dd>
            </div>
            <div>
              <dt>异常线索</dt>
              <dd>{{ selectedTask.alertCount }} 处</dd>
            </div>
          </dl>

          <div class="progress detail-progress">
            <i :style="{ width: selectedTask.progress + '%' }"></i>
          </div>

          <h4>任务状态流转</h4>
          <div class="status-actions">
            <button
              class="ghost"
              :disabled="selectedTask.status === '待执行'"
              @click="changeTaskStatus('PENDING')"
            >
              设为待执行
            </button>
            <button
              class="primary"
              :disabled="selectedTask.status === '采集中'"
              @click="changeTaskStatus('COLLECTING')"
            >
              开始采集
            </button>
            <button
              class="complete-button"
              :disabled="selectedTask.status === '已完成'"
              @click="changeTaskStatus('COMPLETED')"
            >
              完成任务
            </button>
          </div>
          <button class="danger-button task-delete-button" @click="removeTask(selectedTask)">
            删除此任务
          </button>
        </template>
      </section>
    </div>

    <!-- Toast 提示 -->
    <transition name="toast">
      <div v-if="toast" class="toast">✓ {{ toast }}</div>
    </transition>
  </div>
</template>
