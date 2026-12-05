import { reactive, ref } from 'vue'
import { cloneDeep } from 'lodash'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { getUsername, removeKey, removeUsername } from '@/core/auth.js'

const passwordPattern = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z\d]).{8,}$/

export function useAccountDrawer({ api }) {
  const router = useRouter()
  const profileDrawer = ref(false)
  const profileMode = ref('view')
  const profileInfo = ref(null)
  const editProfileForm = ref({})
  const editProfileFormRef = ref()
  const editProfileLoading = ref(false)
  const logoutDrawer = ref(false)
  const logoutLoading = ref(false)

  const emptyProfile = () => ({
    username: getUsername() || '',
    phone: '',
    realName: '',
    mail: ''
  })

  const showProfileDrawer = async () => {
    profileMode.value = 'view'
    profileDrawer.value = true
    try {
      const res = await api.user.queryUserByUsername(getUsername())
      profileInfo.value = res?.data?.data || emptyProfile()
    } catch {
      profileInfo.value = emptyProfile()
    }
  }

  const switchToEdit = async () => {
    try {
      const res = await api.user.queryUserInfo(getUsername())
      editProfileForm.value = cloneDeep(res?.data?.data || profileInfo.value || emptyProfile())
    } catch {
      editProfileForm.value = cloneDeep(profileInfo.value || emptyProfile())
    }
    editProfileForm.value.password = ''
    profileMode.value = 'edit'
  }

  const editProfileRules = reactive({
    phone: [
      { required: true, message: '请输入手机号', trigger: 'blur' },
      { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' },
      { min: 11, max: 11, message: '手机号必须是11位', trigger: 'blur' }
    ],
    mail: [
      { required: true, message: '请输入邮箱', trigger: 'blur' },
      {
        pattern: /^([a-zA-Z]|[0-9])[\w-]+@[a-zA-Z0-9]+\.([a-zA-Z]{2,4})$/,
        message: '请输入正确的邮箱',
        trigger: 'blur'
      }
    ],
    password: [
      {
        validator: (rule, value, callback) => {
          if (!value) {
            callback()
            return
          }
          if (!passwordPattern.test(value)) {
            callback(new Error('密码需至少8位，且包含大写字母、小写字母、数字和特殊符号'))
            return
          }
          callback()
        },
        trigger: 'blur'
      }
    ]
  })

  const submitEditProfile = async () => {
    const formEl = editProfileFormRef.value
    if (!formEl) return
    formEl.validate(async (valid) => {
      if (!valid) return
      editProfileLoading.value = true
      try {
        const res = await api.user.editUser(editProfileForm.value)
        if (res?.data?.code !== '0') {
          ElMessage.error(res.data.message)
          return
        }
        ElMessage.success('修改成功')
        const infoRes = await api.user.queryUserByUsername(getUsername())
        profileInfo.value = infoRes?.data?.data || emptyProfile()
        profileMode.value = 'view'
      } finally {
        editProfileLoading.value = false
      }
    })
  }

  const showLogoutDrawer = () => {
    logoutDrawer.value = true
  }

  const confirmLogout = async () => {
    logoutLoading.value = true
    try {
      await api.user.logout()
      ElMessage.success('已安全退出')
    } catch {
      ElMessage.warning('服务端退出失败，已清除本地登录状态')
    } finally {
      removeUsername()
      removeKey()
      logoutDrawer.value = false
      logoutLoading.value = false
      router.push('/login')
    }
  }

  return {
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
  }
}
