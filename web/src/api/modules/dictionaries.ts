import { DirectionService, PlatformService } from '@/api/generated'

import { unwrapData } from '@/api/client'

export async function fetchDirections() {
  return unwrapData(await DirectionService.listDirections())
}

export async function fetchPlatforms() {
  return unwrapData(await PlatformService.listPlatforms())
}
