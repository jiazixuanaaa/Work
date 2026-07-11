import { defineStore } from 'pinia'
import { ref } from 'vue'

import { resolveApiError, type ApiFailure } from '@/api/client'
import { fetchDirections, fetchPlatforms } from '@/api/modules/dictionaries'
import type { Direction, Platform } from '@/api/generated'

export const useDictionaryStore = defineStore('dictionaries', () => {
  const directions = ref<Direction[]>([])
  const platforms = ref<Platform[]>([])
  const loading = ref(false)
  const loaded = ref(false)
  const error = ref<ApiFailure | null>(null)
  let loadingPromise: Promise<void> | null = null

  async function loadDictionaries() {
    if (loaded.value) {
      return
    }

    if (loadingPromise) {
      return loadingPromise
    }

    loading.value = true
    error.value = null

    loadingPromise = (async () => {
      try {
        const [directionList, platformList] = await Promise.all([
          fetchDirections(),
          fetchPlatforms()
        ])
        directions.value = directionList.filter((item) => item.enabled)
        platforms.value = platformList.filter((item) => item.enabled)
        loaded.value = true
      } catch (currentError) {
        error.value = resolveApiError(currentError)
      } finally {
        loading.value = false
        loadingPromise = null
      }
    })()

    return loadingPromise
  }

  async function ensureDictionariesLoaded() {
    if (!loaded.value) {
      await loadDictionaries()
    }

    return loaded.value
  }

  async function retryFailedDictionaries() {
    return ensureDictionariesLoaded()
  }

  return {
    directions,
    platforms,
    loading,
    loaded,
    error,
    loadDictionaries,
    ensureDictionariesLoaded,
    retryFailedDictionaries
  }
})
