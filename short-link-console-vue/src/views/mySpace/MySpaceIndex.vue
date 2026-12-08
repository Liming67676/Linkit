<template>
  <div style="display: flex; height: 100%">
    <GroupSidebar
      :groups="editableTabs"
      :selected-index="selectedIndex"
      :recycle-bin-nums="recycleBinNums"
      :user-name="userName"
      :user-initial="userInitial"
      :open="sidebarOpen"
      @select="handleSelectGroup"
      @add-group="showAddGroup"
      @view-charts="chartsVisible"
      @group-action="({ cmd, item }) => handleGroupAction(cmd, item)"
      @recycle="handleRecycle"
      @profile="handleProfile"
      @logout="showLogoutDrawer"
      @sort="handleGroupSort"
    />
    <div v-if="sidebarOpen" class="sidebar-mask" @click="sidebarOpen = false"></div>
    <!-- 主要数据展示区域 -->
    <div class="content-panel">
      <div class="mobile-bar">
        <button class="mobile-menu-btn" type="button" @click="sidebarOpen = true" aria-label="打开短链分组菜单">
          <span class="mobile-menu-icon"></span>
          短链分组
        </button>
        <span class="mobile-view-title">{{ isRecycleBin ? '回收站' : (editableTabs[selectedIndex]?.name || '我的空间') }}</span>
      </div>
      <div class="table-card">
        <LinkToolbar
          :is-recycle-bin="isRecycleBin"
          :recycle-bin-nums="recycleBinNums"
          :quick-url="quickUrl"
          :quick-url-loading="quickUrlLoading"
          @update:quick-url="quickUrl = $event"
          @quick-submit="submitQuickUrl"
          @batch-create="showAddLinkDrawerBatch"
        />
        <div class="page-progress" :class="{ active: tableLoading }"></div>
        <LinkTable
          :data="tableData"
          :loading="tableLoading"
          :is-recycle-bin="isRecycleBin"
          :selected-index="selectedIndex"
          :current="pageParams.current"
          :size="pageParams.size"
          :total="totalNums"
          @sort-change="({ order }) => handleSortChange({ prop: 'createTime', order })"
          @sort-tag="({ tag }) => setSortTag(tag)"
          @qr="showQrCode"
          @charts="chartsVisible"
          @edit="editLink"
          @delete="({ row, mode }) => showDeleteDrawer(row, mode)"
          @recover="recoverLink"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>
    <!-- 弹窗 -->
    <component :is="chartsComp" v-if="chartsMounted" ref="chartsInfoRef" :title="chartsInfoTitle" :info="chartsInfo"
      :tableInfo="tableInfo" :isGroup="isGroup" :nums="nums" :favicon="favicon1" :originUrl="originUrl1"
      :fullShortUrl="tableFullShortUrl"
      @changeTime="changeTime" @changePage="changePage" @loadAccessRecords="loadAccessRecords"></component>
    <!-- 右侧新建分组抽屉 -->
    <el-drawer
      v-model="isAddGroup"
      direction="rtl"
      size="420px"
      :show-close="true"
      @close="isAddGroup = false"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">新建短链接分组</span>
        </div>
      </template>
      <div class="drawer-step2">
        <el-form @submit.prevent="addGroup">
          <el-form-item label="分组名称">
            <el-input autocomplete="off" v-model="newGroupName" placeholder="请输入分组名称" @keyup.enter="addGroup" />
          </el-form-item>
        </el-form>
        <div style="display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px;">
          <el-button @click="isAddGroup = false">取消</el-button>
          <el-button type="primary" @click="addGroup" :loading="addGroupLoading">确认</el-button>
        </div>
      </div>
    </el-drawer>
    <!-- 右侧编辑分组抽屉 -->
    <el-drawer
      v-model="isEditGroup"
      direction="rtl"
      size="420px"
      :show-close="true"
      @close="isEditGroup = false"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">编辑短链接分组</span>
        </div>
      </template>
      <div class="drawer-step2">
        <el-form @submit.prevent="editGroup">
          <el-form-item label="分组名称">
            <el-input autocomplete="off" v-model="editGroupName" @keyup.enter="editGroup" />
          </el-form-item>
        </el-form>
        <div style="display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px;">
          <el-button @click="isEditGroup = false">取消</el-button>
          <el-button type="primary" @click="editGroup" :loading="editGroupLoading">确认</el-button>
        </div>
      </div>
    </el-drawer>
    <!-- 右侧删除分组确认抽屉 -->
    <el-drawer
      v-model="groupDeleteDrawer"
      direction="rtl"
      size="420px"
      :show-close="true"
      @close="closeGroupDeleteDrawer"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">删除分组</span>
        </div>
      </template>
      <div class="drawer-step2">
        <div style="padding: 16px 0;">
          <p style="font-size: 15px; color: #1d2129; margin-bottom: 8px;">
            确定删除「{{ groupDeleteTarget?.name }}」分组？
          </p>
          <p v-if="groupDeleteCheckLoading" style="font-size: 13px; color: #6b7280; line-height: 1.6;">
            正在校验分组内短链接数量...
          </p>
          <p v-else-if="groupDeleteCheckFailed" style="font-size: 13px; color: #f56c6c; line-height: 1.6;">
            分组短链接数量校验失败，请稍后重试。
          </p>
          <p v-else-if="groupDeleteHasLinks" style="font-size: 13px; color: #f56c6c; line-height: 1.6;">
            当前分组下还有 {{ groupDeleteTarget?.shortLinkCount ?? 0 }} 条短链接，不能删除。请先删除或移动短链接后再操作。
          </p>
          <p v-else style="font-size: 13px; color: #6b7280; line-height: 1.6;">
            删除后该分组不可恢复。请确认分组内没有需要保留的短链接。
          </p>
        </div>
        <div style="display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px;">
          <el-button @click="closeGroupDeleteDrawer">取消</el-button>
          <el-button
            type="primary"
            :disabled="groupDeleteCheckLoading || groupDeleteCheckFailed || groupDeleteHasLinks"
            :loading="groupDeleteCheckLoading || groupDeleteLoading"
            @click="confirmDeleteGroup"
          >
            确认删除
          </el-button>
        </div>
      </div>
    </el-drawer>
    <!-- 右侧创建短链抽屉 -->
    <el-drawer
      v-model="isAddLinkDrawer"
      title="创建短链接"
      direction="rtl"
      size="520px"
      :close-on-click-modal="true"
      :show-close="true"
      @close="onAddLinkDrawerClose"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">创建短链接</span>
        </div>
      </template>
      <div class="drawer-step2">
        <CreateLink ref="createLink1Ref" :groupInfo="editableTabs" @onSubmit="onCreateLinkSubmit" @cancel="onCreateLinkCancel"
          :defaultGid="pageParams.gid" :is-single="true" :domain="selectedDomain"></CreateLink>
      </div>
    </el-drawer>
    <!-- 右侧批量创建抽屉 -->
    <el-drawer
      v-model="isAddLinkDrawerBatch"
      title="批量创建短链接"
      direction="rtl"
      size="520px"
      :close-on-click-modal="true"
      :show-close="true"
      @close="onBatchLinkCancel"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">批量创建短链接</span>
        </div>
      </template>
      <div class="drawer-step2">
        <CreateLinks ref="createLink2Ref" :groupInfo="editableTabs" @onSubmit="onBatchLinkSubmit" @cancel="onBatchLinkCancel"
          :defaultGid="pageParams.gid" :domain="selectedDomain"></CreateLinks>
      </div>
    </el-drawer>
    <!-- 右侧编辑短链抽屉 -->
    <el-drawer
      v-model="isEditLink"
      title="编辑短链"
      direction="rtl"
      size="520px"
      :show-close="true"
      @close="isEditLink = false"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">编辑短链</span>
        </div>
      </template>
      <div class="drawer-step2">
        <EditLink ref="editLinkRef" :groupInfo="editableTabs" :editData="editData" @onSubmit="coverEditLink"
          @cancel="coverEditLink" @updatePage="updatePage"></EditLink>
      </div>
    </el-drawer>
    <!-- 右侧二维码抽屉 -->
    <el-drawer
      v-model="qrCodeDrawer"
      direction="rtl"
      size="420px"
      :show-close="true"
      @close="closeQrCode"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">二维码</span>
        </div>
      </template>
      <div class="drawer-step2" style="display: flex; flex-direction: column; align-items: center; gap: 24px; padding-top: 40px;">
        <div v-if="qrTarget" class="qr-target">
          <div class="qr-target-title">{{ qrTarget.describe || '短链接' }}</div>
          <div class="qr-target-url">{{ qrTarget.fullShortUrl }}</div>
        </div>
        <div v-if="qrCodeLoading" style="padding: 60px 0; color: #6b7280;">正在生成二维码...</div>
        <img v-else-if="qrCodeOssUrl" :src="qrCodeOssUrl" class="qr-code-img" alt="二维码" />
        <div v-else style="padding: 60px 0; color: #6b7280;">点击二维码图标生成</div>
        <el-button type="primary" @click="downloadQrCode" :disabled="!qrCodeOssUrl">下载二维码</el-button>
      </div>
    </el-drawer>
    <!-- 右侧删除确认抽屉 -->
    <el-drawer
      v-model="deleteDrawer"
      direction="rtl"
      size="420px"
      :show-close="true"
      @close="deleteDrawer = false"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">{{ deleteDrawerMode === 'recycle' ? '移入回收站' : '彻底删除' }}</span>
        </div>
      </template>
      <div class="drawer-step2">
        <div style="padding: 16px 0;">
          <p style="font-size: 15px; color: #1d2129; margin-bottom: 8px;">
            {{ deleteDrawerMode === 'recycle' ? '确定移入回收站？' : '确定彻底删除？' }}
          </p>
          <p style="font-size: 13px; color: #6b7280; line-height: 1.6;">
            <template v-if="deleteDrawerMode === 'recycle'">
              移入回收站后，短链接将停止访问，但仍可在回收站中恢复。
            </template>
            <template v-else>
              删除后短链跳转会失效，同时停止数据统计，此操作不可撤销。
            </template>
          </p>
        </div>
        <div style="display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px;">
          <el-button @click="deleteDrawer = false">取消</el-button>
          <el-button type="primary" @click="confirmDelete" :loading="deleteLoading">
            {{ deleteDrawerMode === 'recycle' ? '移入回收站' : '确认删除' }}
          </el-button>
        </div>
      </div>
    </el-drawer>
    <!-- 右侧个人信息抽屉（查看/编辑双模式） -->
    <el-drawer
      v-model="profileDrawer"
      direction="rtl"
      size="420px"
      :show-close="true"
      @close="profileDrawer = false"
    >
      <template #header>
        <div class="drawer-header">
          <el-button v-if="profileMode === 'edit'" text class="drawer-back" @click="profileMode = 'view'">
            <ArrowLeft class="el-icon" />
          </el-button>
          <span class="drawer-title">{{ profileMode === 'view' ? '个人信息' : '编辑个人信息' }}</span>
        </div>
      </template>

      <!-- 查看模式 -->
      <template v-if="profileMode === 'view'">
        <div class="drawer-step2">
          <div v-if="profileInfo" class="profile-card">
            <div class="profile-avatar">
              {{ userInitial }}
            </div>
            <div class="profile-name">{{ profileInfo.username }}</div>
            <div class="profile-details">
              <div class="profile-row">
                <span class="profile-label">用户名称</span>
                <span class="profile-value">{{ profileInfo.username }}</span>
              </div>
              <div class="profile-row">
                <span class="profile-label">手机号</span>
                <span class="profile-value">{{ profileInfo.phone || '-' }}</span>
              </div>
              <div class="profile-row">
                <span class="profile-label">姓名</span>
                <span class="profile-value">{{ profileInfo.realName || '-' }}</span>
              </div>
              <div class="profile-row">
                <span class="profile-label">邮箱</span>
                <span class="profile-value">{{ profileInfo.mail || '-' }}</span>
              </div>
            </div>
            <el-button type="primary" style="width:100%;margin-top:20px;border-radius:10px;height:42px;font-size:14px;" @click="switchToEdit">
              <Edit class="el-icon" /> 编辑个人信息
            </el-button>
          </div>
          <div v-else style="text-align:center;padding:40px;color:#6b7280">加载中...</div>
        </div>
      </template>

      <!-- 编辑模式 -->
      <template v-if="profileMode === 'edit'">
        <div class="drawer-step2">
          <div class="edit-profile-card">
            <el-form ref="editProfileFormRef" :model="editProfileForm" :rules="editProfileRules" label-width="0" status-icon>
              <el-form-item class="edit-field">
                <span class="edit-field-label">用户名称</span>
                <el-input v-model="editProfileForm.username" disabled />
              </el-form-item>
              <el-form-item class="edit-field" prop="phone">
                <span class="edit-field-label">手机号</span>
                <el-input v-model="editProfileForm.phone" placeholder="请输入手机号" maxlength="11" />
              </el-form-item>
              <el-form-item class="edit-field">
                <span class="edit-field-label">姓名</span>
                <el-input v-model="editProfileForm.realName" placeholder="请输入姓名" />
              </el-form-item>
              <el-form-item class="edit-field" prop="mail">
                <span class="edit-field-label">邮箱</span>
                <el-input v-model="editProfileForm.mail" placeholder="请输入邮箱" />
              </el-form-item>
              <el-form-item class="edit-field" prop="password">
                <span class="edit-field-label">密码</span>
                <el-input
                  v-model="editProfileForm.password"
                  type="password"
                  autocomplete="new-password"
                  placeholder="如需修改密码，请输入新密码"
                  show-password
                />
                <div class="field-tip">留空表示不修改密码；新密码至少8位，并同时包含大写字母、小写字母、数字和特殊符号。</div>
              </el-form-item>
            </el-form>
            <div style="display: flex; gap: 12px; margin-top: 28px;">
              <el-button style="flex:1;border-radius:10px;height:42px;font-size:14px;" @click="profileMode = 'view'">取消</el-button>
              <el-button type="primary" style="flex:1;border-radius:10px;height:42px;font-size:14px;" @click="submitEditProfile" :loading="editProfileLoading">保存</el-button>
            </div>
          </div>
        </div>
      </template>
    </el-drawer>
    <!-- 右侧退出确认抽屉 -->
    <el-drawer
      v-model="logoutDrawer"
      direction="rtl"
      size="420px"
      :show-close="true"
      @close="logoutDrawer = false"
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">退出登录</span>
        </div>
      </template>
      <div class="drawer-step2" style="display: flex; flex-direction: column; align-items: center; padding-top: 32px;">
        <div class="logout-icon">
          <UserFilled class="el-icon" />
        </div>
        <p style="font-size: 17px; font-weight: 600; color: #1d2129; margin: 16px 0 8px;">确认退出登录？</p>
        <p style="font-size: 14px; color: #6b7280; text-align: center; line-height: 1.6; max-width: 280px;">
          退出后需要重新登录<br />你的数据安全由我们保障，期待你再次回来
        </p>
        <div style="display: flex; flex-direction: column; gap: 12px; width: 100%; margin-top: 32px;">
          <el-button type="primary" style="border-radius: 10px; height: 44px; font-size: 15px;" @click="confirmLogout" :loading="logoutLoading">
            确认退出
          </el-button>
          <el-button style="border-radius: 10px; height: 44px; font-size: 15px;" @click="logoutDrawer = false">
            再想想
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, getCurrentInstance, watch, nextTick, shallowRef } from 'vue'
import { getUsername } from '@/core/auth.js'
// 统计抽屉里带着 echarts、中国/世界地图、html2canvas（约 1.2MB），改成按需加载：
// 先把模块取回来，再同步挂载组件，保证挂载后能立刻拿到 ref 调用 isVisible()
let chartsInfoModule = null
const loadChartsInfo = async () => {
  if (!chartsInfoModule) {
    const mod = await import('./components/chartsInfo/ChartsInfo.vue')
    chartsInfoModule = mod.default
  }
  return chartsInfoModule
}
import CreateLink from './components/createLink/CreateLink.vue'
import CreateLinks from './components/createLink/CreateLinks.vue'
import { getTodayFormatDate, getLastWeekFormatDate } from '@/utils/plugins.js'
import EditLink from './components/editLink/EditLink.vue'
import { ElMessage } from 'element-plus'
import { useQrCode } from './composables/useQrCode.js'
import { useAccountDrawer } from './composables/useAccountDrawer.js'
import GroupSidebar from './components/layout/GroupSidebar.vue'
import LinkToolbar from './components/linkTable/LinkToolbar.vue'
import LinkTable from './components/linkTable/LinkTable.vue'

