import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, register as registerApi, getMe } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')

  const userInfo = ref((() => {
    try {
      return JSON.parse(localStorage.getItem('userInfo') || 'null')
    } catch (e) {
      return null
    }
  })())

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
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    roleCode,
    login,
    register,
    fetchMe,
    logout,
  }
})