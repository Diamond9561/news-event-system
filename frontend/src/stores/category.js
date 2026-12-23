import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getCategoryList } from '@/api/category'

export const useCategoryStore = defineStore('category', () => {
  const categories = ref([])
  const loaded = ref(false)

  async function fetchCategories(force = false) {
    if (loaded.value && !force) return categories.value
    const res = await getCategoryList({ status: 1 })
    categories.value = res.result || []
    loaded.value = true
    return categories.value
  }

  function reset() {
    categories.value = []
    loaded.value = false
  }

  return { categories, loaded, fetchCategories, reset }
})