const nums = ref(0)
const favicon1 = ref()
const originUrl1 = ref()
const { proxy } = getCurrentInstance()
const API = proxy.$API
// 统计抽屉：chartsComp 存已加载的组件，chartsMounted 控制是否挂载
const chartsComp = shallowRef(null)
const chartsMounted = ref(false)
const chartsInfoRef = ref()
const chartsInfoTitle = ref()
const chartsInfo = ref()
const tableInfo = ref()
const createLink1Ref = ref()
const createLink2Ref = ref()
let selectedIndex = ref(0)
const editableTabs = ref([])
const userName = ref('')
const userInitial = ref('')
const sidebarOpen = ref(false)

// 个人信息与退出登录抽屉
const {
  profileDrawer,
  profileMode,
  profileInfo,
  editProfileForm,
  editProfileFormRef,
  editProfileLoading,
  editProfileRules,
  showProfileDrawer,
  switchToEdit,
  submitEditProfile,
  logoutDrawer,
  logoutLoading,
  showLogoutDrawer,
  confirmLogout
} = useAccountDrawer({ api: API })

// 窄屏抽屉式侧栏的开关与联动
const handleSelectGroup = (index) => {
  changeSelectIndex(index)
  sidebarOpen.value = false
}
const handleRecycle = () => {
  recycleBin()
  sidebarOpen.value = false
}
const handleProfile = () => {
  showProfileDrawer()
  sidebarOpen.value = false
}

