export type WidgetStyleId = 'midnight' | 'daylight' | 'mono' | 'aurora' | 'papercut' | 'photo'

export type WidgetDateFormat = 'weekdayDate' | 'dayDateYear' | 'short' | 'weekdayOnly'

export interface WidgetStyleConfig {
  id: WidgetStyleId
  label: string
  background: string
  border: string
  accent: string
  textPrimary: string
  textMuted: string
  divider: string
  borderRadius: string
  isDark: boolean
  isPhoto?: boolean
}

export interface WidgetInstance {
  id: string
  kind: 'wide_4x2'
  style: WidgetStyleId
  /**
   * slot 0: main clock (null means phone/browser's detected local timezone)
   * slot 1..4: secondary city timezones (null means hidden)
   */
  slots: [string | null, string | null, string | null, string | null, string | null]
  isInitialized: boolean
  dateFormat?: WidgetDateFormat
  showDate?: boolean

  // Photo background clock theme features
  photoUrl?: string
  photoAlbumId?: string
  photoDimming?: number // 0.1 to 0.8 (dimming overlay on the clock)
  photoBlur?: number // 0 to 10px blur on the clock photo
  autoRotatePhoto?: boolean
  rotateIntervalSec?: number
}

export interface PhotoItem {
  id: string
  title: string
  url: string
  source: 'google_album' | 'curated' | 'upload'
  albumName?: string
}

export interface PhotoAlbum {
  id: string
  title: string
  description: string
  coverUrl: string
  photos: PhotoItem[]
}
