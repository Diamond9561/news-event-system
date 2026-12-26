import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, register as registerApi, getMe } from '@/api/auth'

const LOGIN_EPOCH_KEY = 'auth_login_epoch'

function createLoginEpoch() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID()
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')

  const userInfo = ref((() => {
    try {
      return JSON.parse(localStorage.getItem('userInfo') || 'null')
    } catch (e) {
      return null
    }
  })())

  const loginEpoch = ref(localStorage.getItem(LOGIN_EPOCH_KEY) || '')
  if (token.value && !loginEpoch.value) {
    loginEpoch.value = createLoginEpoch()
    localStorage.setItem(LOGIN_EPOCH_KEY, loginEpoch.value)
  } else if (!token.value && loginEpoch.value) {
    loginEpoch.value = ''
    localStorage.removeItem(LOGIN_EPOCH_KEY)
  }

  const isLoggedIn = computed(() => Boolean(token.value))

  const roleCode = computed(() => userInfo.value?.roleCode || '')

  function setSession(newToken, info) {
    token.value = newToken
    userInfo.value = info
    localStorage.setItem('token', newToken)
    localStorage.setItem('userInfo', JSON.stringify(info))
  }

  async function login(form) {
    const res = await loginApi(form)
    const data = res.result
    setSession(data.token, {
      id: data.id,
      username: data.username,
      realName: data.realName,
      roleCode: data.roleCode,
    })
    loginEpoch.value = createLoginEpoch()
    localStorage.setItem(LOGIN_EPOCH_KEY, loginEpoch.value)
    return data
  }

  async function register(form) {
    return registerApi(form)
  }

  async function fetchMe() {
    const res = await getMe()
    const data = res.result
    userInfo.value = data
    localStorage.setItem('userInfo', JSON.stringify(data))
    return data
  }

  function logout() {
    const identity = userInfo.value?.id || userInfo.value?.username
    if (identity) {
      localStorage.removeItem(`ai_chat_active_session:user:${identity}`)
      if (loginEpoch.value) localStorage.removeItem(`ai_chat_active_session:user:${identity}:${loginEpoch.value}`)
    }
    token.value = ''
    userInfo.value = null
    loginEpoch.value = ''
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    localStorage.removeItem(LOGIN_EPOCH_KEY)
  }

  return {
    token,
    userInfo,
    loginEpoch,
    isLoggedIn,
    roleCode,
    login,
    register,
    fetchMe,
    logout,
  }
})