const statsFormData = reactive({
  endDate: getTodayFormatDate(),
  startDate: getLastWeekFormatDate(),
  size: 10,
  current: 1
})
const initStatsFormData = () => {
  statsFormData.endDate = getTodayFormatDate()
  statsFormData.startDate = getLastWeekFormatDate()
  statsFormData.current = 1
  statsFormData.size = 10
}
// 访问明细类数据（新老访客 / IP TOP / 访问记录）后端仅支持最近30天；
// 超范围时后端是“吞掉异常返回空卡片”，前端感知不到，所以在请求前主动收敛并提示
const STATS_LOG_MAX_DAYS = 30
const fmtDate = (d) => {
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}
const clampStatsRange = () => {
  const min = new Date()
  min.setHours(0, 0, 0, 0)
  min.setDate(min.getDate() - (STATS_LOG_MAX_DAYS - 1))
  const s = new Date(String(statsFormData.startDate).replace(' ', 'T'))
  if (!isNaN(s.getTime()) && s.getTime() < min.getTime()) {
    statsFormData.startDate = `${fmtDate(min)} 00:00:00`
    ElMessage.warning(`访问明细数据仅支持查询最近 ${STATS_LOG_MAX_DAYS} 天，已自动调整为从 ${fmtDate(min)} 起`)
    return true
  }
  return false
}
const applyStatsResult = (res) => {
  if (res?.data && res.data.success === false) {
    ElMessage.error(res.data.message || '统计数据加载失败')
    chartsInfo.value = null
    return
  }
  chartsInfo.value = res?.data?.data
}
const visitLink = {
  fullShortUrl: '',
  gid: '',
  enableStatus: null
}
const isGroup = ref(false)
const tableFullShortUrl = ref()
const tableGid = ref()
const chartsVisible = async (rowInfo, dateList) => {
  chartsInfoTitle.value = rowInfo?.describe
  const { fullShortUrl, gid, group, originUrl, favicon, enableStatus } = rowInfo
  originUrl1.value = originUrl
  favicon1.value = favicon
  isGroup.value = group
  tableFullShortUrl.value = fullShortUrl
  tableGid.value = gid
  visitLink.fullShortUrl = fullShortUrl
  visitLink.gid = gid
  visitLink.enableStatus = enableStatus
  // 先把组件模块取回来（首次会下载 chunk），再同步挂载 + 打开，避免异步挂载导致 ref 取不到
  const comp = await loadChartsInfo()
  if (!chartsComp.value) {
    chartsComp.value = comp
  }
  chartsMounted.value = true
  await nextTick()
  chartsInfoRef.value?.isVisible()
  if (!dateList) {
    initStatsFormData()
  } else {
    statsFormData.startDate = dateList?.[0] + ' 00:00:00'
    statsFormData.endDate = dateList?.[1] + ' 23:59:59'
  }
  clampStatsRange()
  let res = null
  if (group) {
    res = await API.group.queryGroupStats({ startDate: statsFormData.startDate, endDate: statsFormData.endDate, gid })
  } else {
    res = await API.smallLinkPage.queryLinkStats({ startDate: statsFormData.startDate, endDate: statsFormData.endDate, fullShortUrl, gid, enableStatus })
  }
  applyStatsResult(res)
}
const changeTimeData = async (rowInfo, dateList) => {
  const { fullShortUrl, gid, enableStatus } = rowInfo
  if (!dateList) {
    initStatsFormData()
  } else {
    statsFormData.startDate = dateList?.[0] + ' 00:00:00'
    statsFormData.endDate = dateList?.[1] + ' 23:59:59'
  }
  clampStatsRange()
  let res = null
  if (isGroup.value) {
    res = await API.group.queryGroupStats({ startDate: statsFormData.startDate, endDate: statsFormData.endDate, gid })
  } else {
    res = await API.smallLinkPage.queryLinkStats({ startDate: statsFormData.startDate, endDate: statsFormData.endDate, fullShortUrl, gid, enableStatus })
  }
  applyStatsResult(res)
}
const changeTime = (dateList) => {
  changeTimeData(visitLink, dateList)
}
const changePage = async (page) => {
  const { current, size } = page
  statsFormData.current = current ?? 1
  statsFormData.size = size ?? 10
  clampStatsRange()
  let tableRes = null
  if (isGroup.value) {
    tableRes = await API.group.queryGroupTable({ gid: tableGid.value, ...statsFormData })
  } else {
    tableRes = await API.smallLinkPage.queryLinkTable({
      gid: tableGid.value,
      fullShortUrl: tableFullShortUrl.value,
      ...statsFormData
    })
  }
  tableInfo.value = tableRes
}
const loadAccessRecords = async () => {
  clampStatsRange()
  if (isGroup.value) {
    const res = await API.group.queryGroupTable({ gid: tableGid.value, ...statsFormData })
    tableInfo.value = res
  } else {
    const res = await API.smallLinkPage.queryLinkTable({
      gid: tableGid.value,
      fullShortUrl: tableFullShortUrl.value,
      ...statsFormData
    })
    tableInfo.value = res
  }
}
const handleGroupAction = (cmd, item) => {
  if (cmd === 'edit') {
    showEditGroup(item.gid, item.name)
  } else if (cmd === 'delete') {
    showGroupDeleteDrawer(item)
  }
}
const handleGroupSort = async ({ oldIndex, newIndex }) => {
  if (selectedIndex.value === oldIndex) {
    selectedIndex.value = newIndex
  } else if (oldIndex < newIndex && selectedIndex.value > oldIndex && selectedIndex.value <= newIndex) {
    selectedIndex.value--
  } else if (oldIndex > newIndex && selectedIndex.value < oldIndex && selectedIndex.value >= newIndex) {
    selectedIndex.value++
  }
  const formData = editableTabs.value
  const [moved] = formData.splice(oldIndex, 1)
  formData.splice(newIndex, 0, moved)
  formData.forEach((item, index) => {
    item.sortOrder = index
  })
  const res = await API.group.sortGroup(formData)
  if (!res?.data?.success) {
    ElMessage.error(res?.data?.message)
  }
}
onMounted(async () => {
  const actualUsername = getUsername()
  userName.value = actualUsername
  userInitial.value = actualUsername?.charAt(0)?.toUpperCase() || 'U'
  // 首屏渲染完成后预取统计抽屉的 chunk，首次点击“查看统计”不用干等下载
  setTimeout(() => {
    loadChartsInfo().catch(() => {})
  }, 2000)
})
const tableData = ref([])
// 表格加载态：切换分组/翻页/排序期间覆盖旧数据，避免"左变右不变"
const tableLoading = ref(false)
// 请求序号：并发请求只认最后一次响应，避免旧分组的数据覆盖新分组
let requestSeq = 0
const DEFAULT_PAGE_SIZE = 10
// 进入回收站前的分页条数，切回分组时还原
let normalPageSize = DEFAULT_PAGE_SIZE
const pageParams = reactive({
  gid: null,
  current: 1,
  size: DEFAULT_PAGE_SIZE,
  orderTag: 'createTime',
  orderType: 'desc'
})
// 主动切分组时自己会发请求，这里临时屏蔽排序监听，避免重复请求
let skipSortWatch = false
watch(
  () => [pageParams.orderTag, pageParams.orderType],
  () => {
    if (isRecycleBin.value || skipSortWatch) return
    queryPage()
  }
)
// 表头下拉切换排序字段：必须回到第一页，且固定按降序（访问多的在前）
const setSortTag = (tag) => {
  pageParams.current = 1
  pageParams.orderType = 'desc'
  pageParams.orderTag = tag
}
const handleSortChange = ({ prop, order }) => {
  if (isRecycleBin.value || prop !== 'createTime') return
  pageParams.current = 1
  pageParams.orderTag = 'createTime'
  pageParams.orderType = order === 'ascending' ? 'asc' : 'desc'
}
const totalNums = ref(0)
// 列表结果缓存（stale-while-revalidate）：切回看过的分组时先用缓存秒开，再静默刷新
const pageCache = new Map()
const PAGE_CACHE_MAX = 30
const currentCacheKey = () =>
  [pageParams.gid, pageParams.current, pageParams.size, pageParams.orderTag, pageParams.orderType].join('|')
const queryPage = async () => {
  const seq = ++requestSeq
  pageParams.gid = editableTabs.value?.[selectedIndex.value]?.gid
  if (!pageParams.gid) {
    tableData.value = []
    totalNums.value = 0
    tableLoading.value = false
    return
  }
  nums.value = editableTabs.value?.[selectedIndex.value]?.shortLinkCount || 0
  const cacheKey = currentCacheKey()
  const cached = pageCache.get(cacheKey)
  // 命中缓存：先渲染旧数据（用户立刻看到内容），请求继续在后台刷新
  if (cached) {
    tableData.value = cached.records
    totalNums.value = cached.total
  }
  tableLoading.value = true
  try {
    const res = await API.smallLinkPage.queryPage(pageParams)
    // 期间又发了新请求，这份结果已经过期，直接丢弃
    if (seq !== requestSeq) return
    if (res?.data.success) {
      const records = res.data?.data?.records || []
      const total = +res.data?.data?.total || 0
      tableData.value = records
      totalNums.value = total
      pageCache.set(cacheKey, { records, total })
      if (pageCache.size > PAGE_CACHE_MAX) {
        pageCache.delete(pageCache.keys().next().value)
      }
    } else if (!cached) {
      // 没有缓存兜底时才清空，避免把已渲染的内容闪掉
      tableData.value = []
      totalNums.value = 0
      ElMessage.error(res?.data?.message || '加载失败')
    }
  } catch (e) {
    if (seq === requestSeq && !cached) {
      tableData.value = []
      totalNums.value = 0
    }
  } finally {
    if (seq === requestSeq) tableLoading.value = false
  }
}
const handleSizeChange = (val) => {
  pageParams.size = val
  // 改每页条数必须回到第一页，否则可能停在不存在的页码上
  pageParams.current = 1
  !isRecycleBin.value ? queryPage() : queryRecycleBinPage()
}
const handleCurrentChange = (val) => {
  pageParams.current = val
  !isRecycleBin.value ? queryPage() : queryRecycleBinPage()
}
const getGroupInfo = async (fn) => {
  try {
    // 列表刷新前记住当前选中的 gid，刷新后按 gid 找回，避免下标漂移选到别的分组
    const currentGid = editableTabs.value?.[selectedIndex.value]?.gid
    const res = await API.group.queryGroup()
    const groupList = [...(res?.data?.data || [])].reverse()
    editableTabs.value = groupList
    const gids = groupList.map(item => item.gid)
    if (gids.length > 0) {
      const countRes = await API.group.queryLinkCount({ requestParam: gids })
      if (countRes?.data?.success) {
        const countMap = {}
        ;(countRes.data.data || []).forEach(item => {
          countMap[item.gid] = item.shortLinkCount
        })
        editableTabs.value = groupList.map(item => ({
          ...item,
          shortLinkCount: countMap[item.gid] ?? item.shortLinkCount ?? 0
        }))
      }
    } else {
      selectedIndex.value = 0
      tableData.value = []
      totalNums.value = 0
      return
    }
    if (currentGid && editableTabs.value.length) {
      const idx = editableTabs.value.findIndex(item => item.gid === currentGid)
      selectedIndex.value = idx >= 0
        ? idx
        : Math.min(Math.max(selectedIndex.value, 0), editableTabs.value.length - 1)
    }
    fn && fn()
  } catch {
    // 请求失败时由 axios 统一提示，这里清空列表避免展示过期分组
    editableTabs.value = []
    tableData.value = []
    totalNums.value = 0
    selectedIndex.value = 0
  }
}
getGroupInfo(queryPage)
const updatePage = () => {
  // 增删改之后缓存必然失效，清掉避免先渲染出旧列表
  pageCache.clear()
  getGroupInfo(queryPage)
}
const isRecycleBin = ref(false)
const recycleBinNums = ref(0)
const queryRecycleBinPage = async () => {
  const seq = ++requestSeq
  tableLoading.value = true
  try {
    const res = await API.smallLinkPage.queryRecycleBin({
      current: pageParams.current,
      size: pageParams.size
    })
    if (seq !== requestSeq) return
    tableData.value = res.data?.data?.records || []
    totalNums.value = +res.data?.data?.total || 0
    recycleBinNums.value = totalNums.value
  } catch (e) {
    if (seq === requestSeq) {
      tableData.value = []
      totalNums.value = 0
    }
  } finally {
    if (seq === requestSeq) tableLoading.value = false
  }
}
const recycleBin = () => {
  // 记住分组视图的分页条数，切回来时还原（回收站沿用默认每页条数）
  normalPageSize = pageParams.size
  tableData.value = []
  totalNums.value = 0
  recycleBinNums.value = 0
  isRecycleBin.value = true
  selectedIndex.value = -1
  pageParams.current = 1
  pageParams.size = DEFAULT_PAGE_SIZE
  pageParams.orderTag = null
  pageParams.orderType = null
  queryRecycleBinPage()
}
const changeSelectIndex = (index) => {
  // 同一分组且请求还在路上时不重复发起，避免无效并发
  if (index === selectedIndex.value && tableLoading.value) return
  const fromRecycleBin = isRecycleBin.value
  selectedIndex.value = index
  isRecycleBin.value = false
  // 切分组必须回到第一页，否则会带着上一个分组的页码去查
  pageParams.current = 1
  if (fromRecycleBin) {
    tableData.value = []
    totalNums.value = 0
    pageParams.size = normalPageSize
  }
  if (!pageParams.orderTag) {
    // 从回收站回来需要补默认排序，这次赋值不要触发排序监听（下面已手动请求）
    skipSortWatch = true
    pageParams.orderTag = 'createTime'
    pageParams.orderType = 'desc'
    nextTick(() => {
      skipSortWatch = false
    })
  }
  queryPage()
}
const isAddGroup = ref(false)
const newGroupName = ref()
const addGroupLoading = ref(false)
const showAddGroup = () => {
  newGroupName.value = ''
  isAddGroup.value = true
}
const addGroup = async () => {
  const name = newGroupName.value?.trim()
  if (!name) {
    ElMessage.warning('分组名称不能为空')
    return
  }
  addGroupLoading.value = true
  try {
    const res1 = await API.group.addGroup({ name })
    if (res1?.data.success) {
      ElMessage.success('添加成功')
      isAddGroup.value = false
      getGroupInfo(queryPage)
    } else {
      ElMessage.error(res1?.data.message)
    }
  } catch {
    // 错误提示由 axios 统一处理
  } finally {
    addGroupLoading.value = false
  }
}
const groupDeleteDrawer = ref(false)
const groupDeleteTarget = ref(null)
const groupDeleteCheckLoading = ref(false)
const groupDeleteCheckFailed = ref(false)
const groupDeleteLoading = ref(false)
const groupDeleteHasLinks = computed(() => (groupDeleteTarget.value?.shortLinkCount ?? 0) > 0)
const showGroupDeleteDrawer = async (group) => {
  groupDeleteTarget.value = { ...group }
  groupDeleteDrawer.value = true
  groupDeleteCheckFailed.value = false
  groupDeleteCheckLoading.value = true
  try {
    const res = await API.group.queryLinkCount({ requestParam: [group.gid] })
    if (res?.data?.success) {
      const countInfo = res.data.data?.find(item => item.gid === group.gid)
      groupDeleteTarget.value.shortLinkCount = countInfo?.shortLinkCount ?? 0
    } else {
      groupDeleteCheckFailed.value = true
      ElMessage.error(res?.data?.message || '校验分组短链接数量失败')
    }
  } catch (error) {
    groupDeleteCheckFailed.value = true
    ElMessage.error(error?.response?.data?.message || '校验分组短链接数量失败')
  } finally {
    groupDeleteCheckLoading.value = false
  }
}
const closeGroupDeleteDrawer = (force = false) => {
  if ((groupDeleteLoading.value || groupDeleteCheckLoading.value) && !force) return
  groupDeleteDrawer.value = false
  groupDeleteTarget.value = null
}
const confirmDeleteGroup = async () => {
  if (!groupDeleteTarget.value) return
  if (groupDeleteCheckLoading.value) return
  if (groupDeleteCheckFailed.value) {
    ElMessage.warning('请重新打开删除确认并完成校验')
    return
  }
  if (groupDeleteHasLinks.value) {
    ElMessage.warning('该分组下存在短链接，不能删除')
    return
  }
  groupDeleteLoading.value = true
  try {
    const res = await API.group.deleteGroup({ gid: groupDeleteTarget.value.gid })
    if (res.data.success) {
      ElMessage.success('删除成功')
      selectedIndex.value = 0
      closeGroupDeleteDrawer(true)
      getGroupInfo(queryPage)
    } else {
      ElMessage.error(res.data.message)
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '删除失败')
  } finally {
    groupDeleteLoading.value = false
  }
}
const isEditGroup = ref(false)
const editGroupName = ref()
const editGid = ref('')
const editGroupLoading = ref(false)
const showEditGroup = (gid, name) => {
  editGid.value = gid
  editGroupName.value = name
  isEditGroup.value = true
}
const editGroup = async () => {
  const name = editGroupName.value?.trim()
  if (!name) {
    ElMessage.warning('分组名称不能为空')
    return
  }
  editGroupLoading.value = true
  try {
    const res = await API.group.editGroup({ gid: editGid.value, name })
    if (res.data.success) {
      ElMessage.success('编辑成功')
      isEditGroup.value = false
      getGroupInfo(queryPage)
    } else {
      ElMessage.error('编辑失败')
    }
  } catch {
    // 错误提示由 axios 统一处理
  } finally {
    editGroupLoading.value = false
  }
}
const isAddLinkDrawer = ref(false)
const isAddLinkDrawerBatch = ref(false)
const selectedDomain = ref('lnko.cn')
const quickUrl = ref('')
const quickUrlLoading = ref(false)
const quickUrlReg = /^https?:\/\/.+/
const submitQuickUrl = async () => {
  const url = quickUrl.value?.trim()
  if (!url) {
    ElMessage.warning('请输入以 http:// 或 https:// 开头的有效URL')
    return
  }
  if (!/^https?:\/\//.test(url)) {
    ElMessage.warning('请输入以 http:// 或 https:// 开头的有效URL')
    return
  }
  if (!quickUrlReg.test(url)) {
    ElMessage.warning('输入的链接格式无效，请检查后重试')
    return
  }
  quickUrlLoading.value = true
  try {
    const res = await API.smallLinkPage.queryTitle({ url: url })
    if (!res?.data?.success) {
      ElMessage.warning(res?.data?.message || '目标网站不可访问，请检查链接是否正确')
      return
    }
    const title = res?.data?.data || ''
    quickUrl.value = ''
    isAddLinkDrawer.value = true
    nextTick(() => {
      createLink1Ref.value?.initWithUrl(url, title, false)
    })
  } catch (error) {
    ElMessage.warning(error?.response?.data?.message || '目标网站不可访问，请检查链接是否正确')
  } finally {
    quickUrlLoading.value = false
  }
}
const onAddLinkDrawerClose = () => {
  quickUrl.value = ''
  createLink1Ref.value?.initFormData()
}
const onCreateLinkSubmit = () => {
  isAddLinkDrawer.value = false
  createLink1Ref.value?.initFormData()
  const currentGroup = editableTabs.value?.[selectedIndex.value]
  if (currentGroup) {
    currentGroup.shortLinkCount = (currentGroup.shortLinkCount ?? 0) + 1
    nums.value = currentGroup.shortLinkCount
  }
  queryPage()
}
const onCreateLinkCancel = () => {
  isAddLinkDrawer.value = false
  createLink1Ref.value?.initFormData()
}
const showAddLinkDrawerBatch = () => {
  isAddLinkDrawerBatch.value = true
}
const onBatchLinkSubmit = () => {
  isAddLinkDrawerBatch.value = false
  createLink2Ref.value?.initFormData()
  getGroupInfo(queryPage)
}
const onBatchLinkCancel = () => {
  isAddLinkDrawerBatch.value = false
  createLink2Ref.value?.initFormData()
}
const normalizeUrl = (url) => {
  return url?.startsWith('http://') || url?.startsWith('https://') ? url : `https://${url}`
}
const isEditLink = ref(false)
const editLinkRef = ref()
const editData = ref()
const editLink = (data) => {
  editData.value = data
  isEditLink.value = true
}
const coverEditLink = () => {
  isEditLink.value = false
}

// 二维码抽屉
const {
  qrCodeDrawer,
  qrCodeOssUrl,
  qrCodeLoading,
  qrTarget,
  showQrCode,
  closeQrCode,
  downloadQrCode
} = useQrCode({ api: API, normalizeUrl })

// 删除确认抽屉
const deleteDrawer = ref(false)
const deleteDrawerMode = ref('recycle')
const deleteTarget = ref(null)
const deleteLoading = ref(false)
const showDeleteDrawer = (row, mode) => {
  deleteTarget.value = row
  deleteDrawerMode.value = mode
  deleteDrawer.value = true
}
const confirmDelete = async () => {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    const { gid, fullShortUrl } = deleteTarget.value
    if (deleteDrawerMode.value === 'recycle') {
      const res = await API.smallLinkPage.toRecycleBin({ gid, fullShortUrl })
      if (res?.data?.code !== '0') {
        ElMessage.error(res.data.message)
      } else {
        ElMessage.success('已移入回收站')
        getGroupInfo(queryPage)
      }
    } else {
      const res = await API.smallLinkPage.removeLink({ gid, fullShortUrl })
      if (res?.data?.code !== '0') {
        ElMessage.error(res.data.message)
      } else {
        ElMessage.success('已删除')
        queryRecycleBinPage()
      }
    }
  } catch {
    // 错误提示由 axios 统一处理
  } finally {
    deleteLoading.value = false
    deleteDrawer.value = false
    deleteTarget.value = null
  }
}

const recoverLink = (data) => {
  const { gid, fullShortUrl } = data
  API.smallLinkPage
    .recoverLink({ gid, fullShortUrl })
    .then((res) => {
      if (res?.data?.success === false) {
        ElMessage.error(res?.data?.message || '恢复失败')
      } else {
        ElMessage.success('恢复成功')
        queryRecycleBinPage()
        getGroupInfo()
      }
    })
    .catch(() => {
      ElMessage.error('恢复失败')
    })
}
</script>

<style lang="scss" scoped>
// 主色调
$primary: #3464e0;
$primary-light: #4f7df3;
$primary-bg: #eef1fb;
$sidebar-bg: #ffffff;
$content-bg: #f2f4f8;
$card-bg: #ffffff;
$text-primary: #1d2129;
$text-secondary: #4e5969;
$text-muted: #6b7280;
$border-color: #e5e6eb;
$shadow-sm: 0 1px 3px rgba(0, 0, 0, 0.06);
$shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
$shadow-hover: 0 6px 20px rgba(0, 0, 0, 0.1);

// 内容面板
.content-panel {
  flex: 1;
  height: 100%;
  min-width: 0;
  background: $content-bg;
  padding: 20px;
  overflow-y: auto;
}

.table-card {
  height: 100%;
  width: 100%;
  background: $card-bg;
  display: flex;
  flex-direction: column;
  position: relative;
  border-radius: 14px;
  box-shadow: $shadow;
  overflow: hidden;
}

// 窄屏移动端工具条与遮罩（默认隐藏）
.mobile-bar {
  display: none;
}

.sidebar-mask {
  display: none;
}

// 二维码抽屉里的目标短链信息
.qr-target {
  width: 100%;
  text-align: center;
  padding: 0 8px;

  .qr-target-title {
    font-size: 15px;
    font-weight: 600;
    color: $text-primary;
    overflow: hidden;
    text-overflow: ellipsis;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }

  .qr-target-url {
    margin-top: 4px;
    font-size: 12px;
    color: $text-muted;
    word-break: break-all;
  }
}

// 个人信息卡片
.profile-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 0;
}

.profile-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3464e0, #4f7df3);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  font-weight: 700;
  box-shadow: 0 4px 14px rgba(52, 100, 224, 0.35);
  margin-bottom: 12px;
}

.profile-name {
  font-size: 18px;
  font-weight: 600;
  color: #1d2129;
  margin-bottom: 24px;
}

.profile-details {
  width: 100%;
  background: #f8f9fc;
  border-radius: 12px;
  padding: 8px 16px;
}

.profile-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #eef0f2;

  &:last-child {
    border-bottom: none;
  }

  .profile-label {
    font-size: 14px;
    color: #6b7280;
  }

  .profile-value {
    font-size: 14px;
    font-weight: 500;
    color: #1d2129;
  }
}

// 退出抽屉
.logout-icon {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: #eef2ff;
  display: flex;
  align-items: center;
  justify-content: center;

  .el-icon {
    font-size: 32px;
    color: #3464e0;
  }
}

// 空状态
// 切换分组时的细进度条：不遮挡内容，切换不再有"卡住"感
.page-progress {
  position: relative;
  height: 2px;
  width: 100%;
  overflow: hidden;
  opacity: 0;
  transition: opacity 0.25s;

  &.active {
    opacity: 1;
    background: #eef2ff;
  }

  &.active::after {
    content: '';
    position: absolute;
    top: 0;
    left: -40%;
    width: 40%;
    height: 100%;
    background: linear-gradient(90deg, #3464e0, #78dffc);
    animation: page-progress-run 1s ease-in-out infinite;
  }
}

@keyframes page-progress-run {
  0% {
    left: -40%;
  }
  100% {
    left: 100%;
  }
}

// 右侧抽屉
.drawer-header {
  display: flex;
  align-items: center;
  width: 100%;
  gap: 8px;

  .drawer-back {
    font-size: 20px;
    color: $text-muted;
    padding: 4px;
    border-radius: 6px;

    &:hover {
      color: $primary;
      background: $primary-bg;
    }
  }

  .drawer-title {
    font-size: 18px;
    font-weight: 700;
    color: $text-primary;
  }
}

// 编辑个人信息表单
.edit-profile-card {
  padding: 8px 0;
}

.edit-field {
  margin-bottom: 18px;
}

:deep(.edit-field.el-form-item) {
  display: block;
}

.edit-field-label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: #6b7280;
  margin-bottom: 6px;
}

.field-tip {
  margin-top: 6px;
  line-height: 18px;
  font-size: 12px;
  color: $text-muted;
}

:deep(.edit-field .el-input__wrapper) {
  border-radius: 10px;
  box-shadow: 0 0 0 1px #e5e6eb inset;
  transition: box-shadow 0.2s;

  &:hover {
    box-shadow: 0 0 0 1px #3464e0 inset;
  }
}

:deep(.edit-field .el-input.is-disabled .el-input__wrapper) {
  background: #f7f8fa;
}

.drawer-step2 {
  padding: 8px 4px;
}

// 选中标识样式
.selectedItem {
  background: $primary-bg !important;
  color: $primary;
}

// 标签页
.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.sortable-header {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
  user-select: none;
}

.sort-arrows {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #b8bfd0;
  line-height: 1;
}

.sort-arrows.active {
  color: #8c95a8;
}

.sort-arrow {
  font-size: 12px;
  margin: -2px 0;
}

.sort-arrow.active {
  color: $primary;
  font-weight: 700;
}

// 排序索引高亮
.orderIndex {
  color: $primary;
}

// 删除确认弹窗样式
:deep(.el-popconfirm) {
  .el-popconfirm__main {
    font-size: 14px;
    color: $text-primary;
    line-height: 1.5;
    padding: 4px 0;
  }

  .el-popconfirm__action {
    margin-top: 12px;
    display: flex;
    gap: 8px;
    justify-content: flex-end;

    .el-button {
      height: 32px;
      padding: 0 16px;
      border-radius: 6px;
      font-size: 13px;
      font-weight: 500;
    }

    .el-button--primary {
      background: $primary;
      border-color: $primary;

      &:hover {
        background: $primary-light;
        border-color: $primary-light;
      }
    }
  }
}

:deep(.el-popper.is-light) {
  border-radius: 10px;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.12);
}

// 表格内二维码组件
:deep(.qr-code-wrapper) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;

  &:hover {
    background: #f0f2f5;
  }
}

.qr-code-img {
  width: 240px;
  height: 240px;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  object-fit: contain;
}

@media (max-width: 1024px) {
  .content-panel {
    padding: 12px;
  }

  .mobile-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
    padding: 0 2px;
  }

  .mobile-menu-btn {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    height: 36px;
    padding: 0 14px;
    border: 1px solid $border-color;
    border-radius: 10px;
    background: #fff;
    color: $text-primary;
    font-size: 14px;
    font-weight: 500;
    cursor: pointer;

    &:hover {
      border-color: $primary;
      color: $primary;
    }
  }

  .mobile-menu-icon {
    width: 16px;
    height: 12px;
    position: relative;
    display: inline-block;
    border-top: 2px solid currentColor;
    border-bottom: 2px solid currentColor;

    &::after {
      content: '';
      position: absolute;
      left: 0;
      right: 0;
      top: 50%;
      height: 2px;
      margin-top: -1px;
      background: currentColor;
    }
  }

  .mobile-view-title {
    font-size: 15px;
    font-weight: 600;
    color: $text-secondary;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .sidebar-mask {
    display: block;
    position: fixed;
    top: 56px;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.35);
    z-index: 1500;
  }
}
</style>
